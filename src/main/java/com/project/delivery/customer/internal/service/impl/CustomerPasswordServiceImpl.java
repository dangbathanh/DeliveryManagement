package com.project.delivery.customer.internal.service.impl;

import com.project.delivery.auth.api.service.RefreshSessionService;
import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.core.model.RedisCompareAndDeleteResult;
import com.project.delivery.core.model.RedisCompareAndSetResult;
import com.project.delivery.core.security.SecureTokenGenerator;
import com.project.delivery.core.service.RedisService;
import com.project.delivery.core.util.AccountInputNormalizer;
import com.project.delivery.core.util.Sha256TokenHasher;
import com.project.delivery.customer.api.dto.request.CustomerForgotPasswordRequest;
import com.project.delivery.customer.api.dto.request.CustomerResetPasswordRequest;
import com.project.delivery.customer.api.dto.request.CustomerVerifyPasswordResetOtpRequest;
import com.project.delivery.customer.api.dto.response.CustomerPasswordResetTokenResponse;
import com.project.delivery.customer.api.service.CustomerPasswordService;
import com.project.delivery.customer.internal.constant.CustomerPasswordResetErrorCode;
import com.project.delivery.customer.internal.entity.Customer;
import com.project.delivery.customer.internal.model.CustomerPasswordResetAuthorization;
import com.project.delivery.customer.internal.model.CustomerPasswordResetOtpSession;
import com.project.delivery.customer.internal.repository.CustomerRepository;
import com.project.delivery.customer.internal.service.CustomerPasswordResetOtpEmailService;
import com.project.delivery.customer.internal.service.CustomerPasswordResetTransactionalService;
import com.project.delivery.customer.internal.util.CustomerPasswordResetRedisKeyFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import static com.project.delivery.core.constant.BaseConstant.PASSWORD_RESET_MAX_ATTEMPT;
import static com.project.delivery.core.constant.BaseConstant.PASSWORD_RESET_MAX_RESEND;
import static com.project.delivery.core.constant.BaseConstant.PASSWORD_RESET_OTP_TTL;
import static com.project.delivery.core.constant.BaseConstant.PASSWORD_RESET_RESEND_COOLDOWN;
import static com.project.delivery.core.constant.BaseConstant.PASSWORD_RESET_SESSION_TTL;
import static com.project.delivery.core.constant.BaseConstant.PASSWORD_RESET_TOKEN_BYTE_LENGTH;
import static com.project.delivery.core.constant.BaseConstant.PASSWORD_RESET_TOKEN_TTL;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerPasswordServiceImpl
        implements CustomerPasswordService {

    private static final int REQUEST_CAS_MAX_ATTEMPTS = 5;
    private static final int TOKEN_CREATE_MAX_ATTEMPTS = 3;

    private final CustomerRepository customerRepository;
    private final RedisService redisService;
    private final PasswordEncoder passwordEncoder;
    private final Sha256TokenHasher tokenHasher;
    private final SecureTokenGenerator secureTokenGenerator;
    private final CustomerPasswordResetOtpEmailService emailService;
    private final CustomerPasswordResetTransactionalService
            customerPasswordResetTransactionalService;
    private final RefreshSessionService refreshSessionService;

    @Override
    public void requestResetOtp(
            CustomerForgotPasswordRequest request,
            Locale locale
    ) {
        String email = AccountInputNormalizer.email(request.email());

        Optional<Long> customerId = customerRepository.findByEmail(email)
                .map(Customer::getId);

        if (customerId.isEmpty()) {
            return;
        }

        String redisKey = CustomerPasswordResetRedisKeyFactory.pending(email);

        for (int attempt = 0;
             attempt < REQUEST_CAS_MAX_ATTEMPTS;
             attempt++) {
            Instant now = Instant.now();

            CustomerPasswordResetOtpSession currentSession = redisService.get(
                            redisKey,
                            CustomerPasswordResetOtpSession.class
                    )
                    .orElse(null);

            if (currentSession == null) {
                if (createOtpSession(
                        redisKey,
                        customerId.get(),
                        email,
                        locale,
                        now
                )) {
                    return;
                }

                continue;
            }

            if (!isCurrentCustomerSession(
                    currentSession,
                    customerId.get(),
                    email
            )) {
                redisService.compareAndDelete(
                        redisKey,
                        currentSession
                );
                continue;
            }

            if (!now.isBefore(currentSession.sessionExpiresAt())) {
                redisService.compareAndDelete(
                        redisKey,
                        currentSession
                );
                continue;
            }

            if (now.isBefore(currentSession.resendAvailableAt())
                    || currentSession.resendCount()
                    >= PASSWORD_RESET_MAX_RESEND
                    || currentSession.attemptCount()
                    >= PASSWORD_RESET_MAX_ATTEMPT) {
                return;
            }

            if (resendOtp(
                    redisKey,
                    currentSession,
                    locale,
                    now
            )) {
                return;
            }
        }

        log.warn(
                "Customer password reset request reached CAS retry limit. customerId={}",
                customerId.get()
        );
    }

    @Override
    public CustomerPasswordResetTokenResponse verifyResetOtp(
            CustomerVerifyPasswordResetOtpRequest request
    ) {
        String email = AccountInputNormalizer.email(request.email());

        String pendingKey = CustomerPasswordResetRedisKeyFactory.pending(email);

        CustomerPasswordResetOtpSession session = redisService.get(
                        pendingKey,
                        CustomerPasswordResetOtpSession.class
                )
                .orElseThrow(this::resetSessionInvalid);

        Instant now = Instant.now();

        if (!isSessionForEmail(session, email)) {
            redisService.compareAndDelete(
                    pendingKey,
                    session
            );
            throw resetSessionInvalid();
        }

        if (!now.isBefore(session.sessionExpiresAt())) {
            redisService.compareAndDelete(
                    pendingKey,
                    session
            );
            throw resetSessionInvalid();
        }

        if (session.attemptCount() >= PASSWORD_RESET_MAX_ATTEMPT) {
            throw new BusinessException(
                    CustomerPasswordResetErrorCode.OTP_BLOCKED
            );
        }

        if (!now.isBefore(session.otpExpiredAt())) {
            throw new BusinessException(
                    CustomerPasswordResetErrorCode.OTP_EXPIRED
            );
        }

        if (!passwordEncoder.matches(
                request.otp(),
                session.otpHash()
        )) {
            handleWrongOtp(
                    pendingKey,
                    session
            );
        }

        Customer customer = customerRepository.findById(
                        session.accountId()
                )
                .filter(currentCustomer -> Objects.equals(
                        currentCustomer.getEmail(),
                        email
                ))
                .orElseThrow(this::resetSessionInvalid);

        String passwordHashFingerprint = tokenHasher.hash(
                customer.getPassword()
        );

        CreatedResetAuthorization createdAuthorization =
                createResetAuthorization(
                        session,
                        passwordHashFingerprint,
                        now
                );

        RedisCompareAndDeleteResult consumeResult =
                redisService.compareAndDelete(
                        pendingKey,
                        session
                );

        if (consumeResult != RedisCompareAndDeleteResult.DELETED) {
            redisService.compareAndDelete(
                    createdAuthorization.redisKey(),
                    createdAuthorization.authorization()
            );
            throw resetSessionInvalid();
        }

        log.info(
                "Customer password reset OTP verified. customerId={}",
                session.accountId()
        );

        return new CustomerPasswordResetTokenResponse(
                createdAuthorization.rawToken(),
                PASSWORD_RESET_TOKEN_TTL.toSeconds()
        );
    }

    @Override
    public void resetPassword(CustomerResetPasswordRequest request) {
        if (!Objects.equals(
                request.newPassword(),
                request.confirmPassword()
        )) {
            throw new BusinessException(
                    CustomerPasswordResetErrorCode.PASSWORD_CONFIRMATION_MISMATCH
            );
        }

        String tokenHash = tokenHasher.hash(request.resetToken());
        String redisKey = CustomerPasswordResetRedisKeyFactory.authorization(
                tokenHash
        );

        CustomerPasswordResetAuthorization availableAuthorization =
                redisService.get(
                                redisKey,
                                CustomerPasswordResetAuthorization.class
                        )
                        .filter(authorization -> authorization.state()
                                == CustomerPasswordResetAuthorization.State.AVAILABLE)
                        .orElseThrow(this::resetTokenInvalid);

        CustomerPasswordResetAuthorization processingAuthorization =
                availableAuthorization.startProcessing();

        RedisCompareAndSetResult claimResult =
                redisService.compareAndSetKeepTtl(
                        redisKey,
                        availableAuthorization,
                        processingAuthorization
                );

        if (claimResult != RedisCompareAndSetResult.UPDATED) {
            throw resetTokenInvalid();
        }

        boolean passwordUpdated;

        try {
            String encodedPassword = passwordEncoder.encode(
                    request.newPassword()
            );

            passwordUpdated = customerPasswordResetTransactionalService
                    .updatePasswordIfAuthorizationIsValid(
                            processingAuthorization,
                            encodedPassword
                    );
        } catch (RuntimeException exception) {
            releaseAuthorizationClaim(
                    redisKey,
                    processingAuthorization,
                    availableAuthorization,
                    exception
            );
            throw exception;
        }

        if (!passwordUpdated) {
            redisService.compareAndDelete(
                    redisKey,
                    processingAuthorization
            );
            throw resetTokenInvalid();
        }

        /*
         * Transaction update password đã commit trước khi đến đây.
         * Revoke session là side effect security quan trọng nên thực hiện
         * trước khi consume authorization PROCESSING.
         */
        refreshSessionService.revokeAllSessions(
                AccountType.CUSTOMER,
                processingAuthorization.customerId()
        );

        RedisCompareAndDeleteResult consumeResult =
                redisService.compareAndDelete(
                        redisKey,
                        processingAuthorization
                );

        if (consumeResult == RedisCompareAndDeleteResult.MISMATCH) {
            throw new IllegalStateException(
                    "Customer password reset authorization cleanup failed"
            );
        }

        log.info(
                "Customer password reset completed. customerId={}",
                processingAuthorization.customerId()
        );
    }

    private boolean createOtpSession(
            String redisKey,
            Long customerId,
            String email,
            Locale locale,
            Instant now
    ) {
        String rawOtp = secureTokenGenerator.generateSixDigitOtp();

        CustomerPasswordResetOtpSession session =
                new CustomerPasswordResetOtpSession(
                        customerId,
                        email,
                        passwordEncoder.encode(rawOtp),
                        0,
                        0,
                        now.plus(PASSWORD_RESET_OTP_TTL),
                        now.plus(PASSWORD_RESET_RESEND_COOLDOWN),
                        now.plus(PASSWORD_RESET_SESSION_TTL)
                );

        boolean created = redisService.setIfAbsent(
                redisKey,
                session,
                PASSWORD_RESET_SESSION_TTL
        );

        if (!created) {
            return false;
        }

        try {
            emailService.sendPasswordResetOtp(
                    email,
                    rawOtp,
                    locale
            );

            log.info(
                    "Customer password reset OTP session created. customerId={}",
                    customerId
            );
        } catch (RuntimeException exception) {
            try {
                redisService.compareAndDelete(
                        redisKey,
                        session
                );
            } catch (RuntimeException cleanupException) {
                exception.addSuppressed(cleanupException);
            }

            log.error(
                    "Failed to send initial customer password reset OTP. customerId={}",
                    customerId,
                    exception
            );
        }

        return true;
    }

    private boolean resendOtp(
            String redisKey,
            CustomerPasswordResetOtpSession currentSession,
            Locale locale,
            Instant now
    ) {
        String rawOtp = secureTokenGenerator.generateSixDigitOtp();

        CustomerPasswordResetOtpSession updatedSession =
                currentSession.withNewOtp(
                        passwordEncoder.encode(rawOtp),
                        now.plus(PASSWORD_RESET_OTP_TTL),
                        now.plus(PASSWORD_RESET_RESEND_COOLDOWN)
                );

        RedisCompareAndSetResult result =
                redisService.compareAndSetKeepTtl(
                        redisKey,
                        currentSession,
                        updatedSession
                );

        if (result != RedisCompareAndSetResult.UPDATED) {
            return false;
        }

        try {
            emailService.sendPasswordResetOtp(
                    updatedSession.email(),
                    rawOtp,
                    locale
            );

            log.info(
                    "Customer password reset OTP resent. customerId={} resendCount={}",
                    updatedSession.accountId(),
                    updatedSession.resendCount()
            );
        } catch (RuntimeException exception) {
            /*
             * SMTP có thể đã nhận thư trước khi client nhận lỗi.
             * Giữ session mới để OTP đã gửi không bị vô hiệu hóa.
             */
            log.error(
                    "Failed to resend customer password reset OTP. customerId={}",
                    updatedSession.accountId(),
                    exception
            );
        }

        return true;
    }

    private void handleWrongOtp(
            String redisKey,
            CustomerPasswordResetOtpSession currentSession
    ) {
        CustomerPasswordResetOtpSession updatedSession =
                currentSession.withWrongAttempt();

        RedisCompareAndSetResult result =
                redisService.compareAndSetKeepTtl(
                        redisKey,
                        currentSession,
                        updatedSession
                );

        if (result != RedisCompareAndSetResult.UPDATED) {
            throw resetSessionInvalid();
        }

        log.warn(
                "Customer password reset OTP rejected. customerId={} attemptCount={}",
                updatedSession.accountId(),
                updatedSession.attemptCount()
        );

        if (updatedSession.attemptCount()
                >= PASSWORD_RESET_MAX_ATTEMPT) {
            throw new BusinessException(
                    CustomerPasswordResetErrorCode.OTP_BLOCKED
            );
        }

        throw new BusinessException(
                CustomerPasswordResetErrorCode.OTP_INVALID
        );
    }

    private CreatedResetAuthorization createResetAuthorization(
            CustomerPasswordResetOtpSession session,
            String passwordHashFingerprint,
            Instant now
    ) {
        CustomerPasswordResetAuthorization authorization =
                CustomerPasswordResetAuthorization.available(
                        session.accountId(),
                        session.email(),
                        passwordHashFingerprint,
                        now
                );

        for (int attempt = 0;
             attempt < TOKEN_CREATE_MAX_ATTEMPTS;
             attempt++) {
            String rawToken = secureTokenGenerator.generateUrlSafeToken(
                    PASSWORD_RESET_TOKEN_BYTE_LENGTH
            );
            String tokenHash = tokenHasher.hash(rawToken);
            String redisKey = CustomerPasswordResetRedisKeyFactory.authorization(
                    tokenHash
            );

            boolean created = redisService.setIfAbsent(
                    redisKey,
                    authorization,
                    PASSWORD_RESET_TOKEN_TTL
            );

            if (created) {
                return new CreatedResetAuthorization(
                        rawToken,
                        redisKey,
                        authorization
                );
            }
        }

        throw new BusinessException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                ErrorCode.SYSTEM_ERROR
        );
    }

    private void releaseAuthorizationClaim(
            String redisKey,
            CustomerPasswordResetAuthorization processingAuthorization,
            CustomerPasswordResetAuthorization availableAuthorization,
            RuntimeException originalException
    ) {
        try {
            RedisCompareAndSetResult releaseResult =
                    redisService.compareAndSetKeepTtl(
                            redisKey,
                            processingAuthorization,
                            availableAuthorization
                    );

            if (releaseResult != RedisCompareAndSetResult.UPDATED) {
                originalException.addSuppressed(
                        new IllegalStateException(
                                "Customer password reset authorization claim release failed"
                        )
                );
            }
        } catch (RuntimeException releaseException) {
            originalException.addSuppressed(releaseException);
        }
    }

    private boolean isCurrentCustomerSession(
            CustomerPasswordResetOtpSession session,
            Long customerId,
            String email
    ) {
        return Objects.equals(session.accountId(), customerId)
                && Objects.equals(session.email(), email);
    }

    private boolean isSessionForEmail(
            CustomerPasswordResetOtpSession session,
            String email
    ) {
        return Objects.equals(session.email(), email);
    }

    private BusinessException resetSessionInvalid() {
        return new BusinessException(
                CustomerPasswordResetErrorCode.SESSION_INVALID
        );
    }

    private BusinessException resetTokenInvalid() {
        return new BusinessException(
                CustomerPasswordResetErrorCode.TOKEN_INVALID
        );
    }

    private record CreatedResetAuthorization(
            String rawToken,
            String redisKey,
            CustomerPasswordResetAuthorization authorization
    ) {
    }
}

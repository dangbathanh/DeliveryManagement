package com.project.order_and_delivery_management.user.internal.service.impl;

import com.project.order_and_delivery_management.core.constant.AuthDomain;
import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.core.model.RedisCompareAndDeleteResult;
import com.project.order_and_delivery_management.core.model.RedisCompareAndSetResult;
import com.project.order_and_delivery_management.core.service.RedisService;
import com.project.order_and_delivery_management.core.util.AuthRedisKeyFactory;
import com.project.order_and_delivery_management.core.util.Sha256TokenHasher;
import com.project.order_and_delivery_management.user.api.dto.request.ForgotPasswordRequest;
import com.project.order_and_delivery_management.user.api.dto.request.ResetPasswordRequest;
import com.project.order_and_delivery_management.user.api.dto.request.VerifyPasswordResetOtpRequest;
import com.project.order_and_delivery_management.user.api.dto.response.PasswordResetTokenResponse;
import com.project.order_and_delivery_management.user.api.service.AuthPasswordService;
import com.project.order_and_delivery_management.user.api.service.AuthTokenService;
import com.project.order_and_delivery_management.user.api.service.PasswordResetOtpEmailService;
import com.project.order_and_delivery_management.user.internal.entity.AdminAccount;
import com.project.order_and_delivery_management.user.internal.entity.Customer;
import com.project.order_and_delivery_management.user.internal.entity.Shipper;
import com.project.order_and_delivery_management.user.internal.model.PasswordResetAuthorization;
import com.project.order_and_delivery_management.user.internal.model.PasswordResetOtpSession;
import com.project.order_and_delivery_management.user.internal.repository.AdminAccountRepository;
import com.project.order_and_delivery_management.user.internal.repository.CustomerRepository;
import com.project.order_and_delivery_management.user.internal.repository.ShipperRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.project.order_and_delivery_management.core.constant.BaseConstant.*;


import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthPasswordServiceImpl
        implements AuthPasswordService {

    private static final SecureRandom SECURE_RANDOM =
            new SecureRandom();

    private final CustomerRepository customerRepository;
    private final ShipperRepository shipperRepository;
    private final AdminAccountRepository adminAccountRepository;

    private final RedisService redisService;
    private final PasswordEncoder passwordEncoder;
    private final Sha256TokenHasher tokenHasher;

    private final PasswordResetOtpEmailService
            passwordResetOtpEmailService;

    private final AuthTokenService authTokenService;

    @Override
    public void requestResetOtp(
            AuthDomain domain,
            ForgotPasswordRequest request
    ) {
        String email = normalizeEmail(request.email());

        Optional<Long> accountId =
                findAccountIdByEmail(domain, email);

        /*
         * Luôn kết thúc bình thường nếu account không tồn tại
         * để không làm lộ email đã đăng ký.
         */
        if (accountId.isEmpty()) {
            log.info(
                    "Password reset request accepted. domain={}",
                    domain
            );
            return;
        }

        String redisKey =
                AuthRedisKeyFactory.passwordReset(
                        domain,
                        email
                );

        Instant now = Instant.now();

        PasswordResetOtpSession existingSession =
                redisService.get(
                                redisKey,
                                PasswordResetOtpSession.class
                        )
                        .orElse(null);

        if (existingSession == null) {
            createOtpSession(
                    domain,
                    redisKey,
                    accountId.get(),
                    email,
                    now
            );
            return;
        }

        /*
         * Redis thường tự xóa theo TTL, nhưng vẫn kiểm tra
         * thời gian nghiệp vụ để tránh phụ thuộc hoàn toàn
         * vào thời điểm Redis cleanup.
         */
        if (!now.isBefore(
                existingSession.sessionExpiresAt()
        )) {
            redisService.compareAndDelete(
                    redisKey,
                    existingSession
            );

            createOtpSession(
                    domain,
                    redisKey,
                    accountId.get(),
                    email,
                    now
            );
            return;
        }

        /*
         * requestResetOtp cũng đóng vai trò resend.
         * Các trường hợp bị cooldown/blocked vẫn trả thành
         * công chung, không làm lộ trạng thái account.
         */
        if (now.isBefore(
                existingSession.resendAvailableAt()
        )) {
            return;
        }

        if (existingSession.resendCount() >= PASSWORD_RESET_MAX_RESEND
                || existingSession.attemptCount()
                >= PASSWORD_RESET_MAX_ATTEMPT) {
            return;
        }

        resendOtp(
                domain,
                redisKey,
                existingSession,
                now
        );
    }

    @Override
    public PasswordResetTokenResponse verifyResetOtp(
            AuthDomain domain,
            VerifyPasswordResetOtpRequest request
    ) {
        String email = normalizeEmail(request.email());

        String redisKey =
                AuthRedisKeyFactory.passwordReset(
                        domain,
                        email
                );

        PasswordResetOtpSession session =
                redisService.get(
                                redisKey,
                                PasswordResetOtpSession.class
                        )
                        .orElseThrow(
                                this::resetSessionInvalid
                        );

        Instant now = Instant.now();

        if (!now.isBefore(session.sessionExpiresAt())) {
            redisService.compareAndDelete(
                    redisKey,
                    session
            );

            throw resetSessionInvalid();
        }

        if (session.attemptCount() >= PASSWORD_RESET_MAX_ATTEMPT) {
            throw new BusinessException(
                    ErrorCode.PASSWORD_RESET_OTP_BLOCKED
            );
        }

        if (!now.isBefore(session.otpExpiredAt())) {
            throw new BusinessException(
                    ErrorCode.PASSWORD_RESET_OTP_EXPIRED
            );
        }

        if (!passwordEncoder.matches(
                request.otp(),
                session.otpHash()
        )) {
            handleWrongOtp(
                    redisKey,
                    session,
                    now
            );
        }

        /*
         * Chỉ một request verify được phép consume OTP
         * session thành công.
         */
        RedisCompareAndDeleteResult consumeResult =
                redisService.compareAndDelete(
                        redisKey,
                        session
                );

        if (consumeResult
                != RedisCompareAndDeleteResult.DELETED) {
            throw resetSessionInvalid();
        }

        PasswordResetTokenResponse response =
                createResetAuthorization(
                        domain,
                        session,
                        now
                );

        log.info(
                "Password reset OTP verified. domain={}, accountId={}",
                domain,
                session.accountId()
        );

        return response;
    }

    @Override
    @Transactional
    public void resetPassword(
            AuthDomain domain,
            ResetPasswordRequest request
    ) {
        if (!Objects.equals(
                request.newPassword(),
                request.confirmPassword()
        )) {
            throw new BusinessException(
                    ErrorCode.PASSWORD_CONFIRMATION_MISMATCH
            );
        }

        String tokenHash =
                tokenHasher.hash(request.resetToken());

        String redisKey =
                AuthRedisKeyFactory.passwordResetToken(
                        domain,
                        tokenHash
                );

        PasswordResetAuthorization authorization =
                redisService.get(
                                redisKey,
                                PasswordResetAuthorization.class
                        )
                        .orElseThrow(
                                this::resetTokenInvalid
                        );

        /*
         * Consume token trước khi update DB để hai request
         * đồng thời không thể cùng đổi password.
         */
        RedisCompareAndDeleteResult consumeResult =
                redisService.compareAndDelete(
                        redisKey,
                        authorization
                );

        if (consumeResult
                != RedisCompareAndDeleteResult.DELETED) {
            throw resetTokenInvalid();
        }

        String encodedPassword =
                passwordEncoder.encode(
                        request.newPassword()
                );

        updatePassword(
                domain,
                authorization.accountId(),
                encodedPassword
        );

        /*
         * Xóa mọi OTP reset khác của email này nếu có.
         */
        redisService.delete(
                AuthRedisKeyFactory.passwordReset(
                        domain,
                        authorization.email()
                )
        );

        /*
         * Thu hồi refresh session cũ.
         * Reset password không tự đăng nhập lại.
         */
        authTokenService.revokeAll(
                domain,
                authorization.accountId()
        );

        log.info(
                "Password reset completed. domain={}, accountId={}",
                domain,
                authorization.accountId()
        );
    }

    private void createOtpSession(
            AuthDomain domain,
            String redisKey,
            Long accountId,
            String email,
            Instant now
    ) {
        String rawOtp = generateOtp();

        PasswordResetOtpSession session =
                new PasswordResetOtpSession(
                        accountId,
                        email,
                        passwordEncoder.encode(rawOtp),
                        0,
                        0,
                        now.plus(PASSWORD_RESET_OTP_TTL),
                        now.plus(PASSWORD_RESET_RESEND_COOLDOWN),
                        now.plus(PASSWORD_RESET_SESSION_TTL)
                );

        boolean created =
                redisService.setIfAbsent(
                        redisKey,
                        session,
                        PASSWORD_RESET_SESSION_TTL
                );

        /*
         * Request khác vừa tạo session trước.
         * Không gửi thêm OTP.
         */
        if (!created) {
            return;
        }

        sendOtpOrRemoveSession(
                domain,
                redisKey,
                session,
                rawOtp
        );

        log.info(
                "Password reset OTP session created. domain={}, accountId={}",
                domain,
                accountId
        );
    }

    private void resendOtp(
            AuthDomain domain,
            String redisKey,
            PasswordResetOtpSession currentSession,
            Instant now
    ) {
        String rawOtp = generateOtp();

        PasswordResetOtpSession updatedSession =
                currentSession.withNewOtp(
                        passwordEncoder.encode(rawOtp),
                        now.plus(PASSWORD_RESET_OTP_TTL),
                        now.plus(PASSWORD_RESET_RESEND_COOLDOWN)
                );

        Duration remainingTtl =
                remainingTtl(
                        currentSession.sessionExpiresAt(),
                        now
                );

        RedisCompareAndSetResult result =
                redisService.compareAndSet(
                        redisKey,
                        currentSession,
                        updatedSession,
                        remainingTtl
                );

        /*
         * Request resend đồng thời đã thay đổi/xóa session.
         * Giữ response chung và không gửi thêm OTP.
         */
        if (result != RedisCompareAndSetResult.UPDATED) {
            return;
        }

        sendOtpOrRemoveSession(
                domain,
                redisKey,
                updatedSession,
                rawOtp
        );

        log.info(
                "Password reset OTP resent. domain={}, accountId={}, resendCount={}",
                domain,
                updatedSession.accountId(),
                updatedSession.resendCount()
        );
    }

    private void sendOtpOrRemoveSession(
            AuthDomain domain,
            String redisKey,
            PasswordResetOtpSession session,
            String rawOtp
    ) {
        try {
            passwordResetOtpEmailService
                    .sendPasswordResetOtp(
                            session.email(),
                            rawOtp
                    );
        } catch (RuntimeException exception) {
            /*
             * Chỉ xóa nếu Redis vẫn chứa đúng session vừa
             * tạo/cập nhật, tránh xóa session mới hơn.
             */
            redisService.compareAndDelete(
                    redisKey,
                    session
            );

            log.error(
                    "Failed to send password reset OTP. domain={}, accountId={}",
                    domain,
                    session.accountId(),
                    exception
            );

            throw exception;
        }
    }

    private void handleWrongOtp(
            String redisKey,
            PasswordResetOtpSession currentSession,
            Instant now
    ) {
        PasswordResetOtpSession updatedSession =
                currentSession.withWrongAttempt();

        Duration remainingTtl =
                remainingTtl(
                        currentSession.sessionExpiresAt(),
                        now
                );

        RedisCompareAndSetResult result =
                redisService.compareAndSet(
                        redisKey,
                        currentSession,
                        updatedSession,
                        remainingTtl
                );

        if (result != RedisCompareAndSetResult.UPDATED) {
            throw resetSessionInvalid();
        }

        log.warn(
                "Password reset OTP rejected. accountId={}, attemptCount={}",
                updatedSession.accountId(),
                updatedSession.attemptCount()
        );

        if (updatedSession.attemptCount()
                >= PASSWORD_RESET_MAX_ATTEMPT) {
            throw new BusinessException(
                    ErrorCode.PASSWORD_RESET_OTP_BLOCKED
            );
        }

        throw new BusinessException(
                ErrorCode.PASSWORD_RESET_OTP_INVALID
        );
    }

    private PasswordResetTokenResponse
    createResetAuthorization(
            AuthDomain domain,
            PasswordResetOtpSession session,
            Instant now
    ) {
        PasswordResetAuthorization authorization =
                new PasswordResetAuthorization(
                        session.accountId(),
                        session.email(),
                        now
                );

        /*
         * Collision gần như không thể xảy ra, nhưng vẫn
         * thử tối đa 3 lần bằng SET NX.
         */
        for (int attempt = 0; attempt < 3; attempt++) {
            String rawToken = generateResetToken();

            String tokenHash =
                    tokenHasher.hash(rawToken);

            String redisKey =
                    AuthRedisKeyFactory
                            .passwordResetToken(
                                    domain,
                                    tokenHash
                            );

            boolean created =
                    redisService.setIfAbsent(
                            redisKey,
                            authorization,
                            PASSWORD_RESET_TOKEN_TTL
                    );

            if (created) {
                return new PasswordResetTokenResponse(
                        rawToken,
                        PASSWORD_RESET_TOKEN_TTL.toSeconds()
                );
            }
        }

        throw new BusinessException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                ErrorCode.SYSTEM_ERROR
        );
    }

    private Optional<Long> findAccountIdByEmail(
            AuthDomain domain,
            String email
    ) {
        return switch (domain) {
            case CUSTOMER ->
                    customerRepository.findByEmail(email)
                            .map(Customer::getId);

            case SHIPPER ->
                    shipperRepository.findByEmail(email)
                            .map(Shipper::getId);

            case ADMIN ->
                    adminAccountRepository.findByEmail(email)
                            .map(AdminAccount::getId);
        };
    }

    private void updatePassword(
            AuthDomain domain,
            Long accountId,
            String encodedPassword
    ) {
        switch (domain) {
            case CUSTOMER -> {
                Customer customer =
                        customerRepository.findById(accountId)
                                .orElseThrow(() -> {
                                    authTokenService.revokeAll(
                                            AuthDomain.CUSTOMER,
                                            accountId
                                    );

                                    return resetTokenInvalid();
                                });

                customer.setPassword(encodedPassword);
                customerRepository.saveAndFlush(customer);
            }

            case SHIPPER -> {
                Shipper shipper =
                        shipperRepository.findById(accountId)
                                .orElseThrow(() -> {
                                    authTokenService.revokeAll(
                                            AuthDomain.SHIPPER,
                                            accountId
                                    );

                                    return resetTokenInvalid();
                                });

                shipper.setPassword(encodedPassword);
                shipperRepository.saveAndFlush(shipper);
            }

            case ADMIN -> {
                AdminAccount admin =
                        adminAccountRepository.findById(accountId)
                                .orElseThrow(() -> {
                                    authTokenService.revokeAll(
                                            AuthDomain.ADMIN,
                                            accountId
                                    );

                                    return resetTokenInvalid();
                                });

                admin.setPassword(encodedPassword);
                adminAccountRepository.saveAndFlush(admin);
            }
        }
    }

    private String generateOtp() {
        return "%06d".formatted(
                SECURE_RANDOM.nextInt(OTP_BOUND)
        );
    }

    private String generateResetToken() {
        byte[] bytes =
                new byte[PASSWORD_RESET_TOKEN_BYTE_LENGTH];

        SECURE_RANDOM.nextBytes(bytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);
    }

    private String normalizeEmail(String email) {
        return email.trim()
                .toLowerCase(Locale.ROOT);
    }

    private Duration remainingTtl(
            Instant expiresAt,
            Instant now
    ) {
        Duration ttl =
                Duration.between(now, expiresAt);

        if (ttl.isZero() || ttl.isNegative()) {
            throw resetSessionInvalid();
        }

        return ttl;
    }

    private BusinessException resetSessionInvalid() {
        return new BusinessException(
                ErrorCode.PASSWORD_RESET_SESSION_INVALID
        );
    }

    private BusinessException resetTokenInvalid() {
        return new BusinessException(
                HttpStatus.UNAUTHORIZED,
                ErrorCode.PASSWORD_RESET_TOKEN_INVALID
        );
    }
}
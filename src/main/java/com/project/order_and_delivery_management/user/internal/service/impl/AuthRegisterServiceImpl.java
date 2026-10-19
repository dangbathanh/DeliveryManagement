package com.project.order_and_delivery_management.user.internal.service.impl;

import com.project.order_and_delivery_management.core.constant.AuthDomain;
import com.project.order_and_delivery_management.core.service.RedisService;
import com.project.order_and_delivery_management.user.api.service.AuthTokenService;
import com.project.order_and_delivery_management.core.constant.AccountStatus;
import com.project.order_and_delivery_management.core.constant.RegisterRole;
import com.project.order_and_delivery_management.core.exception.BusinessException;

import com.project.order_and_delivery_management.user.api.dto.request.CustomerRegisterRequest;
import com.project.order_and_delivery_management.user.api.dto.request.ResendOtpRequest;
import com.project.order_and_delivery_management.user.api.dto.request.ShipperRegisterRequest;
import com.project.order_and_delivery_management.user.api.dto.request.VerifyOtpRequest;
import com.project.order_and_delivery_management.user.api.dto.response.AuthTokenResponse;
import com.project.order_and_delivery_management.user.api.dto.response.RegisterOtpResponse;
import com.project.order_and_delivery_management.user.api.service.AuthRegisterService;
import com.project.order_and_delivery_management.user.api.service.RegisterOtpEmailService;
import com.project.order_and_delivery_management.user.internal.entity.Customer;
import com.project.order_and_delivery_management.user.internal.entity.Shipper;
import com.project.order_and_delivery_management.user.internal.mapper.RegisterOtpMapper;
import com.project.order_and_delivery_management.user.internal.repository.CustomerRepository;
import com.project.order_and_delivery_management.user.internal.repository.ShipperRepository;
import com.project.order_and_delivery_management.user.internal.service.PendingRegisterData;
import com.project.order_and_delivery_management.user.internal.registration.RegistrationRedisKeyFactory;

import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Set;
import java.util.Locale;

import static com.project.order_and_delivery_management.core.constant.BaseConstant.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthRegisterServiceImpl implements AuthRegisterService {

    private final CustomerRepository customerRepository;
    private final ShipperRepository shipperRepository;
    private final RedisService redisService;
    private final PasswordEncoder passwordEncoder;
    private final AuthTokenService authTokenService;
    private final RegisterOtpEmailService registerOtpEmailService;
    private final RegisterOtpMapper registerOtpMapper;

    @Override
    public RegisterOtpResponse registerCustomer(
            CustomerRegisterRequest request
    ) {
        String normalizedEmail =
                normalizeEmail(request.email());

        String normalizedPhoneNumber =
                normalizePhoneNumber(request.phoneNumber());

        String normalizedUsername =
                normalizeUsername(request.username());

        rejectIfCustomerExists(
                normalizedEmail,
                normalizedPhoneNumber
        );

        PendingRegisterData candidate = newPendingCustomer(
                normalizedEmail,
                normalizedPhoneNumber,
                normalizedUsername,
                request.password()
        );

        if (savePendingIfAbsent(
                AuthDomain.CUSTOMER,
                candidate
        )) {
            registerOtpEmailService.sendRegisterOtp(
                    candidate.email(),
                    candidate.otp()
            );

            log.info(
                    "Customer registration session created. email={}",
                    maskEmail(candidate.email())
            );

            return registerOtpMapper.toResponse(candidate);
        }

        PendingRegisterData existing = getPending(
                AuthDomain.CUSTOMER,
                normalizedEmail
        );

        validatePendingRegisterRequest(
                existing,
                RegisterRole.CUSTOMER,
                normalizedPhoneNumber,
                normalizedUsername
        );

        log.info(
                "Existing customer registration session returned. email={}",
                maskEmail(existing.email())
        );

        return registerOtpMapper.toResponse(existing);
    }

    @Override
    public RegisterOtpResponse registerShipper(
            ShipperRegisterRequest request
    ) {
        String normalizedEmail =
                normalizeEmail(request.email());

        String normalizedPhoneNumber =
                normalizePhoneNumber(request.phoneNumber());

        rejectIfShipperExists(
                normalizedEmail,
                normalizedPhoneNumber
        );

        PendingRegisterData candidate = newPendingShipper(
                normalizedEmail,
                normalizedPhoneNumber,
                request.password()
        );

        if (savePendingIfAbsent(
                AuthDomain.SHIPPER,
                candidate
        )) {
            registerOtpEmailService.sendRegisterOtp(
                    candidate.email(),
                    candidate.otp()
            );

            log.info(
                    "Shipper registration session created. email={}",
                    maskEmail(candidate.email())
            );

            return registerOtpMapper.toResponse(candidate);
        }

        PendingRegisterData existing = getPending(
                AuthDomain.SHIPPER,
                normalizedEmail
        );

        validatePendingRegisterRequest(
                existing,
                RegisterRole.SHIPPER,
                normalizedPhoneNumber,
                null
        );

        log.info(
                "Existing shipper registration session returned. email={}",
                maskEmail(existing.email())
        );

        return registerOtpMapper.toResponse(existing);
    }

    @Override
    @Transactional
    public AuthTokenResponse verifyOtp(
            AuthDomain accountType,
            VerifyOtpRequest request
    ) {
        String normalizedEmail =
                normalizeEmail(request.email());

        PendingRegisterData data = getPending(
                accountType,
                normalizedEmail
        );

        Instant now = Instant.now();

        if (now.isAfter(data.registrationExpiredAt())) {
            redisService.delete(
                    RegistrationRedisKeyFactory.pending(
                            accountType,
                            data.email()
                    )
            );

            throw new BusinessException(
                    "error.register.session.expired"
            );
        }

        if (now.isAfter(data.otpExpiredAt())) {
            throw new BusinessException("error.otp.expired");
        }

        if (data.attemptCount() >= REGISTER_MAX_ATTEMPT) {
            throw new BusinessException("error.otp.blocked");
        }

        if (!data.otp().equals(request.otp())) {
            PendingRegisterData updated =
                    data.withWrongAttempt();

            updatePending(accountType, updated);

            log.warn(
                    "OTP verification rejected. role={}, email={}, attemptCount={}",
                    data.role(),
                    maskEmail(data.email()),
                    updated.attemptCount()
            );

            throw new BusinessException("error.otp.invalid");
        }

        return switch (accountType) {
            case CUSTOMER -> verifyCustomer(data);
            case SHIPPER -> verifyShipper(data);
            case ADMIN -> throw new IllegalArgumentException(
                    "Admin registration is not supported"
            );
        };
    }

    @Override
    public RegisterOtpResponse resendOtp(
            AuthDomain accountType,
            ResendOtpRequest request
    ) {
        String normalizedEmail =
                normalizeEmail(request.email());

        PendingRegisterData data = getPending(
                accountType,
                normalizedEmail
        );

        Instant now = Instant.now();

        if (now.isAfter(data.registrationExpiredAt())) {
            redisService.delete(
                    RegistrationRedisKeyFactory.pending(
                            accountType,
                            data.email()
                    )
            );

            throw new BusinessException(
                    "error.register.session.expired"
            );
        }

        if (now.isBefore(data.resendAvailableAt())) {
            throw new BusinessException(
                    "error.otp.resend.not.available"
            );
        }

        if (data.resendCount() >= REGISTER_MAX_RESEND) {
            throw new BusinessException(
                    "error.otp.resend.exceeded"
            );
        }

        PendingRegisterData updated = data.withNewOtp(
                generateOtp(),
                now.plus(REGISTER_OTP_TTL),
                now.plus(REGISTER_RESEND_COOLDOWN)
        );

        updatePending(accountType, updated);

        registerOtpEmailService.sendRegisterOtp(
                updated.email(),
                updated.otp()
        );

        log.info(
                "Registration OTP resent. role={}, email={}, resendCount={}",
                updated.role(),
                maskEmail(updated.email()),
                updated.resendCount()
        );

        return registerOtpMapper.toResponse(updated);
    }

    private AuthTokenResponse verifyCustomer(
            PendingRegisterData data
    ) {
        rejectIfCustomerExists(
                data.email(),
                data.phoneNumber()
        );

        Customer customer = Customer.builder()
                .email(data.email())
                .phoneNumber(data.phoneNumber())
                .username(data.username())
                .password(data.password())
                .build();

        /*
         * Flush trước khi tạo Redis session để các lỗi DB
         * như duplicate/constraint xuất hiện trước.
         */
        customer = customerRepository.saveAndFlush(customer);

        AuthTokenResponse tokenResponse =
                authTokenService.createSession(
                        AuthDomain.CUSTOMER,
                        customer.getId(),
                        Set.of(),
                        AccountStatus.ACTIVE.name()
                );

        redisService.delete(
                RegistrationRedisKeyFactory.pending(
                        AuthDomain.CUSTOMER,
                        data.email()
                )
        );

        log.info(
                "Customer registration completed. customerId={}, accountStatus={}",
                customer.getId(),
                AccountStatus.ACTIVE
        );

        return tokenResponse;
    }

    private AuthTokenResponse verifyShipper(
            PendingRegisterData data
    ) {
        rejectIfShipperExists(
                data.email(),
                data.phoneNumber()
        );

        Shipper shipper = Shipper.builder()
                .email(data.email())
                .phoneNumber(data.phoneNumber())
                .password(data.password())
                .accountStatus(AccountStatus.PENDING_PROFILE)
                .build();

        shipper = shipperRepository.saveAndFlush(shipper);

        AuthTokenResponse tokenResponse =
                authTokenService.createSession(
                        AuthDomain.SHIPPER,
                        shipper.getId(),
                        Set.of(),
                        shipper.getAccountStatus().name()
                );

        redisService.delete(
                RegistrationRedisKeyFactory.pending(
                        AuthDomain.SHIPPER,
                        data.email()
                )
        );

        log.info(
                "Shipper registration completed. shipperId={}, accountStatus={}",
                shipper.getId(),
                shipper.getAccountStatus()
        );

        return tokenResponse;
    }

    private PendingRegisterData newPendingCustomer(
            String normalizedEmail,
            String normalizedPhoneNumber,
            String normalizedUsername,
            String rawPassword
    ) {
        Instant now = Instant.now();

        return new PendingRegisterData(
                normalizedEmail,
                normalizedPhoneNumber,
                normalizedUsername,
                passwordEncoder.encode(rawPassword),
                RegisterRole.CUSTOMER,
                generateOtp(),
                0,
                0,
                now.plus(REGISTER_OTP_TTL),
                now.plus(REGISTER_RESEND_COOLDOWN),
                now.plus(REGISTER_SESSION_TTL)
        );
    }

    private PendingRegisterData newPendingShipper(
            String normalizedEmail,
            String normalizedPhoneNumber,
            String rawPassword
    ) {
        Instant now = Instant.now();

        return new PendingRegisterData(
                normalizedEmail,
                normalizedPhoneNumber,
                null,
                passwordEncoder.encode(rawPassword),
                RegisterRole.SHIPPER,
                generateOtp(),
                0,
                0,
                now.plus(REGISTER_OTP_TTL),
                now.plus(REGISTER_RESEND_COOLDOWN),
                now.plus(REGISTER_SESSION_TTL)
        );
    }

    private boolean savePendingIfAbsent(
            AuthDomain accountType,
            PendingRegisterData data
    ) {
        return redisService.setIfAbsent(
                RegistrationRedisKeyFactory.pending(
                        accountType,
                        data.email()
                ),
                data,
                REGISTER_SESSION_TTL
        );
    }

    private void updatePending(
            AuthDomain accountType,
            PendingRegisterData data
    ) {
        Duration ttl = Duration.between(
                Instant.now(),
                data.registrationExpiredAt()
        );

        if (ttl.isNegative() || ttl.isZero()) {
            redisService.delete(
                    RegistrationRedisKeyFactory.pending(
                            accountType,
                            data.email()
                    )
            );

            throw new BusinessException(
                    "error.register.session.expired"
            );
        }

        redisService.set(
                RegistrationRedisKeyFactory.pending(
                        accountType,
                        data.email()
                ),
                data,
                ttl
        );
    }

    private PendingRegisterData getPending(
            AuthDomain accountType,
            String normalizedEmail
    ) {
        RegisterRole expectedRole =
                registrationRole(accountType);

        PendingRegisterData data = redisService.get(
                        RegistrationRedisKeyFactory.pending(
                                accountType,
                                normalizedEmail
                        ),
                        PendingRegisterData.class
                )
                .orElseThrow(
                        () -> new BusinessException(
                                "error.otp.expired"
                        )
                );

        if (data.role() != expectedRole) {
            throw new IllegalStateException(
                    "Registration account type does not match pending state"
            );
        }

        return data;
    }

    private void rejectIfCustomerExists(String email, String phoneNumber) {
        if (customerRepository.existsByEmail(email)) {
            log.warn(
                    "Customer registration rejected. reason=EMAIL_ALREADY_EXISTS, email={}",
                    maskEmail(email)
            );

            throw new BusinessException("error.customer.email.exists");
        }

        if (customerRepository.existsByPhoneNumber(phoneNumber)) {
            log.warn(
                    "Customer registration rejected. reason=PHONE_ALREADY_EXISTS, phone={}",
                    maskPhoneNumber(phoneNumber)
            );

            throw new BusinessException("error.customer.phone.exists");
        }
    }

    private void rejectIfShipperExists(String email, String phoneNumber) {
        if (shipperRepository.existsByEmail(email)) {
            log.warn(
                    "Shipper registration rejected. reason=EMAIL_ALREADY_EXISTS, email={}",
                    maskEmail(email)
            );
            throw new BusinessException("error.shipper.email.exists");
        }
        if (shipperRepository.existsByPhoneNumber(phoneNumber)) {
            log.warn(
                    "Shipper registration rejected. reason=PHONE_ALREADY_EXISTS, phone={}",
                    maskPhoneNumber(phoneNumber)
            );
            throw new BusinessException("error.shipper.phone.exists");
        }
    }

    private RegisterRole registrationRole(
            AuthDomain accountType
    ) {
        if (accountType == null) {
            throw new IllegalArgumentException(
                    "Registration account type must not be null"
            );
        }

        return switch (accountType) {
            case CUSTOMER -> RegisterRole.CUSTOMER;
            case SHIPPER -> RegisterRole.SHIPPER;
            case ADMIN -> throw new IllegalArgumentException(
                    "Admin registration is not supported"
            );
        };
    }

    private String generateOtp() {
        return String.format(
                "%06d",
                new SecureRandom().nextInt(1_000_000)
        );
    }

    private void validatePendingRegisterRequest(
            PendingRegisterData existing,
            RegisterRole expectedRole,
            String phoneNumber,
            String username
    ) {
        if (existing.role() != expectedRole) {
            throw new BusinessException(
                    "error.otp.pending.role.mismatch"
            );
        }

        if (!existing.phoneNumber().equals(phoneNumber)) {
            throw new BusinessException(
                    "error.otp.pending.request.mismatch"
            );
        }

        if (expectedRole == RegisterRole.CUSTOMER
                && !existing.username().equals(username)) {
            throw new BusinessException(
                    "error.otp.pending.request.mismatch"
            );
        }
    }

    private String normalizeEmail(String email) {
        return email.strip()
                .toLowerCase(Locale.ROOT);
    }

    private String normalizePhoneNumber(String phoneNumber) {
        return phoneNumber.strip();
    }

    private String normalizeUsername(String username) {
        return username.strip();
    }


    private String maskEmail(String email) {
        if (email == null || email.isBlank()) {
            return "unknown";
        }
        int atIndex = email.indexOf('@');
        if (atIndex <= 0) {
            return "***";
        }
        return email.charAt(0)
                + "***"
                + email.substring(atIndex);
    }

    private String maskPhoneNumber(String phoneNumber) {
        if (phoneNumber == null || phoneNumber.length() < 4) {
            return "***";
        }

        return "***" + phoneNumber.substring(phoneNumber.length() - 4);
    }

}

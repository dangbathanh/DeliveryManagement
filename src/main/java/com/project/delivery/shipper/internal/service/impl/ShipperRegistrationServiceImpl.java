package com.project.delivery.shipper.internal.service.impl;

import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.logging.SensitiveDataMasker;
import com.project.delivery.core.util.AccountInputNormalizer;
import com.project.delivery.shipper.api.dto.request.ResendOtpRequest;
import com.project.delivery.shipper.api.dto.request.ShipperRegisterRequest;
import com.project.delivery.shipper.api.dto.request.VerifyOtpRequest;
import com.project.delivery.shipper.api.dto.response.RegisterOtpResponse;
import com.project.delivery.shipper.api.service.ShipperRegistrationService;
import com.project.delivery.shipper.internal.mapper.ShipperRegistrationOtpMapper;
import com.project.delivery.shipper.internal.model.CreatedShipperAccount;
import com.project.delivery.shipper.internal.model.PendingRegistrationWriteResult;
import com.project.delivery.shipper.internal.model.RegistrationOtpRotationResult;
import com.project.delivery.shipper.internal.model.ShipperPendingRegistration;
import com.project.delivery.shipper.internal.model.ShipperRegistrationData;
import com.project.delivery.shipper.internal.service.ShipperPendingRegistrationService;
import com.project.delivery.shipper.internal.service.ShipperRegistrationAccountTransactionalService;
import com.project.delivery.shipper.internal.service.ShipperRegistrationOtpEmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class ShipperRegistrationServiceImpl
        implements ShipperRegistrationService {

    private final ShipperRegistrationAccountTransactionalService
            shipperRegistrationAccountTransactionalService;
    private final ShipperPendingRegistrationService
            pendingRegistrationService;
    private final PasswordEncoder passwordEncoder;
    private final ShipperRegistrationOtpEmailService registrationOtpEmailService;
    private final ShipperRegistrationOtpMapper registrationOtpMapper;

    @Override
    public RegisterOtpResponse register(
            ShipperRegisterRequest request,
            Locale locale
    ) {
        String normalizedEmail =
                AccountInputNormalizer.email(request.email());
        String normalizedPhoneNumber =
                AccountInputNormalizer.phoneNumber(request.phoneNumber());

        shipperRegistrationAccountTransactionalService.rejectIfShipperExists(
                normalizedEmail,
                normalizedPhoneNumber
        );

        ShipperRegistrationData latestData = new ShipperRegistrationData(
                normalizedPhoneNumber,
                passwordEncoder.encode(request.password())
        );

        PendingRegistrationWriteResult result =
                pendingRegistrationService.createOrUpdate(
                        normalizedEmail,
                        latestData
                );

        if (result.created()) {
            sendInitialRegistrationOtp(result, locale);
            log.info(
                    "Shipper registration session created. email={}",
                    SensitiveDataMasker.maskEmail(normalizedEmail)
            );
        } else {
            log.info(
                    "Shipper registration data updated. email={}",
                    SensitiveDataMasker.maskEmail(normalizedEmail)
            );
        }

        return registrationOtpMapper.toResponse(result.pending());
    }

    @Override
    public void verifyOtp(VerifyOtpRequest request) {
        String normalizedEmail =
                AccountInputNormalizer.email(request.email());

        ShipperPendingRegistration claimed =
                pendingRegistrationService.claimVerification(
                        normalizedEmail,
                        request.otp()
                );

        CreatedShipperAccount createdAccount;

        try {
            /*
             * Method nằm trên Spring bean khác.
             * Khi trả về, transaction tạo account đã commit.
             */
            createdAccount = shipperRegistrationAccountTransactionalService
                    .createAccount(claimed);
        } catch (RuntimeException accountCreationFailure) {
            try {
                pendingRegistrationService.releaseVerification(claimed);
            } catch (RuntimeException releaseFailure) {
                releaseFailure.addSuppressed(accountCreationFailure);
                throw releaseFailure;
            }

            throw accountCreationFailure;
        }

        pendingRegistrationService.consume(claimed);

        log.info(
                "Registration completed. accountType={}, accountId={}, accountStatus={}",
                claimed.accountType(),
                createdAccount.shipperId(),
                createdAccount.accessStatus()
        );
    }

    @Override
    public RegisterOtpResponse resendOtp(
            ResendOtpRequest request,
            Locale locale
    ) {
        String normalizedEmail =
                AccountInputNormalizer.email(request.email());

        RegistrationOtpRotationResult result =
                pendingRegistrationService.rotateOtp(normalizedEmail);
        ShipperPendingRegistration updated = result.pending();

        /*
         * Không rollback OTP state nếu SMTP ném lỗi.
         * Kết quả giao mail có thể không xác định; rollback có thể
         * làm OTP mới đã được gửi mất hiệu lực và khôi phục OTP cũ.
         */
        registrationOtpEmailService.sendRegistrationOtp(
                updated.normalizedEmail(),
                result.rawOtp(),
                locale
        );

        log.info(
                "Registration OTP resent. accountType={}, email={}, resendCount={}",
                AccountType.SHIPPER,
                SensitiveDataMasker.maskEmail(updated.normalizedEmail()),
                updated.verificationState().resendCount()
        );

        return registrationOtpMapper.toResponse(updated);
    }

    private void sendInitialRegistrationOtp(
            PendingRegistrationWriteResult result,
            Locale locale
    ) {
        if (!result.created() || result.rawOtp() == null) {
            throw new IllegalArgumentException(
                    "Initial registration OTP requires a newly created pending state"
            );
        }

        try {
            registrationOtpEmailService.sendRegistrationOtp(
                    result.pending().normalizedEmail(),
                    result.rawOtp(),
                    locale
            );
        } catch (RuntimeException emailFailure) {
            try {
                pendingRegistrationService.removeCreated(result.pending());
            } catch (RuntimeException cleanupFailure) {
                cleanupFailure.addSuppressed(emailFailure);
                throw cleanupFailure;
            }

            throw emailFailure;
        }
    }
}

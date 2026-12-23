package com.project.delivery.customer.internal.service.impl;

import com.project.delivery.core.logging.SensitiveDataMasker;
import com.project.delivery.core.util.AccountInputNormalizer;
import com.project.delivery.customer.api.dto.request.CustomerRegisterRequest;
import com.project.delivery.customer.api.dto.request.CustomerResendRegistrationOtpRequest;
import com.project.delivery.customer.api.dto.request.CustomerVerifyRegistrationOtpRequest;
import com.project.delivery.customer.api.dto.response.CustomerRegistrationOtpResponse;
import com.project.delivery.customer.api.service.CustomerRegistrationService;
import com.project.delivery.customer.internal.mapper.CustomerRegistrationOtpMapper;
import com.project.delivery.customer.internal.model.*;
import com.project.delivery.customer.internal.service.CustomerAccountProvisioningService;
import com.project.delivery.customer.internal.service.CustomerPendingRegistrationService;
import com.project.delivery.customer.internal.service.CustomerRegistrationAccountTransactionalService;
import com.project.delivery.customer.internal.service.CustomerRegistrationOtpEmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerRegistrationServiceImpl
        implements CustomerRegistrationService {

    private final CustomerRegistrationAccountTransactionalService
            customerRegistrationAccountTransactionalService;
    private final CustomerAccountProvisioningService customerAccountProvisioningService;
    private final CustomerPendingRegistrationService
            pendingRegistrationService;
    private final CustomerRegistrationOtpEmailService customerRegistrationOtpEmailService;
    private final CustomerRegistrationOtpMapper customerRegistrationOtpMapper;

    @Override
    public CustomerRegistrationOtpResponse register(
            CustomerRegisterRequest request,
            Locale locale
    ) {
        String normalizedEmail = AccountInputNormalizer.email(request.email());
        String normalizedPhoneNumber = AccountInputNormalizer.phoneNumber(request.phoneNumber());
        String normalizedUsername = AccountInputNormalizer.username(request.username());

        customerRegistrationAccountTransactionalService.rejectIfCustomerExists(
                normalizedEmail,
                normalizedPhoneNumber,
                normalizedUsername
        );

        CustomerRegistrationData latestData = new CustomerRegistrationData(
                normalizedPhoneNumber,
                normalizedUsername
        );

        PendingRegistrationWriteResult result =
                pendingRegistrationService.createOrUpdate(
                        normalizedEmail,
                        latestData
                );

        if (result.created()) {
            sendInitialRegistrationOtp(result, locale);
            log.info(
                    "Customer registration session created. email={}",
                    SensitiveDataMasker.maskEmail(normalizedEmail)
            );
        } else {
            log.info(
                    "Customer registration data updated. email={}",
                    SensitiveDataMasker.maskEmail(normalizedEmail)
            );
        }

        return customerRegistrationOtpMapper.toResponse(result.pending());
    }

    @Override
    public void verifyOtp(
            CustomerVerifyRegistrationOtpRequest request
    ) {
        String normalizedEmail = AccountInputNormalizer.email(request.email());

        CustomerPendingRegistration claimed =
                pendingRegistrationService.claimVerification(
                        normalizedEmail,
                        request.otp()
                );

        CreatedCustomerAccount createdAccount;

        try {
            createdAccount = customerAccountProvisioningService.provision(
                    claimed,
                    request.password()
            );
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
                "Customer registration completed. accountId={}, accountStatus={}",
                createdAccount.customerId(),
                createdAccount.accountStatus()
        );
    }

    @Override
    public CustomerRegistrationOtpResponse resendOtp(
            CustomerResendRegistrationOtpRequest request,
            Locale locale
    ) {
        String normalizedEmail = AccountInputNormalizer.email(request.email());

        RegistrationOtpRotationResult result =
                pendingRegistrationService.rotateOtp(
                        normalizedEmail
                );
        CustomerPendingRegistration updated = result.pending();

        /*
         * Không rollback OTP state nếu SMTP ném lỗi.
         * Kết quả giao mail có thể không xác định; rollback có thể
         * làm OTP mới đã được gửi mất hiệu lực và khôi phục OTP cũ.
         */
        customerRegistrationOtpEmailService.sendRegistrationOtp(
                updated.normalizedEmail(),
                result.rawOtp(),
                locale
        );

        log.info(
                "Customer registration OTP resent. email={}, resendCount={}",
                SensitiveDataMasker.maskEmail(updated.normalizedEmail()),
                updated.verificationState().resendCount()
        );

        return customerRegistrationOtpMapper.toResponse(updated);
    }

    private void sendInitialRegistrationOtp(
            PendingRegistrationWriteResult result,
            Locale locale
    ) {
        if (!result.created() || result.rawOtp() == null) {
            throw new IllegalArgumentException(
                    "Initial customer registration OTP requires a newly created pending state"
            );
        }

        try {
            customerRegistrationOtpEmailService.sendRegistrationOtp(
                    result.pending().normalizedEmail(),
                    result.rawOtp(),
                    locale
            );
        } catch (RuntimeException emailFailure) {
            try {
                pendingRegistrationService.removeCreated(
                        result.pending()
                );
            } catch (RuntimeException cleanupFailure) {
                cleanupFailure.addSuppressed(emailFailure);
                throw cleanupFailure;
            }

            throw emailFailure;
        }
    }

}

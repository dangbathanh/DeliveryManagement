package com.project.delivery.customer.internal.service;

import com.project.delivery.core.constant.AccountStatus;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.customer.internal.constant.CustomerRegistrationErrorCode;
import com.project.delivery.customer.internal.entity.Customer;
import com.project.delivery.customer.internal.model.CreatedCustomerAccount;
import com.project.delivery.customer.internal.model.CustomerPendingRegistration;
import com.project.delivery.customer.internal.model.CustomerRegistrationData;
import com.project.delivery.customer.internal.repository.CustomerRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit test việc kiểm tra account trùng và tạo Customer từ pending registration.
 *
 * CustomerRepository được mock để kiểm tra nhánh nghiệp vụ,
 * dữ liệu lưu và thứ tự tương tác mà không sử dụng database thật.
 */
@ExtendWith(MockitoExtension.class)
class CustomerRegistrationAccountTransactionalServiceTest {

    private static final Long CUSTOMER_ID = 10L;

    private static final String EMAIL =
            "customer@example.com";
    private static final String PHONE_NUMBER =
            "0901234567";
    private static final String USERNAME =
            "customer-name";
    private static final String KEYCLOAK_USER_ID =
            "0b7c1e0e-6a0f-4c55-9d55-8a3f5c1f0a11";

    @Mock
    private CustomerRepository customerRepository;

    @InjectMocks
    private CustomerRegistrationAccountTransactionalService service;

    @Test
    void createAccount_whenIdentifiersAreAvailable_savesAndReturnsAccount() {
        // Arrange
        CustomerPendingRegistration pending = pendingRegistration();

        when(customerRepository.saveAndFlush(
                any(Customer.class)
        )).thenAnswer(invocation -> {
            Customer customer = invocation.getArgument(0);
            customer.setId(CUSTOMER_ID);
            return customer;
        });

        // Act
        CreatedCustomerAccount result =
                service.createAccount(pending, KEYCLOAK_USER_ID);

        // Assert
        ArgumentCaptor<Customer> customerCaptor =
                ArgumentCaptor.forClass(Customer.class);

        verify(customerRepository).saveAndFlush(
                customerCaptor.capture()
        );

        Customer savedCustomer = customerCaptor.getValue();

        assertAll(
                () -> assertEquals(
                        CUSTOMER_ID,
                        result.customerId()
                ),
                () -> assertEquals(
                        AccountStatus.ACTIVE,
                        result.accountStatus()
                ),
                () -> assertEquals(
                        EMAIL,
                        savedCustomer.getEmail()
                ),
                () -> assertEquals(
                        PHONE_NUMBER,
                        savedCustomer.getPhoneNumber()
                ),
                () -> assertEquals(
                        USERNAME,
                        savedCustomer.getUsername()
                ),
                () -> assertEquals(
                        KEYCLOAK_USER_ID,
                        savedCustomer.getKeycloakUserId()
                ),
                () -> assertEquals(
                        AccountStatus.ACTIVE,
                        savedCustomer.getAccountStatus()
                )
        );

        InOrder inOrder = inOrder(customerRepository);

        inOrder.verify(customerRepository)
                .existsByEmail(EMAIL);
        inOrder.verify(customerRepository)
                .existsByPhoneNumber(PHONE_NUMBER);
        inOrder.verify(customerRepository)
                .existsByUsername(USERNAME);
        inOrder.verify(customerRepository)
                .saveAndFlush(savedCustomer);
    }

    @Test
    void createAccount_whenEmailExists_throwsAndStopsChecking() {
        // Arrange
        when(customerRepository.existsByEmail(EMAIL))
                .thenReturn(true);

        // Act + Assert
        assertBusinessException(
                CustomerRegistrationErrorCode.EMAIL_EXISTS,
                () -> service.createAccount(
                        pendingRegistration(),
                        KEYCLOAK_USER_ID
                )
        );

        verify(customerRepository).existsByEmail(EMAIL);

        verify(customerRepository, never())
                .existsByPhoneNumber(any());
        verify(customerRepository, never())
                .existsByUsername(any());
        verify(customerRepository, never())
                .saveAndFlush(any());
    }

    @Test
    void createAccount_whenPhoneNumberExists_throwsAndStopsChecking() {
        // Arrange
        when(customerRepository.existsByPhoneNumber(
                PHONE_NUMBER
        )).thenReturn(true);

        // Act + Assert
        assertBusinessException(
                CustomerRegistrationErrorCode.PHONE_NUMBER_EXISTS,
                () -> service.createAccount(
                        pendingRegistration(),
                        KEYCLOAK_USER_ID
                )
        );

        InOrder inOrder = inOrder(customerRepository);

        inOrder.verify(customerRepository)
                .existsByEmail(EMAIL);
        inOrder.verify(customerRepository)
                .existsByPhoneNumber(PHONE_NUMBER);

        verify(customerRepository, never())
                .existsByUsername(any());
        verify(customerRepository, never())
                .saveAndFlush(any());
    }

    @Test
    void createAccount_whenUsernameExists_throwsWithoutSaving() {
        // Arrange
        when(customerRepository.existsByUsername(USERNAME))
                .thenReturn(true);

        // Act + Assert
        assertBusinessException(
                CustomerRegistrationErrorCode.USERNAME_EXISTS,
                () -> service.createAccount(
                        pendingRegistration(),
                        KEYCLOAK_USER_ID
                )
        );

        InOrder inOrder = inOrder(customerRepository);

        inOrder.verify(customerRepository)
                .existsByEmail(EMAIL);
        inOrder.verify(customerRepository)
                .existsByPhoneNumber(PHONE_NUMBER);
        inOrder.verify(customerRepository)
                .existsByUsername(USERNAME);

        verify(customerRepository, never())
                .saveAndFlush(any());
    }

    @Test
    void createAccount_whenRepositoryFails_propagatesException() {
        // Arrange
        CustomerPendingRegistration pending =
                pendingRegistration();

        RuntimeException repositoryFailure =
                new RuntimeException("Database failure");

        when(customerRepository.saveAndFlush(
                any(Customer.class)
        )).thenThrow(repositoryFailure);

        // Act
        RuntimeException thrown = assertThrows(
                RuntimeException.class,
                () -> service.createAccount(pending, KEYCLOAK_USER_ID)
        );

        // Assert
        assertSame(repositoryFailure, thrown);

        verify(customerRepository).saveAndFlush(
                any(Customer.class)
        );
    }

    private CustomerPendingRegistration pendingRegistration() {
        CustomerRegistrationData registrationData =
                new CustomerRegistrationData(
                        PHONE_NUMBER,
                        USERNAME
                );

        return CustomerPendingRegistration.start(
                EMAIL,
                registrationData,
                "encoded-otp",
                Instant.now()
        );
    }

    private void assertBusinessException(
            String expectedCode,
            Executable executable
    ) {
        BusinessException exception = assertThrows(
                BusinessException.class,
                executable
        );

        assertEquals(
                expectedCode,
                exception.getCode()
        );
    }
}
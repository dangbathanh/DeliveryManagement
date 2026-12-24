package com.project.delivery.customer.internal.service;

import com.project.delivery.core.constant.AccountStatus;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.customer.internal.constant.CustomerRegistrationErrorCode;
import com.project.delivery.customer.internal.entity.Customer;
import com.project.delivery.customer.internal.model.CreatedCustomerAccount;
import com.project.delivery.customer.internal.model.CustomerPendingRegistration;
import com.project.delivery.customer.internal.model.CustomerRegistrationData;
import com.project.delivery.customer.internal.repository.CustomerRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mariadb.MariaDBContainer;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Integration test việc tạo Customer bằng service, repository và MariaDB thật.
 *
 * Kiểm tra persistence, JPA mapping, Liquibase schema,
 * account mặc định và unique constraint của bảng customers.
 */
@Testcontainers
@DataJpaTest(properties = {
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.liquibase.enabled=true"
})
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
@Import({
        CustomerRegistrationAccountTransactionalService.class,
        CustomerRegistrationAccountTransactionalServiceIntegrationTest
                .JpaAuditingTestConfig.class
})
class CustomerRegistrationAccountTransactionalServiceIntegrationTest {

    private static final String EMAIL =
            "customer@example.com";
    private static final String PHONE_NUMBER =
            "0901234567";
    private static final String USERNAME =
            "customer-name";
    private static final String KEYCLOAK_USER_ID =
            "0b7c1e0e-6a0f-4c55-9d55-8a3f5c1f0a11";

    @Container
    @ServiceConnection
    static final MariaDBContainer MARIA_DB =
            new MariaDBContainer("mariadb:11.8")
                    .withDatabaseName("order_delivery_test")
                    .withUsername("test")
                    .withPassword("test");

    @Autowired
    private CustomerRegistrationAccountTransactionalService service;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void createAccount_whenIdentifiersAreAvailable_persistsCustomer() {
        // Arrange
        CustomerPendingRegistration pending =
                pendingRegistration(
                        PHONE_NUMBER,
                        USERNAME
                );

        // Act
        CreatedCustomerAccount result =
                service.createAccount(pending, KEYCLOAK_USER_ID);

        /*
         * Xóa persistence context để lần đọc tiếp theo phải query
         * lại database, thay vì trả entity đang được Hibernate giữ.
         */
        entityManager.clear();

        Customer storedCustomer = customerRepository
                .findById(result.customerId())
                .orElseThrow();

        // Assert
        assertAll(
                () -> assertNotNull(result.customerId()),
                () -> assertEquals(
                        AccountStatus.ACTIVE,
                        result.accountStatus()
                ),
                () -> assertEquals(
                        EMAIL,
                        storedCustomer.getEmail()
                ),
                () -> assertEquals(
                        PHONE_NUMBER,
                        storedCustomer.getPhoneNumber()
                ),
                () -> assertEquals(
                        USERNAME,
                        storedCustomer.getUsername()
                ),
                () -> assertEquals(
                        KEYCLOAK_USER_ID,
                        storedCustomer.getKeycloakUserId()
                ),
                () -> assertEquals(
                        AccountStatus.ACTIVE,
                        storedCustomer.getAccountStatus()
                ),
                () -> assertEquals(
                        1L,
                        customerRepository.count()
                )
        );
    }

    @Test
    void createAccount_whenEmailExists_throwsBusinessException() {
        // Arrange
        customerRepository.saveAndFlush(
                customer(
                        EMAIL,
                        PHONE_NUMBER,
                        USERNAME
                )
        );

        CustomerPendingRegistration pending =
                pendingRegistration(
                        "0911111111",
                        "another-customer"
                );

        // Act
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.createAccount(pending, KEYCLOAK_USER_ID)
        );

        // Assert
        assertEquals(
                CustomerRegistrationErrorCode.EMAIL_EXISTS,
                exception.getCode()
        );

        assertEquals(
                1L,
                customerRepository.count()
        );
    }

    @Test
    void createAccount_whenEmailBelongsToSoftDeletedCustomer_rejectsInsert() {
        // Arrange
        softDelete(
                customer(
                        EMAIL,
                        "0991111111",
                        "deleted-customer"
                )
        );

        /*
         * @SQLRestriction khiến repository không còn nhìn thấy
         * Customer đã soft-delete.
         */
        assertFalse(customerRepository.existsByEmail(EMAIL));

        CustomerPendingRegistration pending =
                pendingRegistration(
                        PHONE_NUMBER,
                        USERNAME
                );

        // Act + Assert
        assertThrows(
                DataIntegrityViolationException.class,
                () -> service.createAccount(pending, KEYCLOAK_USER_ID)
        );
    }

    @Test
    void createAccount_whenPhoneNumberBelongsToSoftDeletedCustomer_rejectsInsert() {
        // Arrange
        softDelete(
                customer(
                        "deleted@example.com",
                        PHONE_NUMBER,
                        "deleted-customer"
                )
        );

        assertFalse(
                customerRepository.existsByPhoneNumber(PHONE_NUMBER)
        );

        CustomerPendingRegistration pending =
                pendingRegistration(
                        PHONE_NUMBER,
                        USERNAME
                );

        // Act + Assert
        assertThrows(
                DataIntegrityViolationException.class,
                () -> service.createAccount(pending, KEYCLOAK_USER_ID)
        );
    }

    @Test
    void createAccount_whenUsernameBelongsToSoftDeletedCustomer_rejectsInsert() {
        // Arrange
        softDelete(
                customer(
                        "deleted@example.com",
                        "0991111111",
                        USERNAME
                )
        );

        assertFalse(customerRepository.existsByUsername(USERNAME));

        CustomerPendingRegistration pending =
                pendingRegistration(
                        PHONE_NUMBER,
                        USERNAME
                );

        // Act + Assert
        assertThrows(
                DataIntegrityViolationException.class,
                () -> service.createAccount(pending, KEYCLOAK_USER_ID)
        );
    }

    @Test
    void database_whenEmailIsDuplicated_rejectsInsert() {
        assertDatabaseRejectsDuplicate(
                customer(
                        EMAIL,
                        PHONE_NUMBER,
                        USERNAME
                ),
                customer(
                        EMAIL,
                        "0911111111",
                        "another-customer"
                )
        );
    }

    @Test
    void database_whenPhoneNumberIsDuplicated_rejectsInsert() {
        assertDatabaseRejectsDuplicate(
                customer(
                        EMAIL,
                        PHONE_NUMBER,
                        USERNAME
                ),
                customer(
                        "another@example.com",
                        PHONE_NUMBER,
                        "another-customer"
                )
        );
    }

    @Test
    void database_whenUsernameIsDuplicated_rejectsInsert() {
        assertDatabaseRejectsDuplicate(
                customer(
                        EMAIL,
                        PHONE_NUMBER,
                        USERNAME
                ),
                customer(
                        "another@example.com",
                        "0911111111",
                        USERNAME
                )
        );
    }

    @Test
    void database_whenKeycloakUserIdIsDuplicated_rejectsInsert() {
        Customer first = Customer.builder()
                .email(EMAIL)
                .phoneNumber(PHONE_NUMBER)
                .username(USERNAME)
                .keycloakUserId(KEYCLOAK_USER_ID)
                .build();
        Customer duplicate = Customer.builder()
                .email("another@example.com")
                .phoneNumber("0911111111")
                .username("another-customer")
                .keycloakUserId(KEYCLOAK_USER_ID)
                .build();

        assertDatabaseRejectsDuplicate(first, duplicate);
    }

    @Test
    void findKeycloakSyncPendingIds_returnsOnlyPendingCustomersAfterCursor() {
        Customer first = customerRepository.saveAndFlush(
                customer("first@example.com", "0911111111", "first")
        );
        Customer synchronizedCustomer = customer("second@example.com", "0922222222", "second");
        synchronizedCustomer.completeKeycloakSync(true);
        customerRepository.saveAndFlush(synchronizedCustomer);
        Customer third = customerRepository.saveAndFlush(
                customer("third@example.com", "0933333333", "third")
        );

        assertAll(
                () -> assertEquals(
                        List.of(first.getId(), third.getId()),
                        customerRepository.findKeycloakSyncPendingIds(0L, PageRequest.ofSize(10))
                ),
                () -> assertEquals(
                        List.of(third.getId()),
                        customerRepository.findKeycloakSyncPendingIds(first.getId(), PageRequest.ofSize(10))
                )
        );
    }

    @Test
    void findExpiredSuspensionIds_returnsOnlyExpiredSuspensions() {
        Instant now = Instant.parse("2027-01-10T00:00:00Z");
        Customer expired = customer("expired@example.com", "0911111111", "expired");
        expired.suspend(now.minusSeconds(60), "reason", null, now.minusSeconds(3600));
        Customer suspended = customer("suspended@example.com", "0922222222", "suspended");
        suspended.suspend(now.plusSeconds(60), "reason", null, now.minusSeconds(3600));
        Customer banned = customer("banned@example.com", "0933333333", "banned");
        banned.ban("reason", null, now.minusSeconds(3600));
        customerRepository.saveAllAndFlush(List.of(expired, suspended, banned));

        assertEquals(
                List.of(expired.getId()),
                customerRepository.findExpiredSuspensionIds(now, 0L, PageRequest.ofSize(10))
        );
    }

    private void assertDatabaseRejectsDuplicate(
            Customer existing,
            Customer duplicate
    ) {
        customerRepository.saveAndFlush(existing);

        entityManager.clear();

        assertThrows(
                DataIntegrityViolationException.class,
                () -> customerRepository.saveAndFlush(duplicate)
        );
    }

    private CustomerPendingRegistration pendingRegistration(
            String phoneNumber,
            String username
    ) {
        CustomerRegistrationData registrationData =
                new CustomerRegistrationData(
                        phoneNumber,
                        username
                );

        return CustomerPendingRegistration.start(
                CustomerRegistrationAccountTransactionalServiceIntegrationTest.EMAIL,
                registrationData,
                "encoded-otp",
                Instant.now()
        );
    }

    private void softDelete(Customer customer) {
        Customer savedCustomer =
                customerRepository.saveAndFlush(customer);

        customerRepository.delete(savedCustomer);
        customerRepository.flush();

        entityManager.clear();
    }

    private Customer customer(
            String email,
            String phoneNumber,
            String username
    ) {
        return Customer.builder()
                .email(email)
                .phoneNumber(phoneNumber)
                .username(username)
                .keycloakUserId(UUID.randomUUID().toString())
                .build();
    }

    @TestConfiguration(proxyBeanMethods = false)
    @EnableJpaAuditing(
            auditorAwareRef = "testAuditorAware"
    )
    static class JpaAuditingTestConfig {

        @Bean
        AuditorAware<String> testAuditorAware() {
            return () -> Optional.of("SYSTEM");
        }
    }
}
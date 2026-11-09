package com.project.delivery.shipper.internal.service;

import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.shipper.api.model.ShipperAccessStatus;
import com.project.delivery.shipper.api.model.ShipperOnboardingStatus;
import com.project.delivery.shipper.api.model.ShipperOnlineStatus;
import com.project.delivery.shipper.internal.constant.ShipperRegistrationErrorCode;
import com.project.delivery.shipper.internal.entity.Shipper;
import com.project.delivery.shipper.internal.model.*;
import com.project.delivery.shipper.internal.repository.ShipperRepository;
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
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mariadb.MariaDBContainer;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
@DataJpaTest(properties = {
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.liquibase.enabled=true"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({
        ShipperRegistrationAccountTransactionalService.class,
        ShipperRegistrationAccountTransactionalServiceIntegrationTest.JpaAuditingTestConfig.class
})
class ShipperRegistrationAccountTransactionalServiceIntegrationTest {
    private static final String EMAIL = "shipper@example.com";
    private static final String PHONE = "0901234567";
    private static final String PASSWORD_HASH = "encoded-password";

    @Container
    @ServiceConnection
    static final MariaDBContainer MARIA_DB =
            new MariaDBContainer("mariadb:11.8")
                    .withDatabaseName("order_delivery_test")
                    .withUsername("test")
                    .withPassword("test");

    @Autowired
    private ShipperRegistrationAccountTransactionalService service;
    @Autowired
    private ShipperRepository repository;
    @Autowired
    private EntityManager entityManager;

    @Test
    void createAccount_whenIdentifiersAreAvailable_persistsInitialShipperState() {
        CreatedShipperAccount result = service.createAccount(pending(EMAIL, PHONE));
        entityManager.clear();

        Shipper stored = repository.findById(result.shipperId()).orElseThrow();
        assertAll(
                () -> assertEquals(EMAIL, stored.getEmail()),
                () -> assertEquals(PHONE, stored.getPhoneNumber()),
                () -> assertEquals(PASSWORD_HASH, stored.getPassword()),
                () -> assertEquals(ShipperAccessStatus.ACTIVE, result.accessStatus()),
                () -> assertEquals(ShipperAccessStatus.ACTIVE, stored.getAccessStatus()),
                () -> assertEquals(ShipperOnboardingStatus.PENDING_PROFILE, stored.getOnboardingStatus()),
                () -> assertEquals(ShipperOnlineStatus.OFFLINE, stored.getOnlineStatus())
        );
    }

    @Test
    void createAccount_whenEmailExists_throwsBusinessException() {
        repository.saveAndFlush(shipper(EMAIL, "0991111111"));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.createAccount(pending(EMAIL, PHONE))
        );

        assertEquals(
                ShipperRegistrationErrorCode.SHIPPER_EMAIL_EXISTS,
                exception.getCode()
        );
    }

    @Test
    void createAccount_whenPhoneExists_throwsBusinessException() {
        repository.saveAndFlush(shipper("existing@example.com", PHONE));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.createAccount(pending(EMAIL, PHONE))
        );

        assertEquals(
                ShipperRegistrationErrorCode.SHIPPER_PHONE_EXISTS,
                exception.getCode()
        );
    }

    @Test
    void createAccount_whenEmailBelongsToSoftDeletedShipper_databaseRejectsInsert() {
        softDelete(shipper(EMAIL, "0991111111"));
        assertFalse(repository.existsByEmail(EMAIL));

        assertThrows(
                DataIntegrityViolationException.class,
                () -> service.createAccount(pending(EMAIL, PHONE))
        );
    }

    @Test
    void createAccount_whenPhoneBelongsToSoftDeletedShipper_databaseRejectsInsert() {
        softDelete(shipper("deleted@example.com", PHONE));
        assertFalse(repository.existsByPhoneNumber(PHONE));

        assertThrows(
                DataIntegrityViolationException.class,
                () -> service.createAccount(pending(EMAIL, PHONE))
        );
    }

    @Test
    void database_whenEmailIsDuplicated_rejectsInsert() {
        assertDatabaseRejectsDuplicate(
                shipper(EMAIL, PHONE),
                shipper(EMAIL, "0911111111")
        );
    }

    @Test
    void database_whenPhoneIsDuplicated_rejectsInsert() {
        assertDatabaseRejectsDuplicate(
                shipper(EMAIL, PHONE),
                shipper("another@example.com", PHONE)
        );
    }

    private void assertDatabaseRejectsDuplicate(Shipper first, Shipper duplicate) {
        repository.saveAndFlush(first);
        entityManager.clear();
        assertThrows(
                DataIntegrityViolationException.class,
                () -> repository.saveAndFlush(duplicate)
        );
    }

    private ShipperPendingRegistration pending(String email, String phone) {
        return ShipperPendingRegistration.start(
                AccountType.SHIPPER,
                email,
                new ShipperRegistrationData(phone, PASSWORD_HASH),
                "encoded-otp",
                Instant.now()
        );
    }

    private void softDelete(Shipper shipper) {
        Shipper saved = repository.saveAndFlush(shipper);
        repository.delete(saved);
        repository.flush();
        entityManager.clear();
    }

    private Shipper shipper(String email, String phone) {
        return Shipper.builder()
                .email(email)
                .phoneNumber(phone)
                .password(PASSWORD_HASH)
                .build();
    }

    @TestConfiguration(proxyBeanMethods = false)
    @EnableJpaAuditing(auditorAwareRef = "testAuditorAware")
    static class JpaAuditingTestConfig {
        @Bean
        AuditorAware<String> testAuditorAware() {
            return () -> Optional.of("SYSTEM");
        }
    }
}

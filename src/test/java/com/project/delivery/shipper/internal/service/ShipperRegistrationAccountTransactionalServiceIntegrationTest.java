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
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mariadb.MariaDBContainer;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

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
    private static final String KEYCLOAK_USER_ID = "0b7c1e0e-6a0f-4c55-9d55-8a3f5c1f0a11";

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
        CreatedShipperAccount result = service.createAccount(pending(EMAIL, PHONE), KEYCLOAK_USER_ID);
        entityManager.clear();

        Shipper stored = repository.findById(result.shipperId()).orElseThrow();
        assertAll(
                () -> assertEquals(EMAIL, stored.getEmail()),
                () -> assertEquals(PHONE, stored.getPhoneNumber()),
                () -> assertEquals(KEYCLOAK_USER_ID, stored.getKeycloakUserId()),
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
                () -> service.createAccount(pending(EMAIL, PHONE), KEYCLOAK_USER_ID)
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
                () -> service.createAccount(pending(EMAIL, PHONE), KEYCLOAK_USER_ID)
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
                () -> service.createAccount(pending(EMAIL, PHONE), KEYCLOAK_USER_ID)
        );
    }

    @Test
    void createAccount_whenPhoneBelongsToSoftDeletedShipper_databaseRejectsInsert() {
        softDelete(shipper("deleted@example.com", PHONE));
        assertFalse(repository.existsByPhoneNumber(PHONE));

        assertThrows(
                DataIntegrityViolationException.class,
                () -> service.createAccount(pending(EMAIL, PHONE), KEYCLOAK_USER_ID)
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

    @Test
    void database_whenKeycloakUserIdIsDuplicated_rejectsInsert() {
        Shipper first = Shipper.builder()
                .email(EMAIL)
                .phoneNumber(PHONE)
                .keycloakUserId(KEYCLOAK_USER_ID)
                .build();
        Shipper duplicate = Shipper.builder()
                .email("another@example.com")
                .phoneNumber("0911111111")
                .keycloakUserId(KEYCLOAK_USER_ID)
                .build();

        assertDatabaseRejectsDuplicate(first, duplicate);
    }

    @Test
    void findKeycloakSyncPendingIds_returnsOnlyPendingShippersAfterCursor() {
        Shipper first = repository.saveAndFlush(shipper("first@example.com", "0911111111"));
        Shipper synchronizedShipper = shipper("second@example.com", "0922222222");
        synchronizedShipper.completeKeycloakSync(true);
        repository.saveAndFlush(synchronizedShipper);
        Shipper third = repository.saveAndFlush(shipper("third@example.com", "0933333333"));

        assertAll(
                () -> assertEquals(
                        List.of(first.getId(), third.getId()),
                        repository.findKeycloakSyncPendingIds(0L, PageRequest.ofSize(10))
                ),
                () -> assertEquals(
                        List.of(third.getId()),
                        repository.findKeycloakSyncPendingIds(first.getId(), PageRequest.ofSize(10))
                )
        );
    }

    @Test
    void findExpiredSuspensionIds_returnsOnlyExpiredSuspensions() {
        Instant now = Instant.parse("2027-01-10T00:00:00Z");
        Shipper expired = approvedShipper("expired@example.com", "0911111111");
        assertTrue(expired.suspend(now.minusSeconds(60), "reason", null, now.minusSeconds(3600)));
        Shipper suspended = approvedShipper("suspended@example.com", "0922222222");
        assertTrue(suspended.suspend(now.plusSeconds(60), "reason", null, now.minusSeconds(3600)));
        repository.saveAllAndFlush(List.of(expired, suspended));

        assertEquals(
                List.of(expired.getId()),
                repository.findExpiredSuspensionIds(now, 0L, PageRequest.ofSize(10))
        );
    }

    private Shipper approvedShipper(String email, String phone) {
        return Shipper.builder()
                .email(email)
                .phoneNumber(phone)
                .keycloakUserId(UUID.randomUUID().toString())
                .onboardingStatus(ShipperOnboardingStatus.APPROVED)
                .build();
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
                new ShipperRegistrationData(phone),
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
                .keycloakUserId(UUID.randomUUID().toString())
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

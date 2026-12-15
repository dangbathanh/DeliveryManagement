package com.project.delivery.core.util;

import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;

import static org.junit.jupiter.api.Assertions.*;

class ConstraintViolationUtilsTest {

    @Test
    void readsConstraintNameFromHibernateException() {
        DataIntegrityViolationException exception = hibernateViolation("uk_orders_order_code");

        assertEquals("uk_orders_order_code", ConstraintViolationUtils.constraintName(exception));
        assertTrue(ConstraintViolationUtils.isViolationOf(exception, "UK_ORDERS_ORDER_CODE"));
        assertFalse(ConstraintViolationUtils.isViolationOf(exception, "uk_orders_customer_idempotency_key"));
    }

    @Test
    void fallsBackToDatabaseMessageWhenNameIsMissing() {
        DataIntegrityViolationException exception = new DataIntegrityViolationException(
                "could not execute statement",
                new SQLIntegrityConstraintViolationException(
                        "Duplicate entry '1-key' for key 'uk_orders_customer_idempotency_key'"
                )
        );

        assertNull(ConstraintViolationUtils.constraintName(exception));
        assertTrue(ConstraintViolationUtils.isViolationOf(exception, "uk_orders_customer_idempotency_key"));
        assertFalse(ConstraintViolationUtils.isViolationOf(exception, "uk_orders_order_code"));
    }

    @Test
    void returnsFalseWhenNothingMentionsTheConstraint() {
        DataIntegrityViolationException exception = new DataIntegrityViolationException("Column cannot be null");

        assertFalse(ConstraintViolationUtils.isViolationOf(exception, "uk_orders_order_code"));
    }

    private static DataIntegrityViolationException hibernateViolation(String constraintName) {
        return new DataIntegrityViolationException(
                "could not execute statement",
                new ConstraintViolationException(
                        "Duplicate entry",
                        new SQLException("Duplicate entry"),
                        constraintName
                )
        );
    }
}

package com.project.delivery.core.model;

import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AccountSearchCriteriaTest {

    @Test
    void of_normalizesKeywordAndSortsNewestFirst() {
        AccountSearchCriteria criteria = AccountSearchCriteria.of("  An@Example.Test ", 1, 20);

        assertEquals("%an@example.test%", criteria.containsPattern());
        assertEquals(PageRequest.of(1, 20, Sort.by(Sort.Order.desc("id"))), criteria.pageRequest());
        assertNull(AccountSearchCriteria.of("  ", 0, 20).keyword());
    }

    @Test
    void containsPattern_escapesWildcards() {
        assertEquals("%a!_b!%c!!%", AccountSearchCriteria.of("a_b%c!", 0, 20).containsPattern());
    }

    @Test
    void of_rejectsInvalidInput() {
        assertInvalid(null, -1, 20);
        assertInvalid(null, 0, 0);
        assertInvalid(null, 0, 101);
        assertInvalid("a".repeat(101), 0, 20);
    }

    private static void assertInvalid(String keyword, int page, int size) {
        BusinessException error = assertThrows(
                BusinessException.class,
                () -> AccountSearchCriteria.of(keyword, page, size)
        );
        assertEquals(ErrorCode.VALIDATE_ERROR, error.getCode());
    }
}

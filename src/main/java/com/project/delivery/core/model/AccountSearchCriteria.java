package com.project.delivery.core.model;

import com.project.delivery.core.constant.BaseConstant;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.exception.BusinessException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;

import java.util.Locale;

public record AccountSearchCriteria(
        String keyword,
        int page,
        int size
) {

    public static final char LIKE_ESCAPE = '!';

    public static AccountSearchCriteria of(String keyword, int page, int size) {
        String normalized = keyword == null || keyword.isBlank()
                ? null
                : keyword.strip().toLowerCase(Locale.ROOT);

        if (page < 0
                || size < 1
                || size > BaseConstant.ACCOUNT_SEARCH_MAX_PAGE_SIZE
                || normalized != null
                && normalized.length() > BaseConstant.ACCOUNT_SEARCH_KEYWORD_MAX_LENGTH) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATE_ERROR);
        }

        return new AccountSearchCriteria(normalized, page, size);
    }

    public PageRequest pageRequest() {
        return PageRequest.of(page, size, Sort.by(Sort.Order.desc("id")));
    }

    public String containsPattern() {
        String escaped = keyword
                .replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");
        return "%" + escaped + "%";
    }
}

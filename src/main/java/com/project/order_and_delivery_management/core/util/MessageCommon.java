package com.project.order_and_delivery_management.core.util;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.context.NoSuchMessageException;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class MessageCommon {

    private final MessageSource messageSource;

    public String getMessage(String messageCode, Object... params) {
        try {
            return messageSource.getMessage(messageCode, params, LocaleContextHolder.getLocale());
        } catch (NoSuchMessageException e) {
            log.warn("Missing i18n key: {}", messageCode);
            return messageCode;
        }
    }
}

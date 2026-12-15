package com.project.delivery.order.internal.service;

import com.project.delivery.core.constant.BaseConstant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDate;

@Component
@RequiredArgsConstructor
public class OrderCodeGenerator {

    private final Clock clock;
    private final SecureRandom secureRandom = new SecureRandom();

    public String generate() {
        String payload = LocalDate.now(clock)
                .format(OrderCodeFormat.DATE_FORMATTER)
                + randomPart();

        return BaseConstant.ORDER_CODE_PREFIX
                + payload
                + OrderCodeFormat.checkCharacter(payload);
    }

    private String randomPart() {
        String alphabet = BaseConstant.ORDER_CODE_ALPHABET;
        StringBuilder builder = new StringBuilder(
                BaseConstant.ORDER_CODE_RANDOM_LENGTH
        );

        for (int index = 0; index < BaseConstant.ORDER_CODE_RANDOM_LENGTH; index++) {
            builder.append(
                    alphabet.charAt(secureRandom.nextInt(alphabet.length()))
            );
        }

        return builder.toString();
    }
}

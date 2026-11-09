package com.project.delivery.core.logging;

import com.project.delivery.core.constant.BaseConstant;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.NonNull;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationIdFilter extends OncePerRequestFilter {

    private static final String MDC_KEY = "correlationId";

    private static final Pattern VALID_CORRELATION_ID =
            Pattern.compile("[A-Za-z0-9._-]{1,128}");

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {
        String correlationId = resolveCorrelationId(request);

        response.setHeader(
                BaseConstant.CORRELATION_ID_HEADER,
                correlationId
        );

        try {
            MDC.put(MDC_KEY, correlationId);
            filterChain.doFilter(request, response);
        } finally {
            MDC.remove(MDC_KEY);
        }
    }

    private String resolveCorrelationId(
            HttpServletRequest request
    ) {
        String requestCorrelationId = request.getHeader(
                BaseConstant.CORRELATION_ID_HEADER
        );

        if (requestCorrelationId != null
                && VALID_CORRELATION_ID.matcher(requestCorrelationId).matches()) {
            return requestCorrelationId;
        }

        return UUID.randomUUID().toString();
    }
}
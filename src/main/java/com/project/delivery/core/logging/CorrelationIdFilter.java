package com.project.delivery.core.logging;

import com.project.delivery.core.constant.BaseConstant;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.NonNull;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationIdFilter extends OncePerRequestFilter {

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
            CorrelationId.set(correlationId);
            filterChain.doFilter(request, response);
        } finally {
            CorrelationId.clear();
        }
    }

    private String resolveCorrelationId(
            HttpServletRequest request
    ) {
        String requestCorrelationId = request.getHeader(
                BaseConstant.CORRELATION_ID_HEADER
        );

        return CorrelationId.isValid(requestCorrelationId)
                ? requestCorrelationId
                : CorrelationId.generate();
    }
}

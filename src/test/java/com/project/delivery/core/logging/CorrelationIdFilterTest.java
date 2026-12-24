package com.project.delivery.core.logging;

import com.project.delivery.core.constant.BaseConstant;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.io.IOException;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CorrelationIdFilterTest {

    private final CorrelationIdFilter filter = new CorrelationIdFilter();
    private final MockHttpServletRequest request = new MockHttpServletRequest();
    private final MockHttpServletResponse response = new MockHttpServletResponse();
    private final AtomicReference<String> loggedCorrelationId = new AtomicReference<>();
    private final FilterChain chain = (servletRequest, servletResponse) ->
            loggedCorrelationId.set(MDC.get(CorrelationId.MDC_KEY));

    @AfterEach
    void clearCorrelationId() {
        CorrelationId.clear();
    }

    @Test
    void validRequestHeader_isKeptAndClearedAfterRequest() throws ServletException, IOException {
        request.addHeader(BaseConstant.CORRELATION_ID_HEADER, "request-123");

        filter.doFilter(request, response, chain);

        assertEquals("request-123", loggedCorrelationId.get());
        assertEquals("request-123", response.getHeader(BaseConstant.CORRELATION_ID_HEADER));
        assertNull(MDC.get(CorrelationId.MDC_KEY));
    }

    @Test
    void invalidRequestHeader_isReplaced() throws ServletException, IOException {
        request.addHeader(BaseConstant.CORRELATION_ID_HEADER, "forged value");

        filter.doFilter(request, response, chain);

        assertNotEquals("forged value", loggedCorrelationId.get());
        assertTrue(CorrelationId.isValid(loggedCorrelationId.get()));
        assertEquals(loggedCorrelationId.get(), response.getHeader(BaseConstant.CORRELATION_ID_HEADER));
    }
}

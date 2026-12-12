package com.project.delivery.core.exception;

import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.model.ApiResponse;
import com.project.delivery.core.util.MessageCommon;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GlobalExceptionHandlerServiceUnavailableTest {

    private final MessageCommon messageCommon = mock(MessageCommon.class);
    private final GlobalExceptionHandler handler = new GlobalExceptionHandler(messageCommon);

    @Test
    void redisConnectionFailure_returns503() {
        assertServiceUnavailable(new RedisConnectionFailureException("Unable to connect to Redis"));
    }

    @Test
    void redisCommandTimeout_returns503() {
        assertServiceUnavailable(new QueryTimeoutException("Redis command timed out"));
    }

    private void assertServiceUnavailable(DataAccessException exception) {
        when(messageCommon.getMessage(any())).thenReturn("unavailable");

        ResponseEntity<ApiResponse<Object>> response = handler.handleServiceUnavailable(exception);

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
        assertEquals(ErrorCode.SERVICE_UNAVAILABLE, response.getBody().getCode());
    }
}

package com.example.oldcaresys.common;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class RateLimitExceptionHandlerTest {

    @Test
    void returnsHttp429AndRetryAfterHeader() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();

        ResponseEntity<JsonResult<?>> response = handler.handleRateLimit(
                new RateLimitException("请求过于频繁", 38)
        );

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, response.getStatusCode());
        assertEquals("38", response.getHeaders().getFirst("Retry-After"));
        assertNotNull(response.getBody());
        assertEquals(429, response.getBody().getCode());
    }
}

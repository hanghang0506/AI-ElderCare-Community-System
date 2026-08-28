package com.example.oldcaresys.common;

import lombok.Getter;

/**
 * 接口限流异常。
 * 除了业务错误码 429，还携带剩余等待秒数，供响应头 Retry-After 使用。
 */
@Getter
public class RateLimitException extends BizException {

    private final long retryAfterSeconds;

    public RateLimitException(String message, long retryAfterSeconds) {
        super(message, 429);
        this.retryAfterSeconds = Math.max(1, retryAfterSeconds);
    }
}

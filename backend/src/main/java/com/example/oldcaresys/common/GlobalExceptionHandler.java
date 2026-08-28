package com.example.oldcaresys.common;

import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.nio.file.AccessDeniedException;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** 限流异常需要返回真实 HTTP 429，并告知客户端剩余等待秒数。 */
    @ExceptionHandler(RateLimitException.class)
    public ResponseEntity<JsonResult<?>> handleRateLimit(RateLimitException e) {
        log.warn("[接口限流] retryAfter={}s msg={}", e.getRetryAfterSeconds(), e.getMessage());
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.RETRY_AFTER, String.valueOf(e.getRetryAfterSeconds()));
        return new ResponseEntity<>(JsonResult.error(429, e.getMessage()), headers, HttpStatus.TOO_MANY_REQUESTS);
    }

    // 业务异常（统一处理所有业务错误码）
    @ExceptionHandler(BizException.class)
    public JsonResult<?> handleBiz(BizException e) {
        String traceId = MDC.get("traceId");
        log.error("[业务异常] traceId={} code={} msg={}", traceId, e.getCode(), e.getMessage());
        return JsonResult.error(e.getCode(), e.getMessage());
    }

    // 参数校验异常
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public JsonResult<?> handleValid(MethodArgumentNotValidException e) {
        String msg = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + ":" + f.getDefaultMessage())
                .collect(Collectors.joining("；"));
        log.warn("[参数校验失败] {}", msg);
        return JsonResult.error(400, msg);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public JsonResult<?> handleValid(HandlerMethodValidationException e) {
        String msg = e.getAllErrors().stream()
                .map(MessageSourceResolvable::getDefaultMessage)
                .collect(Collectors.joining("；"));
        log.warn("[参数校验失败] {}", msg);
        return JsonResult.error(400, msg);
    }

    // 缺少请求参数
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public JsonResult<?> handleMissingParam(MissingServletRequestParameterException e) {
        log.warn("[参数缺失] {}", e.getParameterName());
        return JsonResult.error(400, "缺少必要参数: " + e.getParameterName());
    }

    /** multipart 请求在进入 Controller 前超过全局 20MB 限制。 */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public JsonResult<?> handleMaxUploadSize(MaxUploadSizeExceededException e) {
        log.warn("[文件超限] {}", e.getMessage());
        return JsonResult.error(413, "上传文件大小不能超过 20MB");
    }


    // 403 - 无权限
    @ExceptionHandler(AccessDeniedException.class)
    public JsonResult<?> handleAccessDenied(AccessDeniedException e) {
        log.warn("[无权限] {}", e.getMessage());
        return JsonResult.error(403, "无操作权限");
    }

    // 404 - 资源不存在
    @ExceptionHandler(NoResourceFoundException.class)
    public JsonResult<?> handleNotFound(NoResourceFoundException e) {
        log.warn("[资源不存在] {}", e.getResourcePath());
        return JsonResult.error(404, "请求的资源不存在");
    }

    // 405 - 请求方法不支持
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public JsonResult<?> handleMethodNotSupported(HttpRequestMethodNotSupportedException e) {
        log.warn("[请求方法不支持] 当前方法: {}", e.getMethod());
        return JsonResult.error(405, "不支持的请求方法: " + e.getMethod());
    }

    // 415 - 不支持的媒体类型
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public JsonResult<?> handleMediaType(HttpMediaTypeNotSupportedException e) {
        log.warn("[不支持的媒体类型] {}", e.getContentType());
        return JsonResult.error(415, "不支持的 Content-Type");
    }

    // 409 - 数据冲突（需要业务层抛 BizException，或单独处理）
    // 可以在 BizException 中直接使用 code=409

    // 429 - 限流（如果有 Sentinel 等）
    // @ExceptionHandler(BlockException.class)
    // public JsonResult<?> handleBlock(BlockException e) {
    //     log.warn("[限流] {}", e.getMessage());
    //     return JsonResult.error(429, "请求过于频繁，请稍后再试");
    // }

    // 兜底
    @ExceptionHandler(Throwable.class)
    public JsonResult<?> handleAll(Throwable e) {
        String traceId = MDC.get("traceId");
        log.error("[系统异常] traceId={} ", traceId, e);
        return JsonResult.error(500, "系统繁忙，请稍后再试");
    }
}

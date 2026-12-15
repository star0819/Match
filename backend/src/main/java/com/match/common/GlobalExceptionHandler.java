package com.match.common;

import cn.dev33.satoken.exception.NotLoginException;
import cn.dev33.satoken.exception.NotPermissionException;
import cn.dev33.satoken.exception.NotRoleException;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {
    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // Retain Spring MVC status/headers (e.g. Allow), never echo request values or framework details.
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        int code = status.value();
        String message = switch (code) {
            case 400 -> "请求参数或格式不正确";
            case 401 -> "请先登录";
            case 403 -> "无权访问";
            case 404 -> "资源不存在";
            case 405 -> "请求方法不支持";
            case 409 -> "数据冲突";
            case 413 -> "请求内容过大";
            case 415 -> "请求内容类型不支持";
            case 429 -> "请求过于频繁，请稍后重试";
            default -> status.is5xxServerError() ? "服务暂时不可用" : "请求失败";
        };
        // Application-defined 4xx reasons are user-facing; framework exception messages are not.
        if (ex.getClass() == ResponseStatusException.class && status.is4xxClientError()) {
            String reason = ((ResponseStatusException) ex).getReason();
            if (reason != null && !reason.isBlank()) message = reason;
        }
        return super.handleExceptionInternal(ex, ApiResponse.fail(code, message), headers, status, request);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    ResponseEntity<ApiResponse<Void>> invalidInput() {
        return ResponseEntity.badRequest().body(ApiResponse.fail(400, "请求参数不正确"));
    }

    @ExceptionHandler(NotLoginException.class)
    ResponseEntity<ApiResponse<Void>> notLoggedIn() {
        return ResponseEntity.status(401).body(ApiResponse.fail(401, "请先登录或重新登录"));
    }

    @ExceptionHandler({NotRoleException.class, NotPermissionException.class})
    ResponseEntity<ApiResponse<Void>> forbidden() {
        return ResponseEntity.status(403).body(ApiResponse.fail(403, "无权访问"));
    }

    @ExceptionHandler({DataAccessResourceFailureException.class, CannotCreateTransactionException.class})
    ResponseEntity<ApiResponse<Void>> unavailable(Exception ex) {
        LOG.warn("Data service unavailable: {}", ex.getClass().getName());
        return ResponseEntity.status(503).body(ApiResponse.fail(503, "服务暂时不可用"));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiResponse<Void>> unexpected(Exception ex) {
        // Avoid logging SQL parameters, tokens or passwords contained in exception text.
        LOG.error("Unexpected {} at {}", ex.getClass().getName(),
                ex.getStackTrace().length == 0 ? "unknown" : ex.getStackTrace()[0]);
        return ResponseEntity.status(500).body(ApiResponse.fail(500, "服务器内部错误"));
    }
}

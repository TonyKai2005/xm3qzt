package com.xm3qzt.common;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * 全局异常处理器。
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<R<Void>> handleBusinessException(BusinessException exception) {
        log.warn("业务异常: {}", exception.getMessage());
        int status = exception.getCode() >= 400 && exception.getCode() <= 599
                ? exception.getCode() : 500;
        return ResponseEntity.status(status).body(R.fail(status, exception.getMessage()));
    }

    @ExceptionHandler({BindException.class, MethodArgumentNotValidException.class})
    public ResponseEntity<R<Void>> handleValidationException(Exception exception) {
        org.springframework.validation.BindingResult bindingResult = exception instanceof BindException
                ? ((BindException) exception).getBindingResult()
                : ((MethodArgumentNotValidException) exception).getBindingResult();
        String message = bindingResult.getAllErrors().stream()
                .findFirst()
                .map(error -> error.getDefaultMessage())
                .orElse("参数校验失败");
        log.warn("参数校验异常: {}", message);
        return ResponseEntity.badRequest().body(R.fail(400, message));
    }

    @ExceptionHandler({
            MethodArgumentTypeMismatchException.class,
            HttpMessageNotReadableException.class,
            MissingServletRequestParameterException.class
    })
    public ResponseEntity<R<Void>> handleBadRequest(Exception exception) {
        log.warn("请求参数格式异常: {}", exception.getClass().getSimpleName());
        return ResponseEntity.badRequest().body(R.fail(400, "请求参数格式无效"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<R<Void>> handleException(Exception exception) {
        log.error("系统异常", exception);
        return ResponseEntity.status(500).body(R.fail("系统繁忙，请稍后重试"));
    }
}

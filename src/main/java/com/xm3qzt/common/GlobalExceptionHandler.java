package com.xm3qzt.common;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * 全局异常处理器
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** 业务异常 */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<R<Void>> handleBusinessException(BusinessException e) {
        log.warn("业务异常: {}", e.getMessage());
        int status = e.getCode() >= 400 && e.getCode() <= 599 ? e.getCode() : 500;
        return ResponseEntity.status(status).body(R.fail(status, e.getMessage()));
    }

    /** 参数校验异常 */
    @ExceptionHandler({BindException.class, MethodArgumentNotValidException.class})
    public ResponseEntity<R<Void>> handleBindException(Exception e) {
        org.springframework.validation.BindingResult bindingResult = e instanceof BindException
                ? ((BindException) e).getBindingResult()
                : ((MethodArgumentNotValidException) e).getBindingResult();
        String msg = bindingResult.getAllErrors().stream()
                .findFirst()
                .map(err -> err.getDefaultMessage())
                .orElse("参数校验失败");
        log.warn("参数校验异常: {}", msg);
        return ResponseEntity.badRequest().body(R.fail(400, msg));
    }

    /** 请求参数格式异常 */
    @ExceptionHandler({
            MethodArgumentTypeMismatchException.class,
            HttpMessageNotReadableException.class,
            MissingServletRequestParameterException.class
    })
    public ResponseEntity<R<Void>> handleBadRequest(Exception e) {
        log.warn("请求参数格式异常: {}", e.getClass().getSimpleName());
        return ResponseEntity.badRequest().body(R.fail(400, "请求参数格式无效"));
    }

    /** 兜底异常 */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<R<Void>> handleException(Exception e) {
        log.error("系统异常", e);
        return ResponseEntity.status(500).body(R.fail("系统繁忙，请稍后重试"));
    }

}

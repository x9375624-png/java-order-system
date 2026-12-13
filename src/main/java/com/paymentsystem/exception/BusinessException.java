package com.paymentsystem.exception;

/**
 * 业务逻辑异常类
 * 用于处理业务规则校验不通过的情况（如：用户名已存在、余额不足等）
 */
public class BusinessException extends RuntimeException {
    public BusinessException(String message) {
        super(message);
    }
    public BusinessException(String message, Throwable cause) {
        super(message, cause);
    }
}
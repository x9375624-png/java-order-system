package com.paymentsystem.exception;

/**
 * 数据库操作异常类
 * 用于统一封装 MySQL 和 MongoDB 的底层数据库异常
 */
public class DBException extends RuntimeException {
    public DBException(String message) {
        super(message);
    }
    public DBException(String message, Throwable cause) {
        super(message, cause);
    }
}
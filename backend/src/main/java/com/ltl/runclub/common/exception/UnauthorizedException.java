package com.ltl.runclub.common.exception;

/**
 * 未登录异常（HTTP 401）
 */
public class UnauthorizedException extends RuntimeException {
    public UnauthorizedException(String message) {
        super(message);
    }
}

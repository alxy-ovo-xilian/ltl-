package com.ltl.runclub.common.exception;

import com.ltl.runclub.common.result.ErrorCode;
import lombok.Getter;

/**
 * 业务异常：携带业务码，由全局异常处理器转 HTTP 200 + body.code
 */
@Getter
public class BusinessException extends RuntimeException {

    private final int code;

    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.code = errorCode.getCode();
    }

    public BusinessException(ErrorCode errorCode, String message) {
        super(message);
        this.code = errorCode.getCode();
    }

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }
}

package com.example.blog.common;

import lombok.Getter;

/**
 * 业务异常。由 GlobalExceptionHandler 捕获后转成对应错误码的 Result，
 * HTTP 状态仍为 200。
 */
@Getter
public class BizException extends RuntimeException {

    private final ResultCode resultCode;

    public BizException(ResultCode resultCode) {
        super(resultCode.getMessage());
        this.resultCode = resultCode;
    }

    public BizException(ResultCode resultCode, String message) {
        super(message);
        this.resultCode = resultCode;
    }
}

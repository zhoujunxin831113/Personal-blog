package com.example.blog.common;

import lombok.Getter;

/**
 * 业务错误码。HTTP 状态统一返回 200，真实结果由 code 字段表达，
 * 前端响应拦截器按 code 判断。
 */
@Getter
public enum ResultCode {

    SUCCESS(200, "ok"),
    BAD_REQUEST(400, "参数错误"),
    UNAUTHORIZED(401, "未登录"),
    FORBIDDEN(403, "无权限"),
    NOT_FOUND(404, "资源不存在"),
    CONFLICT(409, "冲突"),
    SERVER_ERROR(500, "服务异常");

    private final int code;
    private final String message;

    ResultCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}

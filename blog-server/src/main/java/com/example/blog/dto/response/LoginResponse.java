package com.example.blog.dto.response;

/**
 * 登录 / 注册成功响应：token + 用户信息（不含密码哈希）。
 */
public record LoginResponse(String token, UserVO user) {
}

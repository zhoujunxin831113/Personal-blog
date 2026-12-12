package com.example.blog.security;

/**
 * 认证通过后放入 SecurityContext 的主体。
 * 只保留 userId 与 username，不放邮箱等易变/敏感信息。
 */
public record LoginUser(Long id, String username) {
}

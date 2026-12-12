package com.example.blog.dto.request;

import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 修改个人资料。所有字段均非必填，只更新传入的非 null 字段。
 * username 不在此 DTO 中（登录凭证，不允许修改）。
 */
@Data
public class UpdateProfileRequest {

    /** 昵称，选填，≤20 字；为空时前端展示 username */
    @Size(max = 20, message = "昵称最长20字")
    private String nickname;

    /** 头像 URL，选填，≤500 字符，必须 http(s):// 或 /uploads/ 开头 */
    @Size(max = 500, message = "头像地址最长500字符")
    private String avatar;

    @jakarta.validation.constraints.Email(message = "邮箱格式不正确")
    private String email;
}

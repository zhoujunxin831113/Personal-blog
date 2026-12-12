package com.example.blog.controller;

import com.example.blog.common.Result;
import com.example.blog.dto.request.UpdateProfileRequest;
import com.example.blog.dto.response.UserVO;
import com.example.blog.security.JwtAuthFilter;
import com.example.blog.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    public Result<UserVO> me() {
        // userId 从 SecurityContext 取，禁止前端传
        return Result.success(userService.getProfile(JwtAuthFilter.currentUserId()));
    }

    @PutMapping("/me")
    public Result<UserVO> updateMe(@Valid @RequestBody UpdateProfileRequest request) {
        return Result.success(userService.updateProfile(JwtAuthFilter.currentUserId(), request));
    }
}

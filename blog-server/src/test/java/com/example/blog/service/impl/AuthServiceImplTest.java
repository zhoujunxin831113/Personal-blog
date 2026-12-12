package com.example.blog.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.blog.common.BizException;
import com.example.blog.common.ResultCode;
import com.example.blog.dto.request.LoginRequest;
import com.example.blog.dto.request.RegisterRequest;
import com.example.blog.dto.response.LoginResponse;
import com.example.blog.entity.User;
import com.example.blog.mapper.UserMapper;
import com.example.blog.security.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private UserMapper userMapper;

    @Mock
    private JwtUtil jwtUtil;

    private PasswordEncoder passwordEncoder;

    private AuthServiceImpl authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        authService = new AuthServiceImpl(userMapper, passwordEncoder, jwtUtil);
    }

    private RegisterRequest registerRequest() {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("tester");
        request.setEmail("t@a.com");
        request.setPassword("123456");
        return request;
    }

    @Test
    void register_duplicateUsername_throws409() {
        when(userMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);

        BizException ex = assertThrows(BizException.class,
                () -> authService.register(registerRequest()));
        assertEquals(ResultCode.CONFLICT.getCode(), ex.getResultCode().getCode());
        assertEquals("用户名已被占用", ex.getMessage());
        verify(userMapper, never()).insert(any(User.class));
    }

    @Test
    void register_duplicateEmail_throws409() {
        // 第一次查用户名=不存在，第二次查邮箱=已存在
        when(userMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L, 1L);

        BizException ex = assertThrows(BizException.class,
                () -> authService.register(registerRequest()));
        assertEquals(ResultCode.CONFLICT.getCode(), ex.getResultCode().getCode());
        assertEquals("邮箱已被注册", ex.getMessage());
        verify(userMapper, never()).insert(any(User.class));
    }

    @Test
    void register_success_encodesPasswordAndReturnsToken() {
        when(userMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        when(userMapper.insert(any(User.class))).thenAnswer(invocation -> {
            invocation.getArgument(0, User.class).setId(1L);
            return 1;
        });
        when(jwtUtil.generateToken(any(), any())).thenReturn("test-token");

        LoginResponse response = authService.register(registerRequest());

        assertEquals("test-token", response.token());
        assertEquals(1L, response.user().getId());
        assertEquals("tester", response.user().getUsername());

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userMapper).insert(captor.capture());
        User saved = captor.getValue();
        assertTrue(saved.getPasswordHash().startsWith("$2a$"), "密码必须为 BCrypt 哈希");
        assertNotEquals("123456", saved.getPasswordHash());
        assertEquals(1, saved.getStatus());
    }

    @Test
    void login_wrongPassword_throws401WithUnifiedMessage() {
        User user = new User();
        user.setId(1L);
        user.setUsername("tester");
        user.setPasswordHash(passwordEncoder.encode("correct-pwd"));
        user.setStatus(1);
        when(userMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(user);

        LoginRequest request = new LoginRequest();
        request.setUsername("tester");
        request.setPassword("wrong-pwd");

        BizException ex = assertThrows(BizException.class, () -> authService.login(request));
        assertEquals(ResultCode.UNAUTHORIZED.getCode(), ex.getResultCode().getCode());
        assertEquals("用户名或密码错误", ex.getMessage());
    }

    @Test
    void login_userNotFound_throws401() {
        when(userMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);

        LoginRequest request = new LoginRequest();
        request.setUsername("ghost");
        request.setPassword("123456");

        BizException ex = assertThrows(BizException.class, () -> authService.login(request));
        assertEquals(ResultCode.UNAUTHORIZED.getCode(), ex.getResultCode().getCode());
        assertEquals("用户名或密码错误", ex.getMessage());
    }

    @Test
    void login_disabledAccount_throws403() {
        User user = new User();
        user.setId(1L);
        user.setUsername("tester");
        user.setPasswordHash(passwordEncoder.encode("123456"));
        user.setStatus(0);
        when(userMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(user);

        LoginRequest request = new LoginRequest();
        request.setUsername("tester");
        request.setPassword("123456");

        BizException ex = assertThrows(BizException.class, () -> authService.login(request));
        assertEquals(ResultCode.FORBIDDEN.getCode(), ex.getResultCode().getCode());
        assertEquals("账号已被禁用", ex.getMessage());
    }

    @Test
    void login_success_returnsToken() {
        User user = new User();
        user.setId(1L);
        user.setUsername("tester");
        user.setPasswordHash(passwordEncoder.encode("123456"));
        user.setStatus(1);
        when(userMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(user);
        when(jwtUtil.generateToken(any(), any())).thenReturn("test-token");

        LoginRequest request = new LoginRequest();
        request.setUsername("tester");
        request.setPassword("123456");

        LoginResponse response = authService.login(request);
        assertEquals("test-token", response.token());
        assertEquals(1L, response.user().getId());
    }
}

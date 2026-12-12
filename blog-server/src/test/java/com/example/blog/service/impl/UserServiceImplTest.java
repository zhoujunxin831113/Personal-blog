package com.example.blog.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.example.blog.common.BizException;
import com.example.blog.common.ResultCode;
import com.example.blog.dto.request.UpdateProfileRequest;
import com.example.blog.dto.response.UserVO;
import com.example.blog.entity.User;
import com.example.blog.mapper.UserMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock
    private UserMapper userMapper;

    private UserServiceImpl userService;

    private User currentUser;

    @BeforeEach
    void setUp() {
        // 纯单元测试无 Spring 上下文，需手动初始化实体 lambda 缓存，
        // 否则 LambdaUpdateWrapper.set() 会抛 "can not find lambda cache"
        TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(new MybatisConfiguration(), ""), User.class);
        userService = new UserServiceImpl(userMapper);
        currentUser = new User();
        currentUser.setId(1L);
        currentUser.setUsername("tester");
        currentUser.setEmail("t@a.com");
        currentUser.setNickname("oldNick");
        currentUser.setAvatar(null);
        currentUser.setStatus(1);
    }

    @Test
    void getProfile_success() {
        when(userMapper.selectById(1L)).thenReturn(currentUser);

        UserVO vo = userService.getProfile(1L);

        assertEquals("tester", vo.getUsername());
        assertEquals("oldNick", vo.getNickname());
    }

    @Test
    void getProfile_notFound_throws404() {
        when(userMapper.selectById(99L)).thenReturn(null);

        BizException ex = assertThrows(BizException.class, () -> userService.getProfile(99L));
        assertEquals(ResultCode.NOT_FOUND.getCode(), ex.getResultCode().getCode());
    }

    @Test
    void updateProfile_changeNicknameOnly() {
        when(userMapper.selectById(1L)).thenReturn(currentUser);
        when(userMapper.update(isNull(), any(LambdaUpdateWrapper.class))).thenReturn(1);
        User updated = new User();
        updated.setId(1L);
        updated.setUsername("tester");
        updated.setEmail("t@a.com");
        updated.setNickname("newNick");
        when(userMapper.selectById(1L)).thenReturn(currentUser, updated);

        UpdateProfileRequest req = new UpdateProfileRequest();
        req.setNickname("  newNick  ");

        UserVO vo = userService.updateProfile(1L, req);
        assertEquals("newNick", vo.getNickname());
        assertEquals("t@a.com", vo.getEmail());
    }

    @Test
    void updateProfile_blankNickname_storedAsNull() {
        when(userMapper.selectById(1L)).thenReturn(currentUser);
        when(userMapper.update(isNull(), any(LambdaUpdateWrapper.class))).thenReturn(1);
        User updated = new User();
        updated.setId(1L);
        updated.setNickname(null);
        when(userMapper.selectById(1L)).thenReturn(currentUser, updated);

        UpdateProfileRequest req = new UpdateProfileRequest();
        req.setNickname("   ");

        UserVO vo = userService.updateProfile(1L, req);
        assertNull(vo.getNickname());
    }

    @Test
    void updateProfile_invalidAvatar_throws400() {
        when(userMapper.selectById(1L)).thenReturn(currentUser);

        UpdateProfileRequest req = new UpdateProfileRequest();
        req.setAvatar("ftp://x.com/a.jpg");

        BizException ex = assertThrows(BizException.class, () -> userService.updateProfile(1L, req));
        assertEquals(ResultCode.BAD_REQUEST.getCode(), ex.getResultCode().getCode());
        verify(userMapper, never()).update(isNull(), any(LambdaUpdateWrapper.class));
    }

    @Test
    void updateProfile_validUploadsAvatar_ok() {
        when(userMapper.selectById(1L)).thenReturn(currentUser);
        when(userMapper.update(isNull(), any(LambdaUpdateWrapper.class))).thenReturn(1);
        when(userMapper.selectById(1L)).thenReturn(currentUser, currentUser);

        UpdateProfileRequest req = new UpdateProfileRequest();
        req.setAvatar("/uploads/2026/cover.jpg");

        userService.updateProfile(1L, req);
        verify(userMapper).update(isNull(), any(LambdaUpdateWrapper.class));
    }

    @Test
    void updateProfile_emailDuplicatedWithOthers_throws409() {
        when(userMapper.selectById(1L)).thenReturn(currentUser);
        // 邮箱已被其他人（id != 1）占用
        when(userMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);

        UpdateProfileRequest req = new UpdateProfileRequest();
        req.setEmail("other@a.com");

        BizException ex = assertThrows(BizException.class, () -> userService.updateProfile(1L, req));
        assertEquals(ResultCode.CONFLICT.getCode(), ex.getResultCode().getCode());
        assertEquals("邮箱已被注册", ex.getMessage());
        verify(userMapper, never()).update(isNull(), any(LambdaUpdateWrapper.class));
    }

    @Test
    void updateProfile_emailSameAsOwn_ok() {
        when(userMapper.selectById(1L)).thenReturn(currentUser);
        // 排除自己后无重复
        when(userMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        when(userMapper.update(isNull(), any(LambdaUpdateWrapper.class))).thenReturn(1);
        when(userMapper.selectById(1L)).thenReturn(currentUser, currentUser);

        UpdateProfileRequest req = new UpdateProfileRequest();
        req.setEmail("t@a.com");

        UserVO vo = userService.updateProfile(1L, req);
        assertEquals("t@a.com", vo.getEmail());
    }

    @Test
    void updateProfile_allFieldsNull_returnsOriginalWithoutUpdate() {
        when(userMapper.selectById(1L)).thenReturn(currentUser);

        UserVO vo = userService.updateProfile(1L, new UpdateProfileRequest());

        assertEquals("oldNick", vo.getNickname());
        verify(userMapper, never()).update(isNull(), any(LambdaUpdateWrapper.class));
    }
}

package com.example.blog.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.example.blog.common.BizException;
import com.example.blog.common.ResultCode;
import com.example.blog.dto.request.UpdateProfileRequest;
import com.example.blog.dto.response.UserVO;
import com.example.blog.entity.User;
import com.example.blog.mapper.UserMapper;
import com.example.blog.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;

    @Override
    public UserVO getProfile(Long userId) {
        User user = getByIdOrThrow(userId);
        return UserVO.from(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserVO updateProfile(Long userId, UpdateProfileRequest request) {
        User user = getByIdOrThrow(userId);

        LambdaUpdateWrapper<User> update = new LambdaUpdateWrapper<User>()
                .eq(User::getId, userId);
        boolean anyChange = false;

        if (request.getNickname() != null) {
            // trim 后为空存 null，前端展示 username
            String nickname = request.getNickname().trim();
            update.set(User::getNickname, nickname.isEmpty() ? null : nickname);
            anyChange = true;
        }
        if (request.getAvatar() != null) {
            String avatar = request.getAvatar().trim();
            if (!isValidAvatar(avatar)) {
                throw new BizException(ResultCode.BAD_REQUEST, "头像地址必须以 http(s):// 或 /uploads/ 开头");
            }
            update.set(User::getAvatar, avatar);
            anyChange = true;
        }
        if (request.getEmail() != null) {
            String email = request.getEmail().trim();
            // 查重排除自己：id != currentId
            if (existsEmailExcludingId(email, userId)) {
                throw new BizException(ResultCode.CONFLICT, "邮箱已被注册");
            }
            update.set(User::getEmail, email);
            anyChange = true;
        }

        // 无字段更新直接返回原资料
        if (!anyChange) {
            return UserVO.from(user);
        }

        try {
            userMapper.update(null, update);
        } catch (DuplicateKeyException e) {
            // 兜底并发：邮箱唯一索引冲突
            throw new BizException(ResultCode.CONFLICT, "邮箱已被注册");
        }

        return UserVO.from(userMapper.selectById(userId));
    }

    private User getByIdOrThrow(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(ResultCode.NOT_FOUND, "用户不存在");
        }
        return user;
    }

    private boolean isValidAvatar(String avatar) {
        return avatar.startsWith("http://")
                || avatar.startsWith("https://")
                || avatar.startsWith("/uploads/");
    }

    private boolean existsEmailExcludingId(String email, Long userId) {
        return userMapper.selectCount(new LambdaQueryWrapper<User>()
                .eq(User::getEmail, email)
                .ne(User::getId, userId)) > 0;
    }
}

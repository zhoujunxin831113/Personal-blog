package com.example.blog.service;

import com.example.blog.dto.request.UpdateProfileRequest;
import com.example.blog.dto.response.UserVO;

public interface UserService {

    UserVO getProfile(Long userId);

    UserVO updateProfile(Long userId, UpdateProfileRequest request);
}

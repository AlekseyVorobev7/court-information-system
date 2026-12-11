package com.example.court.mapper;

import com.example.court.dto.user.UserRequest;
import com.example.court.dto.user.UserResponse;
import com.example.court.dto.user.UserResponseList;
import com.example.court.model.User;

import java.util.List;

public interface UserMapper {
    UserResponse toResponse(User user);
    User toEntity(UserRequest userRequest);
    List<UserResponse> toResponseList(List<User> users);
    UserResponseList toListResponse(List<User> users);

}

package com.example.court.service;

import com.example.court.dto.user.UserRequest;
import com.example.court.dto.user.UserResponse;
import com.example.court.dto.user.UserResponseList;
import com.example.court.model.User;

public interface UserService {
    boolean existsByEmail(String email);
    void register(String email, String password);
    User findByEmail(String email);
    User findById(Long id);
    UserResponseList findAll();
    UserResponse save(UserRequest userRequest);
    UserResponse updateUser(Long id, UserRequest userRequest);
    void deleteById(Long id);
}

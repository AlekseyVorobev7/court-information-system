package com.example.court.service.impl;

import com.example.court.dto.user.UserRequest;
import com.example.court.dto.user.UserResponse;
import com.example.court.dto.user.UserResponseList;
import com.example.court.exception.EmailAlreadyExistsException;
import com.example.court.exception.EntityNotFoundException;
import com.example.court.mapper.UserMapper;
import com.example.court.model.User;
import com.example.court.repository.UserRepository;
import com.example.court.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.MessageFormat;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {
    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    public boolean existsByEmail(String email) {
        return userRepository.existsByEmail(email);
    }

    @Transactional
    @Override
    public void register(String email, String password) {
        String normalized = email == null ? "" : email.trim().toLowerCase(java.util.Locale.ROOT);
        if (normalized.isBlank() || !normalized.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$"))
            throw new IllegalArgumentException("Укажите корректный email");
        if (password == null || password.length() < 8)
            throw new IllegalArgumentException("Пароль должен содержать не менее 8 символов");
        if (userRepository.existsByEmail(normalized))
            throw new EmailAlreadyExistsException("Этот email уже зарегистрирован");
        User user = new User();
        user.setEmail(normalized);
        user.setPassword(passwordEncoder.encode(password));
        user.setRoles(java.util.Set.of(com.example.court.model.Role.VIEWER));
        try {
            userRepository.saveAndFlush(user);
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            throw new EmailAlreadyExistsException("Этот email уже зарегистрирован");
        }
    }

    @Override
    public User findByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(
                        ()->new EntityNotFoundException(
                                MessageFormat.format("User with email {0} not found!", email)));
    }

    @Override
    public User findById(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("Пользователь не найден"));
    }

    @Transactional(readOnly = true)
    @Override
    public UserResponseList findAll() {
        return userMapper.toListResponse(userRepository.findAll());
    }

    @Transactional
    @Override
    public UserResponse save(UserRequest userRequest) {
        if (userRepository.existsByEmail(userRequest.getEmail())) {
            throw new EmailAlreadyExistsException(
                    MessageFormat.format("Email {0} is already exists", userRequest.getEmail()));
        } else {
            User user = new User();
            user.setEmail(userRequest.getEmail());
            user.setPassword(passwordEncoder.encode(userRequest.getPassword()));
            user.setRoles(userRequest.getRoles());
            return userMapper.toResponse(userRepository.save(user));
        }
    }

    @Transactional
    @Override
    public UserResponse updateUser(Long id, UserRequest request) {
        User user = userRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("Пользователь не найден"));
        if (request.getEmail() == null || request.getEmail().isBlank() || request.getRoles() == null || request.getRoles().isEmpty())
            throw new IllegalArgumentException("Укажите email и хотя бы одну роль");
        if (!user.getEmail().equals(request.getEmail()) && userRepository.existsByEmail(request.getEmail()))
            throw new EmailAlreadyExistsException("Email уже используется");
        user.setEmail(request.getEmail());
        user.setRoles(request.getRoles());
        if (request.getPassword() != null && !request.getPassword().isBlank())
            user.setPassword(passwordEncoder.encode(request.getPassword()));
        return userMapper.toResponse(userRepository.save(user));
    }

    @Override
    public void deleteById(Long id) {
        userRepository.deleteById(id);
    }
}

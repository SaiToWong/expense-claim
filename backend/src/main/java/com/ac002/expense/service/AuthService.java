package com.ac002.expense.service;

import com.ac002.expense.dto.LoginRequest;
import com.ac002.expense.dto.LoginResponse;
import com.ac002.expense.entity.UserEntity;
import com.ac002.expense.repo.UserRepository;
import com.ac002.expense.security.JwtService;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public LoginResponse login(LoginRequest request) {
        UserEntity user = userRepository.findByUsername(request.username().trim())
                .orElseThrow(() -> new BadCredentialsException("Invalid username or password"));
        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new BadCredentialsException("Invalid username or password");
        }
        String token = jwtService.generateToken(user);
        return new LoginResponse(
                token,
                user.getUsername(),
                user.getRole(),
                user.getDisplayName() == null ? user.getUsername() : user.getDisplayName());
    }
}

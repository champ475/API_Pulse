package com.apipulse.auth;

import com.apipulse.auth.dto.AuthResponse;
import com.apipulse.auth.dto.LoginRequest;
import com.apipulse.auth.dto.RegisterRequest;
import com.apipulse.common.exception.DuplicateResourceException;
import com.apipulse.security.JwtService;
import com.apipulse.user.Role;
import com.apipulse.user.User;
import com.apipulse.user.UserRepository;
import com.apipulse.user.dto.UserResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new DuplicateResourceException("An account with this email already exists");
        }

        User user = User.builder()
                .name(request.name())
                .email(request.email())
                .password(passwordEncoder.encode(request.password()))
                .role(Role.USER)
                .build();
        User saved = userRepository.save(user);

        String token = jwtService.generateToken(saved);
        return AuthResponse.of(token, UserResponse.from(saved));
    }

    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password()));

        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new IllegalStateException("Authenticated user disappeared"));

        String token = jwtService.generateToken(user);
        return AuthResponse.of(token, UserResponse.from(user));
    }
}

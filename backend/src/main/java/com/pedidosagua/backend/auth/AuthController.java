package com.pedidosagua.backend.auth;

import com.pedidosagua.backend.security.JwtService;
import com.pedidosagua.backend.user.User;
import com.pedidosagua.backend.user.UserRepository;
import jakarta.validation.Valid;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final JwtService jwtService;

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password())
        );

        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        String token = jwtService.generateToken(
                Map.of("name", user.getName(), "userId", user.getId(), "role", user.getRole().name()),
                new org.springframework.security.core.userdetails.User(user.getEmail(), user.getPasswordHash(), java.util.List.of())
        );

        return new LoginResponse(
                token,
                new LoginResponse.UserResponse(user.getId(), user.getName(), user.getEmail(), user.getRole())
        );
    }
}

package com.intelliassist.service;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.intelliassist.dto.AuthResponse;
import com.intelliassist.dto.LoginRequest;
import com.intelliassist.dto.RegisterRequest;
import com.intelliassist.dto.UserResponse;
import com.intelliassist.entity.Role;
import com.intelliassist.entity.User;
import com.intelliassist.exception.ConflictException;
import com.intelliassist.repository.UserRepository;
import com.intelliassist.security.JwtService;
import com.intelliassist.security.UserPrincipal;

/** Registration and login. Public sign-up always creates a CUSTOMER; admins are created by DataInitializer. */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with this email already exists");
        }
        User user = new User(request.fullName().trim(), email,
                passwordEncoder.encode(request.password()), Role.CUSTOMER);
        User saved = userRepository.save(user);
        String token = jwtService.generateToken(UserPrincipal.from(saved));
        return AuthResponse.bearer(token, jwtService.getExpirationMs(), UserResponse.from(saved));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        // Delegates to DaoAuthenticationProvider: loads the user and checks BCrypt hash.
        // Throws BadCredentialsException (-> 401) if email or password is wrong.
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email().trim().toLowerCase(), request.password()));
        UserPrincipal principal = (UserPrincipal) auth.getPrincipal();
        User user = userRepository.findById(principal.id()).orElseThrow();
        String token = jwtService.generateToken(principal);
        return AuthResponse.bearer(token, jwtService.getExpirationMs(), UserResponse.from(user));
    }
}

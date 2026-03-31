package com.interview.auth.service;

import com.interview.auth.domain.Role;
import com.interview.auth.domain.UserAccount;
import com.interview.auth.repository.UserAccountRepository;
import com.interview.auth.web.AuthResponse;
import com.interview.auth.web.LoginRequest;
import com.interview.auth.web.RegisterRequest;
import com.interview.platform.common.exception.BusinessException;
import com.interview.platform.common.exception.ResourceNotFoundException;
import com.interview.platform.common.security.JwtClaims;
import com.interview.platform.common.security.JwtTokenService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
public class AuthService {

    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenService jwtTokenService;

    public AuthService(UserAccountRepository userAccountRepository,
                       PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager,
                       JwtTokenService jwtTokenService) {
        this.userAccountRepository = userAccountRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtTokenService = jwtTokenService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userAccountRepository.existsByEmail(request.email())) {
            throw new BusinessException("Email already registered");
        }

        UserAccount account = new UserAccount();
        account.setEmail(request.email());
        account.setFullName(request.fullName());
        account.setPasswordHash(passwordEncoder.encode(request.password()));
        account.setRoles(Set.of(Role.CUSTOMER));

        UserAccount saved = userAccountRepository.save(account);
        String token = buildToken(saved);

        return new AuthResponse(saved.getId(), saved.getEmail(), saved.getFullName(),
                saved.getRoles().stream().map(Enum::name).toList(), token);
    }

    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password())
        );

        UserAccount account = userAccountRepository.findByEmail(request.email())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        String token = buildToken(account);
        return new AuthResponse(account.getId(), account.getEmail(), account.getFullName(),
                account.getRoles().stream().map(Enum::name).toList(), token);
    }

    public AuthResponse me(String email) {
        UserAccount account = userAccountRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return new AuthResponse(account.getId(), account.getEmail(), account.getFullName(),
                account.getRoles().stream().map(Enum::name).toList(), null);
    }

    private String buildToken(UserAccount account) {
        return jwtTokenService.generateToken(
                new JwtClaims(
                        String.valueOf(account.getId()),
                        account.getEmail(),
                        account.getRoles().stream().map(Enum::name).toList()
                )
        );
    }
}

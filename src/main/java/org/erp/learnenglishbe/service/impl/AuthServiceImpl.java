package org.erp.learnenglishbe.service.impl;

import lombok.AllArgsConstructor;
import org.erp.learnenglishbe.dto.request.AuthLogoutRequest;
import org.erp.learnenglishbe.dto.request.AuthRefreshRequest;
import org.erp.learnenglishbe.dto.response.common.ApiResponse;
import org.erp.learnenglishbe.dto.request.AuthLoginRequest;
import org.erp.learnenglishbe.dto.request.AuthRegisterRequest;
import org.erp.learnenglishbe.dto.response.AuthLoginResponse;
import org.erp.learnenglishbe.dto.response.AccountDto;
import org.erp.learnenglishbe.dto.response.UserDto;
import org.erp.learnenglishbe.entity.Account;
import org.erp.learnenglishbe.entity.User;
import org.erp.learnenglishbe.entity.constant.Role;
import org.erp.learnenglishbe.repository.AccountRepository;
import org.erp.learnenglishbe.repository.UserRepository;
import org.erp.learnenglishbe.security.JwtService;
import org.erp.learnenglishbe.security.RefreshTokenService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@AllArgsConstructor
public class AuthServiceImpl implements org.erp.learnenglishbe.service.AuthService {

    private final AccountRepository accountRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtUtil;
    private final RefreshTokenService refreshTokenService;

    @Override
    public ApiResponse<String> register(AuthRegisterRequest req) {
        if (req.getUsername() == null || req.getUsername().isBlank()
                || req.getPassword() == null || req.getPassword().isBlank()) {
            return new ApiResponse<>("Username/password is required", "VALIDATION_ERROR");
        }

        if (accountRepository.existsByUsername(req.getUsername())) {
            return new ApiResponse<>("Username already exists", "USERNAME_EXISTS");
        }

        Role role = resolveRegisterRole(req);

        Account acc = new Account();
        acc.setUsername(req.getUsername());
        acc.setPassword(passwordEncoder.encode(req.getPassword()));
        acc.setStatus(true);
        acc.setRole(role);

        User user = new User();
        user.setUsername(req.getUsername());
        user.setFullName(req.getFullName());
        user.setGender(req.getGender());
        user.setEmail(req.getEmail());
        user.setPhone(req.getPhone());
        user.setAddress(req.getAddress());
        user.setBirth(req.getBirth());

        user.setAccount(acc);
        acc.setUser(user);

        userRepository.save(user);

        return new ApiResponse<>("REGISTER_SUCCESS");
    }

    @Override
    public ApiResponse<AuthLoginResponse> login(AuthLoginRequest req) {
        try {
            Authentication auth = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(req.getUsername(), req.getPassword())
            );

            Account acc = accountRepository.findByUsername(req.getUsername())
                    .orElseThrow(() -> new BadCredentialsException("Invalid username/password"));

            // 1 account = 1 role
            String roleCode = "ROLE_" + acc.getRole().name();
            String accessToken = jwtUtil.generateToken(acc.getUsername(), List.of(roleCode));
            String refreshToken = refreshTokenService.newPlainToken();
            refreshTokenService.saveNew(acc.getId(), refreshToken);

            AccountDto accountDto = new AccountDto(
                    acc.getId(),
                    acc.getUsername(),
                    acc.getStatus(),
                    acc.getRole().name()
            );

            User u = acc.getUser();
            UserDto userDto = new UserDto(
                    u != null ? u.getId() : null,
                    u != null ? u.getUsername() : acc.getUsername(),
                    u != null ? u.getFullName() : null,
                    u != null ? u.getGender() : null,
                    u != null ? u.getEmail() : null,
                    u != null ? u.getPhone() : null,
                    u != null ? u.getAddress() : null,
                    u != null ? u.getBirth() : null
            );

            return new ApiResponse<>(new AuthLoginResponse(accessToken, refreshToken, accountDto, userDto));

        } catch (BadCredentialsException e) {
            return new ApiResponse<>("Tài khoản hoặc mật khẩu không đúng", "AUTH_INVALID");
        } catch (Exception e) {
            return new ApiResponse<>(e.getMessage(), "AUTH_ERROR");
        }
    }

    private Role resolveRegisterRole(AuthRegisterRequest req) {
        try {
            var method = req.getClass().getMethod("getRole");
            Object val = method.invoke(req);
            if (val instanceof String s && !s.isBlank()) {
                return parseRoleOrDefault(s, Role.CUSTOMER);
            }
        } catch (Exception ignored) {
            //TODO: log
        }
        return Role.CUSTOMER;
    }

    private Role parseRoleOrDefault(String raw, Role defaultRole) {
        String normalized = raw.trim().toUpperCase(Locale.ROOT);

        if (normalized.startsWith("ROLE_")) {
            normalized = normalized.substring("ROLE_".length());
        }

        try {
            return Role.valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            return defaultRole;
        }
    }

    public ApiResponse<AuthLoginResponse> refresh(AuthRefreshRequest req) {
        try {
            var old = refreshTokenService.requireValid(req.getRefreshToken());

            Account acc = accountRepository.findById(old.getAccountId())
                    .orElseThrow(() -> new RuntimeException("ACCOUNT_NOT_FOUND"));

            String roleCode = "ROLE_" + acc.getRole().name();
            String newAccess = jwtUtil.generateToken(acc.getUsername(), List.of(roleCode));

            // rotate refresh
            String newRefresh = refreshTokenService.rotate(old);

            // build DTO giống login (accountDto/userDto)
            AccountDto accountDto = new AccountDto(acc.getId(), acc.getUsername(), acc.getStatus(), acc.getRole().name());
            User u = acc.getUser();
            UserDto userDto = new UserDto(
                    u != null ? u.getId() : null,
                    u != null ? u.getUsername() : acc.getUsername(),
                    u != null ? u.getFullName() : null,
                    u != null ? u.getGender() : null,
                    u != null ? u.getEmail() : null,
                    u != null ? u.getPhone() : null,
                    u != null ? u.getAddress() : null,
                    u != null ? u.getBirth() : null
            );

            return new ApiResponse<>(new AuthLoginResponse(newAccess, newRefresh, accountDto, userDto));
        } catch (Exception e) {
            return new ApiResponse<>(e.getMessage(), "REFRESH_ERROR");
        }
    }

    public ApiResponse<String> logout(AuthLogoutRequest req) {
        refreshTokenService.revoke(req.getRefreshToken());
        return new ApiResponse<>("LOGOUT_SUCCESS");
    }

}

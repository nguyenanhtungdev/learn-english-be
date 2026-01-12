package org.erp.learnenglishbe.service.impl;

import lombok.AllArgsConstructor;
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
import org.erp.learnenglishbe.util.JwtUtil;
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
    private final JwtUtil jwtUtil;

    @Override
    public ApiResponse<String> register(AuthRegisterRequest req) {
        if (req.getUsername() == null || req.getUsername().isBlank()
                || req.getPassword() == null || req.getPassword().isBlank()) {
            return new ApiResponse<>("Username/password is required", "VALIDATION_ERROR");
        }

        if (accountRepository.existsByUsername(req.getUsername())) {
            return new ApiResponse<>("Username already exists", "USERNAME_EXISTS");
        }

        // Default role = CUSTOMER (đúng với hệ thống có 2 role)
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
            String token = jwtUtil.generateToken(acc.getUsername(), List.of(roleCode));

            // DTO: nếu bạn trước đó trả roles list, giờ trả 1 role string cho gọn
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

            return new ApiResponse<>(new AuthLoginResponse(token, accountDto, userDto));

        } catch (BadCredentialsException e) {
            return new ApiResponse<>("Tài khoản hoặc mật khẩu không đúng", "AUTH_INVALID");
        } catch (Exception e) {
            return new ApiResponse<>(e.getMessage(), "AUTH_ERROR");
        }
    }

    /**
     * Ưu tiên đăng ký mặc định CUSTOMER.
     * Nếu request có role (hoặc roleCodes) thì chỉ chấp nhận ADMIN/CUSTOMER.
     * Khuyến nghị: chỉ cho phép CUSTOMER ở API public, ADMIN chỉ seed trong DB.
     */
    private Role resolveRegisterRole(AuthRegisterRequest req) {
        // Option 1: nếu DTO có field role (String)
        try {
            var method = req.getClass().getMethod("getRole");
            Object val = method.invoke(req);
            if (val instanceof String s && !s.isBlank()) {
                return parseRoleOrDefault(s, Role.CUSTOMER);
            }
        } catch (Exception ignored) {
            // ignore reflection errors
        }

        // Option 2: nếu DTO có getRoleCodes(): Set<String>
        try {
            var method = req.getClass().getMethod("getRoleCodes");
            Object val = method.invoke(req);
            if (val instanceof Set<?> set && !set.isEmpty()) {
                Object first = set.iterator().next();
                if (first != null) {
                    return parseRoleOrDefault(first.toString(), Role.CUSTOMER);
                }
            }
        } catch (Exception ignored) {
        }

        return Role.CUSTOMER;
    }

    private Role parseRoleOrDefault(String raw, Role defaultRole) {
        String normalized = raw.trim().toUpperCase(Locale.ROOT);

        // Cho phép client gửi "admin" / "ROLE_ADMIN" / "ADMIN"
        if (normalized.startsWith("ROLE_")) {
            normalized = normalized.substring("ROLE_".length());
        }

        try {
            return Role.valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            return defaultRole;
        }
    }
}

package org.erp.learnenglishbe.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AuthLoginResponse {
    private String token;
    String refreshToken;
    private AccountDto account;
    private UserDto user;
}
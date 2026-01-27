package org.erp.learnenglishbe.service;

import org.erp.learnenglishbe.dto.request.AuthLoginRequest;
import org.erp.learnenglishbe.dto.request.AuthLogoutRequest;
import org.erp.learnenglishbe.dto.request.AuthRefreshRequest;
import org.erp.learnenglishbe.dto.request.AuthRegisterRequest;
import org.erp.learnenglishbe.dto.response.AuthLoginResponse;
import org.erp.learnenglishbe.dto.response.common.ApiResponse;

public interface AuthService {
    ApiResponse<String> register(AuthRegisterRequest req);
    ApiResponse<AuthLoginResponse> login(AuthLoginRequest req);
    ApiResponse<AuthLoginResponse> refresh(AuthRefreshRequest req);
    ApiResponse<String> logout(AuthLogoutRequest req);

}

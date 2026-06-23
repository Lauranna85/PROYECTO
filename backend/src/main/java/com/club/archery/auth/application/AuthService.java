package com.club.archery.auth.application;

import com.club.archery.auth.api.dto.AuthResponse;
import com.club.archery.auth.api.dto.LoginRequest;
import com.club.archery.auth.api.dto.LogoutRequest;
import com.club.archery.auth.api.dto.RefreshTokenRequest;
import com.club.archery.auth.api.dto.RegisterRequest;
import com.club.archery.auth.api.dto.RegistrationResponse;

public interface AuthService {

    RegistrationResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);

    AuthResponse refresh(RefreshTokenRequest request);

    void logout(LogoutRequest request);
}

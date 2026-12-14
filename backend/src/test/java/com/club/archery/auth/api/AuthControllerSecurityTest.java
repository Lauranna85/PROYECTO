package com.club.archery.auth.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS;
import static org.springframework.http.HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN;
import static org.springframework.http.HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS;
import static org.springframework.http.HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD;
import static org.springframework.http.HttpHeaders.ORIGIN;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.club.archery.auth.api.dto.AuthResponse;
import com.club.archery.auth.api.dto.RegistrationResponse;
import com.club.archery.auth.application.AuthService;
import com.club.archery.common.api.GlobalExceptionHandler;
import com.club.archery.reservation.api.ReservationAuthorizationService;
import com.club.archery.security.JwtAuthenticationFilter;
import com.club.archery.security.JwtTokenService;
import com.club.archery.security.MemberAuthenticationService;
import com.club.archery.security.RestAuthenticationEntryPoint;
import com.club.archery.security.SecurityConfig;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = AuthController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, RestAuthenticationEntryPoint.class, GlobalExceptionHandler.class})
class AuthControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AuthService authService;

    @MockBean
    private JwtTokenService jwtTokenService;

    @MockBean
    private MemberAuthenticationService memberAuthenticationService;

    @MockBean
    private ReservationAuthorizationService reservationAuthorizationService;

    @Test
    void registerShouldRemainPublic() throws Exception {
        when(authService.register(any())).thenReturn(new RegistrationResponse(
                42L,
                "alice@example.com",
                "PENDING_APPROVAL",
                "STUDENT",
                Set.of("ROLE_STUDENT"),
                "La solicitud de registro se envió correctamente."
        ));

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "firstName": "Alice",
                                  "lastName": "Archer",
                                  "email": "alice@example.com",
                                  "password": "PlainPassword1!",
                                  "phone": "600123123",
                                  "birthDate": "2000-01-01",
                                  "dni": "12345678A",
                                  "licenseNumber": "LIC-9",
                                  "licenseExpiryDate": "2030-06-01",
                                  "memberType": "STUDENT"
                                }
                                """))
                .andExpect(status().isAccepted());

        verify(authService).register(any());
    }

    @Test
    void registerPreflightShouldAllowAngularDevOrigin() throws Exception {
        mockMvc.perform(options("/api/v1/auth/register")
                        .header(ORIGIN, "http://localhost:4200")
                        .header(ACCESS_CONTROL_REQUEST_METHOD, "POST")
                        .header(ACCESS_CONTROL_REQUEST_HEADERS, "content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string(ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:4200"))
                .andExpect(header().string(ACCESS_CONTROL_ALLOW_METHODS, org.hamcrest.Matchers.containsString("POST")));
    }

    @Test
    void loginShouldRemainPublic() throws Exception {
        when(authService.login(any())).thenReturn(new AuthResponse(
                "access-token",
                "refresh-token",
                "Bearer",
                900,
                "ACTIVE",
                "Inicio de sesión correcto."
        ));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "alice@example.com",
                                  "password": "PlainPassword1!"
                                }
                                """))
                .andExpect(status().isOk());

        verify(authService).login(any());
    }

    @Test
    void refreshShouldRemainPublic() throws Exception {
        when(authService.refresh(any())).thenReturn(new AuthResponse(
                "new-access-token",
                "refresh-token",
                "Bearer",
                900,
                "ACTIVE",
                "Token de acceso actualizado correctamente."
        ));

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "refreshToken": "refresh-token"
                                }
                                """))
                .andExpect(status().isOk());

        verify(authService).refresh(any());
    }

    @Test
    void logoutShouldRemainPublic() throws Exception {
        mockMvc.perform(post("/api/v1/auth/logout")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "refreshToken": "refresh-token"
                                }
                                """))
                .andExpect(status().isNoContent());

        verify(authService).logout(any());
    }
}

package com.club.archery.auth.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.club.archery.auth.api.dto.RegistrationResponse;
import com.club.archery.auth.api.dto.AuthResponse;
import com.club.archery.auth.application.AuthService;
import com.club.archery.common.api.GlobalExceptionHandler;
import com.club.archery.member.application.DuplicateMemberEmailException;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthService authService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        ObjectMapper objectMapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        mockMvc = MockMvcBuilders.standaloneSetup(new AuthController(authService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
                .build();
    }

    @Test
    void registerShouldExposeAcceptedContract() throws Exception {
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
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.memberId").value(42))
                .andExpect(jsonPath("$.email").value("alice@example.com"))
                .andExpect(jsonPath("$.accountStatus").value("PENDING_APPROVAL"))
                .andExpect(jsonPath("$.memberType").value("STUDENT"))
                .andExpect(jsonPath("$.roles[0]").value("ROLE_STUDENT"));
    }

    @Test
    void registerShouldReturnConflictPayloadForDuplicateEmail() throws Exception {
        when(authService.register(any())).thenThrow(new DuplicateMemberEmailException("alice@example.com"));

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
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_EMAIL"))
                .andExpect(jsonPath("$.path").value("/api/v1/auth/register"));
    }

    @Test
    void loginShouldExposeTokenContract() throws Exception {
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
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("access-token"))
                .andExpect(jsonPath("$.refreshToken").value("refresh-token"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(900))
                .andExpect(jsonPath("$.accountStatus").value("ACTIVE"));
    }

    @Test
    void refreshShouldExposeTokenContract() throws Exception {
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
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("new-access-token"))
                .andExpect(jsonPath("$.refreshToken").value("refresh-token"))
                .andExpect(jsonPath("$.expiresIn").value(900));
    }

    @Test
    void logoutShouldExposeNoContentContract() throws Exception {
        mockMvc.perform(post("/api/v1/auth/logout")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "refreshToken": "refresh-token"
                                }
                                """))
                .andExpect(status().isNoContent());
    }

    @Test
    void refreshShouldReturnSpanishValidationMessageForBlankRefreshToken() throws Exception {
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "refreshToken": ""
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("El token de renovación es obligatorio."));
    }
}

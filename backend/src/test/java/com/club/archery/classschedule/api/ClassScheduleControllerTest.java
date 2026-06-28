package com.club.archery.classschedule.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.club.archery.classschedule.api.dto.ClassEnrollmentResponse;
import com.club.archery.classschedule.api.dto.CreateClassSessionRequest;
import com.club.archery.classschedule.application.ClassEnrollmentStateException;
import com.club.archery.classschedule.application.ClassScheduleConflictException;
import com.club.archery.classschedule.application.ClassScheduleService;
import com.club.archery.classschedule.application.ClassSessionNotFoundException;
import com.club.archery.common.api.GlobalExceptionHandler;
import com.club.archery.security.AuthenticatedMemberPrincipal;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class ClassScheduleControllerTest {

    @Mock
    private ClassScheduleService classScheduleService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        ObjectMapper objectMapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        mockMvc = MockMvcBuilders.standaloneSetup(new ClassScheduleController(classScheduleService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
                .build();
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void enrollShouldMapMissingClassToNotFound() throws Exception {
        when(classScheduleService.enroll(eq(55L), eq(7L), any())).thenThrow(new ClassSessionNotFoundException(55L));

        SecurityContextHolder.getContext().setAuthentication(authenticatedStudentPrincipal());

        mockMvc.perform(post("/api/v1/classes/55/enrollments"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CLASS_NOT_FOUND"));
    }

    @Test
    void enrollShouldMapDuplicateEnrollmentToConflict() throws Exception {
        when(classScheduleService.enroll(eq(55L), eq(7L), any()))
                .thenThrow(new ClassScheduleConflictException("El alumno 7 ya esta inscrito en la clase 55."));

        SecurityContextHolder.getContext().setAuthentication(authenticatedStudentPrincipal());

        mockMvc.perform(post("/api/v1/classes/55/enrollments"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CLASS_CONFLICT"));
    }

    @Test
    void confirmEnrollmentShouldMapInvalidStateToConflict() throws Exception {
        when(classScheduleService.confirmEnrollment(eq(55L), eq(12L), eq(3L), any()))
                .thenThrow(new ClassEnrollmentStateException("Solo se pueden confirmar las inscripciones solicitadas."));

        SecurityContextHolder.getContext().setAuthentication(authenticatedMonitorPrincipal());

        mockMvc.perform(post("/api/v1/classes/55/enrollments/12/confirm"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CLASS_CONFLICT"));
    }

    @Test
    void createSessionShouldDelegateValidRequest() throws Exception {
        LocalDate futureDate = LocalDate.now().plusDays(1);

        when(classScheduleService.createSession(eq(3L), any(), any(CreateClassSessionRequest.class)))
                .thenReturn(new com.club.archery.classschedule.api.dto.ClassSessionSummaryResponse(
                        15L,
                        futureDate,
                        "MORNING",
                        "RECURVE",
                        "OLYMPIC",
                        "PUBLISHED",
                        3L,
                        "Monitor Member",
                        "Intro class",
                        0,
                        0,
                        0,
                        null,
                        null
                ));

        SecurityContextHolder.getContext().setAuthentication(authenticatedMonitorPrincipal());

        mockMvc.perform(post("/api/v1/classes")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "classDate": "%s",
                                  "timeSlot": "MORNING",
                                  "bowType": "RECURVE",
                                  "bowCategory": "OLYMPIC",
                                  "notes": "Intro class"
                                }
                                """.formatted(futureDate)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(15));

        verify(classScheduleService).createSession(eq(3L), any(), any(CreateClassSessionRequest.class));
    }

    private UsernamePasswordAuthenticationToken authenticatedStudentPrincipal() {
        AuthenticatedMemberPrincipal principal = new AuthenticatedMemberPrincipal(
                7L,
                "student@example.com",
                "ACTIVE",
                List.of(new SimpleGrantedAuthority("ROLE_STUDENT"))
        );

        return new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
    }

    private UsernamePasswordAuthenticationToken authenticatedMonitorPrincipal() {
        AuthenticatedMemberPrincipal principal = new AuthenticatedMemberPrincipal(
                3L,
                "monitor@example.com",
                "ACTIVE",
                List.of(new SimpleGrantedAuthority("ROLE_MONITOR"))
        );

        return new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
    }
}

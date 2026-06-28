package com.club.archery.reservation.api;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.club.archery.classschedule.domain.TimeSlot;
import com.club.archery.common.api.GlobalExceptionHandler;
import com.club.archery.reservation.api.dto.CreateReservationRequest;
import com.club.archery.reservation.api.dto.ReservationAvailabilityResponse;
import com.club.archery.reservation.api.dto.ReservationResponse;
import com.club.archery.reservation.api.dto.TargetAvailabilityResponse;
import com.club.archery.reservation.application.ReservationService;
import com.club.archery.reservation.application.WeeklyReservationLimitExceededException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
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
class ReservationControllerTest {

    @Mock
    private ReservationService reservationService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        ObjectMapper objectMapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        mockMvc = MockMvcBuilders.standaloneSetup(new ReservationController(reservationService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
                .build();
    }

    @Test
    void createReservationShouldDelegateAndSerializeResponse() throws Exception {
        LocalDate futureDate = futureReservationDate();

        when(reservationService.createReservation(eq(7L), any(), any(CreateReservationRequest.class)))
                .thenReturn(new ReservationResponse(
                        44L,
                        7L,
                        1L,
                        "TARGET-1",
                        futureDate,
                        "MORNING",
                        "PENDING",
                        "STUDENT_REQUEST",
                        null,
                        null,
                        "Need lane practice",
                        LocalDateTime.of(2026, 6, 21, 12, 0),
                        LocalDateTime.of(2026, 6, 21, 12, 0)
                ));

        SecurityContextHolder.getContext().setAuthentication(authenticatedPrincipal());
        try {
            mockMvc.perform(post("/api/v1/reservations")
                            .contentType(APPLICATION_JSON)
                            .content("""
                                    {
                                      "targetId": 1,
                                      "reservationDate": "%s",
                                      "timeSlot": "MORNING",
                                      "notes": "Need lane practice"
                                    }
                                    """.formatted(futureDate)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.reservationId").value(44))
                    .andExpect(jsonPath("$.status").value("PENDING"))
                    .andExpect(jsonPath("$.targetCode").value("TARGET-1"));
        } finally {
            SecurityContextHolder.clearContext();
        }

        verify(reservationService).createReservation(eq(7L), any(), any(CreateReservationRequest.class));
    }

    @Test
    void availabilityShouldRequireDateQueryParameterContract() throws Exception {
        LocalDate futureDate = futureReservationDate();

        when(reservationService.getAvailability(futureDate, TimeSlot.MORNING))
                .thenReturn(List.of(new ReservationAvailabilityResponse(
                        futureDate,
                        "MORNING",
                        4,
                        1,
                        3,
                        List.of(new TargetAvailabilityResponse(1L, "TARGET-1", "Target 1", false, 10L, "APPROVED"))
                )));

        mockMvc.perform(get("/api/v1/reservations/availability")
                        .param("date", futureDate.toString())
                        .param("timeSlot", "MORNING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].reservedCount").value(1))
                .andExpect(jsonPath("$[0].availableCount").value(3));
    }

    @Test
    void createReservationShouldReturnConflictPayloadWhenWeeklyLimitIsHit() throws Exception {
        LocalDate futureDate = futureReservationDate();

        when(reservationService.createReservation(eq(7L), any(), any(CreateReservationRequest.class)))
                .thenThrow(new WeeklyReservationLimitExceededException(futureDate));

        SecurityContextHolder.getContext().setAuthentication(authenticatedPrincipal());
        try {
            mockMvc.perform(post("/api/v1/reservations")
                            .contentType(APPLICATION_JSON)
                            .content("""
                                    {
                                      "targetId": 1,
                                      "reservationDate": "%s",
                                      "timeSlot": "MORNING"
                                    }
                                    """.formatted(futureDate)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("RESERVATION_CONFLICT"));
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    @Test
    void createReservationShouldReturnSpanishValidationMessages() throws Exception {
        SecurityContextHolder.getContext().setAuthentication(authenticatedPrincipal());
        try {
            mockMvc.perform(post("/api/v1/reservations")
                            .contentType(APPLICATION_JSON)
                            .content("""
                                    {
                                      "notes": "Need lane practice"
                                    }
                                    """))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value(allOf(
                            containsString("El identificador de la diana es obligatorio."),
                            containsString("La fecha de la reserva es obligatoria."),
                            containsString("El turno es obligatorio.")
                    )));
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private UsernamePasswordAuthenticationToken authenticatedPrincipal() {
        return new UsernamePasswordAuthenticationToken(
                new com.club.archery.security.AuthenticatedMemberPrincipal(
                        7L,
                        "student@example.com",
                        "ACTIVE",
                        List.of(new SimpleGrantedAuthority("ROLE_STUDENT"))
                ),
                null,
                List.of(new SimpleGrantedAuthority("ROLE_STUDENT"))
        );
    }

    private LocalDate futureReservationDate() {
        return LocalDate.now().plusDays(1);
    }
}

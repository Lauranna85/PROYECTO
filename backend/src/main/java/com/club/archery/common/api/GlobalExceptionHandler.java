package com.club.archery.common.api;

import com.club.archery.championship.application.ChampionshipConflictException;
import com.club.archery.championship.application.ChampionshipNotFoundException;
import com.club.archery.classschedule.application.ClassEnrollmentNotFoundException;
import com.club.archery.classschedule.application.ClassEnrollmentStateException;
import com.club.archery.classschedule.application.ClassScheduleAccessDeniedException;
import com.club.archery.classschedule.application.ClassScheduleConflictException;
import com.club.archery.classschedule.application.ClassSessionNotFoundException;
import com.club.archery.classschedule.application.ClassSessionStateException;
import com.club.archery.member.application.DuplicateMemberDniException;
import com.club.archery.member.application.DuplicateMemberEmailException;
import com.club.archery.member.application.DuplicateMemberRegistrationException;
import com.club.archery.member.application.MemberApprovalStateException;
import com.club.archery.member.application.MemberNotFoundException;
import com.club.archery.reservation.application.ReservationAccessDeniedException;
import com.club.archery.reservation.application.ReservationNotFoundException;
import com.club.archery.reservation.application.ReservationStateException;
import com.club.archery.reservation.application.TargetNotFoundException;
import com.club.archery.reservation.application.TargetReservationConflictException;
import com.club.archery.reservation.application.WeeklyReservationLimitExceededException;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(DuplicateMemberEmailException.class)
    public ResponseEntity<ApiErrorResponse> handleDuplicateEmail(
            DuplicateMemberEmailException exception,
            HttpServletRequest request
    ) {
        return buildResponse(HttpStatus.CONFLICT, "DUPLICATE_EMAIL", exception.getMessage(), request);
    }

    @ExceptionHandler(DuplicateMemberDniException.class)
    public ResponseEntity<ApiErrorResponse> handleDuplicateDni(
            DuplicateMemberDniException exception,
            HttpServletRequest request
    ) {
        return buildResponse(HttpStatus.CONFLICT, "DUPLICATE_DNI", exception.getMessage(), request);
    }

    @ExceptionHandler(DuplicateMemberRegistrationException.class)
    public ResponseEntity<ApiErrorResponse> handleDuplicateRegistration(
            DuplicateMemberRegistrationException exception,
            HttpServletRequest request
    ) {
        return buildResponse(HttpStatus.CONFLICT, "DUPLICATE_MEMBER_REGISTRATION", exception.getMessage(), request);
    }

    @ExceptionHandler(MemberNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleMemberNotFound(
            MemberNotFoundException exception,
            HttpServletRequest request
    ) {
        return buildResponse(HttpStatus.NOT_FOUND, "MEMBER_NOT_FOUND", exception.getMessage(), request);
    }

    @ExceptionHandler(MemberApprovalStateException.class)
    public ResponseEntity<ApiErrorResponse> handleMemberApprovalState(
            MemberApprovalStateException exception,
            HttpServletRequest request
    ) {
        return buildResponse(HttpStatus.CONFLICT, "INVALID_MEMBER_APPROVAL_STATE", exception.getMessage(), request);
    }

    @ExceptionHandler(ReservationNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleReservationNotFound(
            ReservationNotFoundException exception,
            HttpServletRequest request
    ) {
        return buildResponse(HttpStatus.NOT_FOUND, "RESERVATION_NOT_FOUND", exception.getMessage(), request);
    }

    @ExceptionHandler(TargetNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleTargetNotFound(
            TargetNotFoundException exception,
            HttpServletRequest request
    ) {
        return buildResponse(HttpStatus.NOT_FOUND, "TARGET_NOT_FOUND", exception.getMessage(), request);
    }

    @ExceptionHandler({TargetReservationConflictException.class, WeeklyReservationLimitExceededException.class, ReservationStateException.class})
    public ResponseEntity<ApiErrorResponse> handleReservationConflict(RuntimeException exception, HttpServletRequest request) {
        return buildResponse(HttpStatus.CONFLICT, "RESERVATION_CONFLICT", exception.getMessage(), request);
    }

    @ExceptionHandler(ReservationAccessDeniedException.class)
    public ResponseEntity<ApiErrorResponse> handleReservationAccessDenied(
            ReservationAccessDeniedException exception,
            HttpServletRequest request
    ) {
        return buildResponse(HttpStatus.FORBIDDEN, "RESERVATION_FORBIDDEN", exception.getMessage(), request);
    }

    @ExceptionHandler({ClassSessionNotFoundException.class, ClassEnrollmentNotFoundException.class})
    public ResponseEntity<ApiErrorResponse> handleClassNotFound(
            RuntimeException exception,
            HttpServletRequest request
    ) {
        return buildResponse(HttpStatus.NOT_FOUND, "CLASS_NOT_FOUND", exception.getMessage(), request);
    }

    @ExceptionHandler(ClassScheduleAccessDeniedException.class)
    public ResponseEntity<ApiErrorResponse> handleClassAccessDenied(
            ClassScheduleAccessDeniedException exception,
            HttpServletRequest request
    ) {
        return buildResponse(HttpStatus.FORBIDDEN, "CLASS_FORBIDDEN", exception.getMessage(), request);
    }

    @ExceptionHandler({ClassScheduleConflictException.class, ClassEnrollmentStateException.class, ClassSessionStateException.class})
    public ResponseEntity<ApiErrorResponse> handleClassConflict(
            RuntimeException exception,
            HttpServletRequest request
    ) {
        return buildResponse(HttpStatus.CONFLICT, "CLASS_CONFLICT", exception.getMessage(), request);
    }

    @ExceptionHandler(ChampionshipNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleChampionshipNotFound(
            ChampionshipNotFoundException exception,
            HttpServletRequest request
    ) {
        return buildResponse(HttpStatus.NOT_FOUND, "CHAMPIONSHIP_NOT_FOUND", exception.getMessage(), request);
    }

    @ExceptionHandler(ChampionshipConflictException.class)
    public ResponseEntity<ApiErrorResponse> handleChampionshipConflict(
            ChampionshipConflictException exception,
            HttpServletRequest request
    ) {
        return buildResponse(HttpStatus.CONFLICT, "CHAMPIONSHIP_CONFLICT", exception.getMessage(), request);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidation(
            MethodArgumentNotValidException exception,
            HttpServletRequest request
    ) {
        String message = exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining(", "));

        return ResponseEntity.badRequest().body(new ApiErrorResponse(
                Instant.now(),
                HttpStatus.BAD_REQUEST.value(),
                "VALIDATION_ERROR",
                message,
                request.getRequestURI()
        ));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleUnreadableRequest(
            HttpMessageNotReadableException exception,
            HttpServletRequest request
    ) {
        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "INVALID_REQUEST_BODY",
                defaultMessageFor(HttpStatus.BAD_REQUEST),
                request
        );
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiErrorResponse> handleResponseStatus(
            ResponseStatusException exception,
            HttpServletRequest request
    ) {
        HttpStatus status = HttpStatus.valueOf(exception.getStatusCode().value());

        return ResponseEntity.status(status).body(new ApiErrorResponse(
                Instant.now(),
                status.value(),
                status.name(),
                exception.getReason() != null ? exception.getReason() : defaultMessageFor(status),
                request.getRequestURI()
        ));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleGeneric(Exception exception, HttpServletRequest request) {
        return buildResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "INTERNAL_ERROR",
                defaultMessageFor(HttpStatus.INTERNAL_SERVER_ERROR),
                request
        );
    }

    private String defaultMessageFor(HttpStatus status) {
        return switch (status) {
            case BAD_REQUEST -> "La solicitud no es valida.";
            case UNAUTHORIZED -> "No esta autorizado para realizar esta accion.";
            case FORBIDDEN -> "No tiene permiso para acceder a este recurso.";
            case NOT_FOUND -> "No se encontro el recurso solicitado.";
            case CONFLICT -> "La solicitud entro en conflicto con el estado actual del recurso.";
            case INTERNAL_SERVER_ERROR -> "Se produjo un error interno del servidor.";
            default -> status.getReasonPhrase();
        };
    }

    private ResponseEntity<ApiErrorResponse> buildResponse(
            HttpStatus status,
            String code,
            String message,
            HttpServletRequest request
    ) {
        return ResponseEntity.status(status).body(new ApiErrorResponse(
                Instant.now(),
                status.value(),
                code,
                message,
                request.getRequestURI()
        ));
    }
}

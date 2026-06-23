package com.club.archery.reservation.api;

import com.club.archery.reservation.infrastructure.TargetReservationRepository;
import com.club.archery.security.AuthenticatedMemberPrincipal;
import java.util.Set;
import java.util.function.Supplier;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.stereotype.Component;

@Component
public class ReservationAuthorizationService implements AuthorizationManager<RequestAuthorizationContext> {

    private static final Set<String> PRIVILEGED_AUTHORITIES = Set.of("ROLE_ADMIN", "ROLE_MONITOR");

    private final TargetReservationRepository targetReservationRepository;

    public ReservationAuthorizationService(TargetReservationRepository targetReservationRepository) {
        this.targetReservationRepository = targetReservationRepository;
    }

    @Override
    public AuthorizationDecision check(Supplier<Authentication> authenticationSupplier, RequestAuthorizationContext context) {
        Authentication authentication = authenticationSupplier.get();
        return new AuthorizationDecision(isPrivileged(authentication) || isOwner(authentication, reservationIdFrom(context)));
    }

    private boolean isPrivileged(Authentication authentication) {
        if (authentication == null) {
            return false;
        }

        return authentication.getAuthorities().stream()
                .map(grantedAuthority -> grantedAuthority.getAuthority())
                .anyMatch(PRIVILEGED_AUTHORITIES::contains);
    }

    private boolean isOwner(Authentication authentication, Long reservationId) {
        if (authentication == null
                || reservationId == null
                || !(authentication.getPrincipal() instanceof AuthenticatedMemberPrincipal principal)) {
            return false;
        }

        return targetReservationRepository.findById(reservationId)
                .map(reservation -> reservation.getMemberId().equals(principal.memberId()))
                .orElse(false);
    }

    private Long reservationIdFrom(RequestAuthorizationContext context) {
        String requestUri = context.getRequest().getRequestURI();
        String[] segments = requestUri.split("/");
        if (segments.length < 5) {
            return null;
        }

        try {
            return Long.valueOf(segments[4]);
        } catch (NumberFormatException exception) {
            return null;
        }
    }
}

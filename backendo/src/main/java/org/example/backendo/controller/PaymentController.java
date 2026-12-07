package org.example.backendo.controller;

import jakarta.validation.Valid;
import org.example.backendo.dto.booking.PaymentCheckoutRequest;
import org.example.backendo.dto.booking.PaymentCheckoutResponse;
import org.example.backendo.model.Booking;
import org.example.backendo.model.User;
import org.example.backendo.service.BookingService;
import org.example.backendo.service.PaymentService;
import org.example.backendo.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.Objects;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;
    private final BookingService bookingService;
    private final UserService userService;

    public PaymentController(PaymentService paymentService,
                             BookingService bookingService,
                             UserService userService) {
        this.paymentService = paymentService;
        this.bookingService = bookingService;
        this.userService = userService;
    }

    /**
     * Avvia il pagamento immediato (PAGA_ORA) oppure la registrazione carta a garanzia (GARANZIA_7GG).
     */
    @PostMapping("/checkout")
    public ResponseEntity<PaymentCheckoutResponse> checkout(
            @Valid @RequestBody PaymentCheckoutRequest request,
            Authentication authentication) {
        checkOwnershipOrAdmin(request.getBookingId(), authentication);
        PaymentCheckoutResponse response = paymentService.startCheckout(
                request.getBookingId(),
                request.getMetodoPagamento()
        );
        return ResponseEntity.ok(response);
    }

    /**
     * Completa il saldo di una prenotazione (utile per saldare una prenotazione in IN_ATTESA_GARANZIA).
     */
    @PostMapping("/{bookingId}/complete")
    public ResponseEntity<PaymentCheckoutResponse> completePayment(
            @PathVariable Long bookingId,
            @RequestParam(name = "sessionId", required = false) String sessionId,
            Authentication authentication) {
        checkOwnershipOrAdmin(bookingId, authentication);
        PaymentCheckoutResponse response = paymentService.completePayment(bookingId, sessionId);
        return ResponseEntity.ok(response);
    }

    private void checkOwnershipOrAdmin(Long bookingId, Authentication authentication) {
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (!isAdmin) {
            if (!(authentication.getPrincipal() instanceof Jwt jwt)) {
                throw new AccessDeniedException("Token JWT non valido");
            }
            User currentUser = userService.findOrCreateFromJwt(jwt);
            Booking booking = bookingService.getBookingById(bookingId)
                    .orElseThrow(() -> new RuntimeException("Prenotazione non trovata con ID: " + bookingId));
            if (!Objects.equals(booking.getUser().getId(), currentUser.getId())) {
                throw new AccessDeniedException("Non hai i permessi per gestire il pagamento di questa prenotazione");
            }
        }
    }
}

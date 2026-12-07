package org.example.backendo.controller;

import jakarta.validation.Valid;
import org.example.backendo.dto.booking.BookingCreateRequest;
import org.example.backendo.dto.booking.BookingGuestDto;
import org.example.backendo.dto.booking.BookingResponse;
import org.example.backendo.model.Booking;
import org.example.backendo.model.User;
import org.example.backendo.service.BookingService;
import org.example.backendo.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;
    private final UserService userService;

    public BookingController(BookingService bookingService, UserService userService) {
        this.bookingService = bookingService;
        this.userService = userService;
    }

    @PostMapping
    public ResponseEntity<BookingResponse> createBooking(
            @Valid @RequestBody BookingCreateRequest request,
            Authentication authentication) {
        User currentUser = getCurrentDbUser(authentication);

        Booking booking = bookingService.createBooking(
                currentUser.getId(),
                request.getRoomId(),
                request.getCheckIn(),
                request.getCheckOut(),
                request.getNumeroOspiti(),
                request.getOspitiAggiuntivi()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(mapToBookingResponse(booking));
    }

    @PutMapping("/{id}/confirm")
    public ResponseEntity<BookingResponse> confirmBooking(
            @PathVariable Long id,
            Authentication authentication) {
        checkOwnershipOrAdmin(id, authentication);
        Booking confirmed = bookingService.confirmBooking(id);
        return ResponseEntity.ok(mapToBookingResponse(confirmed));
    }

    @PutMapping("/{id}/cancel")
    public ResponseEntity<BookingResponse> cancelBooking(
            @PathVariable Long id,
            Authentication authentication) {
        checkOwnershipOrAdmin(id, authentication);
        Booking cancelled = bookingService.cancelBooking(id);
        return ResponseEntity.ok(mapToBookingResponse(cancelled));
    }

    @GetMapping("/my")
    public ResponseEntity<List<BookingResponse>> getMyBookings(Authentication authentication) {
        User currentUser = getCurrentDbUser(authentication);
        List<Booking> bookings = bookingService.getBookingsByUser(currentUser.getId());
        List<BookingResponse> response = bookings.stream()
                .map(this::mapToBookingResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<BookingResponse> getBookingById(
            @PathVariable Long id,
            Authentication authentication) {
        checkOwnershipOrAdmin(id, authentication);
        Booking booking = bookingService.getBookingById(id)
                .orElseThrow(() -> new RuntimeException("Prenotazione non trovata con ID: " + id));
        return ResponseEntity.ok(mapToBookingResponse(booking));
    }

    private User getCurrentDbUser(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof Jwt jwt)) {
            throw new AccessDeniedException("Utente non autenticato tramite token JWT Keycloak");
        }
        return userService.findOrCreateFromJwt(jwt);
    }

    private void checkOwnershipOrAdmin(Long bookingId, Authentication authentication) {
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        if (!isAdmin) {
            User currentUser = getCurrentDbUser(authentication);
            Booking booking = bookingService.getBookingById(bookingId)
                    .orElseThrow(() -> new RuntimeException("Prenotazione non trovata con ID: " + bookingId));
            if (!Objects.equals(booking.getUser().getId(), currentUser.getId())) {
                throw new AccessDeniedException("Non hai i permessi per accedere a questa prenotazione");
            }
        }
    }

    private BookingResponse mapToBookingResponse(Booking booking) {
        List<BookingGuestDto> guests = booking.getOspitiAggiuntivi() == null ? List.of()
                : booking.getOspitiAggiuntivi().stream()
                .map(g -> BookingGuestDto.builder().nome(g.getNome()).cognome(g.getCognome()).build())
                .collect(Collectors.toList());

        return BookingResponse.builder()
                .id(booking.getId())
                .roomId(booking.getRoom().getId())
                .roomName(booking.getRoom().getNomeStanza())
                .userId(booking.getUser().getId())
                .userEmail(booking.getUser().getEmail())
                .userName(booking.getUser().getNome() + " " + booking.getUser().getCognome())
                .checkIn(booking.getCheckIn())
                .checkOut(booking.getCheckOut())
                .numeroOspiti(booking.getNumeroOspiti())
                .prezzoTotale(booking.getPrezzoTotale())
                .stato(booking.getStato())
                .createdAt(booking.getCreatedAt())
                .metodoPagamento(booking.getMetodoPagamento())
                .pagato(booking.getPagato())
                .scadenzaGaranzia(booking.getScadenzaGaranzia())
                .promemoriaInviato(booking.getPromemoriaInviato())
                .ospitiAggiuntivi(guests)
                .build();
    }
}

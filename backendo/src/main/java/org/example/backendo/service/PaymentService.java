package org.example.backendo.service;

import com.stripe.Stripe;
import com.stripe.exception.StripeException;
import com.stripe.model.checkout.Session;
import com.stripe.param.checkout.SessionCreateParams;
import org.example.backendo.dto.booking.BookingGuestDto;
import org.example.backendo.dto.booking.BookingResponse;
import org.example.backendo.dto.booking.PaymentCheckoutResponse;
import org.example.backendo.model.Booking;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class PaymentService {

    private final BookingService bookingService;
    private final String stripeSecretKey;
    private final String frontendUrl;

    public PaymentService(
            BookingService bookingService,
            @Value("${app.stripe.secret-key:}") String stripeSecretKey,
            @Value("${app.frontend.url:http://localhost:4200}") String frontendUrl) {
        this.bookingService = bookingService;
        this.stripeSecretKey = stripeSecretKey;
        this.frontendUrl = frontendUrl;
    }

    /**
     * Avvia il checkout Stripe (o simulato se app.stripe.secret-key non è configurata).
     * - PAGA_ORA: pagamento immediato -> stato CONFERMATA
     * - GARANZIA_7GG: salvataggio metodo di pagamento a garanzia -> stato IN_ATTESA_GARANZIA (scadenza checkIn - 7 giorni)
     */
    public PaymentCheckoutResponse startCheckout(Long bookingId, String metodoPagamento) {
        Booking booking = bookingService.getBookingById(bookingId)
                .orElseThrow(() -> new RuntimeException("Prenotazione non trovata con ID: " + bookingId));

        String metodo = metodoPagamento != null ? metodoPagamento.trim().toUpperCase() : Booking.METODO_PAGA_ORA;
        if (!Booking.METODO_PAGA_ORA.equals(metodo) && !Booking.METODO_GARANZIA_7GG.equals(metodo)) {
            throw new IllegalArgumentException("Metodo non valido: usa 'PAGA_ORA' oppure 'GARANZIA_7GG'");
        }

        // Modalità Stripe reale (Test o Live) se è stata configurata una chiave API in application.yaml
        if (stripeSecretKey != null && !stripeSecretKey.isBlank()) {
            return createStripeSession(booking, metodo);
        }

        // Modalità simulata locale (senza chiavi esterne, ideale per test ed esame)
        String simulatedSessionId = "sim_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        Booking updated;
        String msg;

        if (Booking.METODO_GARANZIA_7GG.equals(metodo)) {
            updated = bookingService.confirmWithGuarantee(bookingId, simulatedSessionId);
            msg = "Carta a garanzia registrata (modalità simulata). Saldo richiesto entro il " + updated.getScadenzaGaranzia();
        } else {
            updated = bookingService.confirmWithPayment(bookingId, simulatedSessionId);
            msg = "Pagamento completato con successo (modalità simulata). Prenotazione confermata!";
        }

        return PaymentCheckoutResponse.builder()
                .mode("SIMULATED")
                .sessionId(simulatedSessionId)
                .checkoutUrl(null)
                .message(msg)
                .booking(mapToBookingResponse(updated))
                .build();
    }

    /**
     * Completa il saldo di una prenotazione (sia da IN_ATTESA che da IN_ATTESA_GARANZIA).
     */
    public PaymentCheckoutResponse completePayment(Long bookingId, String sessionId) {
        String effectiveSession = (sessionId != null && !sessionId.isBlank())
                ? sessionId
                : "sim_paid_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);

        Booking confirmed = bookingService.confirmWithPayment(bookingId, effectiveSession);
        return PaymentCheckoutResponse.builder()
                .mode((stripeSecretKey != null && !stripeSecretKey.isBlank()) ? "STRIPE" : "SIMULATED")
                .sessionId(effectiveSession)
                .checkoutUrl(null)
                .message("Saldo completato! Prenotazione confermata definitivamente.")
                .booking(mapToBookingResponse(confirmed))
                .build();
    }

    private PaymentCheckoutResponse createStripeSession(Booking booking, String metodo) {
        Stripe.apiKey = stripeSecretKey;
        try {
            SessionCreateParams.Builder paramsBuilder = SessionCreateParams.builder()
                    .setSuccessUrl(frontendUrl + "/my-bookings?payment=success&bookingId=" + booking.getId() + "&session_id={CHECKOUT_SESSION_ID}")
                    .setCancelUrl(frontendUrl + "/my-bookings?payment=cancel&bookingId=" + booking.getId())
                    .setCustomerEmail(booking.getUser().getEmail())
                    .putMetadata("bookingId", String.valueOf(booking.getId()))
                    .putMetadata("metodoPagamento", metodo);

            if (Booking.METODO_GARANZIA_7GG.equals(metodo)) {
                // Modalità SETUP: verifica e salva una carta valida a garanzia senza addebitare subito
                paramsBuilder.setMode(SessionCreateParams.Mode.SETUP);
            } else {
                // Modalità PAYMENT: incasso immediato del soggiorno
                long amountCents = Math.round(booking.getPrezzoTotale() * 100);
                paramsBuilder
                        .setMode(SessionCreateParams.Mode.PAYMENT)
                        .addLineItem(
                                SessionCreateParams.LineItem.builder()
                                        .setQuantity(1L)
                                        .setPriceData(
                                                SessionCreateParams.LineItem.PriceData.builder()
                                                        .setCurrency("eur")
                                                        .setUnitAmount(amountCents)
                                                        .setProductData(
                                                                SessionCreateParams.LineItem.PriceData.ProductData.builder()
                                                                        .setName("Soggiorno " + booking.getRoom().getNomeStanza())
                                                                        .setDescription("Check-in " + booking.getCheckIn() + " - Check-out " + booking.getCheckOut())
                                                                        .build()
                                                        )
                                                        .build()
                                        )
                                        .build()
                        );
            }

            Session session = Session.create(paramsBuilder.build());

            return PaymentCheckoutResponse.builder()
                    .mode("STRIPE")
                    .sessionId(session.getId())
                    .checkoutUrl(session.getUrl())
                    .message("Sessione Stripe Checkout creata. Reindirizza l'utente a checkoutUrl.")
                    .booking(mapToBookingResponse(booking))
                    .build();
        } catch (StripeException e) {
            throw new RuntimeException("Errore durante la creazione della sessione Stripe: " + e.getMessage(), e);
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

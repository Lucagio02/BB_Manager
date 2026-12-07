package org.example.backendo.dto.booking;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentCheckoutResponse {

    private String mode;        // "STRIPE" oppure "SIMULATED"
    private String sessionId;
    private String checkoutUrl; // URL di redirect Stripe (null in modalità simulata)
    private String message;
    private BookingResponse booking;
}

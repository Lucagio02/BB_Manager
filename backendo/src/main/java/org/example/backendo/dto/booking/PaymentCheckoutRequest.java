package org.example.backendo.dto.booking;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentCheckoutRequest {

    @NotNull(message = "L'ID della prenotazione è obbligatorio")
    private Long bookingId;

    @NotBlank(message = "Il metodo di pagamento è obbligatorio (PAGA_ORA o GARANZIA_7GG)")
    private String metodoPagamento;
}

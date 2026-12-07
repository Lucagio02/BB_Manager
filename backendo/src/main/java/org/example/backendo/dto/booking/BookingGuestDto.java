package org.example.backendo.dto.booking;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookingGuestDto {

    @NotBlank(message = "Il nome dell'ospite aggiuntivo è obbligatorio")
    private String nome;

    @NotBlank(message = "Il cognome dell'ospite aggiuntivo è obbligatorio")
    private String cognome;
}

package org.example.backendo.dto.room;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RoomRequest {

    @NotBlank(message = "Il nome della stanza è obbligatorio")
    private String nomeStanza;

    @NotNull(message = "I posti letto minimi sono obbligatori")
    @Min(value = 1, message = "Il numero minimo di ospiti deve essere almeno 1")
    private Integer postiMinimi;

    @NotNull(message = "I posti letto massimi sono obbligatori")
    @Min(value = 1, message = "La capienza massima deve essere almeno 1")
    private Integer postiLetto;

    @NotNull(message = "Il prezzo a persona per notte è obbligatorio")
    @Min(value = 1, message = "Il prezzo a persona per notte deve essere maggiore di zero")
    private Double prezzoPerNotte;

    private String descrizione;

    private String imageUrl;

    private Boolean disponibile;
}

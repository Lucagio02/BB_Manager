package org.example.backendo.dto.recommendation;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RecommendationRequest {

    @NotBlank(message = "Il titolo è obbligatorio")
    private String titolo;

    @NotBlank(message = "La categoria è obbligatoria")
    private String categoria;

    private String descrizione;

    private String link;

    private String imageUrl;

    private String scontoConvenzione;
}

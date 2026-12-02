package org.example.backendo.dto.recommendation;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RecommendationResponse {

    private Long id;
    private String titolo;
    private String categoria;
    private String descrizione;
    private String link;
    private String imageUrl;
    private String scontoConvenzione;
}

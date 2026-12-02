package org.example.backendo.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "recommendations")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Recommendation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String titolo;

    @Column(nullable = false)
    private String categoria; // es. Ristorazione, Spiagge, Escursioni, Noleggio

    @Column(length = 1500)
    private String descrizione;

    @Column(length = 1000)
    private String link; // URL esterno o link Google Maps

    @Column(length = 1000)
    private String imageUrl; // Immagine o logo del partner

    @Column(length = 255)
    private String scontoConvenzione; // es. "Sconto 15% presentando la chiave della stanza"
}

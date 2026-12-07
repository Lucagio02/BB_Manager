package org.example.backendo.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "rooms")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Room {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String nomeStanza;

    @Column(nullable = false, columnDefinition = "integer default 1")
    private Integer postiMinimi; // Numero minimo di persone per prenotare

    @Column(nullable = false)
    private Integer postiLetto;  // Numero massimo di persone (capienza stanza)

    @Column(nullable = false)
    private Double prezzoPerNotte; // Prezzo a persona per notte

    @Column(length = 1000)
    private String descrizione;

    @Column(length = 1000)
    private String imageUrl;     // URL foto della camera

    @Column(nullable = false)
    private Boolean Disponibile;

    @Version
    @Column(nullable = false, columnDefinition = "bigint default 0")
    private Long version;

    @PrePersist
    protected void onPrePersist() {
        if (this.postiMinimi == null || this.postiMinimi < 1) {
            this.postiMinimi = 1;
        }
        if (this.Disponibile == null) {
            this.Disponibile = true;
        }
    }
}

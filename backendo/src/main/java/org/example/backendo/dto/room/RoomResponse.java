package org.example.backendo.dto.room;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RoomResponse {

    private Long id;
    private String nomeStanza;
    private Integer postiMinimi;
    private Integer postiLetto;
    private Double prezzoPerNotte;
    private String descrizione;
    private String imageUrl;
    private Boolean disponibile;
}

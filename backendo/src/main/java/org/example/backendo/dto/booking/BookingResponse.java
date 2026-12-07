package org.example.backendo.dto.booking;

import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookingResponse {

    private Long id;
    private Long roomId;
    private String roomName;
    private Long userId;
    private String userEmail;
    private String userName;
    private LocalDate checkIn;
    private LocalDate checkOut;
    private Integer numeroOspiti;
    private Double prezzoTotale;
    private String stato;
    private LocalDateTime createdAt;
    private String metodoPagamento;
    private Boolean pagato;
    private LocalDate scadenzaGaranzia;
    private Boolean promemoriaInviato;
    private List<BookingGuestDto> ospitiAggiuntivi;
}

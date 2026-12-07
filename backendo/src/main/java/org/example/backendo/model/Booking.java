package org.example.backendo.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "bookings")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Booking {

    public static final String STATO_IN_ATTESA = "IN_ATTESA";
    public static final String STATO_IN_ATTESA_GARANZIA = "IN_ATTESA_GARANZIA";
    public static final String STATO_CONFERMATA = "CONFERMATA";
    public static final String STATO_SCADUTA = "SCADUTA";
    public static final String STATO_CANCELLATA = "CANCELLATA";

    public static final String METODO_PAGA_ORA = "PAGA_ORA";
    public static final String METODO_GARANZIA_7GG = "GARANZIA_7GG";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

    @Column(nullable = false)
    private LocalDate checkIn;

    @Column(nullable = false)
    private LocalDate checkOut;

    @Column(nullable = false)
    private Double prezzoTotale;

    @Column(nullable = false)
    private String stato;

    @Column(nullable = false, columnDefinition = "integer default 1")
    private Integer numeroOspiti;

    @Column(nullable = false, updatable = false, columnDefinition = "timestamp default now()")
    private LocalDateTime createdAt;

    @Column(length = 50)
    private String metodoPagamento; // PAGA_ORA oppure GARANZIA_7GG

    @Column(nullable = false, columnDefinition = "boolean default false")
    private Boolean pagato;

    @Column
    private LocalDate scadenzaGaranzia; // checkIn - 7 giorni se metodo GARANZIA_7GG

    @Column(length = 255)
    private String stripeSessionId;

    @Column(nullable = false, columnDefinition = "boolean default false")
    private Boolean promemoriaInviato; // true dopo invio email promemoria 3 giorni prima della scadenza

    @OneToMany(mappedBy = "booking", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @Builder.Default
    private List<BookingGuest> ospitiAggiuntivi = new ArrayList<>();

    @Version
    @Column(nullable = false, columnDefinition = "bigint default 0")
    private Long version;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
        if (this.stato == null) {
            this.stato = STATO_IN_ATTESA;
        }
        if (this.pagato == null) {
            this.pagato = false;
        }
        if (this.promemoriaInviato == null) {
            this.promemoriaInviato = false;
        }
    }
}

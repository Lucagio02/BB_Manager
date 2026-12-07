package org.example.backendo.service;

import org.example.backendo.dto.booking.BookingGuestDto;
import org.example.backendo.model.Booking;
import org.example.backendo.model.BookingGuest;
import org.example.backendo.model.Room;
import org.example.backendo.model.RoomDailyRate;
import org.example.backendo.model.User;
import org.example.backendo.repository.BookingRepository;
import org.example.backendo.repository.RoomDailyRateRepository;
import org.example.backendo.repository.RoomRepository;
import org.example.backendo.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class BookingService {

    public static final long HOLD_DURATION_MINUTES = 10;
    public static final long GUARANTEE_DAYS_BEFORE_CHECKIN = 7;

    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;
    private final RoomRepository roomRepository;
    private final RoomDailyRateRepository roomDailyRateRepository;
    private final EmailNotificationService emailNotificationService;

    public BookingService(BookingRepository bookingRepository,
                          UserRepository userRepository,
                          RoomRepository roomRepository,
                          RoomDailyRateRepository roomDailyRateRepository,
                          EmailNotificationService emailNotificationService) {
        this.bookingRepository = bookingRepository;
        this.userRepository = userRepository;
        this.roomRepository = roomRepository;
        this.roomDailyRateRepository = roomDailyRateRepository;
        this.emailNotificationService = emailNotificationService;
    }

    /**
     * Calcola il prezzo totale del soggiorno in base al prezzo a persona per notte.
     * Per ogni notte tra check-in e check-out moltiplica la tariffa per persona
     * (personalizzata da RoomDailyRate o base da room.getPrezzoPerNotte()) per il numero totale di ospiti.
     */
    public Double calculateBookingPrice(Room room, LocalDate checkIn, LocalDate checkOut, Integer numeroOspiti) {
        if (checkIn == null || checkOut == null) {
            throw new IllegalArgumentException("Le date di check-in e check-out non possono essere null");
        }
        if (checkIn.isAfter(checkOut) || checkIn.isEqual(checkOut)) {
            throw new IllegalArgumentException("La data di check-out deve essere successiva al check-in");
        }
        if (numeroOspiti == null || numeroOspiti <= 0) {
            throw new IllegalArgumentException("Il numero di ospiti deve essere maggiore di zero");
        }

        // Recupero in batch delle tariffe personalizzate per tutte le notti comprese tra checkIn e checkOut - 1
        LocalDate lastNight = checkOut.minusDays(1);
        List<RoomDailyRate> customRates = roomDailyRateRepository.findByRoomIdAndDataBetween(room.getId(), checkIn, lastNight);
        Map<LocalDate, Double> customRateMap = customRates.stream()
                .collect(Collectors.toMap(RoomDailyRate::getData, RoomDailyRate::getPrezzo));

        double totalPrice = 0.0;
        for (LocalDate date = checkIn; date.isBefore(checkOut); date = date.plusDays(1)) {
            // Tariffa a persona per la notte specifica
            double tariffaPersonaNotte = customRateMap.getOrDefault(date, room.getPrezzoPerNotte());
            totalPrice += (tariffaPersonaNotte * numeroOspiti);
        }

        return Math.round(totalPrice * 100.0) / 100.0;
    }

    /**
     * Avvia una prenotazione creando un blocco temporaneo di 10 minuti con stato "IN_ATTESA".
     * Previene l'overbooking controllando la presenza di prenotazioni sia CONFERMATE che IN_ATTESA.
     */
    @Transactional
    public Booking createBooking(Long userId, Long roomId, LocalDate checkIn, LocalDate checkOut, Integer numeroOspiti) {
        return createBooking(userId, roomId, checkIn, checkOut, numeroOspiti, null);
    }

    @Transactional
    public Booking createBooking(Long userId, Long roomId, LocalDate checkIn, LocalDate checkOut,
                                 Integer numeroOspiti, List<BookingGuestDto> ospitiAggiuntivi) {
        // Controllo coerenza date
        if (checkIn == null || checkOut == null) {
            throw new IllegalArgumentException("Le date di check-in e check-out sono obbligatorie");
        }
        if (checkIn.isAfter(checkOut) || checkIn.isEqual(checkOut)) {
            throw new IllegalArgumentException("La data di check-out deve essere successiva al check-in");
        }
        if (checkIn.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("La data di check-in non può essere nel passato");
        }

        // Verifica esistenza di utente e stanza (con lock pessimistico sulla stanza per evitare race condition)
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Utente non trovato con ID: " + userId));
        Room room = roomRepository.findByIdWithLock(roomId)
                .orElseThrow(() -> new RuntimeException("Stanza non trovata con ID: " + roomId));

        // Controllo capienza ospiti (minimo e massimo consentito per la stanza)
        if (numeroOspiti == null || numeroOspiti <= 0) {
            throw new IllegalArgumentException("Il numero di ospiti deve essere maggiore di zero");
        }
        int minOspiti = room.getPostiMinimi() != null ? room.getPostiMinimi() : 1;
        if (numeroOspiti < minOspiti) {
            throw new IllegalArgumentException("Il numero di ospiti (" + numeroOspiti +
                    ") è inferiore al minimo consentito per questa camera (" + minOspiti + " persone)");
        }
        if (numeroOspiti > room.getPostiLetto()) {
            throw new IllegalArgumentException("Il numero di ospiti (" + numeroOspiti +
                    ") supera i posti letto massimi disponibili per questa stanza (" + room.getPostiLetto() + ")");
        }

        // Controllo numero nominativi ospiti aggiuntivi (massimo numeroOspiti - 1 oltre all'intestatario)
        if (ospitiAggiuntivi != null && ospitiAggiuntivi.size() > numeroOspiti - 1) {
            throw new IllegalArgumentException("Puoi indicare al massimo " + (numeroOspiti - 1) +
                    " ospiti aggiuntivi oltre all'intestatario della prenotazione.");
        }

        // Controllo overbooking (blocca se presente prenotazione CONFERMATA, IN_ATTESA_GARANZIA o IN_ATTESA)
        List<Booking> overlapping = bookingRepository.findOverlappingBookings(roomId, checkIn, checkOut);
        if (!overlapping.isEmpty()) {
            boolean hasConfirmedOrGuaranteed = overlapping.stream()
                    .anyMatch(b -> Booking.STATO_CONFERMATA.equals(b.getStato())
                            || Booking.STATO_IN_ATTESA_GARANZIA.equals(b.getStato()));
            if (hasConfirmedOrGuaranteed) {
                throw new IllegalStateException("La stanza selezionata è già prenotata nel periodo richiesto.");
            }

            long maxRemainingMinutes = overlapping.stream()
                    .mapToLong(b -> {
                        if (b.getCreatedAt() == null) {
                            return HOLD_DURATION_MINUTES;
                        }
                        long elapsed = Duration.between(b.getCreatedAt(), LocalDateTime.now()).toMinutes();
                        return Math.max(1L, HOLD_DURATION_MINUTES - elapsed);
                    })
                    .max()
                    .orElse(HOLD_DURATION_MINUTES);

            throw new IllegalStateException(
                    "Qualcun altro sta provando a prenotare questa stanza proprio ora: riprova tra circa "
                            + maxRemainingMinutes + (maxRemainingMinutes == 1 ? " minuto." : " minuti."));
        }

        // Calcolo dinamico del totale per notte
        Double totalPrice = calculateBookingPrice(room, checkIn, checkOut, numeroOspiti);

        LocalDateTime now = LocalDateTime.now();

        // Creazione record con blocco temporaneo: stato "IN_ATTESA" e timestamp di creazione
        Booking booking = Booking.builder()
                .user(user)
                .room(room)
                .checkIn(checkIn)
                .checkOut(checkOut)
                .numeroOspiti(numeroOspiti)
                .prezzoTotale(totalPrice)
                .stato(Booking.STATO_IN_ATTESA)
                .createdAt(now)
                .build();

        // Salvataggio in cascata degli ospiti aggiuntivi (relazione @OneToMany -> BookingGuest)
        if (ospitiAggiuntivi != null && !ospitiAggiuntivi.isEmpty()) {
            for (BookingGuestDto guestDto : ospitiAggiuntivi) {
                BookingGuest guest = BookingGuest.builder()
                        .nome(guestDto.getNome().trim())
                        .cognome(guestDto.getCognome().trim())
                        .booking(booking)
                        .build();
                booking.getOspitiAggiuntivi().add(guest);
            }
        }

        return bookingRepository.save(booking);
    }

    /**
     * Conferma una prenotazione con pagamento immediato (o saldo di una prenotazione IN_ATTESA_GARANZIA).
     */
    @Transactional
    public Booking confirmBooking(Long bookingId) {
        return confirmWithPayment(bookingId, null);
    }

    /**
     * Conferma definitivamente una prenotazione dopo pagamento (da IN_ATTESA entro 10 min, o da IN_ATTESA_GARANZIA entro scadenza).
     */
    @Transactional
    public Booking confirmWithPayment(Long bookingId, String stripeSessionId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new RuntimeException("Prenotazione non trovata con ID: " + bookingId));

        if (Booking.STATO_IN_ATTESA.equals(booking.getStato())) {
            if (Duration.between(booking.getCreatedAt(), LocalDateTime.now()).toMinutes() >= HOLD_DURATION_MINUTES) {
                booking.setStato(Booking.STATO_SCADUTA);
                bookingRepository.save(booking);
                throw new IllegalStateException("Il tempo limite di 10 minuti per confermare la prenotazione è scaduto");
            }
        } else if (Booking.STATO_IN_ATTESA_GARANZIA.equals(booking.getStato())) {
            if (booking.getScadenzaGaranzia() != null && LocalDate.now().isAfter(booking.getScadenzaGaranzia())) {
                booking.setStato(Booking.STATO_SCADUTA);
                bookingRepository.save(booking);
                throw new IllegalStateException("La scadenza della garanzia (" + booking.getScadenzaGaranzia() + ") è stata superata");
            }
        } else {
            throw new IllegalStateException("Impossibile confermare: stato attuale non valido (" + booking.getStato() + ")");
        }

        booking.setStato(Booking.STATO_CONFERMATA);
        booking.setPagato(true);
        if (booking.getMetodoPagamento() == null) {
            booking.setMetodoPagamento(Booking.METODO_PAGA_ORA);
        }
        if (stripeSessionId != null && !stripeSessionId.isBlank()) {
            booking.setStripeSessionId(stripeSessionId);
        }

        Booking saved = bookingRepository.save(booking);
        if (emailNotificationService != null) {
            emailNotificationService.sendBookingConfirmedEmail(saved);
        }
        return saved;
    }

    /**
     * Riservazione con carta a garanzia (stato IN_ATTESA_GARANZIA):
     * disponibile solo se mancano almeno 7 giorni al check-in; il saldo va completato entro checkIn - 7 giorni.
     */
    @Transactional
    public Booking confirmWithGuarantee(Long bookingId, String stripeSessionId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new RuntimeException("Prenotazione non trovata con ID: " + bookingId));

        if (!Booking.STATO_IN_ATTESA.equals(booking.getStato())) {
            throw new IllegalStateException("Impossibile attivare la garanzia: la prenotazione non è in attesa (stato attuale: " + booking.getStato() + ")");
        }

        if (Duration.between(booking.getCreatedAt(), LocalDateTime.now()).toMinutes() >= HOLD_DURATION_MINUTES) {
            booking.setStato(Booking.STATO_SCADUTA);
            bookingRepository.save(booking);
            throw new IllegalStateException("Il tempo limite di 10 minuti per confermare la prenotazione è scaduto");
        }

        LocalDate deadline = booking.getCheckIn().minusDays(GUARANTEE_DAYS_BEFORE_CHECKIN);
        if (deadline.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "Mancano meno di 7 giorni al check-in: per questa prenotazione è richiesto il pagamento immediato.");
        }

        booking.setStato(Booking.STATO_IN_ATTESA_GARANZIA);
        booking.setMetodoPagamento(Booking.METODO_GARANZIA_7GG);
        booking.setPagato(false);
        booking.setScadenzaGaranzia(deadline);
        booking.setPromemoriaInviato(false);
        if (stripeSessionId != null && !stripeSessionId.isBlank()) {
            booking.setStripeSessionId(stripeSessionId);
        }

        Booking saved = bookingRepository.save(booking);
        if (emailNotificationService != null) {
            emailNotificationService.sendGuaranteeCreatedEmail(saved);
        }
        return saved;
    }

    /**
     * Cancella una prenotazione impostando lo stato su "CANCELLATA".
     */
    @Transactional
    public Booking cancelBooking(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new RuntimeException("Prenotazione non trovata con ID: " + bookingId));

        booking.setStato(Booking.STATO_CANCELLATA);
        return bookingRepository.save(booking);
    }

    public Optional<Booking> getBookingById(Long id) {
        return bookingRepository.findById(id);
    }

    public List<Booking> getBookingsByUser(Long userId) {
        return bookingRepository.findByUserId(userId);
    }

    public List<Booking> getBookingsByRoom(Long roomId) {
        return bookingRepository.findByRoomId(roomId);
    }

    public List<Booking> getAllBookings() {
        return bookingRepository.findAll();
    }
}

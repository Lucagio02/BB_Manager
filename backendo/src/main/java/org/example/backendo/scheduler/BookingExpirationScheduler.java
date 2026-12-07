package org.example.backendo.scheduler;

import org.example.backendo.model.Booking;
import org.example.backendo.repository.BookingRepository;
import org.example.backendo.service.BookingService;
import org.example.backendo.service.EmailNotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class BookingExpirationScheduler {

    private static final Logger log = LoggerFactory.getLogger(BookingExpirationScheduler.class);
    public static final long REMINDER_DAYS_BEFORE_DEADLINE = 3;

    private final BookingRepository bookingRepository;
    private final EmailNotificationService emailNotificationService;

    public BookingExpirationScheduler(BookingRepository bookingRepository,
                                      EmailNotificationService emailNotificationService) {
        this.bookingRepository = bookingRepository;
        this.emailNotificationService = emailNotificationService;
    }

    /**
     * Esegue ogni minuto il controllo delle prenotazioni in stato "IN_ATTESA".
     * Se una prenotazione è stata creata più di 10 minuti fa, viene impostata a "SCADUTA",
     * liberando automaticamente la stanza per nuove prenotazioni.
     */
    @Scheduled(cron = "0 * * * * *")
    @Transactional
    public int releaseExpiredPendingBookings() {
        LocalDateTime cutoffTime = LocalDateTime.now().minusMinutes(BookingService.HOLD_DURATION_MINUTES);
        List<Booking> expiredBookings = bookingRepository.findByStatoAndCreatedAtBefore(Booking.STATO_IN_ATTESA, cutoffTime);

        if (!expiredBookings.isEmpty()) {
            for (Booking booking : expiredBookings) {
                booking.setStato(Booking.STATO_SCADUTA);
            }
            bookingRepository.saveAll(expiredBookings);
            log.info("Rilasciate {} prenotazioni scadute (stato aggiornato a '{}')",
                    expiredBookings.size(), Booking.STATO_SCADUTA);
        }

        return expiredBookings.size();
    }

    /**
     * Esegue ogni ora due controlli sulle prenotazioni in stato "IN_ATTESA_GARANZIA":
     * 1) Se la data di scadenza garanzia (checkIn - 7 giorni) è trascorsa senza saldo, le imposta a "SCADUTA".
     * 2) Se mancano 3 giorni o meno alla scadenza e il promemoria non è stato ancora inviato,
     *    invia un'email di promemoria al cliente e marca promemoriaInviato = true.
     */
    @Scheduled(cron = "0 0 * * * *")
    @Transactional
    public void processGuaranteeDeadlinesAndReminders() {
        LocalDate today = LocalDate.now();

        // 1. Scadenza garanzie non saldate
        List<Booking> expiredGuarantees = bookingRepository.findByStatoAndScadenzaGaranziaBefore(
                Booking.STATO_IN_ATTESA_GARANZIA, today);
        if (!expiredGuarantees.isEmpty()) {
            for (Booking booking : expiredGuarantees) {
                booking.setStato(Booking.STATO_SCADUTA);
            }
            bookingRepository.saveAll(expiredGuarantees);
            log.info("Rilasciate {} prenotazioni con garanzia scaduta", expiredGuarantees.size());
        }

        // 2. Promemoria email 3 giorni prima della scadenza del pagamento
        LocalDate reminderThreshold = today.plusDays(REMINDER_DAYS_BEFORE_DEADLINE);
        List<Booking> toRemind = bookingRepository
                .findByStatoAndPromemoriaInviatoFalseAndScadenzaGaranziaLessThanEqual(
                        Booking.STATO_IN_ATTESA_GARANZIA, reminderThreshold);

        if (!toRemind.isEmpty()) {
            for (Booking booking : toRemind) {
                if (emailNotificationService != null) {
                    emailNotificationService.sendPaymentReminderEmail(booking);
                }
                booking.setPromemoriaInviato(true);
            }
            bookingRepository.saveAll(toRemind);
            log.info("Inviati {} promemoria email di scadenza pagamento", toRemind.size());
        }
    }
}

package org.example.backendo.service;

import org.example.backendo.model.Booking;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailNotificationService {

    private static final Logger log = LoggerFactory.getLogger(EmailNotificationService.class);

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final String mailHost;
    private final String fromAddress;

    public EmailNotificationService(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            @Value("${spring.mail.host:}") String mailHost,
            @Value("${app.mail.from:noreply@bbmanager.it}") String fromAddress) {
        this.mailSenderProvider = mailSenderProvider;
        this.mailHost = mailHost;
        this.fromAddress = fromAddress;
    }

    public void sendBookingConfirmedEmail(Booking booking) {
        String subject = "BB-Manager - Prenotazione #" + booking.getId() + " Confermata";
        String body = String.format(
                "Ciao %s,%n%nLa tua prenotazione per '%s' dal %s al %s (%d ospiti) è CONFERMATA.%n" +
                        "Totale saldato: €%.2f.%n%nTi aspettiamo al B&B!",
                booking.getUser().getNome(),
                booking.getRoom().getNomeStanza(),
                booking.getCheckIn(),
                booking.getCheckOut(),
                booking.getNumeroOspiti(),
                booking.getPrezzoTotale()
        );
        sendEmail(booking.getUser().getEmail(), subject, body);
    }

    public void sendGuaranteeCreatedEmail(Booking booking) {
        String subject = "BB-Manager - Prenotazione #" + booking.getId() + " Riservata con Garanzia";
        String body = String.format(
                "Ciao %s,%n%nLa tua prenotazione per '%s' dal %s al %s è stata riservata con metodo di pagamento a garanzia.%n" +
                        "Ricorda di completare il saldo di €%.2f entro il %s (7 giorni prima del check-in), altrimenti la stanza verrà rilasciata automaticamente.%n%n" +
                        "Ti invieremo un promemoria 3 giorni prima della scadenza.",
                booking.getUser().getNome(),
                booking.getRoom().getNomeStanza(),
                booking.getCheckIn(),
                booking.getCheckOut(),
                booking.getPrezzoTotale(),
                booking.getScadenzaGaranzia()
        );
        sendEmail(booking.getUser().getEmail(), subject, body);
    }

    public void sendPaymentReminderEmail(Booking booking) {
        String subject = "BB-Manager - Promemoria scadenza pagamento Prenotazione #" + booking.getId();
        String body = String.format(
                "Ciao %s,%n%nTi ricordiamo che mancano pochi giorni alla scadenza del pagamento per la tua prenotazione #%d (%s, check-in %s).%n" +
                        "Importo da saldare: €%.2f entro il %s.%n" +
                        "Accedi alla sezione 'Le Mie Prenotazioni' su BB-Manager per completare il pagamento ed evitare la cancellazione automatica.",
                booking.getUser().getNome(),
                booking.getId(),
                booking.getRoom().getNomeStanza(),
                booking.getCheckIn(),
                booking.getPrezzoTotale(),
                booking.getScadenzaGaranzia()
        );
        sendEmail(booking.getUser().getEmail(), subject, body);
    }

    private void sendEmail(String to, String subject, String body) {
        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender != null && mailHost != null && !mailHost.isBlank()) {
            try {
                SimpleMailMessage message = new SimpleMailMessage();
                message.setFrom(fromAddress);
                message.setTo(to);
                message.setSubject(subject);
                message.setText(body);
                mailSender.send(message);
                log.info("📧 Email inviata via SMTP a {} | Oggetto: {}", to, subject);
                return;
            } catch (Exception ex) {
                log.warn("⚠️ Invio SMTP fallito per {}: {}. Passo al log simulato.", to, ex.getMessage());
            }
        }

        // Modalità simulata (nessun SMTP configurato): registra l'email nei log
        log.info("📧 [EMAIL SIMULATA] A: {} | Oggetto: {}\n{}", to, subject, body);
    }
}

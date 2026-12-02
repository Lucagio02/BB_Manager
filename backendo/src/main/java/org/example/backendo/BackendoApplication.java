package org.example.backendo;

import org.example.backendo.model.Recommendation;
import org.example.backendo.model.Room;
import org.example.backendo.model.User;
import org.example.backendo.repository.RecommendationRepository;
import org.example.backendo.repository.RoomRepository;
import org.example.backendo.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.security.crypto.password.PasswordEncoder;

@SpringBootApplication
@EnableScheduling
public class BackendoApplication {

    public static void main(String[] args) {
        SpringApplication.run(BackendoApplication.class, args);
    }

    // Inizializzazione dati di default all'avvio
    @Bean
    public CommandLineRunner initDatabase(UserRepository userRepository,
                                          RoomRepository roomRepository,
                                          RecommendationRepository recommendationRepository,
                                          PasswordEncoder passwordEncoder) {
        return args -> {
            // Utente Guest di test
            if (userRepository.findByEmail("mario.rossi@email.com").isEmpty()) {
                User guest = User.builder()
                        .Nome("Mario")
                        .Cognome("Rossi")
                        .email("mario.rossi@email.com")
                        .password(passwordEncoder.encode("password123"))
                        .role_guest("ROLE_GUEST")
                        .build();
                userRepository.save(guest);
                System.out.println("✅ UTENTE GUEST DI TEST CREATO (mario.rossi@email.com / password123)");
            }

            // Utente Admin di test
            if (userRepository.findByEmail("admin@bbmanager.it").isEmpty()) {
                User admin = User.builder()
                        .Nome("Amministratore")
                        .Cognome("BB-Manager")
                        .email("admin@bbmanager.it")
                        .password(passwordEncoder.encode("admin123"))
                        .role_guest("ROLE_ADMIN")
                        .build();
                userRepository.save(admin);
                System.out.println("✅ UTENTE ADMIN DI TEST CREATO (admin@bbmanager.it / admin123)");
            }

            // Camere demo iniziali se tabella vuota
            if (roomRepository.count() == 0) {
                Room room1 = Room.builder()
                        .nomeStanza("Suite Vista Mare")
                        .postiMinimi(2)
                        .postiLetto(4)
                        .prezzoPerNotte(50.0) // 50€ a persona
                        .descrizione("Splendida suite matrimoniale con terrazza panoramica affacciata sul golfo, vasca idromassaggio e letto king size.")
                        .imageUrl("https://images.unsplash.com/photo-1582719478250-c89cae4dc85b?auto=format&fit=crop&w=800&q=80")
                        .Disponibile(true)
                        .build();

                Room room2 = Room.builder()
                        .nomeStanza("Camera Deluxe Giardino")
                        .postiMinimi(1)
                        .postiLetto(2)
                        .prezzoPerNotte(40.0) // 40€ a persona
                        .descrizione("Camera silenziosa e accogliente con vista sul giardino fiorito, bagno privato in marmo e scrivania da lavoro.")
                        .imageUrl("https://images.unsplash.com/photo-1590490360182-c33d57733427?auto=format&fit=crop&w=800&q=80")
                        .Disponibile(true)
                        .build();

                Room room3 = Room.builder()
                        .nomeStanza("Junior Suite Familiare")
                        .postiMinimi(2)
                        .postiLetto(5)
                        .prezzoPerNotte(45.0) // 45€ a persona
                        .descrizione("Ampia camera ideale per famiglie o piccoli gruppi, dotata di letto matrimoniale, letti singoli e salottino.")
                        .imageUrl("https://images.unsplash.com/photo-1566665797739-1674de7a421a?auto=format&fit=crop&w=800&q=80")
                        .Disponibile(true)
                        .build();

                roomRepository.save(room1);
                roomRepository.save(room2);
                roomRepository.save(room3);
                System.out.println("✅ 3 CAMERE DIMOSTRATIVE CREATE CON FOTO E CAPACITÀ MIN/MAX");
            }

            // Consigli & Collaborazioni iniziali se tabella vuota
            if (recommendationRepository.count() == 0) {
                Recommendation rec1 = Recommendation.builder()
                        .titolo("Ristorante Il Veliero")
                        .categoria("Ristorazione")
                        .descrizione("Rinomato ristorante sul lungomare specializzato in pesce fresco pescato del giorno e cucina tipica marinara.")
                        .link("https://maps.google.com")
                        .imageUrl("https://images.unsplash.com/photo-1517248135467-4c7edcad34c4?auto=format&fit=crop&w=800&q=80")
                        .scontoConvenzione("Sconto 15% su cena mostrando la chiave del B&B")
                        .build();

                Recommendation rec2 = Recommendation.builder()
                        .titolo("Lido Paradiso Beach Club")
                        .categoria("Spiagge")
                        .descrizione("Stabilimento balneare con spiaggia dorata, lettini prendisole, ombrelloni e cocktail bar al tramonto.")
                        .link("https://maps.google.com")
                        .imageUrl("https://images.unsplash.com/photo-1507525428034-b723cf961d3e?auto=format&fit=crop&w=800&q=80")
                        .scontoConvenzione("Postazione ombrellone + 2 lettini a tariffa agevolata di 15€/giorno")
                        .build();

                Recommendation rec3 = Recommendation.builder()
                        .titolo("Riviera E-Bike & Scooter Rent")
                        .categoria("Noleggio & Tour")
                        .descrizione("Noleggio di bici elettriche e scooter per esplorare la costa e i borghi panoramici in totale libertà.")
                        .link("https://maps.google.com")
                        .imageUrl("https://images.unsplash.com/photo-1558981403-c5f9899a28bc?auto=format&fit=crop&w=800&q=80")
                        .scontoConvenzione("Sconto 10% sul noleggio giornaliero e settimanale")
                        .build();

                recommendationRepository.save(rec1);
                recommendationRepository.save(rec2);
                recommendationRepository.save(rec3);
                System.out.println("✅ CONSIGLI & COLLABORAZIONI INIZIALI CREATI");
            }
        };
    }
}

package org.example.backendo.service;

import org.example.backendo.model.User;
import org.example.backendo.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public User registerUser(User user) {
        if (user.getEmail() == null || user.getEmail().isBlank()) {
            throw new IllegalArgumentException("L'email è obbligatoria");
        }
        Optional<User> existingUser = userRepository.findByEmail(user.getEmail());
        if (existingUser.isPresent()) {
            throw new RuntimeException("Esiste già un utente registrato con l'email: " + user.getEmail());
        }

        // Cifratura sicura password con BCrypt
        user.setPassword(passwordEncoder.encode(user.getPassword()));

        if (user.getRole_guest() == null || user.getRole_guest().isBlank()) {
            user.setRole_guest("ROLE_GUEST");
        } else if (!user.getRole_guest().startsWith("ROLE_")) {
            user.setRole_guest("ROLE_" + user.getRole_guest().toUpperCase());
        }

        return userRepository.save(user);
    }

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    public Optional<User> getUserByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    public Optional<User> getUserById(Long id) {
        return userRepository.findById(id);
    }

    /**
     * Sincronizza automaticamente su PostgreSQL un utente autenticato tramite Keycloak JWT.
     * Se l'utente non esiste ancora nel DB locale (es. appena registrato su Keycloak), lo crea al volo.
     */
    @Transactional
    public User findOrCreateFromJwt(Jwt jwt) {
        String emailClaim = jwt.getClaimAsString("email");
        if (emailClaim == null || emailClaim.isBlank()) {
            emailClaim = jwt.getClaimAsString("preferred_username");
        }
        if (emailClaim == null || emailClaim.isBlank()) {
            emailClaim = jwt.getSubject();
        }

        final String email = emailClaim.toLowerCase().trim();
        final String role = extractPrimaryRole(jwt);

        return userRepository.findByEmail(email)
                .map(existing -> {
                    if (!role.equals(existing.getRole_guest())) {
                        existing.setRole_guest(role);
                        return userRepository.save(existing);
                    }
                    return existing;
                })
                .orElseGet(() -> {
                    String givenName = jwt.getClaimAsString("given_name");
                    String familyName = jwt.getClaimAsString("family_name");

                    User newUser = User.builder()
                            .Nome((givenName != null && !givenName.isBlank()) ? givenName : "Ospite")
                            .Cognome((familyName != null && !familyName.isBlank()) ? familyName : "Keycloak")
                            .email(email)
                            .password(passwordEncoder.encode(UUID.randomUUID().toString()))
                            .role_guest(role)
                            .build();
                    return userRepository.save(newUser);
                });
    }

    private String extractPrimaryRole(Jwt jwt) {
        Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
        if (realmAccess != null && realmAccess.get("roles") instanceof Collection<?> roles) {
            for (Object r : roles) {
                String roleStr = String.valueOf(r).toUpperCase();
                if ("ADMIN".equals(roleStr) || "ROLE_ADMIN".equals(roleStr)) {
                    return "ROLE_ADMIN";
                }
            }
        }
        return "ROLE_GUEST";
    }
}

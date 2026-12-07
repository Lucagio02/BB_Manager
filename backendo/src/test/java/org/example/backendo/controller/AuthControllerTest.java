package org.example.backendo.controller;

import org.example.backendo.model.User;
import org.example.backendo.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private UserService userService;

    @InjectMocks
    private AuthController authController;

    private User sampleUser;

    @BeforeEach
    void setUp() {
        sampleUser = User.builder()
                .id(1L)
                .Nome("Mario")
                .Cognome("Rossi")
                .email("mario@example.com")
                .password("encoded_pass")
                .role_guest("ROLE_GUEST")
                .build();
    }

    @Test
    void getCurrentUser_withJwt_returnsSyncedUser() {
        Jwt jwt = Jwt.withTokenValue("mock-token")
                .header("alg", "none")
                .claim("email", "mario@example.com")
                .build();

        when(userService.findOrCreateFromJwt(any(Jwt.class))).thenReturn(sampleUser);

        ResponseEntity<?> response = authController.getCurrentUser(jwt);
        assertEquals(200, response.getStatusCode().value());
        assertNotNull(response.getBody());
    }
}

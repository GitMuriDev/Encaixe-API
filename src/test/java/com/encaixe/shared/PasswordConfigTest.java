package com.encaixe.shared;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordConfigTest {

    private final PasswordEncoder encoder = new PasswordConfig().passwordEncoder();

    @Test
    @DisplayName("O hash não pode ser igual à senha")
    void hashShouldNotBeThePassword() {
        assertNotEquals("senha123", encoder.encode("senha123"));
    }

    @Test
    @DisplayName("Deve aceitar a senha certa e recusar a errada")
    void shouldMatchOnlyTheRightPassword() {
        String hash = encoder.encode("senha123");

        assertTrue(encoder.matches("senha123", hash));
        assertFalse(encoder.matches("senhaErrada", hash));
    }

    @Test
    @DisplayName("A mesma senha deve gerar hashes diferentes")
    void samePasswordShouldGenerateDifferentHashes() {
        assertNotEquals(encoder.encode("senha123"), encoder.encode("senha123"));
    }
}
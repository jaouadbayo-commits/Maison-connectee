package com.maison.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PasswordUtilTest {

    // Hash présent dans maison_connectee.sql pour le mot de passe "password"
    private static final String HASH_DEMO =
            "$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi";

    @Test
    void hashNeContientPasLeMotDePasseEnClair() {
        String hash = PasswordUtil.hacher("secret123");
        assertNotEquals("secret123", hash);
        assertFalse(hash.contains("secret123"));
    }

    @Test
    void verifieLeBonMotDePasse() {
        String hash = PasswordUtil.hacher("secret123");
        assertTrue(PasswordUtil.verifier("secret123", hash));
    }

    @Test
    void rejetteUnMauvaisMotDePasse() {
        String hash = PasswordUtil.hacher("secret123");
        assertFalse(PasswordUtil.verifier("autre", hash));
    }

    @Test
    void rejetteUnHashInvalide() {
        assertFalse(PasswordUtil.verifier("password", "pas-un-hash"));
    }

    @Test
    void hashDeDemoCorrespondAPassword() {
        // Si ce test échoue, régénérer le hash dans le script SQL avant la démo
        assertTrue(PasswordUtil.verifier("password", HASH_DEMO));
    }
}
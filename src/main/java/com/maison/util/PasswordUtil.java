package com.maison.util;

import org.mindrot.jbcrypt.BCrypt;

/** Hachage et vérification des mots de passe avec BCrypt (RF3). */
public final class PasswordUtil {

    private static final int COST = 12;

    private PasswordUtil() {
    }

    /** Retourne le hash BCrypt du mot de passe, jamais le mot de passe en clair. */
    public static String hacher(String motDePasse) {
        return BCrypt.hashpw(motDePasse, BCrypt.gensalt(COST));
    }

    /** Vérifie un mot de passe contre un hash. Retourne false si le hash est invalide. */
    public static boolean verifier(String motDePasse, String hash) {
        if (motDePasse == null || hash == null) {
            return false;
        }
        try {
            return BCrypt.checkpw(motDePasse, hash);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
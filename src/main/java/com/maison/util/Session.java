package com.maison.util;

import com.maison.model.Utilisateur;

/** Utilisateur connecté pendant la session en cours (RF4). */
public final class Session {

    private static Utilisateur utilisateurCourant;

    private Session() {
    }

    public static void ouvrir(Utilisateur utilisateur) {
        utilisateurCourant = utilisateur;
    }

    public static Utilisateur getUtilisateur() {
        return utilisateurCourant;
    }

    public static void fermer() {
        utilisateurCourant = null;
    }
}
package com.maison.service;

import com.maison.dao.UtilisateurDao;
import com.maison.model.Utilisateur;
import com.maison.util.PasswordUtil;
import com.maison.util.Session;

/** Logique d'authentification (RF1, RF3). */
public class AuthService {

    private final UtilisateurDao utilisateurDao = new UtilisateurDao();

    /** Vérifie les identifiants et ouvre la session si ils sont corrects. */
    public Utilisateur connecter(String email, String motDePasse) {
        if (email == null || email.isBlank() || motDePasse == null || motDePasse.isEmpty()) {
            throw new ValidationException("Saisissez l'e-mail et le mot de passe.");
        }

        // Même message pour un e-mail inconnu ou un mauvais mot de passe : on ne révèle pas lequel est faux
        Utilisateur utilisateur = utilisateurDao.trouverParEmail(email.trim())
                .orElseThrow(() -> new AccesRefuseException("E-mail ou mot de passe incorrect."));

        if (!PasswordUtil.verifier(motDePasse, utilisateur.getMotDePasseHache())) {
            throw new AccesRefuseException("E-mail ou mot de passe incorrect.");
        }

        Session.ouvrir(utilisateur);
        return utilisateur;
    }
}
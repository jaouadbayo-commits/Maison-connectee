package com.maison.service;

import com.maison.dao.UtilisateurDao;
import com.maison.model.Role;
import com.maison.model.Utilisateur;
import com.maison.util.PasswordUtil;
import com.maison.util.Session;

import java.util.List;

/** Fonctions réservées à l'administrateur (RF2, RF26). */
public class AdminService {

    private final UtilisateurDao utilisateurDao = new UtilisateurDao();

    private void verifierAdmin() {
        Utilisateur u = Session.getUtilisateur();
        if (u == null || u.getRole() != Role.ADMIN) {
            throw new AccesRefuseException("Réservé à l'administrateur.");
        }
    }

    /** Crée un compte résident (RF2). Le mot de passe est haché avant l'enregistrement (RF3). */
    public void creerResident(String nom, String prenom, String email, String motDePasse) {
        verifierAdmin();
        if (nom.isBlank() || prenom.isBlank() || email.isBlank() || motDePasse.length() < 6) {
            throw new ValidationException("Tous les champs sont obligatoires, mot de passe de 6 caractères minimum.");
        }
        utilisateurDao.creer(nom.trim(), prenom.trim(), email.trim().toLowerCase(),
                PasswordUtil.hacher(motDePasse), Role.RESIDENT);
    }

    public List<Utilisateur> listerUtilisateurs() {
        verifierAdmin();
        return utilisateurDao.trouverTous();
    }

    /** Statistiques globales (RF26) : nombre de résidents et d'utilisateurs. */
    public int nombreResidents() {
        verifierAdmin();
        return utilisateurDao.compterResidents();
    }
}
package com.maison.service;

import com.maison.dao.AppareilDao;
import com.maison.dao.GestionDao;
import com.maison.dao.PieceDao;
import com.maison.dao.UtilisateurDao;
import com.maison.model.Appareil;
import com.maison.model.Maison;
import com.maison.model.Piece;
import com.maison.model.Role;
import com.maison.model.TypeAppareil;
import com.maison.model.Utilisateur;
import com.maison.util.Session;

import java.util.List;

/** Création, suppression et lecture des maisons, pièces et appareils par l'administrateur (RF6 à RF9). */
public class GestionMaisonService {

    private final GestionDao gestionDao = new GestionDao();
    private final PieceDao pieceDao = new PieceDao();
    private final AppareilDao appareilDao = new AppareilDao();
    private final UtilisateurDao utilisateurDao = new UtilisateurDao();

    private void verifierAdmin() {
        Utilisateur u = Session.getUtilisateur();
        if (u == null || u.getRole() != Role.ADMIN) {
            throw new AccesRefuseException("Réservé à l'administrateur.");
        }
    }

    public List<Utilisateur> residents() {
        verifierAdmin();
        return utilisateurDao.trouverTous().stream()
                .filter(u -> u.getRole() == Role.RESIDENT)
                .toList();
    }

    public List<Maison> maisons() {
        verifierAdmin();
        return gestionDao.trouverMaisons();
    }

    public List<TypeAppareil> types() {
        verifierAdmin();
        return gestionDao.trouverTypes();
    }

    public List<Piece> pieces(Maison maison) {
        verifierAdmin();
        return pieceDao.trouverParMaison(maison.getId());
    }

    /** Appareils d'une pièce, pour l'écran de suppression. */
    public List<Appareil> appareils(Piece piece) {
        verifierAdmin();
        return appareilDao.trouverParPiece(piece.getId());
    }

    /** RF6 : crée une maison rattachée à un résident. */
    public int creerMaison(String nom, String adresse, Utilisateur proprietaire) {
        verifierAdmin();
        if (proprietaire == null) {
            throw new ValidationException("Choisissez le résident propriétaire.");
        }
        if (nom == null || nom.isBlank() || adresse == null || adresse.isBlank()) {
            throw new ValidationException("Le nom et l'adresse de la maison sont obligatoires.");
        }
        return gestionDao.creerMaison(nom.trim(), adresse.trim(), proprietaire.getId());
    }

    /** RF7 : crée une pièce dans une maison. */
    public int creerPiece(String nom, String type, double surface, Maison maison) {
        verifierAdmin();
        if (maison == null) {
            throw new ValidationException("Choisissez la maison.");
        }
        if (nom == null || nom.isBlank() || type == null || type.isBlank()) {
            throw new ValidationException("Le nom et le type de la pièce sont obligatoires.");
        }
        if (surface <= 0) {
            throw new ValidationException("La surface doit être supérieure à 0.");
        }
        return gestionDao.creerPiece(nom.trim(), type.trim().toUpperCase(), surface, maison.getId());
    }

    /** RF9 : crée un appareil dans une pièce. Si la puissance n'est pas saisie, celle du type est utilisée. */
    public int creerAppareil(String nom, TypeAppareil type, Piece piece, Double puissanceSaisie, boolean essentiel) {
        verifierAdmin();
        if (nom == null || nom.isBlank()) {
            throw new ValidationException("Le nom de l'appareil est obligatoire.");
        }
        if (type == null) {
            throw new ValidationException("Choisissez un type d'appareil.");
        }
        if (piece == null) {
            throw new ValidationException("Choisissez une pièce.");
        }
        double puissance = puissanceSaisie != null ? puissanceSaisie : type.getPuissanceParDefaut();
        if (puissance < 0 || puissance > 5000) {
            throw new ValidationException("La puissance doit être comprise entre 0 et 5000 W.");
        }
        return gestionDao.creerAppareil(nom.trim(), type.getId(), piece.getId(), puissance, essentiel);
    }

    /** RG8 : suppression d'un appareil. La confirmation est demandée par l'interface avant l'appel. */
    public void supprimerAppareil(Appareil appareil) {
        verifierAdmin();
        if (appareil == null) {
            throw new ValidationException("Choisissez un appareil à supprimer.");
        }
        gestionDao.supprimerAppareil(appareil.getId());
    }
}
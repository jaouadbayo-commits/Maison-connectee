package com.maison.dao;

import com.maison.model.Maison;
import com.maison.model.TypeAppareil;
import com.maison.service.ElementIntrouvableException;
import com.maison.service.MaisonException;
import com.maison.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** Créations, suppressions et listes de référence pour les maisons, pièces et appareils (RF6 à RF9). */
public class GestionDao {

    private static final String SQL_MAISONS =
            "SELECT id, nom, adresse, id_proprietaire, seuil_journalier_kwh FROM maison ORDER BY id";

    private static final String SQL_TYPES =
            "SELECT id, libelle, puissance_par_defaut, essentiel FROM type_appareil ORDER BY id";

    private static final String SQL_SUPPRIMER_APPAREIL =
            "DELETE FROM appareil WHERE id = ?";

    public int creerMaison(String nom, String adresse, int idProprietaire) {
        return inserer("INSERT INTO maison (nom, adresse, id_proprietaire, seuil_journalier_kwh) " +
                "VALUES (?, ?, ?, 20)", nom, adresse, idProprietaire);
    }

    public int creerPiece(String nom, String type, double surface, int idMaison) {
        return inserer("INSERT INTO piece (nom, type, surface, id_maison) VALUES (?, ?, ?, ?)",
                nom, type, surface, idMaison);
    }

    public int creerAppareil(String nom, int idType, int idPiece, double puissanceW, boolean essentiel) {
        return inserer("INSERT INTO appareil (nom, id_type, id_piece, puissance_w, etat, parametre, essentiel) " +
                "VALUES (?, ?, ?, ?, FALSE, 0, ?)", nom, idType, idPiece, puissanceW, essentiel);
    }

    /** Supprime un appareil. Les actions de scénarios et de règles qui le ciblent sont supprimées par cascade (RG8). */
    public void supprimerAppareil(int idAppareil) {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(SQL_SUPPRIMER_APPAREIL)) {
            ps.setInt(1, idAppareil);
            if (ps.executeUpdate() == 0) {
                throw new ElementIntrouvableException("Appareil introuvable : " + idAppareil);
            }
        } catch (SQLException e) {
            throw new MaisonException("Suppression de l'appareil impossible", e);
        }
    }

    public List<Maison> trouverMaisons() {
        List<Maison> maisons = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(SQL_MAISONS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                maisons.add(new Maison(
                        rs.getInt("id"),
                        rs.getString("nom"),
                        rs.getString("adresse"),
                        rs.getInt("id_proprietaire"),
                        rs.getDouble("seuil_journalier_kwh")));
            }
        } catch (SQLException e) {
            throw new MaisonException("Lecture des maisons impossible", e);
        }
        return maisons;
    }

    public List<TypeAppareil> trouverTypes() {
        List<TypeAppareil> types = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(SQL_TYPES);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                types.add(new TypeAppareil(
                        rs.getInt("id"),
                        rs.getString("libelle"),
                        rs.getDouble("puissance_par_defaut"),
                        rs.getBoolean("essentiel")));
            }
        } catch (SQLException e) {
            throw new MaisonException("Lecture des types d'appareils impossible", e);
        }
        return types;
    }

    /** Insère une ligne et renvoie la clé générée par la base. */
    private int inserer(String sql, Object... valeurs) {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            for (int i = 0; i < valeurs.length; i++) {
                ps.setObject(i + 1, valeurs[i]);
            }
            ps.executeUpdate();
            try (ResultSet cles = ps.getGeneratedKeys()) {
                cles.next();
                return cles.getInt(1);
            }
        } catch (SQLException e) {
            throw new MaisonException("Enregistrement impossible", e);
        }
    }
}
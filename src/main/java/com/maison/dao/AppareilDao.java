package com.maison.dao;

import com.maison.model.Appareil;
import com.maison.service.ElementIntrouvableException;
import com.maison.service.MaisonException;
import com.maison.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Accès à la table appareil (RF9, RF10, RF11). */
public class AppareilDao {

    private static final String COLONNES =
            "a.id, a.nom, a.id_type, a.id_piece, a.puissance_w, a.etat, a.parametre, a.essentiel ";

    private static final String SQL_PAR_PIECE =
            "SELECT " + COLONNES + "FROM appareil a WHERE a.id_piece = ? ORDER BY a.id";

    private static final String SQL_PAR_MAISON =
            "SELECT " + COLONNES + "FROM appareil a JOIN piece p ON p.id = a.id_piece " +
                    "WHERE p.id_maison = ? ORDER BY a.id";

    private static final String SQL_PAR_ID =
            "SELECT " + COLONNES + "FROM appareil a WHERE a.id = ?";

    private static final String SQL_MAJ_ETAT =
            "UPDATE appareil SET etat = ?, parametre = ? WHERE id = ?";

    private static final String SQL_PROPRIETAIRE =
            "SELECT m.id_proprietaire FROM appareil a " +
                    "JOIN piece p ON p.id = a.id_piece " +
                    "JOIN maison m ON m.id = p.id_maison " +
                    "WHERE a.id = ?";

    /** Appareils d'une pièce. */
    public List<Appareil> trouverParPiece(int idPiece) {
        return requeteListe(SQL_PAR_PIECE, idPiece);
    }

    /** Tous les appareils d'une maison (utilisé par le moteur de règles). */
    public List<Appareil> trouverParMaison(int idMaison) {
        return requeteListe(SQL_PAR_MAISON, idMaison);
    }

    /** Un appareil par son identifiant, ou un Optional vide. */
    public Optional<Appareil> trouverParId(int idAppareil) {
        List<Appareil> resultat = requeteListe(SQL_PAR_ID, idAppareil);
        return resultat.isEmpty() ? Optional.empty() : Optional.of(resultat.get(0));
    }

    /** Identifiant du résident propriétaire de l'appareil (RG2). */
    public Optional<Integer> trouverIdProprietaire(int idAppareil) {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(SQL_PROPRIETAIRE)) {
            ps.setInt(1, idAppareil);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(rs.getInt(1)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new MaisonException("Lecture du propriétaire impossible", e);
        }
    }

    /** Enregistre l'état et le paramètre d'un appareil (RF10). */
    public void mettreAJourEtatEtParametre(Appareil appareil) {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(SQL_MAJ_ETAT)) {
            ps.setBoolean(1, appareil.isEtat());
            ps.setDouble(2, appareil.getParametre());
            ps.setInt(3, appareil.getId());
            if (ps.executeUpdate() == 0) {
                throw new ElementIntrouvableException("Appareil introuvable : " + appareil.getId());
            }
        } catch (SQLException e) {
            throw new MaisonException("Mise à jour de l'appareil impossible", e);
        }
    }

    private List<Appareil> requeteListe(String sql, int parametre) {
        List<Appareil> appareils = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, parametre);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    appareils.add(new Appareil(
                            rs.getInt("id"),
                            rs.getString("nom"),
                            rs.getInt("id_type"),
                            rs.getInt("id_piece"),
                            rs.getDouble("puissance_w"),
                            rs.getBoolean("etat"),
                            rs.getDouble("parametre"),
                            rs.getBoolean("essentiel")));
                }
            }
        } catch (SQLException e) {
            throw new MaisonException("Lecture des appareils impossible", e);
        }
        return appareils;
    }
}
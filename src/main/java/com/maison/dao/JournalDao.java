package com.maison.dao;

import com.maison.model.Evenement;
import com.maison.service.MaisonException;
import com.maison.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Accès à la table journal (RF28 : journal d'événements, consultable et filtrable). */
public class JournalDao {

    private static final String SQL_INSERT =
            "INSERT INTO journal (id_utilisateur, id_maison, type_evenement, detail) VALUES (?, ?, ?, ?)";

    private static final String SQL_LISTE =
            "SELECT id, id_utilisateur, type_evenement, detail, date_heure FROM journal " +
                    "WHERE (? IS NULL OR type_evenement = ?) " +
                    "AND date_heure >= ? AND date_heure < ? " +
                    "ORDER BY date_heure DESC, id DESC LIMIT 500";

    /** Journal personnel : actions de l'utilisateur OU événements système de ses maisons (RG2). */
    private static final String SQL_LISTE_UTILISATEUR =
            "SELECT id, id_utilisateur, type_evenement, detail, date_heure FROM journal " +
                    "WHERE (id_utilisateur = ? OR (id_utilisateur IS NULL AND id_maison IN " +
                    "    (SELECT id FROM maison WHERE id_proprietaire = ?))) " +
                    "AND (? IS NULL OR type_evenement = ?) " +
                    "AND date_heure >= ? AND date_heure < ? " +
                    "ORDER BY date_heure DESC, id DESC LIMIT 500";

    /** Ajoute une ligne. idUtilisateur et idMaison peuvent être null. */
    public void ajouter(Integer idUtilisateur, Integer idMaison, String typeEvenement, String detail) {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(SQL_INSERT)) {
            if (idUtilisateur == null) {
                ps.setNull(1, Types.INTEGER);
            } else {
                ps.setInt(1, idUtilisateur);
            }
            if (idMaison == null) {
                ps.setNull(2, Types.INTEGER);
            } else {
                ps.setInt(2, idMaison);
            }
            ps.setString(3, typeEvenement);
            ps.setString(4, detail);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new MaisonException("Écriture dans le journal impossible", e);
        }
    }

    /** Événements filtrés par type (null = tous) et par période [debut, fin[. */
    public List<Evenement> rechercher(String type, LocalDateTime debut, LocalDateTime fin) {
        List<Evenement> liste = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(SQL_LISTE)) {
            ps.setString(1, type);
            ps.setString(2, type);
            ps.setTimestamp(3, Timestamp.valueOf(debut));
            ps.setTimestamp(4, Timestamp.valueOf(fin));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(lire(rs));
                }
            }
        } catch (SQLException e) {
            throw new MaisonException("Lecture du journal impossible", e);
        }
        return liste;
    }

    /** Journal d'un résident : ses actions et les événements système de ses maisons (RF28, RG2). */
    public List<Evenement> rechercherPourUtilisateur(int idUtilisateur, String type,
                                                     LocalDateTime debut, LocalDateTime fin) {
        List<Evenement> liste = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(SQL_LISTE_UTILISATEUR)) {
            ps.setInt(1, idUtilisateur);
            ps.setInt(2, idUtilisateur);
            ps.setString(3, type);
            ps.setString(4, type);
            ps.setTimestamp(5, Timestamp.valueOf(debut));
            ps.setTimestamp(6, Timestamp.valueOf(fin));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(lire(rs));
                }
            }
        } catch (SQLException e) {
            throw new MaisonException("Lecture du journal impossible", e);
        }
        return liste;
    }

    /** Transforme une ligne du journal en objet Evenement (id_utilisateur peut être NULL). */
    private Evenement lire(ResultSet rs) throws SQLException {
        Integer idUtil = rs.getInt("id_utilisateur");
        if (rs.wasNull()) {
            idUtil = null;
        }
        return new Evenement(
                rs.getLong("id"),
                idUtil,
                rs.getString("type_evenement"),
                rs.getString("detail"),
                rs.getTimestamp("date_heure").toLocalDateTime());
    }
}
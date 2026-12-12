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
            "INSERT INTO journal (id_utilisateur, type_evenement, detail) VALUES (?, ?, ?)";

    private static final String SQL_LISTE =
            "SELECT id, id_utilisateur, type_evenement, detail, date_heure FROM journal " +
                    "WHERE (? IS NULL OR type_evenement = ?) " +
                    "AND date_heure >= ? AND date_heure < ? " +
                    "ORDER BY date_heure DESC, id DESC LIMIT 500";

    private static final String SQL_LISTE_UTILISATEUR =
            "SELECT id, id_utilisateur, type_evenement, detail, date_heure FROM journal " +
                    "WHERE id_utilisateur = ? " +
                    "AND (? IS NULL OR type_evenement = ?) " +
                    "AND date_heure >= ? AND date_heure < ? " +
                    "ORDER BY date_heure DESC, id DESC LIMIT 500";

    /** Ajoute une ligne au journal. idUtilisateur peut être null pour un événement système. */
    public void ajouter(Integer idUtilisateur, String typeEvenement, String detail) {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(SQL_INSERT)) {
            if (idUtilisateur == null) {
                ps.setNull(1, Types.INTEGER);
            } else {
                ps.setInt(1, idUtilisateur);
            }
            ps.setString(2, typeEvenement);
            ps.setString(3, detail);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new MaisonException("Écriture dans le journal impossible", e);
        }
    }

    /**
     * Événements filtrés par type (null = tous) et par période [debut, fin[.
     * Limité à 500 lignes, les plus récentes d'abord.
     */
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

    /** Événements d'un utilisateur donné (RF28 : un résident ne voit que ses propres actions). */
    public List<Evenement> rechercherPourUtilisateur(int idUtilisateur, String type,
                                                     LocalDateTime debut, LocalDateTime fin) {
        List<Evenement> liste = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(SQL_LISTE_UTILISATEUR)) {
            ps.setInt(1, idUtilisateur);
            ps.setString(2, type);
            ps.setString(3, type);
            ps.setTimestamp(4, Timestamp.valueOf(debut));
            ps.setTimestamp(5, Timestamp.valueOf(fin));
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
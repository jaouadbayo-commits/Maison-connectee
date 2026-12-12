package com.maison.dao;

import com.maison.service.MaisonException;
import com.maison.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Lectures pour le tableau de bord (RF23, RF24). */
public class DashboardDao {

    /** Un relevé brut, utilisé pour calculer le coût selon l'heure (RG4). */
    public record Releve(LocalDateTime dateHeure, double kwh) {}

    private static final String SQL_PAR_PIECE =
            "SELECT piece, SUM(kwh) FROM v_conso_par_piece WHERE id_maison = ? GROUP BY piece ORDER BY 2 DESC";

    private static final String SQL_PAR_APPAREIL =
            "SELECT a.nom, SUM(r.kwh) FROM releve_consommation r " +
                    "JOIN appareil a ON a.id = r.id_appareil " +
                    "JOIN piece p ON p.id = a.id_piece " +
                    "WHERE p.id_maison = ? GROUP BY a.id, a.nom ORDER BY 2 DESC";

    private static final String SQL_PAR_JOUR =
            "SELECT DATE(r.date_heure), SUM(r.kwh) FROM releve_consommation r " +
                    "JOIN appareil a ON a.id = r.id_appareil " +
                    "JOIN piece p ON p.id = a.id_piece " +
                    "WHERE p.id_maison = ? GROUP BY DATE(r.date_heure) ORDER BY 1";

    private static final String SQL_RELEVES =
            "SELECT r.date_heure, r.kwh FROM releve_consommation r " +
                    "JOIN appareil a ON a.id = r.id_appareil " +
                    "JOIN piece p ON p.id = a.id_piece WHERE p.id_maison = ?";

    private static final String SQL_ACTIFS =
            "SELECT COUNT(*) FROM appareil a JOIN piece p ON p.id = a.id_piece " +
                    "WHERE p.id_maison = ? AND a.etat = TRUE";

    private static final String SQL_REGLES =
            "SELECT COUNT(*) FROM journal WHERE type_evenement = 'REGLE'";

    private static final String SQL_ALERTES =
            "SELECT message, date_heure FROM alerte WHERE id_maison = ? ORDER BY date_heure DESC LIMIT 5";

    public Map<String, Double> consoParPiece(int idMaison) {
        return groupes(SQL_PAR_PIECE, idMaison);
    }

    public Map<String, Double> consoParAppareil(int idMaison) {
        return groupes(SQL_PAR_APPAREIL, idMaison);
    }

    public Map<String, Double> consoParJour(int idMaison) {
        return groupes(SQL_PAR_JOUR, idMaison);
    }

    public List<Releve> trouverReleves(int idMaison) {
        List<Releve> releves = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(SQL_RELEVES)) {
            ps.setInt(1, idMaison);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    releves.add(new Releve(rs.getTimestamp(1).toLocalDateTime(), rs.getDouble(2)));
                }
            }
        } catch (SQLException e) {
            throw new MaisonException("Lecture des relevés impossible", e);
        }
        return releves;
    }

    public int appareilsActifs(int idMaison) {
        return compter(SQL_ACTIFS, idMaison);
    }

    public int reglesDeclenchees() {
        return compter(SQL_REGLES, null);
    }

    public List<String> alertesRecentes(int idMaison) {
        List<String> alertes = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(SQL_ALERTES)) {
            ps.setInt(1, idMaison);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    alertes.add(rs.getString(1) + " (" + rs.getTimestamp(2).toLocalDateTime() + ")");
                }
            }
        } catch (SQLException e) {
            throw new MaisonException("Lecture des alertes impossible", e);
        }
        return alertes;
    }

    /** Requête « clé, valeur » (libellé, total kWh), en gardant l'ordre renvoyé par SQL. */
    private Map<String, Double> groupes(String sql, int idMaison) {
        Map<String, Double> resultat = new LinkedHashMap<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, idMaison);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    resultat.put(rs.getString(1), rs.getDouble(2));
                }
            }
        } catch (SQLException e) {
            throw new MaisonException("Lecture des statistiques impossible", e);
        }
        return resultat;
    }

    /** Compte simple. Si idMaison est null, la requête ne prend pas de paramètre. */
    private int compter(String sql, Integer idMaison) {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            if (idMaison != null) {
                ps.setInt(1, idMaison);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new MaisonException("Lecture du compteur impossible", e);
        }
    }
}
package com.maison.dao;

import com.maison.service.MaisonException;
import com.maison.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Accès à la table releve_consommation (RF22, RF23). */
public class ReleveDao {

    private static final String SQL_INSERT =
            "INSERT INTO releve_consommation (id_appareil, date_heure, kwh) VALUES (?, ?, ?)";

    /** Consommation totale de la maison pour un jour donné, en kWh. */
    private static final String SQL_CONSO_JOUR =
            "SELECT COALESCE(SUM(r.kwh), 0) FROM releve_consommation r " +
                    "JOIN appareil a ON a.id = r.id_appareil " +
                    "JOIN piece p ON p.id = a.id_piece " +
                    "WHERE p.id_maison = ? AND DATE(r.date_heure) = ?";

    /** Enregistre un relevé pour un appareil à un instant donné (RF23). */
    public void ajouter(int idAppareil, LocalDateTime dateHeure, double kwh) {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(SQL_INSERT)) {
            ps.setInt(1, idAppareil);
            ps.setTimestamp(2, Timestamp.valueOf(dateHeure));
            ps.setDouble(3, kwh);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new MaisonException("Enregistrement du relevé impossible", e);
        }
    }

    /** Consommation cumulée de la maison pour une journée (utilisée par le plafond RG6). */
    public double consommationDuJour(int idMaison, LocalDate jour) {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(SQL_CONSO_JOUR)) {
            ps.setInt(1, idMaison);
            ps.setDate(2, java.sql.Date.valueOf(jour));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getDouble(1) : 0;
            }
        } catch (SQLException e) {
            throw new MaisonException("Lecture de la consommation impossible", e);
        }
    }
}
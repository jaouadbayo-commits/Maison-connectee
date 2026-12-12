package com.maison.dao;

import com.maison.service.MaisonException;
import com.maison.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/** Accès à la table alerte (RF17, RF24). */
public class AlerteDao {

    private static final String SQL_INSERT =
            "INSERT INTO alerte (id_maison, message) VALUES (?, ?)";

    /** Crée une alerte, datée de maintenant par la base. */
    public void creer(int idMaison, String message) {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(SQL_INSERT)) {
            ps.setInt(1, idMaison);
            ps.setString(2, message);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new MaisonException("Création de l'alerte impossible", e);
        }
    }
}
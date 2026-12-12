package com.maison.dao;

import com.maison.service.MaisonException;
import com.maison.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;

/** Accès à la table journal (RF28 : journal d'événements). */
public class JournalDao {

    private static final String SQL_INSERT =
            "INSERT INTO journal (id_utilisateur, type_evenement, detail) VALUES (?, ?, ?)";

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
}
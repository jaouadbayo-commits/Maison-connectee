package com.maison.dao;

import com.maison.model.Role;
import com.maison.model.Utilisateur;
import com.maison.service.MaisonException;
import com.maison.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

/** Accès à la table utilisateur (RF1 : connexion par e-mail). */
public class UtilisateurDao {

    private static final String SQL_PAR_EMAIL =
            "SELECT id, nom, prenom, email, mot_de_passe_hache, role " +
                    "FROM utilisateur WHERE email = ?";

    /** Retourne l'utilisateur ayant cet e-mail, ou un Optional vide. */
    public Optional<Utilisateur> trouverParEmail(String email) {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(SQL_PAR_EMAIL)) {

            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapper(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new MaisonException("Lecture de l'utilisateur impossible", e);
        }
    }

    /** Transforme une ligne de la table en objet Utilisateur. */
    private Utilisateur mapper(ResultSet rs) throws SQLException {
        return new Utilisateur(
                rs.getInt("id"),
                rs.getString("nom"),
                rs.getString("prenom"),
                rs.getString("email"),
                rs.getString("mot_de_passe_hache"),
                Role.valueOf(rs.getString("role")));
    }
}
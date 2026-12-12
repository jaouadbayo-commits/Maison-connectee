package com.maison.dao;

import com.maison.model.Role;
import com.maison.model.Utilisateur;
import com.maison.service.MaisonException;
import com.maison.service.ValidationException;
import com.maison.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Accès à la table utilisateur (RF1 : connexion, RF2 : création de comptes). */
public class UtilisateurDao {

    private static final String SQL_PAR_EMAIL =
            "SELECT id, nom, prenom, email, mot_de_passe_hache, role " +
                    "FROM utilisateur WHERE email = ?";

    private static final String SQL_INSERT =
            "INSERT INTO utilisateur (nom, prenom, email, mot_de_passe_hache, role) VALUES (?, ?, ?, ?, ?)";

    private static final String SQL_TOUS =
            "SELECT id, nom, prenom, email, mot_de_passe_hache, role FROM utilisateur ORDER BY id";

    private static final String SQL_COMPTE_RESIDENTS =
            "SELECT COUNT(*) FROM utilisateur WHERE role = 'RESIDENT'";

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

    /** Crée un compte. Le mot de passe est reçu haché : jamais en clair (RF3). */
    public void creer(String nom, String prenom, String email, String motDePasseHache, Role role) {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(SQL_INSERT)) {
            ps.setString(1, nom);
            ps.setString(2, prenom);
            ps.setString(3, email);
            ps.setString(4, motDePasseHache);
            ps.setString(5, role.name());
            ps.executeUpdate();
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) { // doublon sur l'e-mail (contrainte UNIQUE)
                throw new ValidationException("Cet e-mail existe déjà.");
            }
            throw new MaisonException("Création du compte impossible", e);
        }
    }

    public List<Utilisateur> trouverTous() {
        List<Utilisateur> liste = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(SQL_TOUS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                liste.add(mapper(rs));
            }
        } catch (SQLException e) {
            throw new MaisonException("Lecture des utilisateurs impossible", e);
        }
        return liste;
    }

    public int compterResidents() {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(SQL_COMPTE_RESIDENTS);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new MaisonException("Lecture des statistiques impossible", e);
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
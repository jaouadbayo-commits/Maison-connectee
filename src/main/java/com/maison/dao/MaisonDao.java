package com.maison.dao;

import com.maison.model.Maison;
import com.maison.service.MaisonException;
import com.maison.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Accès à la table maison (RF6 : CRUD des maisons, RG2 : confidentialité). */
public class MaisonDao {

    private static final String SQL_PAR_PROPRIETAIRE =
            "SELECT id, nom, adresse, id_proprietaire, seuil_journalier_kwh " +
                    "FROM maison WHERE id_proprietaire = ?";

    private static final String SQL_PAR_ID =
            "SELECT id, nom, adresse, id_proprietaire, seuil_journalier_kwh " +
                    "FROM maison WHERE id = ?";

    /** Maisons appartenant à un résident. Un résident ne voit que les siennes (RG2). */
    public List<Maison> trouverParProprietaire(int idProprietaire) {
        List<Maison> maisons = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(SQL_PAR_PROPRIETAIRE)) {

            ps.setInt(1, idProprietaire);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    maisons.add(mapper(rs));
                }
            }
        } catch (SQLException e) {
            throw new MaisonException("Lecture des maisons impossible", e);
        }
        return maisons;
    }

    /** Maison d'identifiant donné, ou un Optional vide. */
    public Optional<Maison> trouverParId(int id) {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(SQL_PAR_ID)) {

            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapper(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new MaisonException("Lecture de la maison impossible", e);
        }
    }

    private Maison mapper(ResultSet rs) throws SQLException {
        return new Maison(
                rs.getInt("id"),
                rs.getString("nom"),
                rs.getString("adresse"),
                rs.getInt("id_proprietaire"),
                rs.getDouble("seuil_journalier_kwh"));
    }
}
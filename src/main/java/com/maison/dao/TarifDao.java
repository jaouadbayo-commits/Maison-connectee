package com.maison.dao;

import com.maison.service.MaisonException;
import com.maison.util.DatabaseConnection;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** Accès à la table tarif (RG4 : heures pleines et heures creuses). */
public class TarifDao {

    /** Un tarif : libellé, prix au kWh et plage horaire. */
    public record Tarif(String libelle, double prixKwh, LocalTime debut, LocalTime fin) {}

    private static final String SQL_TOUS =
            "SELECT libelle, prix_kwh, heure_debut, heure_fin FROM tarif";

    public List<Tarif> trouverTous() {
        List<Tarif> tarifs = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(SQL_TOUS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                BigDecimal prix = rs.getBigDecimal("prix_kwh");
                tarifs.add(new Tarif(
                        rs.getString("libelle"),
                        prix.doubleValue(),
                        rs.getTime("heure_debut").toLocalTime(),
                        rs.getTime("heure_fin").toLocalTime()));
            }
        } catch (SQLException e) {
            throw new MaisonException("Lecture des tarifs impossible", e);
        }
        return tarifs;
    }
}
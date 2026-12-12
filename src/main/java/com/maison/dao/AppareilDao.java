package com.maison.dao;

import com.maison.model.Appareil;
import com.maison.service.ElementIntrouvableException;
import com.maison.service.MaisonException;
import com.maison.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Accès à la table appareil (RF9, RF10, RF11). */
public class AppareilDao {

    private static final String SQL_PAR_PIECE =
            "SELECT id, nom, id_type, id_piece, puissance_w, etat, parametre, essentiel " +
                    "FROM appareil WHERE id_piece = ? ORDER BY id";

    private static final String SQL_MAJ_ETAT =
            "UPDATE appareil SET etat = ?, parametre = ? WHERE id = ?";

    /** Appareils d'une pièce. */
    public List<Appareil> trouverParPiece(int idPiece) {
        List<Appareil> appareils = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(SQL_PAR_PIECE)) {

            ps.setInt(1, idPiece);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    appareils.add(new Appareil(
                            rs.getInt("id"),
                            rs.getString("nom"),
                            rs.getInt("id_type"),
                            rs.getInt("id_piece"),
                            rs.getDouble("puissance_w"),
                            rs.getBoolean("etat"),
                            rs.getDouble("parametre"),
                            rs.getBoolean("essentiel")));
                }
            }
        } catch (SQLException e) {
            throw new MaisonException("Lecture des appareils impossible", e);
        }
        return appareils;
    }

    /** Enregistre l'état et le paramètre d'un appareil (RF10). */
    public void mettreAJourEtatEtParametre(Appareil appareil) {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(SQL_MAJ_ETAT)) {

            ps.setBoolean(1, appareil.isEtat());
            ps.setDouble(2, appareil.getParametre());
            ps.setInt(3, appareil.getId());

            if (ps.executeUpdate() == 0) {
                throw new ElementIntrouvableException("Appareil introuvable : " + appareil.getId());
            }
        } catch (SQLException e) {
            throw new MaisonException("Mise à jour de l'appareil impossible", e);
        }
    }
}
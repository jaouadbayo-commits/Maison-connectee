package com.maison.dao;

import com.maison.model.Piece;
import com.maison.service.MaisonException;
import com.maison.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Accès à la table piece (RF7). */
public class PieceDao {

    private static final String SQL_PAR_MAISON =
            "SELECT id, nom, type, surface, id_maison FROM piece WHERE id_maison = ? ORDER BY id";

    /** Pièces d'une maison, dans l'ordre de création. */
    public List<Piece> trouverParMaison(int idMaison) {
        List<Piece> pieces = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(SQL_PAR_MAISON)) {

            ps.setInt(1, idMaison);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    pieces.add(new Piece(
                            rs.getInt("id"),
                            rs.getString("nom"),
                            rs.getString("type"),
                            rs.getDouble("surface"),
                            rs.getInt("id_maison")));
                }
            }
        } catch (SQLException e) {
            throw new MaisonException("Lecture des pièces impossible", e);
        }
        return pieces;
    }
}
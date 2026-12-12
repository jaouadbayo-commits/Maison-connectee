package com.maison.dao;

import com.maison.model.Action;
import com.maison.model.Condition;
import com.maison.model.Operateur;
import com.maison.model.Regle;
import com.maison.model.TypeCondition;
import com.maison.service.MaisonException;
import com.maison.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;

/** Accès aux tables regle, condition_regle et action_regle (RF15 à RF18). */
public class RegleDao {

    private static final String SQL_REGLES =
            "SELECT id, nom, id_maison, priorite, active, delai_min_secondes " +
                    "FROM regle WHERE id_maison = ? AND active = TRUE ORDER BY id";

    private static final String SQL_CONDITIONS =
            "SELECT c.id, c.id_regle, c.type, c.operateur, c.valeur " +
                    "FROM condition_regle c JOIN regle r ON r.id = c.id_regle " +
                    "WHERE r.id_maison = ? ORDER BY c.id";

    private static final String SQL_ACTIONS =
            "SELECT a.id, a.id_regle, a.id_appareil, a.id_scenario, a.etat_cible, a.parametre_cible " +
                    "FROM action_regle a JOIN regle r ON r.id = a.id_regle " +
                    "WHERE r.id_maison = ? ORDER BY a.id";

    /**
     * Règles actives d'une maison, avec leurs conditions et actions chargées.
     * Trois requêtes simples plutôt qu'une jointure, pour éviter les doublons à assembler.
     */
    public List<Regle> trouverActivesParMaison(int idMaison) {
        Map<Integer, Regle> regles = new HashMap<>();
        List<Regle> ordre = new ArrayList<>();

        try (Connection c = DatabaseConnection.getConnection()) {

            try (PreparedStatement ps = c.prepareStatement(SQL_REGLES)) {
                ps.setInt(1, idMaison);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Regle r = new Regle(
                                rs.getInt("id"),
                                rs.getString("nom"),
                                rs.getInt("id_maison"),
                                rs.getInt("priorite"),
                                rs.getBoolean("active"),
                                rs.getInt("delai_min_secondes"));
                        regles.put(r.getId(), r);
                        ordre.add(r);
                    }
                }
            }

            try (PreparedStatement ps = c.prepareStatement(SQL_CONDITIONS)) {
                ps.setInt(1, idMaison);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Regle r = regles.get(rs.getInt("id_regle"));
                        if (r != null) {
                            r.getConditions().add(new Condition(
                                    rs.getInt("id"),
                                    rs.getInt("id_regle"),
                                    TypeCondition.valueOf(rs.getString("type")),
                                    Operateur.depuisSymbole(rs.getString("operateur")),
                                    rs.getString("valeur")));
                        }
                    }
                }
            }

            try (PreparedStatement ps = c.prepareStatement(SQL_ACTIONS)) {
                ps.setInt(1, idMaison);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Regle r = regles.get(rs.getInt("id_regle"));
                        if (r != null) {
                            int idAppareil = rs.getInt("id_appareil");
                            Integer appareil = rs.wasNull() ? null : idAppareil;
                            int idScenario = rs.getInt("id_scenario");
                            Integer scenario = rs.wasNull() ? null : idScenario;
                            r.getActions().add(new Action(
                                    rs.getInt("id"),
                                    rs.getInt("id_regle"),
                                    appareil,
                                    scenario,
                                    rs.getBoolean("etat_cible"),
                                    rs.getDouble("parametre_cible")));
                        }
                    }
                }
            }

        } catch (SQLException e) {
            throw new MaisonException("Lecture des règles impossible", e);
        }
        return ordre;
    }
}
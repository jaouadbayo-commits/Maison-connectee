package com.maison.dao;

import com.maison.model.ActionScenario;
import com.maison.model.Scenario;
import com.maison.service.MaisonException;
import com.maison.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Accès aux tables scenario et action_scenario (RF12 à RF14). */
public class ScenarioDao {

    private static final String SQL_PAR_MAISON =
            "SELECT id, nom, description, id_maison FROM scenario WHERE id_maison = ? ORDER BY id";

    private static final String SQL_ACTIONS =
            "SELECT id, id_scenario, id_appareil, etat_cible, parametre_cible " +
                    "FROM action_scenario WHERE id_scenario = ?";

    private static final String SQL_MAJ_APPAREIL =
            "UPDATE appareil SET etat = ?, parametre = ? WHERE id = ?";

    /** Scénarios d'une maison. */
    public List<Scenario> trouverParMaison(int idMaison) {
        List<Scenario> scenarios = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(SQL_PAR_MAISON)) {

            ps.setInt(1, idMaison);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    scenarios.add(new Scenario(
                            rs.getInt("id"),
                            rs.getString("nom"),
                            rs.getString("description"),
                            rs.getInt("id_maison")));
                }
            }
        } catch (SQLException e) {
            throw new MaisonException("Lecture des scénarios impossible", e);
        }
        return scenarios;
    }

    /** Actions définies par un scénario. */
    public List<ActionScenario> trouverActions(int idScenario) {
        List<ActionScenario> actions = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(SQL_ACTIONS)) {

            ps.setInt(1, idScenario);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    actions.add(new ActionScenario(
                            rs.getInt("id"),
                            rs.getInt("id_scenario"),
                            rs.getInt("id_appareil"),
                            rs.getBoolean("etat_cible"),
                            rs.getDouble("parametre_cible")));
                }
            }
        } catch (SQLException e) {
            throw new MaisonException("Lecture des actions impossible", e);
        }
        return actions;
    }

    /** Applique toutes les actions dans une seule transaction : tout ou rien. */
    public void appliquerActions(List<ActionScenario> actions) {
        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try (PreparedStatement ps = c.prepareStatement(SQL_MAJ_APPAREIL)) {
                for (ActionScenario a : actions) {
                    ps.setBoolean(1, a.isEtatCible());
                    ps.setDouble(2, a.getParametreCible());
                    ps.setInt(3, a.getIdAppareil());
                    ps.addBatch();
                }
                ps.executeBatch();
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new MaisonException("Application du scénario impossible", e);
        }
    }
}
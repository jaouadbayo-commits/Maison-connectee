package com.maison.service;

import com.maison.dao.JournalDao;
import com.maison.dao.MaisonDao;
import com.maison.dao.ScenarioDao;
import com.maison.model.ActionScenario;
import com.maison.model.Role;
import com.maison.model.Scenario;
import com.maison.model.Utilisateur;
import com.maison.util.Session;

import java.util.List;

/** Activation d'un scénario (RF14, RG2 pour l'interface, RF17 pour les règles). */
public class ScenarioService {

    private final ScenarioDao scenarioDao = new ScenarioDao();
    private final MaisonDao maisonDao = new MaisonDao();
    private final JournalDao journalDao = new JournalDao();

    /** Activation manuelle par un utilisateur connecté, avec contrôle de la maison (RG2). */
    public void activer(Scenario scenario) {
        Utilisateur utilisateur = Session.getUtilisateur();
        if (utilisateur == null) {
            throw new AccesRefuseException("Vous devez être connecté pour activer un scénario.");
        }

        if (utilisateur.getRole() != Role.ADMIN) {
            int proprietaire = maisonDao.trouverParId(scenario.getIdMaison())
                    .orElseThrow(() -> new ElementIntrouvableException("Maison introuvable."))
                    .getIdProprietaire();
            if (proprietaire != utilisateur.getId()) {
                throw new AccesRefuseException("Ce scénario n'appartient pas à votre maison.");
            }
        }

        List<ActionScenario> actions = scenarioDao.trouverActions(scenario.getId());
        scenarioDao.appliquerActions(actions);
        journalDao.ajouter(utilisateur.getId(), scenario.getIdMaison(), "SCENARIO",
                "Scénario « " + scenario.getNom() + " » activé (" + actions.size() + " actions)");
    }

    /** Activation par une règle d'automatisation : pas de session, donc pas de contrôle utilisateur. */
    public void activerParId(int idScenario, int idMaison) {
        List<ActionScenario> actions = scenarioDao.trouverActions(idScenario);
        scenarioDao.appliquerActions(actions);
        journalDao.ajouter(null, idMaison, "SCENARIO",
                "Scénario n° " + idScenario + " activé par une règle (" + actions.size() + " actions)");
    }
}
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

/** Activation d'un scénario en un clic (RF14, RG2). */
public class ScenarioService {

    private final ScenarioDao scenarioDao = new ScenarioDao();
    private final MaisonDao maisonDao = new MaisonDao();
    private final JournalDao journalDao = new JournalDao();

    public void activer(Scenario scenario) {
        Utilisateur utilisateur = Session.getUtilisateur();
        if (utilisateur == null) {
            throw new AccesRefuseException("Vous devez être connecté pour activer un scénario.");
        }

        // RG2 : un résident ne peut activer que les scénarios de sa maison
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

        journalDao.ajouter(utilisateur.getId(), "SCENARIO",
                "Scénario « " + scenario.getNom() + " » activé (" + actions.size() + " actions)");
    }
}
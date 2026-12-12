package com.maison.service;

import com.maison.dao.AlerteDao;
import com.maison.dao.AppareilDao;
import com.maison.dao.JournalDao;
import com.maison.dao.MaisonDao;
import com.maison.dao.ReleveDao;
import com.maison.dao.RegleDao;
import com.maison.model.Action;
import com.maison.model.Appareil;
import com.maison.model.Maison;
import com.maison.model.Regle;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Orchestration à chaque tick de simulation (RF22, RG5, RG6, RG9).
 * S'exécute dans le thread de simulation, jamais dans le thread JavaFX.
 */
public class MoteurService {

    private final RegleDao regleDao = new RegleDao();
    private final RegleService regleService = new RegleService();
    private final ResolutionService resolutionService = new ResolutionService();
    private final AppareilDao appareilDao = new AppareilDao();
    private final ReleveDao releveDao = new ReleveDao();
    private final MaisonDao maisonDao = new MaisonDao();
    private final JournalDao journalDao = new JournalDao();
    private final AlerteDao alerteDao = new AlerteDao();
    private final ScenarioService scenarioService = new ScenarioService();

    /** RG6 : plafond déjà signalé, par maison et par jour, pour ne créer qu'une alerte par jour. */
    private final Set<String> plafondsSignales = new HashSet<>();

    /** Compte rendu d'un tick, utile pour les tests et l'affichage. */
    public record BilanTick(int reglesDeclenchees, int actionsAppliquees, int conflits, boolean plafondAtteint) {}

    /**
     * Traite un tick pour une maison.
     * @param idMaison         identifiant de la maison simulée
     * @param etat             état des capteurs produit par SimulationService
     * @param intervalleHeures durée du tick en heures simulées (pour calculer les kWh)
     */
    public synchronized BilanTick traiterTick(int idMaison, SimulationService.Etat etat, double intervalleHeures) {
        LocalDateTime maintenant = etat.heure();
        LocalDate jour = maintenant.toLocalDate();

        // 1. Consommation du jour, pour la condition CONSOMMATION et le plafond RG6
        double conso = releveDao.consommationDuJour(idMaison, jour);

        // 2. Évaluation des règles actives (RF16)
        List<Regle> regles = regleDao.trouverActivesParMaison(idMaison);
        List<Regle> declenchees = new ArrayList<>();
        for (Regle r : regles) {
            if (regleService.conditionsVraies(r, etat, conso)) {
                declenchees.add(r);
            }
        }

        // 3. Résolution des conflits (RG5) et anti-boucle (RG9)
        ResolutionService.Resultat resultat = resolutionService.resoudre(declenchees, maintenant);

        // 4. Application des actions retenues
        int appliquees = 0;
        for (Action action : resultat.aExecuter()) {
            if (action.getIdAppareil() != null) {
                appliquerSurAppareil(action);
                appliquees++;
            } else if (action.getIdScenario() != null) {
                scenarioService.activerParId(action.getIdScenario(), idMaison);
                appliquees++;
            }
        }

        for (String conflit : resultat.conflits()) {
            journalDao.ajouter(null, idMaison, "CONFLIT", conflit);
        }
        for (Regle r : declenchees) {
            journalDao.ajouter(null, idMaison, "REGLE", "Règle « " + r.getNom() + " » déclenchée");
        }

        // 5. Relevés de consommation des appareils allumés (RF22, RF23)
        enregistrerReleves(idMaison, maintenant, intervalleHeures);

        // 6. Plafond de consommation (RG6)
        boolean plafond = appliquerPlafond(idMaison, jour);

        return new BilanTick(declenchees.size(), appliquees, resultat.conflits().size(), plafond);
    }

    /** Met à jour un appareil ciblé par une action de règle. */
    private void appliquerSurAppareil(Action action) {
        Appareil actuel = appareilDao.trouverParId(action.getIdAppareil())
                .orElseThrow(() -> new ElementIntrouvableException(
                        "Appareil introuvable : " + action.getIdAppareil()));
        appareilDao.mettreAJourEtatEtParametre(new Appareil(
                actuel.getId(), actuel.getNom(), actuel.getIdType(), actuel.getIdPiece(),
                actuel.getPuissanceW(), action.isEtatCible(), action.getParametreCible(),
                actuel.isEssentiel()));
    }

    /** Un relevé par appareil allumé : kWh = puissance (kW) × durée (h), RG3. */
    private void enregistrerReleves(int idMaison, LocalDateTime maintenant, double intervalleHeures) {
        for (Appareil a : appareilDao.trouverParMaison(idMaison)) {
            if (a.isEtat()) {
                releveDao.ajouter(a.getId(), maintenant, a.getPuissanceKw() * intervalleHeures);
            }
        }
    }

    /**
     * RG6 : si la consommation du jour dépasse le seuil, éteint les appareils non essentiels
     * et crée une alerte, une seule fois par jour. Retourne true si le plafond est atteint.
     */
    private boolean appliquerPlafond(int idMaison, LocalDate jour) {
        Maison maison = maisonDao.trouverParId(idMaison).orElse(null);
        if (maison == null) {
            return false;
        }
        double conso = releveDao.consommationDuJour(idMaison, jour);
        if (conso <= maison.getSeuilJournalierKwh()) {
            return false;
        }

        // Le plafond n'est traité qu'une fois par maison et par jour
        String cle = idMaison + "|" + jour;
        if (!plafondsSignales.add(cle)) {
            return true;
        }

        for (Appareil a : appareilDao.trouverParMaison(idMaison)) {
            if (a.isEtat() && !a.isEssentiel()) {
                appareilDao.mettreAJourEtatEtParametre(new Appareil(
                        a.getId(), a.getNom(), a.getIdType(), a.getIdPiece(),
                        a.getPuissanceW(), false, a.getParametre(), a.isEssentiel()));
            }
        }
        alerteDao.creer(idMaison, "Seuil journalier de " + maison.getSeuilJournalierKwh()
                + " kWh dépassé : appareils non essentiels éteints.");
        journalDao.ajouter(null, idMaison, "ALERTE",
                "Plafond de consommation atteint pour la maison " + idMaison);
        return true;
    }
}
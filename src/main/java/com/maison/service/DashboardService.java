package com.maison.service;

import com.maison.dao.DashboardDao;
import com.maison.dao.MaisonDao;
import com.maison.model.Role;
import com.maison.model.Utilisateur;
import com.maison.util.Session;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** Calcul des statistiques du tableau de bord (RF23, RF24, RG3, RG4). */
public class DashboardService {

    /** Valeurs de test en DH par kWh : à vérifier avec le tarif officiel. */
    private static final double PRIX_HEURES_PLEINES = 1.20;
    private static final double PRIX_HEURES_CREUSES = 0.90;

    private final DashboardDao dashboardDao = new DashboardDao();
    private final MaisonDao maisonDao = new MaisonDao();

    /** Données prêtes à afficher. */
    public record Tableau(
            Map<String, Double> parPiece,
            Map<String, Double> parAppareil,
            Map<String, Double> parJour,
            int appareilsActifs,
            int reglesDeclenchees,
            List<String> alertes,
            double coutEstime) {}

    public Tableau charger(int idMaison) {
        Utilisateur utilisateur = Session.getUtilisateur();
        if (utilisateur == null) {
            throw new AccesRefuseException("Vous devez être connecté.");
        }

        // RG2 : un résident ne voit que les statistiques de sa maison
        if (utilisateur.getRole() != Role.ADMIN) {
            int proprietaire = maisonDao.trouverParId(idMaison)
                    .orElseThrow(() -> new ElementIntrouvableException("Maison introuvable."))
                    .getIdProprietaire();
            if (proprietaire != utilisateur.getId()) {
                throw new AccesRefuseException("Cette maison ne vous appartient pas.");
            }
        }

        List<DashboardDao.Releve> releves = dashboardDao.trouverReleves(idMaison);
        double cout = 0;
        for (DashboardDao.Releve r : releves) {
            double prix = estHeureCreuse(r.dateHeure()) ? PRIX_HEURES_CREUSES : PRIX_HEURES_PLEINES;
            cout += r.kwh() * prix;
        }

        return new Tableau(
                dashboardDao.consoParPiece(idMaison),
                dashboardDao.consoParAppareil(idMaison),
                dashboardDao.consoParJour(idMaison),
                dashboardDao.appareilsActifs(idMaison),
                dashboardDao.reglesDeclenchees(),
                dashboardDao.alertesRecentes(idMaison),
                cout);
    }

    /** Heures creuses supposées : de 22h à 6h. */
    static boolean estHeureCreuse(LocalDateTime t) {
        int heure = t.getHour();
        return heure >= 22 || heure < 6;
    }
}
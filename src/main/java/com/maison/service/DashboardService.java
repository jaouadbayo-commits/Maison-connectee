package com.maison.service;

import com.maison.dao.DashboardDao;
import com.maison.dao.MaisonDao;
import com.maison.dao.TarifDao;
import com.maison.dao.TarifDao.Tarif;
import com.maison.model.Role;
import com.maison.model.Utilisateur;
import com.maison.util.Session;

import java.time.LocalTime;
import java.util.List;
import java.util.Map;

/** Calcul des statistiques du tableau de bord (RF23, RF24, RG3, RG4). */
public class DashboardService {

    private final DashboardDao dashboardDao = new DashboardDao();
    private final MaisonDao maisonDao = new MaisonDao();
    private final TarifDao tarifDao = new TarifDao();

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

        // RG4 : le coût se calcule avec les tarifs enregistrés en base
        List<Tarif> tarifs = tarifDao.trouverTous();
        List<DashboardDao.Releve> releves = dashboardDao.trouverReleves(idMaison);
        double cout = 0;
        for (DashboardDao.Releve r : releves) {
            cout += r.kwh() * prixPour(r.dateHeure().toLocalTime(), tarifs);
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

    /** RG4 : prix applicable à une heure donnée. La plage peut traverser minuit (22h–6h). */
    static double prixPour(LocalTime heure, List<Tarif> tarifs) {
        for (Tarif t : tarifs) {
            boolean dedans = t.debut().isBefore(t.fin())
                    ? !heure.isBefore(t.debut()) && heure.isBefore(t.fin())
                    : !heure.isBefore(t.debut()) || heure.isBefore(t.fin());
            if (dedans) {
                return t.prixKwh();
            }
        }
        throw new IllegalStateException("Aucun tarif ne couvre l'heure " + heure);
    }
}
package com.maison.service;

import com.maison.dao.AppareilDao;
import com.maison.dao.JournalDao;
import com.maison.model.Appareil;
import com.maison.model.Utilisateur;
import com.maison.util.Session;

/** Logique de commande des appareils (RF10, RG7). */
public class CommandeService {

    /** Identifiant du type « Thermostat » dans la table type_appareil. */
    private static final int ID_TYPE_THERMOSTAT = 2;

    private final AppareilDao appareilDao = new AppareilDao();
    private final JournalDao journalDao = new JournalDao();

    /** Applique l'état et le paramètre demandés, puis les enregistre dans la base et le journal. */
    public Appareil commander(Appareil appareil, boolean etat, double parametre) {
        Utilisateur utilisateur = Session.getUtilisateur();
        if (utilisateur == null) {
            throw new AccesRefuseException("Vous devez être connecté pour commander un appareil.");
        }

        verifierParametre(appareil, parametre);

        Appareil miseAJour = new Appareil(
                appareil.getId(),
                appareil.getNom(),
                appareil.getIdType(),
                appareil.getIdPiece(),
                appareil.getPuissanceW(),
                etat,
                parametre,
                appareil.isEssentiel());

        appareilDao.mettreAJourEtatEtParametre(miseAJour);

        String action = etat ? "Allumage" : "Extinction";
        journalDao.ajouter(utilisateur.getId(), null, "COMMANDE",
                action + " de « " + appareil.getNom() + " » (paramètre " + parametre + ")");

        return miseAJour;
    }

    /** RG7 : un thermostat doit rester entre 10 et 30 °C, les autres paramètres entre 0 et 100. */
    private void verifierParametre(Appareil appareil, double parametre) {
        if (appareil.getIdType() == ID_TYPE_THERMOSTAT) {
            if (parametre < 10 || parametre > 30) {
                throw new ValidationException("Le thermostat doit être réglé entre 10 et 30 °C.");
            }
        } else if (parametre < 0 || parametre > 100) {
            throw new ValidationException("Le paramètre doit être compris entre 0 et 100.");
        }
    }
}
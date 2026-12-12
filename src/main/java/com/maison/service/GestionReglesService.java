package com.maison.service;

import com.maison.dao.AppareilDao;
import com.maison.dao.RegleDao;
import com.maison.model.Action;
import com.maison.model.Condition;
import com.maison.model.Operateur;
import com.maison.model.TypeCondition;
import com.maison.model.Utilisateur;
import com.maison.util.Session;

import java.time.LocalTime;
import java.time.format.DateTimeParseException;

/** Création et activation des règles par le résident (RF15, RF17, RF18, RG7). */
public class GestionReglesService {

    /** Identifiant du type « Thermostat » dans la table type_appareil. */
    private static final int ID_TYPE_THERMOSTAT = 2;

    private final RegleDao regleDao = new RegleDao();
    private final AppareilDao appareilDao = new AppareilDao();

    /**
     * Crée une règle « SI condition ALORS action ».
     * RG7 : l'appareil ciblé doit exister, les valeurs doivent être dans les limites,
     * et un thermostat ne peut être réglé qu'entre 10 et 30 °C.
     */
    public int creer(String nom, int idMaison, int priorite, int delaiSecondes,
                     TypeCondition type, Operateur operateur, String valeur,
                     Integer idAppareil, boolean etatCible, double parametreCible) {
        Utilisateur utilisateur = Session.getUtilisateur();
        if (utilisateur == null) {
            throw new AccesRefuseException("Vous devez être connecté.");
        }
        if (nom == null || nom.isBlank()) {
            throw new ValidationException("Le nom de la règle est obligatoire.");
        }
        if (priorite < 1 || priorite > 10) {
            throw new ValidationException("La priorité doit être comprise entre 1 et 10.");
        }
        if (delaiSecondes < 0) {
            throw new ValidationException("Le délai minimal ne peut pas être négatif.");
        }
        validerValeurCondition(type, valeur);

        if (idAppareil == null) {
            throw new ValidationException("Choisissez un appareil à commander.");
        }
        if (parametreCible < 0 || parametreCible > 100) {
            throw new ValidationException("Le paramètre de l'action doit être compris entre 0 et 100.");
        }

        // RG7 : un thermostat doit être réglé entre 10 et 30 °C
        var appareil = appareilDao.trouverParId(idAppareil)
                .orElseThrow(() -> new ElementIntrouvableException("Appareil introuvable."));
        if (appareil.getIdType() == ID_TYPE_THERMOSTAT && (parametreCible < 10 || parametreCible > 30)) {
            throw new ValidationException("Un thermostat doit être réglé entre 10 et 30 °C.");
        }

        Action action = new Action(0, 0, idAppareil, null, etatCible, parametreCible);
        Condition condition = new Condition(0, 0, type, operateur, valeur.trim());
        return regleDao.creer(nom.trim(), idMaison, priorite, delaiSecondes, condition, action);
    }

    public void activer(int idRegle, boolean active) {
        if (Session.getUtilisateur() == null) {
            throw new AccesRefuseException("Vous devez être connecté.");
        }
        regleDao.changerActive(idRegle, active);
    }

    /** Valide la valeur selon le type de condition (format attendu par l'évaluateur). */
    private void validerValeurCondition(TypeCondition type, String valeur) {
        if (valeur == null || valeur.isBlank()) {
            throw new ValidationException("La valeur de la condition est obligatoire.");
        }
        try {
            switch (type) {
                case HEURE -> LocalTime.parse(valeur.trim());
                case TEMPERATURE -> {
                    double t = Double.parseDouble(valeur.trim().replace(',', '.'));
                    if (t < -20 || t > 50) {
                        throw new ValidationException("La température doit être comprise entre -20 et 50 °C.");
                    }
                }
                case LUMINOSITE -> {
                    double l = Double.parseDouble(valeur.trim().replace(',', '.'));
                    if (l < 0 || l > 100) {
                        throw new ValidationException("La luminosité doit être comprise entre 0 et 100.");
                    }
                }
                case CONSOMMATION -> {
                    double k = Double.parseDouble(valeur.trim().replace(',', '.'));
                    if (k < 0) {
                        throw new ValidationException("Le seuil de consommation ne peut pas être négatif.");
                    }
                }
            }
        } catch (DateTimeParseException | NumberFormatException e) {
            throw new ValidationException("Valeur incorrecte pour le type " + type + " : « " + valeur + " ».");
        }
    }
}
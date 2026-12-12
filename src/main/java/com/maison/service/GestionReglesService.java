package com.maison.service;

import com.maison.dao.RegleDao;
import com.maison.model.Action;
import com.maison.model.Condition;
import com.maison.model.Operateur;
import com.maison.model.Role;
import com.maison.model.TypeCondition;
import com.maison.model.Utilisateur;
import com.maison.util.Session;

/** Création et activation des règles par le résident (RF15, RF17, RF18, RG7). */
public class GestionReglesService {

    private final RegleDao regleDao = new RegleDao();

    /**
     * Crée une règle « SI condition ALORS action ».
     * RG7 : l'appareil ciblé doit appartenir à la maison, et les valeurs doivent être dans les limites.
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

        Action action = new Action(0, 0, idAppareil, null, etatCible, parametreCible);
        if (idAppareil == null) {
            throw new ValidationException("Choisissez un appareil à commander.");
        }
        if (action.getParametreCible() < 0 || action.getParametreCible() > 100) {
            throw new ValidationException("Le paramètre de l'action doit être compris entre 0 et 100.");
        }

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
                case HEURE -> java.time.LocalTime.parse(valeur.trim());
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
        } catch (java.time.format.DateTimeParseException | NumberFormatException e) {
            throw new ValidationException("Valeur incorrecte pour le type " + type + " : « " + valeur + " ».");
        }
    }
}
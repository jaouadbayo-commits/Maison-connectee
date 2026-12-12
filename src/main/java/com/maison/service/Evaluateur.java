package com.maison.service;

import com.maison.model.Condition;
import com.maison.model.Operateur;
import com.maison.model.TypeCondition;

import java.time.LocalTime;

/** Évalue une condition de règle à partir de l'état des capteurs (RF16). */
public final class Evaluateur {

    private Evaluateur() {
    }

    /**
     * @param condition   la condition à vérifier
     * @param etat        état des capteurs (température, luminosité, heure)
     * @param conso       consommation journalière en kWh (pour le type CONSOMMATION)
     * @param etatAppareil état allumé ou éteint de l'appareil ciblé (pour le type ETAT)
     */
    public static boolean evaluer(Condition condition, SimulationService.Etat etat, double conso) {
        TypeCondition type = condition.getType();
        Operateur op = condition.getOperateur();

        switch (type) {
            case TEMPERATURE:
                return comparer(etat.temperatureExterieure(), op, Double.parseDouble(condition.getValeur()));
            case LUMINOSITE:
                return comparer(etat.luminosite(), op, Double.parseDouble(condition.getValeur()));
            case CONSOMMATION:
                return comparer(conso, op, Double.parseDouble(condition.getValeur()));
            case HEURE:
                return comparerHeure(etat.heure().toLocalTime(), op, LocalTime.parse(condition.getValeur()));
            default:
                throw new IllegalStateException("Type de condition inconnu : " + type);
        }
    }

    private static boolean comparer(double valeur, Operateur op, double cible) {
        return switch (op) {
            case INFERIEUR -> valeur < cible;
            case INFERIEUR_EGAL -> valeur <= cible;
            case SUPERIEUR -> valeur > cible;
            case SUPERIEUR_EGAL -> valeur >= cible;
            case EGAL -> Double.compare(valeur, cible) == 0;
            case DIFFERENT -> Double.compare(valeur, cible) != 0;
        };
    }

    private static boolean comparerHeure(LocalTime heure, Operateur op, LocalTime cible) {
        int c = heure.compareTo(cible);
        return switch (op) {
            case INFERIEUR -> c < 0;
            case INFERIEUR_EGAL -> c <= 0;
            case SUPERIEUR -> c > 0;
            case SUPERIEUR_EGAL -> c >= 0;
            case EGAL -> c == 0;
            case DIFFERENT -> c != 0;
        };
    }
}
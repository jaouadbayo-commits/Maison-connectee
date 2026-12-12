package com.maison.service;

import com.maison.model.Condition;
import com.maison.model.Regle;

import java.util.List;

/** Détermine quelles règles sont déclenchables à partir de l'état des capteurs (RF16, RF18). */
public class RegleService {

    /** Une règle est vraie si elle est active et que toutes ses conditions sont vraies (ET). */
    public boolean conditionsVraies(Regle regle, SimulationService.Etat etat, double conso) {
        if (!regle.isActive()) {
            return false;
        }
        List<Condition> conditions = regle.getConditions();
        if (conditions.isEmpty()) {
            return false; // une règle sans condition ne se déclenche jamais
        }
        for (Condition c : conditions) {
            if (!Evaluateur.evaluer(c, etat, conso)) {
                return false;
            }
        }
        return true;
    }
}
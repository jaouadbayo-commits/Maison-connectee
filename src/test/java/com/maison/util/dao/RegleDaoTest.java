package com.maison.dao;

import com.maison.model.Regle;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RegleDaoTest {

    private final RegleDao regleDao = new RegleDao();

    @Test
    void chargeLesCinqReglesDeLaDemo() {
        List<Regle> regles = regleDao.trouverActivesParMaison(1);
        assertEquals(5, regles.size());
    }

    @Test
    void chaqueRegleASesConditionsEtSesActions() {
        List<Regle> regles = regleDao.trouverActivesParMaison(1);
        for (Regle r : regles) {
            assertFalse(r.getConditions().isEmpty(), "conditions manquantes : " + r.getNom());
            assertFalse(r.getActions().isEmpty(), "actions manquantes : " + r.getNom());
        }
    }

    @Test
    void regleAvecDeuxConditionsEstBienChargee() {
        Regle nuit = regleDao.trouverActivesParMaison(1).stream()
                .filter(r -> r.getNom().startsWith("Éteindre la lampe chambre"))
                .findFirst()
                .orElseThrow();
        assertEquals(2, nuit.getConditions().size());
    }

    @Test
    void actionSurScenarioAUnIdScenarioEtPasDAppareil() {
        Regle scenario = regleDao.trouverActivesParMaison(1).stream()
                .filter(r -> r.getNom().startsWith("Activer le scénario"))
                .findFirst()
                .orElseThrow();
        assertNull(scenario.getActions().get(0).getIdAppareil());
        assertNotNull(scenario.getActions().get(0).getIdScenario());
    }
}
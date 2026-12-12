package com.maison.service;

import com.maison.model.Condition;
import com.maison.model.Operateur;
import com.maison.model.Regle;
import com.maison.model.TypeCondition;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class RegleServiceTest {

    private final RegleService service = new RegleService();

    private SimulationService.Etat etat(int heure, double temperature, double luminosite) {
        return new SimulationService.Etat(LocalDateTime.of(2026, 12, 12, heure, 0), temperature, luminosite);
    }

    private Regle regle(boolean active, Condition... conditions) {
        Regle r = new Regle(1, "test", 1, 1, active, 60);
        for (Condition c : conditions) {
            r.getConditions().add(c);
        }
        return r;
    }

    @Test
    void temperatureSuperieureDeclencheLaRegle() {
        Regle r = regle(true, new Condition(1, 1, TypeCondition.TEMPERATURE, Operateur.SUPERIEUR, "28"));
        assertTrue(service.conditionsVraies(r, etat(15, 30, 80), 0));
        assertFalse(service.conditionsVraies(r, etat(15, 25, 80), 0));
    }

    @Test
    void toutesLesConditionsDoiventEtreVraies() {
        Regle r = regle(true,
                new Condition(1, 1, TypeCondition.TEMPERATURE, Operateur.SUPERIEUR, "28"),
                new Condition(2, 1, TypeCondition.HEURE, Operateur.SUPERIEUR_EGAL, "22:00"));
        assertFalse(service.conditionsVraies(r, etat(15, 30, 80), 0)); // heure non atteinte
        assertTrue(service.conditionsVraies(r, etat(23, 30, 80), 0));
    }

    @Test
    void regleDesactiveeNeSeDeclenchePas() {
        Regle r = regle(false, new Condition(1, 1, TypeCondition.LUMINOSITE, Operateur.INFERIEUR, "30"));
        assertFalse(service.conditionsVraies(r, etat(23, 20, 0), 0));
    }

    @Test
    void regleSansConditionNeSeDeclenchePas() {
        Regle r = regle(true);
        assertFalse(service.conditionsVraies(r, etat(12, 20, 50), 0));
    }

    @Test
    void consommationDepasseLeSeuil() {
        Regle r = regle(true, new Condition(1, 1, TypeCondition.CONSOMMATION, Operateur.SUPERIEUR, "15"));
        assertTrue(service.conditionsVraies(r, etat(12, 20, 50), 16));
        assertFalse(service.conditionsVraies(r, etat(12, 20, 50), 10));
    }
}
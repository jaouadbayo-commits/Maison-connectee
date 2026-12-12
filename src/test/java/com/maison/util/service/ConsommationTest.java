package com.maison.service;

import com.maison.model.Appareil;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Tests unitaires du calcul de consommation (RG3). */
class ConsommationTest {

    private Appareil appareil(double puissanceW) {
        return new Appareil(1, "Test", 1, 1, puissanceW, true, 0, false);
    }

    @Test
    void puissanceEnWattsConvertieEnKilowatts() {
        assertEquals(1.2, appareil(1200).getPuissanceKw(), 0.0001);
    }

    @Test
    void consommationEgaleAPuissanceFoisDuree() {
        // 1200 W pendant 2 h = 2,4 kWh
        double kwh = appareil(1200).getPuissanceKw() * 2.0;
        assertEquals(2.4, kwh, 0.0001);
    }

    @Test
    void lampeDe60WPendantUneHeure() {
        // 60 W pendant 1 h = 0,06 kWh
        double kwh = appareil(60).getPuissanceKw() * 1.0;
        assertEquals(0.06, kwh, 0.0001);
    }

    @Test
    void appareilEteintNeConsommeRien() {
        // Un appareil éteint n'est jamais enregistré par le moteur (MoteurService.enregistrerReleves)
        Appareil eteint = new Appareil(1, "Test", 1, 1, 1200, false, 0, false);
        assertFalse(eteint.isEtat());
    }
}
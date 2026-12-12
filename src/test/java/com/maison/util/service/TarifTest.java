package com.maison.service;

import com.maison.dao.TarifDao.Tarif;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Tests du choix de tarif selon l'heure (RG4), sans base. */
class TarifTest {

    private final List<Tarif> tarifs = List.of(
            new Tarif("HEURES_PLEINES", 1.2, LocalTime.of(6, 0), LocalTime.of(22, 0)),
            new Tarif("HEURES_CREUSES", 0.9, LocalTime.of(22, 0), LocalTime.of(6, 0)));

    @Test
    void midiEstHeuresPleines() {
        assertEquals(1.2, DashboardService.prixPour(LocalTime.of(12, 0), tarifs), 0.0001);
    }

    @Test
    void vingtTroisHeuresEstHeuresCreuses() {
        assertEquals(0.9, DashboardService.prixPour(LocalTime.of(23, 0), tarifs), 0.0001);
    }

    @Test
    void deuxHeuresDuMatinEstHeuresCreuses() {
        assertEquals(0.9, DashboardService.prixPour(LocalTime.of(2, 0), tarifs), 0.0001);
    }

    @Test
    void sixHeuresPrecisesEstHeuresPleines() {
        assertEquals(1.2, DashboardService.prixPour(LocalTime.of(6, 0), tarifs), 0.0001);
    }
}
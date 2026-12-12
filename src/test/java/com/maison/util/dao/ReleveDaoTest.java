package com.maison.dao;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class ReleveDaoTest {

    private final ReleveDao releveDao = new ReleveDao();

    @Test
    void ajouteUnReleveEtLaConsommationDuJourAugmente() {
        LocalDate jour = LocalDate.of(2026, 12, 12);
        double avant = releveDao.consommationDuJour(1, jour);

        releveDao.ajouter(1, LocalDateTime.of(2026, 12, 12, 10, 0), 0.5);

        double apres = releveDao.consommationDuJour(1, jour);
        assertEquals(0.5, apres - avant, 0.0001);
    }
}
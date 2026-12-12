package com.maison.util.dao;

import com.maison.dao.MaisonDao;
import com.maison.model.Maison;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MaisonDaoTest {

    @Test
    void trouveLesMaisonsDeSara() {
        List<Maison> maisons = new MaisonDao().trouverParProprietaire(2);
        assertEquals(1, maisons.size());
        assertEquals("Villa Alaoui", maisons.get(0).getNom());
    }

    @Test
    void trouveUneMaisonParId() {
        assertTrue(new MaisonDao().trouverParId(1).isPresent());
    }
}
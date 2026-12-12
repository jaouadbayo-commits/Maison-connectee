package com.maison.service;

import com.maison.model.Role;
import com.maison.model.Operateur;
import com.maison.model.TypeCondition;
import com.maison.model.Utilisateur;
import com.maison.util.Session;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GestionReglesServiceTest {

    private final GestionReglesService service = new GestionReglesService();

    @AfterEach
    void deconnecter() {
        Session.fermer();
    }

    @Test
    void refuseSansSession() {
        assertThrows(AccesRefuseException.class, () ->
                service.creer("Test", 1, 1, 60, TypeCondition.LUMINOSITE, Operateur.INFERIEUR,
                        "30", 1, true, 80));
    }

    @Test
    void refuseUneTemperatureHorsLimites() {
        Session.ouvrir(new Utilisateur(2, "Alaoui", "Sara", "sara@maison.ma", "x", Role.RESIDENT));
        assertThrows(ValidationException.class, () ->
                service.creer("Test", 1, 1, 60, TypeCondition.TEMPERATURE, Operateur.SUPERIEUR,
                        "80", 1, true, 80));
    }

    @Test
    void refuseUnParametreHorsLimites() {
        Session.ouvrir(new Utilisateur(2, "Alaoui", "Sara", "sara@maison.ma", "x", Role.RESIDENT));
        assertThrows(ValidationException.class, () ->
                service.creer("Test", 1, 1, 60, TypeCondition.LUMINOSITE, Operateur.INFERIEUR,
                        "30", 1, true, 150));
    }
}
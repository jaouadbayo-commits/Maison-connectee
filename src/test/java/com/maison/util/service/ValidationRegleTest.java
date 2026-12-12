package com.maison.service;

import com.maison.model.Operateur;
import com.maison.model.Role;
import com.maison.model.TypeCondition;
import com.maison.model.Utilisateur;
import com.maison.util.Session;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Tests de validation des règles (RG7), sans écriture en base. */
class ValidationRegleTest {

    private final GestionReglesService service = new GestionReglesService();

    @AfterEach
    void deconnecter() {
        Session.fermer();
    }

    private void connecterResident() {
        Session.ouvrir(new Utilisateur(2, "Alaoui", "Sara", "sara@maison.ma", "x", Role.RESIDENT));
    }

    @Test
    void refuseUnNomVide() {
        connecterResident();
        assertThrows(ValidationException.class, () ->
                service.creer(" ", 1, 1, 60, TypeCondition.LUMINOSITE, Operateur.INFERIEUR,
                        "30", 1, true, 80));
    }

    @Test
    void refusePrioriteHorsLimites() {
        connecterResident();
        assertThrows(ValidationException.class, () ->
                service.creer("Test", 1, 11, 60, TypeCondition.LUMINOSITE, Operateur.INFERIEUR,
                        "30", 1, true, 80));
    }

    @Test
    void refuseDelaiNegatif() {
        connecterResident();
        assertThrows(ValidationException.class, () ->
                service.creer("Test", 1, 1, -5, TypeCondition.LUMINOSITE, Operateur.INFERIEUR,
                        "30", 1, true, 80));
    }

    @Test
    void refuseHeureInvalide() {
        connecterResident();
        assertThrows(ValidationException.class, () ->
                service.creer("Test", 1, 1, 60, TypeCondition.HEURE, Operateur.SUPERIEUR_EGAL,
                        "25:99", 1, true, 80));
    }

    @Test
    void refuseSansAppareil() {
        connecterResident();
        assertThrows(ValidationException.class, () ->
                service.creer("Test", 1, 1, 60, TypeCondition.LUMINOSITE, Operateur.INFERIEUR,
                        "30", null, true, 80));
    }

    @Test
    void refuseUneTemperatureAbsurde() {
        connecterResident();
        assertThrows(ValidationException.class, () ->
                service.creer("Test", 1, 1, 60, TypeCondition.TEMPERATURE, Operateur.SUPERIEUR,
                        "80", 1, true, 20));
    }

    @Test
    void refuseThermostatHorsPlage() {
        connecterResident();
        // Appareil 2 = Thermostat salon de la base de démo (la validation échoue avant toute écriture)
        assertThrows(ValidationException.class, () ->
                service.creer("Test", 1, 1, 60, TypeCondition.HEURE, Operateur.SUPERIEUR_EGAL,
                        "22:00", 2, true, 35));
    }
}
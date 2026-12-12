package com.maison.service;

import com.maison.dao.AppareilDao;
import com.maison.dao.ReleveDao;
import com.maison.model.Appareil;
import com.maison.util.DatabaseConnection;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Tests d'intégration du moteur : décision des règles et plafond RG6, sur la base de démo. */
class MoteurServiceTest {

    private static final int MAISON = 1;
    private static final LocalDateTime T = LocalDateTime.of(2000, 1, 1, 10, 0);

    private final AppareilDao appareilDao = new AppareilDao();
    private final ReleveDao releveDao = new ReleveDao();
    private List<Appareil> etatInitial;
    private long maxAlerte;
    private long maxJournal;

    @BeforeEach
    void sauvegarder() {
        etatInitial = appareilDao.trouverParMaison(MAISON);
        maxAlerte = scalaire("SELECT COALESCE(MAX(id), 0) FROM alerte");
        maxJournal = scalaire("SELECT COALESCE(MAX(id), 0) FROM journal");
    }

    @AfterEach
    void restaurer() {
        for (Appareil a : etatInitial) {
            appareilDao.mettreAJourEtatEtParametre(a);
        }
        executer("DELETE FROM releve_consommation WHERE date_heure >= '2000-01-01'");
        executer("DELETE FROM alerte WHERE id > " + maxAlerte);
        executer("DELETE FROM journal WHERE id > " + maxJournal);
    }

    @Test
    void regleLumineuseAllumeLaLampeDuSalon() {
        // Lampe salon éteinte au départ
        appareilDao.mettreAJourEtatEtParametre(new Appareil(1, "Lampe salon", 1, 1, 60, false, 0, false));

        // Luminosité 10 % : seule la règle « lampe si sombre » (lumière < 30) doit se déclencher
        MoteurService.BilanTick bilan = new MoteurService()
                .traiterTick(MAISON, new SimulationService.Etat(T, 20, 10), 0.01);

        assertEquals(1, bilan.reglesDeclenchees());
        assertEquals(1, bilan.actionsAppliquees());
        assertFalse(bilan.plafondAtteint());
        Appareil lampe = appareilDao.trouverParId(1).orElseThrow();
        assertTrue(lampe.isEtat(), "la lampe du salon doit être allumée par la règle");
        assertEquals(80, lampe.getParametre(), 0.001);
    }

    @Test
    void aucuneRegleNeSeDeclenchePourDesCapteursNeutres() {
        // 10 h, 20 °C, 50 % : aucune des cinq règles de la démo n'est vraie
        MoteurService.BilanTick bilan = new MoteurService()
                .traiterTick(MAISON, new SimulationService.Etat(T, 20, 50), 0.01);

        assertEquals(0, bilan.reglesDeclenchees());
        assertEquals(0, bilan.actionsAppliquees());
    }

    @Test
    void plafondEteintLesAppareilsNonEssentiels() {
        // Seuil de la maison : 7 kWh. On ajoute 10 kWh ce jour-là.
        releveDao.ajouter(5, T, 10.0);

        MoteurService.BilanTick bilan = new MoteurService()
                .traiterTick(MAISON, new SimulationService.Etat(T, 20, 50), 0.01);

        assertTrue(bilan.plafondAtteint());
        assertFalse(appareilDao.trouverParId(5).orElseThrow().isEtat(),
                "la prise TV (non essentielle) doit être éteinte");
        assertTrue(appareilDao.trouverParId(12).orElseThrow().isEtat(),
                "la caméra (essentielle) doit rester allumée");
    }

    @Test
    void plafondNeCreeQu_uneAlerteParJour() {
        releveDao.ajouter(5, T, 10.0);
        long avant = scalaire("SELECT COUNT(*) FROM alerte WHERE id > " + maxAlerte);

        MoteurService moteur = new MoteurService();
        moteur.traiterTick(MAISON, new SimulationService.Etat(T, 20, 50), 0.01);
        moteur.traiterTick(MAISON, new SimulationService.Etat(T.plusMinutes(1), 20, 50), 0.01);

        long apres = scalaire("SELECT COUNT(*) FROM alerte WHERE id > " + maxAlerte);
        assertEquals(avant + 1, apres, "une seule alerte pour la journée");
    }

    private long scalaire(String sql) {
        try (Connection c = DatabaseConnection.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getLong(1);
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    private void executer(String sql) {
        try (Connection c = DatabaseConnection.getConnection();
             Statement st = c.createStatement()) {
            st.executeUpdate(sql);
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }
}
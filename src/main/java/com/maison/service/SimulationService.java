package com.maison.service;

import java.time.LocalDateTime;
import java.util.Random;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Moteur de simulation (RF20, RF21, RF22).
 * Tourne dans un thread séparé : il ne bloque jamais l'interface JavaFX.
 */
public class SimulationService {

    /** Vitesses autorisées par le cahier des charges (RF20). */
    public enum Vitesse {
        X1(1), X10(10), X60(60);

        private final int facteur;

        Vitesse(int facteur) {
            this.facteur = facteur;
        }

        public int getFacteur() {
            return facteur;
        }
    }

    /** État des capteurs à un instant donné. */
    public record Etat(LocalDateTime heure, double temperatureExterieure, double luminosite) {}

    private final Random random = new Random();
    private ScheduledExecutorService executeur;
    private volatile LocalDateTime heureVirtuelle;
    private volatile Vitesse vitesse = Vitesse.X1;
    private volatile boolean enPause = true;
    private volatile Consumer<Etat> surTick = etat -> { };

    /** Pas de simulation : une seconde réelle correspond à « vitesse » secondes virtuelles. */
    public SimulationService(LocalDateTime heureDepart) {
        this.heureVirtuelle = heureDepart;
    }

    /** Enregistre la fonction appelée à chaque tick (à utiliser avec Platform.runLater dans l'interface). */
    public void surTick(Consumer<Etat> callback) {
        this.surTick = callback;
    }

    public synchronized void demarrer() {
        if (executeur != null) {
            enPause = false;
            return;
        }
        executeur = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "simulation");
            t.setDaemon(true); // ne bloque pas la fermeture de l'application
            return t;
        });
        enPause = false;
        executeur.scheduleAtFixedRate(this::tick, 0, 1, TimeUnit.SECONDS);
    }

    public void mettrePause() {
        enPause = true;
    }

    public void reprendre() {
        enPause = false;
    }

    public void changerVitesse(Vitesse nouvelle) {
        this.vitesse = nouvelle;
    }

    public Vitesse getVitesse() {
        return vitesse;
    }

    public synchronized void arreter() {
        if (executeur != null) {
            executeur.shutdownNow();
            executeur = null;
        }
    }

    /** Un tick : avance l'horloge virtuelle et transmet l'état. Une erreur ne doit pas arrêter la simulation. */
    private void tick() {
        if (enPause) {
            return;
        }
        try {
            heureVirtuelle = heureVirtuelle.plusSeconds(vitesse.getFacteur());
            Etat etat = calculerEtat(heureVirtuelle);
            surTick.accept(etat);
        } catch (RuntimeException e) {
            System.err.println("Erreur pendant le tick de simulation : " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * RF21 : température et luminosité selon l'heure de la journée.
     * Température : maximum vers 15h, minimum vers 3h, avec un léger aléa.
     * Luminosité : nulle la nuit, maximale vers 13h (valeur de 0 à 100).
     */
    Etat calculerEtat(LocalDateTime heure) {
        double h = heure.getHour() + heure.getMinute() / 60.0;

        double temperature = 22 + 6 * Math.sin((h - 9) * Math.PI / 12) + random.nextGaussian() * 0.5;

        double luminosite = 0;
        if (h >= 6 && h <= 20) {
            luminosite = 100 * Math.sin((h - 6) * Math.PI / 14);
        }
        luminosite = Math.max(0, Math.min(100, luminosite + random.nextGaussian() * 2));

        return new Etat(heure, Math.round(temperature * 10) / 10.0, Math.round(luminosite));
    }
}
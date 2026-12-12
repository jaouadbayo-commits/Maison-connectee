package com.maison.model;

/** Action d'un scénario sur un appareil : état et paramètre cibles (RF13). */
public class ActionScenario {

    private int id;
    private int idScenario;
    private int idAppareil;
    private boolean etatCible;
    private double parametreCible;

    public ActionScenario(int id, int idScenario, int idAppareil,
                          boolean etatCible, double parametreCible) {
        this.id = id;
        this.idScenario = idScenario;
        this.idAppareil = idAppareil;
        this.etatCible = etatCible;
        this.parametreCible = parametreCible;
    }

    public int getId() { return id; }
    public int getIdScenario() { return idScenario; }
    public int getIdAppareil() { return idAppareil; }
    public boolean isEtatCible() { return etatCible; }
    public double getParametreCible() { return parametreCible; }
}
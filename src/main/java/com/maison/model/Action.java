package com.maison.model;

/**
 * Action d'une règle (RF17). Elle cible soit un appareil, soit un scénario.
 * Les identifiants absents valent null, d'où l'usage de Integer.
 */
public class Action {

    private int id;
    private int idRegle;
    private Integer idAppareil;  // null si l'action cible un scénario
    private Integer idScenario;  // null si l'action cible un appareil
    private boolean etatCible;
    private double parametreCible;

    public Action(int id, int idRegle, Integer idAppareil, Integer idScenario,
                  boolean etatCible, double parametreCible) {
        this.id = id;
        this.idRegle = idRegle;
        this.idAppareil = idAppareil;
        this.idScenario = idScenario;
        this.etatCible = etatCible;
        this.parametreCible = parametreCible;
    }

    public int getId() { return id; }
    public int getIdRegle() { return idRegle; }
    public Integer getIdAppareil() { return idAppareil; }
    public Integer getIdScenario() { return idScenario; }
    public boolean isEtatCible() { return etatCible; }
    public double getParametreCible() { return parametreCible; }
}
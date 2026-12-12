package com.maison.model;

import java.util.ArrayList;
import java.util.List;

/** Règle d'automatisation « SI conditions ALORS actions » (RF15 à RF18). */
public class Regle {

    private int id;
    private String nom;
    private int idMaison;
    private int priorite;
    private boolean active;
    private int delaiMinSecondes;   // anti-boucle (RG9)
    private final List<Condition> conditions = new ArrayList<>();
    private final List<Action> actions = new ArrayList<>();

    public Regle(int id, String nom, int idMaison, int priorite, boolean active, int delaiMinSecondes) {
        this.id = id;
        this.nom = nom;
        this.idMaison = idMaison;
        this.priorite = priorite;
        this.active = active;
        this.delaiMinSecondes = delaiMinSecondes;
    }

    public int getId() { return id; }
    public String getNom() { return nom; }
    public int getIdMaison() { return idMaison; }
    public int getPriorite() { return priorite; }
    public boolean isActive() { return active; }
    public int getDelaiMinSecondes() { return delaiMinSecondes; }

    /** Liste modifiable des conditions, remplie par le DAO. */
    public List<Condition> getConditions() { return conditions; }

    /** Liste modifiable des actions, remplie par le DAO. */
    public List<Action> getActions() { return actions; }
}
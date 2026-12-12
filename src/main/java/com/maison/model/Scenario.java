package com.maison.model;

/** Scénario : activation groupée d'appareils (RF12 à RF14). */
public class Scenario {

    private int id;
    private String nom;
    private String description;
    private int idMaison;

    public Scenario(int id, String nom, String description, int idMaison) {
        this.id = id;
        this.nom = nom;
        this.description = description;
        this.idMaison = idMaison;
    }

    public int getId() { return id; }
    public String getNom() { return nom; }
    public String getDescription() { return description; }
    public int getIdMaison() { return idMaison; }

    @Override
    public String toString() {
        return nom;
    }
}
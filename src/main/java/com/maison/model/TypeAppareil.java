package com.maison.model;

/** Catalogue des types d'appareils : lampe, thermostat, volet... (RF8). */
public class TypeAppareil {

    private int id;
    private String libelle;
    private double puissanceParDefaut;
    private boolean essentiel;

    public TypeAppareil(int id, String libelle, double puissanceParDefaut, boolean essentiel) {
        this.id = id;
        this.libelle = libelle;
        this.puissanceParDefaut = puissanceParDefaut;
        this.essentiel = essentiel;
    }

    public int getId() { return id; }
    public String getLibelle() { return libelle; }
    public double getPuissanceParDefaut() { return puissanceParDefaut; }
    public boolean isEssentiel() { return essentiel; }

    @Override
    public String toString() {
        return libelle;
    }
}
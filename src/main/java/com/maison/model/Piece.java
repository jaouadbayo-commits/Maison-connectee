package com.maison.model;

/** Pièce rattachée à une maison (RF7). */
public class Piece {

    private int id;
    private String nom;
    private String type;
    private double surface;
    private int idMaison;

    public Piece(int id, String nom, String type, double surface, int idMaison) {
        this.id = id;
        this.nom = nom;
        this.type = type;
        this.surface = surface;
        this.idMaison = idMaison;
    }

    public int getId() { return id; }
    public String getNom() { return nom; }
    public String getType() { return type; }
    public double getSurface() { return surface; }
    public int getIdMaison() { return idMaison; }
    @Override
    public String toString() {
        return nom + " (" + surface + " m²)";
    }
}
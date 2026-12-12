package com.maison.model;

/** Appareil connecté placé dans une pièce (RF9, RG1). */
public class Appareil {

    private int id;
    private String nom;
    private int idType;
    private int idPiece;
    private double puissanceW;
    private boolean etat;        // true = allumé
    private double parametre;    // intensité (%), température cible (°C) ou position du volet (%)
    private boolean essentiel;

    public Appareil(int id, String nom, int idType, int idPiece, double puissanceW,
                    boolean etat, double parametre, boolean essentiel) {
        this.id = id;
        this.nom = nom;
        this.idType = idType;
        this.idPiece = idPiece;
        this.puissanceW = puissanceW;
        this.etat = etat;
        this.parametre = parametre;
        this.essentiel = essentiel;
    }

    public int getId() { return id; }
    public String getNom() { return nom; }
    public int getIdType() { return idType; }
    public int getIdPiece() { return idPiece; }
    public double getPuissanceW() { return puissanceW; }
    public boolean isEtat() { return etat; }
    public double getParametre() { return parametre; }
    public boolean isEssentiel() { return essentiel; }

    /** Puissance en kW, utilisée pour le calcul de consommation (RG3). */
    public double getPuissanceKw() {
        return puissanceW / 1000.0;
    }
    @Override
    public String toString() {
        return nom + (etat ? " : allumé" : " : éteint");
    }
}
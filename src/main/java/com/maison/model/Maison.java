package com.maison.model;

/** Maison d'un résident (RF6). */
public class Maison {

    private int id;
    private String nom;
    private String adresse;
    private int idProprietaire;
    private double seuilJournalierKwh;

    public Maison(int id, String nom, String adresse, int idProprietaire, double seuilJournalierKwh) {
        this.id = id;
        this.nom = nom;
        this.adresse = adresse;
        this.idProprietaire = idProprietaire;
        this.seuilJournalierKwh = seuilJournalierKwh;
    }

    public int getId() { return id; }
    public String getNom() { return nom; }
    public String getAdresse() { return adresse; }
    public int getIdProprietaire() { return idProprietaire; }
    public double getSeuilJournalierKwh() { return seuilJournalierKwh; }
}
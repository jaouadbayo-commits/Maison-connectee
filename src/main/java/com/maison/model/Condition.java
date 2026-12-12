package com.maison.model;

/** Condition d'une règle, par exemple « TEMPERATURE > 28 » (RF16). */
public class Condition {

    private int id;
    private int idRegle;
    private TypeCondition type;
    private Operateur operateur;
    private String valeur;       // ex. "28" ou "22:00"

    public Condition(int id, int idRegle, TypeCondition type, Operateur operateur, String valeur) {
        this.id = id;
        this.idRegle = idRegle;
        this.type = type;
        this.operateur = operateur;
        this.valeur = valeur;
    }

    public int getId() { return id; }
    public int getIdRegle() { return idRegle; }
    public TypeCondition getType() { return type; }
    public Operateur getOperateur() { return operateur; }
    public String getValeur() { return valeur; }
}
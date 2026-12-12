package com.maison.model;

/** Utilisateur de l'application : administrateur ou résident. */
public class Utilisateur {

    private int id;
    private String nom;
    private String prenom;
    private String email;
    private String motDePasseHache;
    private Role role;

    public Utilisateur(int id, String nom, String prenom, String email,
                       String motDePasseHache, Role role) {
        this.id = id;
        this.nom = nom;
        this.prenom = prenom;
        this.email = email;
        this.motDePasseHache = motDePasseHache;
        this.role = role;
    }

    public int getId() { return id; }
    public String getNom() { return nom; }
    public String getPrenom() { return prenom; }
    public String getEmail() { return email; }
    public String getMotDePasseHache() { return motDePasseHache; }
    public Role getRole() { return role; }
    @Override
    public String toString() {
        return prenom + " " + nom + " (" + email + ") - " + role;
    }
}
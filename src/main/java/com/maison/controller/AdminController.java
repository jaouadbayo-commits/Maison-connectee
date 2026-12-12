package com.maison.controller;

import com.maison.model.Utilisateur;
import com.maison.service.AdminService;
import com.maison.service.MaisonException;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/** Écran d'administration : création de comptes et statistiques (RF2, RF26). */
public class AdminController {

    private final AdminService adminService = new AdminService();

    public void afficher(Stage proprietaire) {
        Stage fenetre = new Stage();
        fenetre.initOwner(proprietaire);
        fenetre.setTitle("Administration");

        Label stats = new Label("Résidents : " + adminService.nombreResidents());

        ListView<Utilisateur> liste = new ListView<>();
        liste.getItems().setAll(adminService.listerUtilisateurs());
        liste.setPrefHeight(200);

        TextField nom = new TextField();
        TextField prenom = new TextField();
        TextField email = new TextField();
        PasswordField motDePasse = new PasswordField();

        GridPane formulaire = new GridPane();
        formulaire.setHgap(10);
        formulaire.setVgap(8);
        formulaire.addRow(0, new Label("Nom :"), nom);
        formulaire.addRow(1, new Label("Prénom :"), prenom);
        formulaire.addRow(2, new Label("E-mail :"), email);
        formulaire.addRow(3, new Label("Mot de passe :"), motDePasse);

        Button creer = new Button("Créer le résident");
        creer.setOnAction(e -> {
            try {
                adminService.creerResident(nom.getText(), prenom.getText(),
                        email.getText(), motDePasse.getText());
                liste.getItems().setAll(adminService.listerUtilisateurs());
                stats.setText("Résidents : " + adminService.nombreResidents());
                nom.clear(); prenom.clear(); email.clear(); motDePasse.clear();
            } catch (MaisonException ex) {
                Alert alerte = new Alert(Alert.AlertType.ERROR, ex.getMessage());
                alerte.setHeaderText("Création impossible");
                alerte.showAndWait();
            }
        });

        VBox contenu = new VBox(12, stats, new Label("Utilisateurs"), liste,
                new Label("Nouveau résident"), formulaire, creer);
        contenu.setPadding(new Insets(15));

        fenetre.setScene(new Scene(contenu, 520, 560));
        fenetre.show();
    }
}
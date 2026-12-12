package com.maison.controller;

import com.maison.model.Utilisateur;
import com.maison.service.AuthService;
import com.maison.service.MaisonException;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.stage.Stage;

import java.util.function.Consumer;

/** Écran de connexion (RF1). */
public class LoginController {

    private final AuthService authService = new AuthService();
    private final Stage stage;
    private final Consumer<Utilisateur> onSucces;

    public LoginController(Stage stage, Consumer<Utilisateur> onSucces) {
        this.stage = stage;
        this.onSucces = onSucces;
    }

    public void afficher() {
        TextField email = new TextField();
        email.setPromptText("sara@maison.ma");
        PasswordField motDePasse = new PasswordField();
        Button connexion = new Button("Se connecter");
        connexion.setDefaultButton(true);

        GridPane grille = new GridPane();
        grille.setHgap(10);
        grille.setVgap(10);
        grille.setPadding(new Insets(20));
        grille.addRow(0, new Label("E-mail :"), email);
        grille.addRow(1, new Label("Mot de passe :"), motDePasse);
        grille.add(connexion, 1, 2);

        connexion.setOnAction(e -> {
            try {
                Utilisateur utilisateur = authService.connecter(email.getText(), motDePasse.getText());
                onSucces.accept(utilisateur);
            } catch (MaisonException ex) {
                Alert alerte = new Alert(Alert.AlertType.ERROR, ex.getMessage());
                alerte.setHeaderText("Connexion impossible");
                alerte.showAndWait();
            }
        });

        stage.setTitle("Connexion - Maison connectée");
        stage.setScene(new Scene(grille, 420, 180));
        stage.show();
    }
}
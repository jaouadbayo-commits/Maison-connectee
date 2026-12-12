package com.maison.controller;

import com.maison.dao.AppareilDao;
import com.maison.dao.RegleDao;
import com.maison.model.Appareil;
import com.maison.model.Operateur;
import com.maison.model.Regle;
import com.maison.model.TypeCondition;
import com.maison.service.GestionReglesService;
import com.maison.service.MaisonException;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.util.List;

/** Fenêtre « Mes règles » : liste, activation et création de règles (RF15, RF17, RF18). */
public class RegleController {

    private final RegleDao regleDao = new RegleDao();
    private final AppareilDao appareilDao = new AppareilDao();
    private final GestionReglesService gestion = new GestionReglesService();
    private final int idMaison;
    private final List<Appareil> appareils;

    public RegleController(int idMaison) {
        this.idMaison = idMaison;
        this.appareils = appareilDao.trouverParMaison(idMaison);
    }

    public void afficher(Stage proprietaire) {
        Stage fenetre = new Stage();
        fenetre.initOwner(proprietaire);
        fenetre.setTitle("Mes règles");

        ListView<Regle> liste = new ListView<>();
        liste.setPrefHeight(200);
        liste.getItems().setAll(regleDao.trouverToutesParMaison(idMaison));

        Button basculer = new Button("Activer / Désactiver");
        basculer.setDisable(true);
        liste.getSelectionModel().selectedItemProperty().addListener((obs, a, r) -> basculer.setDisable(r == null));
        basculer.setOnAction(e -> {
            Regle r = liste.getSelectionModel().getSelectedItem();
            try {
                gestion.activer(r.getId(), !r.isActive());
                liste.getItems().setAll(regleDao.trouverToutesParMaison(idMaison));
            } catch (MaisonException ex) {
                erreur(ex.getMessage());
            }
        });

        // Formulaire de création
        TextField nom = new TextField();
        TextField priorite = new TextField("1");
        TextField delai = new TextField("60");

        ComboBox<TypeCondition> type = new ComboBox<>();
        type.getItems().setAll(TypeCondition.values());
        type.setValue(TypeCondition.TEMPERATURE);

        ComboBox<Operateur> operateur = new ComboBox<>();
        operateur.getItems().setAll(Operateur.values());
        operateur.setValue(Operateur.SUPERIEUR);

        TextField valeur = new TextField();
        valeur.setPromptText("ex. 28, 30, 22:00");

        ComboBox<Appareil> cible = new ComboBox<>();
        cible.getItems().setAll(appareils);
        cible.setPromptText("Appareil à commander");

        ComboBox<String> etat = new ComboBox<>();
        etat.getItems().setAll("Allumer", "Éteindre");
        etat.setValue("Allumer");

        TextField parametre = new TextField("0");

        GridPane grille = new GridPane();
        grille.setHgap(10);
        grille.setVgap(8);
        grille.addRow(0, new Label("Nom :"), nom);
        grille.addRow(1, new Label("Priorité (1-10) :"), priorite);
        grille.addRow(2, new Label("Délai minimal (s) :"), delai);
        grille.addRow(3, new Label("SI (type) :"), type);
        grille.addRow(4, new Label("Opérateur :"), operateur);
        grille.addRow(5, new Label("Valeur :"), valeur);
        grille.addRow(6, new Label("ALORS appareil :"), cible);
        grille.addRow(7, new Label("Action :"), etat);
        grille.addRow(8, new Label("Paramètre (0-100) :"), parametre);

        Button creer = new Button("Créer la règle");
        creer.setOnAction(e -> {
            try {
                Appareil a = cible.getValue();
                if (a == null) {
                    throw new com.maison.service.ValidationException("Choisissez un appareil.");
                }
                gestion.creer(
                        nom.getText(),
                        idMaison,
                        Integer.parseInt(priorite.getText().trim()),
                        Integer.parseInt(delai.getText().trim()),
                        type.getValue(),
                        operateur.getValue(),
                        valeur.getText(),
                        a.getId(),
                        "Allumer".equals(etat.getValue()),
                        Double.parseDouble(parametre.getText().trim().replace(',', '.')));
                liste.getItems().setAll(regleDao.trouverToutesParMaison(idMaison));
                nom.clear();
                valeur.clear();
            } catch (NumberFormatException ex) {
                erreur("Priorité, délai et paramètre doivent être des nombres.");
            } catch (MaisonException ex) {
                erreur(ex.getMessage());
            }
        });

        VBox contenu = new VBox(12,
                new Label("Règles de la maison"), liste, basculer,
                new Label("Nouvelle règle"), grille, creer);
        contenu.setPadding(new Insets(15));

        fenetre.setScene(new Scene(contenu, 520, 720));
        fenetre.show();
    }

    private void erreur(String message) {
        Alert alerte = new Alert(Alert.AlertType.ERROR, message);
        alerte.setHeaderText("Opération impossible");
        alerte.showAndWait();
    }
}
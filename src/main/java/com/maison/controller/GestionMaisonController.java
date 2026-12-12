package com.maison.controller;

import com.maison.model.Appareil;
import com.maison.model.Maison;
import com.maison.model.Piece;
import com.maison.model.TypeAppareil;
import com.maison.model.Utilisateur;
import com.maison.service.GestionMaisonService;
import com.maison.service.MaisonException;
import com.maison.service.ValidationException;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.StringConverter;

import java.util.List;
import java.util.function.Function;

/** Fenêtre « Gestion des maisons » : création et suppression de maisons, pièces et appareils (RF6 à RF9). */
public class GestionMaisonController {

    private final GestionMaisonService service = new GestionMaisonService();

    public void afficher(Stage proprietaire) {
        Stage fenetre = new Stage();
        fenetre.initOwner(proprietaire);
        fenetre.setTitle("Gestion des maisons");

        TabPane onglets = new TabPane(
                new Tab("Maisons", ongletMaisons()),
                new Tab("Pièces", ongletPieces()),
                new Tab("Appareils", ongletAppareils()));
        onglets.getTabs().forEach(t -> t.setClosable(false));

        fenetre.setScene(new Scene(onglets, 640, 560));
        fenetre.show();
    }

    private VBox ongletMaisons() {
        ComboBox<Utilisateur> proprietaire = new ComboBox<>();
        proprietaire.setConverter(convertisseur(u -> u.getPrenom() + " " + u.getNom()));
        proprietaire.setOnShowing(e -> proprietaire.getItems().setAll(service.residents()));

        TextField nom = new TextField();
        TextField adresse = new TextField();

        ListView<String> liste = new ListView<>();
        liste.getItems().setAll(libellesMaisons());

        Button creer = new Button("Créer la maison");
        creer.setOnAction(e -> {
            try {
                service.creerMaison(nom.getText(), adresse.getText(), proprietaire.getValue());
                liste.getItems().setAll(libellesMaisons());
                nom.clear();
                adresse.clear();
            } catch (MaisonException ex) {
                erreur(ex.getMessage());
            }
        });

        GridPane grille = new GridPane();
        grille.setHgap(10);
        grille.setVgap(8);
        grille.addRow(0, new Label("Résident :"), proprietaire);
        grille.addRow(1, new Label("Nom :"), nom);
        grille.addRow(2, new Label("Adresse :"), adresse);
        grille.add(creer, 1, 3);

        VBox contenu = new VBox(10, grille, new Label("Maisons existantes"), liste);
        contenu.setPadding(new Insets(15));
        return contenu;
    }

    private VBox ongletPieces() {
        ComboBox<Maison> maison = new ComboBox<>();
        maison.setConverter(convertisseur(Maison::getNom));
        maison.setOnShowing(e -> maison.getItems().setAll(service.maisons()));

        TextField nom = new TextField();
        TextField type = new TextField();
        type.setPromptText("SALON, CUISINE, CHAMBRE, SALLE_DE_BAIN...");
        TextField surface = new TextField();
        surface.setPromptText("m²");

        ListView<Piece> liste = new ListView<>();
        maison.valueProperty().addListener((obs, ancien, m) -> {
            if (m != null) {
                liste.getItems().setAll(service.pieces(m));
            }
        });

        Button creer = new Button("Créer la pièce");
        creer.setOnAction(e -> {
            try {
                service.creerPiece(nom.getText(), type.getText(), nombre(surface.getText()), maison.getValue());
                liste.getItems().setAll(service.pieces(maison.getValue()));
                nom.clear();
                surface.clear();
            } catch (MaisonException ex) {
                erreur(ex.getMessage());
            }
        });

        GridPane grille = new GridPane();
        grille.setHgap(10);
        grille.setVgap(8);
        grille.addRow(0, new Label("Maison :"), maison);
        grille.addRow(1, new Label("Nom :"), nom);
        grille.addRow(2, new Label("Type :"), type);
        grille.addRow(3, new Label("Surface (m²) :"), surface);
        grille.add(creer, 1, 4);

        VBox contenu = new VBox(10, grille, new Label("Pièces de la maison"), liste);
        contenu.setPadding(new Insets(15));
        return contenu;
    }

    private VBox ongletAppareils() {
        ComboBox<Maison> maison = new ComboBox<>();
        maison.setConverter(convertisseur(Maison::getNom));
        maison.setOnShowing(e -> maison.getItems().setAll(service.maisons()));

        ComboBox<Piece> piece = new ComboBox<>();
        piece.setConverter(convertisseur(Piece::getNom));
        maison.valueProperty().addListener((obs, ancien, m) ->
                piece.getItems().setAll(m == null ? List.of() : service.pieces(m)));

        CheckBox essentiel = new CheckBox("Appareil essentiel");

        ComboBox<TypeAppareil> type = new ComboBox<>();
        type.setOnShowing(e -> type.getItems().setAll(service.types()));
        type.valueProperty().addListener((obs, ancien, t) -> {
            if (t != null) {
                essentiel.setSelected(t.isEssentiel());
            }
        });

        TextField nom = new TextField();
        TextField puissance = new TextField();
        puissance.setPromptText("Laisser vide : puissance du type");

        // Liste des appareils de la pièce choisie (suppression, RG8)
        ListView<Appareil> liste = new ListView<>();
        liste.setPrefHeight(120);
        piece.valueProperty().addListener((obs, ancien, p) ->
                liste.getItems().setAll(p == null ? List.of() : service.appareils(p)));

        Button supprimer = new Button("Supprimer l'appareil sélectionné");
        supprimer.setMaxWidth(Double.MAX_VALUE);
        supprimer.setDisable(true);
        liste.getSelectionModel().selectedItemProperty().addListener((obs, ancien, a) ->
                supprimer.setDisable(a == null));
        supprimer.setOnAction(e -> {
            Appareil selection = liste.getSelectionModel().getSelectedItem();
            Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION,
                    "Supprimer « " + selection.getNom() + " » ? Il sera retiré des scénarios et règles qui l'utilisent.");
            confirmation.setHeaderText("Confirmation");
            if (confirmation.showAndWait().orElse(null) == ButtonType.OK) {
                try {
                    service.supprimerAppareil(selection);
                    liste.getItems().setAll(service.appareils(piece.getValue()));
                } catch (MaisonException ex) {
                    erreur(ex.getMessage());
                }
            }
        });

        Button creer = new Button("Créer l'appareil");
        creer.setOnAction(e -> {
            try {
                Double watts = puissance.getText().isBlank() ? null : nombre(puissance.getText());
                service.creerAppareil(nom.getText(), type.getValue(), piece.getValue(), watts, essentiel.isSelected());
                liste.getItems().setAll(service.appareils(piece.getValue()));
                nom.clear();
                puissance.clear();
            } catch (MaisonException ex) {
                erreur(ex.getMessage());
            }
        });

        GridPane grille = new GridPane();
        grille.setHgap(10);
        grille.setVgap(8);
        grille.addRow(0, new Label("Maison :"), maison);
        grille.addRow(1, new Label("Pièce :"), piece);
        grille.addRow(2, new Label("Type :"), type);
        grille.addRow(3, new Label("Nom :"), nom);
        grille.addRow(4, new Label("Puissance (W) :"), puissance);
        grille.add(essentiel, 1, 5);
        grille.add(creer, 1, 6);

        VBox contenu = new VBox(10, grille, new Label("Appareils de la pièce"), liste, supprimer);
        contenu.setPadding(new Insets(15));
        return contenu;
    }

    private List<String> libellesMaisons() {
        return service.maisons().stream()
                .map(m -> m.getNom() + " - " + m.getAdresse() + " (résident n° " + m.getIdProprietaire() + ")")
                .toList();
    }

    private static double nombre(String texte) {
        try {
            return Double.parseDouble(texte.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new ValidationException("Saisissez un nombre valide.");
        }
    }

    private static <T> StringConverter<T> convertisseur(Function<T, String> libelle) {
        return new StringConverter<>() {
            @Override
            public String toString(T objet) {
                return objet == null ? "" : libelle.apply(objet);
            }

            @Override
            public T fromString(String texte) {
                return null;
            }
        };
    }

    private void erreur(String message) {
        Alert alerte = new Alert(Alert.AlertType.ERROR, message);
        alerte.setHeaderText("Opération impossible");
        alerte.showAndWait();
    }
}
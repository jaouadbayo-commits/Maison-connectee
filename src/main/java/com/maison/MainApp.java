package com.maison;

import com.maison.controller.LoginController;
import com.maison.dao.AppareilDao;
import com.maison.dao.MaisonDao;
import com.maison.dao.PieceDao;
import com.maison.model.Appareil;
import com.maison.model.Maison;
import com.maison.model.Piece;
import com.maison.model.Utilisateur;
import com.maison.service.CommandeService;
import com.maison.service.MaisonException;
import com.maison.util.Session;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.util.List;

public class MainApp extends Application {

    private final MaisonDao maisonDao = new MaisonDao();
    private final PieceDao pieceDao = new PieceDao();
    private final AppareilDao appareilDao = new AppareilDao();
    private final CommandeService commandeService = new CommandeService();
    private Stage stage;

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        new LoginController(stage, this::afficherAccueil).afficher();
    }

    /** Affiche la maison de l'utilisateur connecté (RG2 : il ne voit que sa maison). */
    private void afficherAccueil(Utilisateur utilisateur) {
        BorderPane racine = new BorderPane();
        racine.setPadding(new Insets(15));

        // Barre du haut : titre à gauche, bouton de déconnexion à droite
        Label titre = new Label("Bienvenue " + utilisateur.getPrenom());
        titre.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);

        Button deconnexion = new Button("Se déconnecter");
        deconnexion.setOnAction(e -> seDeconnecter());

        HBox barre = new HBox(10, titre, espace, deconnexion);
        barre.setAlignment(Pos.CENTER_LEFT);
        barre.setPadding(new Insets(0, 0, 15, 0));
        racine.setTop(barre);

        List<Maison> maisons = maisonDao.trouverParProprietaire(utilisateur.getId());
        if (maisons.isEmpty()) {
            racine.setCenter(new Label("Aucune maison n'est associée à ce compte."));
        } else {
            Maison maison = maisons.get(0);
            titre.setText("Maison : " + maison.getNom() + " - " + maison.getAdresse());

            ListView<Piece> listePieces = new ListView<>();
            listePieces.setPrefWidth(250);
            listePieces.getItems().setAll(pieceDao.trouverParMaison(maison.getId()));

            ListView<Appareil> listeAppareils = new ListView<>();
            listeAppareils.setPrefWidth(350);

            // Commandes : bascule, puis réglage du paramètre
            Button bascule = new Button("Allumer / Éteindre");
            bascule.setMaxWidth(Double.MAX_VALUE);

            TextField champParametre = new TextField();
            champParametre.setPromptText("Valeur (0-100, thermostat 10-30)");
            HBox.setHgrow(champParametre, Priority.ALWAYS);

            Button appliquer = new Button("Appliquer");
            HBox ligneParametre = new HBox(8, champParametre, appliquer);

            bascule.setDisable(true);
            champParametre.setDisable(true);
            appliquer.setDisable(true);

            listePieces.getSelectionModel().selectedItemProperty().addListener((obs, ancien, piece) -> {
                if (piece != null) {
                    listeAppareils.getItems().setAll(appareilDao.trouverParPiece(piece.getId()));
                }
            });

            listeAppareils.getSelectionModel().selectedItemProperty().addListener((obs, ancien, appareil) -> {
                boolean rien = appareil == null;
                bascule.setDisable(rien);
                champParametre.setDisable(rien);
                appliquer.setDisable(rien);
                if (appareil != null) {
                    champParametre.setText(String.valueOf(Math.round(appareil.getParametre())));
                }
            });

            bascule.setOnAction(e -> {
                Appareil appareil = listeAppareils.getSelectionModel().getSelectedItem();
                commander(appareil, !appareil.isEtat(), appareil.getParametre(), listePieces, listeAppareils);
            });

            appliquer.setOnAction(e -> {
                Appareil appareil = listeAppareils.getSelectionModel().getSelectedItem();
                try {
                    double valeur = Double.parseDouble(champParametre.getText().trim().replace(',', '.'));
                    commander(appareil, appareil.isEtat(), valeur, listePieces, listeAppareils);
                } catch (NumberFormatException ex) {
                    afficherErreur("Saisissez un nombre pour le paramètre.");
                }
            });

            VBox gauche = new VBox(8, new Label("Pièces"), listePieces);
            VBox droite = new VBox(8, new Label("Appareils"), listeAppareils, bascule, ligneParametre);

            racine.setLeft(gauche);
            racine.setCenter(droite);
            BorderPane.setMargin(gauche, new Insets(0, 15, 0, 0));
        }

        stage.setTitle("Maison connectée - " + utilisateur.getPrenom() + " " + utilisateur.getNom());
        stage.setScene(new Scene(racine, 750, 480));
    }

    /** Envoie la commande au service, puis recharge la liste en gardant l'appareil sélectionné. */
    private void commander(Appareil appareil, boolean etat, double parametre,
                           ListView<Piece> listePieces, ListView<Appareil> listeAppareils) {
        try {
            commandeService.commander(appareil, etat, parametre);

            int index = listeAppareils.getSelectionModel().getSelectedIndex();
            Piece piece = listePieces.getSelectionModel().getSelectedItem();
            listeAppareils.getItems().setAll(appareilDao.trouverParPiece(piece.getId()));
            listeAppareils.getSelectionModel().select(index);
        } catch (MaisonException ex) {
            afficherErreur(ex.getMessage());
        }
    }

    private void afficherErreur(String message) {
        Alert alerte = new Alert(Alert.AlertType.ERROR, message);
        alerte.setHeaderText("Commande impossible");
        alerte.showAndWait();
    }

    /** Vide la session puis renvoie à l'écran de connexion. */
    private void seDeconnecter() {
        Session.fermer();
        new LoginController(stage, this::afficherAccueil).afficher();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
package com.maison;

import com.maison.controller.LoginController;
import com.maison.dao.AppareilDao;
import com.maison.dao.MaisonDao;
import com.maison.dao.PieceDao;
import com.maison.model.Appareil;
import com.maison.model.Maison;
import com.maison.model.Piece;
import com.maison.model.Utilisateur;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.util.List;

public class MainApp extends Application {

    private final MaisonDao maisonDao = new MaisonDao();
    private final PieceDao pieceDao = new PieceDao();
    private final AppareilDao appareilDao = new AppareilDao();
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

        List<Maison> maisons = maisonDao.trouverParProprietaire(utilisateur.getId());
        if (maisons.isEmpty()) {
            racine.setCenter(new Label("Bienvenue " + utilisateur.getPrenom()
                    + ". Aucune maison n'est associée à ce compte."));
        } else {
            Maison maison = maisons.get(0);

            Label titre = new Label("Maison : " + maison.getNom() + " - " + maison.getAdresse());
            titre.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

            ListView<Piece> listePieces = new ListView<>();
            listePieces.setPrefWidth(250);
            listePieces.getItems().setAll(pieceDao.trouverParMaison(maison.getId()));

            ListView<Appareil> listeAppareils = new ListView<>();
            listeAppareils.setPrefWidth(350);

            listePieces.getSelectionModel().selectedItemProperty().addListener((obs, ancien, piece) -> {
                if (piece != null) {
                    listeAppareils.getItems().setAll(appareilDao.trouverParPiece(piece.getId()));
                }
            });

            VBox gauche = new VBox(8, new Label("Pièces"), listePieces);
            VBox droite = new VBox(8, new Label("Appareils"), listeAppareils);

            racine.setTop(titre);
            racine.setLeft(gauche);
            racine.setCenter(droite);
            BorderPane.setMargin(gauche, new Insets(0, 15, 0, 0));
        }

        stage.setTitle("Maison connectée - " + utilisateur.getPrenom() + " " + utilisateur.getNom());
        stage.setScene(new Scene(racine, 700, 450));
    }

    public static void main(String[] args) {
        launch(args);
    }
}
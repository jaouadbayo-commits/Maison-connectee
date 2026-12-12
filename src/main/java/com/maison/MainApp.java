package com.maison;

import com.maison.dao.AppareilDao;
import com.maison.dao.MaisonDao;
import com.maison.dao.PieceDao;
import com.maison.model.Appareil;
import com.maison.model.Maison;
import com.maison.model.Piece;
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

    private final PieceDao pieceDao = new PieceDao();
    private final AppareilDao appareilDao = new AppareilDao();

    @Override
    public void start(Stage stage) {
        // Temporaire : maison de Sara (id_proprietaire = 2) en attendant le login
        List<Maison> maisons = new MaisonDao().trouverParProprietaire(2);
        Maison maison = maisons.get(0);

        Label titre = new Label("Maison : " + maison.getNom() + " - " + maison.getAdresse());
        titre.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        ListView<Piece> listePieces = new ListView<>();
        listePieces.setPrefWidth(250);
        listePieces.getItems().setAll(pieceDao.trouverParMaison(maison.getId()));

        ListView<Appareil> listeAppareils = new ListView<>();
        listeAppareils.setPrefWidth(350);

        // Au clic sur une pièce, les appareils sont lus dans la base
        listePieces.getSelectionModel().selectedItemProperty().addListener((obs, ancien, piece) -> {
            if (piece != null) {
                listeAppareils.getItems().setAll(appareilDao.trouverParPiece(piece.getId()));
            }
        });

        VBox gauche = new VBox(8, new Label("Pièces"), listePieces);
        VBox droite = new VBox(8, new Label("Appareils"), listeAppareils);

        BorderPane racine = new BorderPane();
        racine.setTop(titre);
        racine.setLeft(gauche);
        racine.setCenter(droite);
        racine.setPadding(new Insets(15));
        BorderPane.setMargin(gauche, new Insets(0, 15, 0, 0));

        stage.setTitle("Maison connectée (simulée)");
        stage.setScene(new Scene(racine, 700, 450));
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
package com.maison;

import com.maison.controller.AdminController;
import com.maison.controller.DashboardController;
import com.maison.controller.GestionMaisonController;
import com.maison.controller.JournalController;
import com.maison.controller.LoginController;
import com.maison.controller.RegleController;
import com.maison.dao.AppareilDao;
import com.maison.dao.MaisonDao;
import com.maison.dao.PieceDao;
import com.maison.dao.ScenarioDao;
import com.maison.model.Appareil;
import com.maison.model.Maison;
import com.maison.model.Piece;
import com.maison.model.Role;
import com.maison.model.Scenario;
import com.maison.model.Utilisateur;
import com.maison.service.CommandeService;
import com.maison.service.DashboardService;
import com.maison.service.ExportService;
import com.maison.service.MaisonException;
import com.maison.service.MoteurService;
import com.maison.service.ScenarioService;
import com.maison.service.SimulationService;
import com.maison.util.Session;
import javafx.application.Application;
import javafx.application.Platform;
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
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.time.LocalDateTime;
import java.util.List;

public class MainApp extends Application {

    private final SimulationService simulation = new SimulationService(LocalDateTime.of(2026, 12, 12, 8, 0));
    private final MoteurService moteur = new MoteurService();
    private volatile Integer idMaisonSimulee = null; // null tant qu'aucune maison n'est affichée
    private Label libelleCapteurs;
    private final MaisonDao maisonDao = new MaisonDao();
    private final PieceDao pieceDao = new PieceDao();
    private final AppareilDao appareilDao = new AppareilDao();
    private final ScenarioDao scenarioDao = new ScenarioDao();
    private final CommandeService commandeService = new CommandeService();
    private final ScenarioService scenarioService = new ScenarioService();
    private final DashboardService dashboardService = new DashboardService();
    private final ExportService exportService = new ExportService();
    private Stage stage;

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        new LoginController(stage, this::afficherAccueil).afficher();
    }

    @Override
    public void stop() {
        simulation.arreter(); // ferme le thread de simulation à la fermeture de la fenêtre
    }

    /** Feuille de style commune, appliquée à chaque scène de l'application. */
    private String feuilleStyle() {
        return getClass().getResource("/css/style.css").toExternalForm();
    }

    /** Affiche la maison de l'utilisateur connecté (RG2 : il ne voit que sa maison). */
    private void afficherAccueil(Utilisateur utilisateur) {
        BorderPane racine = new BorderPane();
        racine.setPadding(new Insets(15));

        // Barre du haut : titre, boutons et déconnexion
        Label titre = new Label("Bienvenue " + utilisateur.getPrenom());
        titre.getStyleClass().add("titre-maison");

        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);

        Button deconnexion = new Button("Se déconnecter");
        deconnexion.getStyleClass().add("button-danger");
        deconnexion.setOnAction(e -> seDeconnecter());

        HBox barre = new HBox(10, titre, espace, deconnexion);
        barre.setAlignment(Pos.CENTER_LEFT);
        barre.setPadding(new Insets(0, 0, 15, 0));
        racine.setTop(barre);

        // RF28 : chaque utilisateur consulte son propre journal
        Button monJournal = new Button("Mon journal");
        monJournal.setOnAction(e -> new JournalController(utilisateur.getId()).afficher(stage));
        barre.getChildren().add(1, monJournal);

        // RF4 : les boutons d'administration n'existent que pour l'administrateur
        if (utilisateur.getRole() == Role.ADMIN) {
            Button administration = new Button("Administration");
            administration.setOnAction(e -> new AdminController().afficher(stage));
            barre.getChildren().add(2, administration);

            Button journal = new Button("Journal");
            journal.setOnAction(e -> new JournalController().afficher(stage));
            barre.getChildren().add(2, journal);

            // Gestion des maisons, pièces et appareils (RF6, RF7, RF9)
            Button gestion = new Button("Gestion des maisons");
            gestion.setOnAction(e -> new GestionMaisonController().afficher(stage));
            barre.getChildren().add(2, gestion);
        }

        // Bandeau de simulation : boutons Lancer / Pause et état des capteurs (RF20, RF21)
        libelleCapteurs = new Label("Simulation en pause");
        libelleCapteurs.getStyleClass().add("bandeau-simulation");

        Button lancer = new Button("Lancer");
        lancer.getStyleClass().add("button-principal");
        lancer.setOnAction(e -> simulation.reprendre());

        Button pause = new Button("Pause");
        pause.setOnAction(e -> simulation.mettrePause());

        HBox commandesSimulation = new HBox(8, lancer, pause, libelleCapteurs);
        commandesSimulation.setAlignment(Pos.CENTER_LEFT);
        commandesSimulation.setPadding(new Insets(10, 0, 0, 0));
        racine.setBottom(commandesSimulation);

        // À chaque tick : le moteur traite les règles de la maison (thread de simulation),
        // puis l'affichage est mis à jour dans le thread JavaFX
        simulation.surTick(etat -> {
            Integer idMaison = idMaisonSimulee;
            if (idMaison != null) {
                double heures = simulation.getVitesse().getFacteur() / 3600.0;
                moteur.traiterTick(idMaison, etat, heures);
            }
            Platform.runLater(() ->
                    libelleCapteurs.setText(String.format("%s   |   Extérieur : %.1f °C   |   Luminosité : %.0f %%",
                            etat.heure().toLocalTime().withSecond(0),
                            etat.temperatureExterieure(),
                            etat.luminosite())));
        });

        simulation.demarrer();
        simulation.mettrePause(); // démarrage en pause, l'utilisateur lance avec « Lancer »

        List<Maison> maisons = maisonDao.trouverParProprietaire(utilisateur.getId());
        if (maisons.isEmpty()) {
            racine.setCenter(new Label("Aucune maison n'est associée à ce compte."));
        } else {
            Maison maison = maisons.get(0);
            titre.setText("Maison : " + maison.getNom() + " - " + maison.getAdresse());
            idMaisonSimulee = maison.getId(); // le moteur traite cette maison à chaque tick

            // Tableau de bord (RF24, RF25)
            Button tableauBord = new Button("Tableau de bord");
            tableauBord.setOnAction(e -> {
                try {
                    DashboardController.afficher(stage, dashboardService.charger(maison.getId()));
                } catch (MaisonException ex) {
                    afficherErreur(ex.getMessage());
                }
            });
            barre.getChildren().add(2, tableauBord);

            // Mes règles (RF15, RF18)
            Button mesRegles = new Button("Mes règles");
            mesRegles.setOnAction(e -> new RegleController(maison.getId()).afficher(stage));
            barre.getChildren().add(2, mesRegles);

            // Export CSV des rapports de consommation (RF27)
            Button exporter = new Button("Exporter CSV");
            exporter.setOnAction(e -> {
                FileChooser choix = new FileChooser();
                choix.setTitle("Enregistrer le rapport de consommation");
                choix.setInitialFileName("consommation_maison.csv");
                choix.getExtensionFilters().add(new FileChooser.ExtensionFilter("Fichier CSV", "*.csv"));
                File fichier = choix.showSaveDialog(stage);
                if (fichier != null) {
                    try {
                        exportService.exporterConsommationCsv(maison.getId(), fichier.toPath());
                        Alert ok = new Alert(Alert.AlertType.INFORMATION,
                                "Rapport enregistré : " + fichier.getAbsolutePath());
                        ok.setHeaderText("Export CSV");
                        ok.showAndWait();
                    } catch (MaisonException ex) {
                        afficherErreur(ex.getMessage());
                    }
                }
            });
            barre.getChildren().add(2, exporter);

            // Export PDF des rapports de consommation (RF27)
            Button exporterPdf = new Button("Exporter PDF");
            exporterPdf.setOnAction(e -> {
                FileChooser choix = new FileChooser();
                choix.setTitle("Enregistrer le rapport PDF");
                choix.setInitialFileName("consommation_maison.pdf");
                choix.getExtensionFilters().add(new FileChooser.ExtensionFilter("Fichier PDF", "*.pdf"));
                File fichier = choix.showSaveDialog(stage);
                if (fichier != null) {
                    try {
                        exportService.exporterConsommationPdf(maison.getId(), fichier.toPath());
                        Alert ok = new Alert(Alert.AlertType.INFORMATION,
                                "Rapport PDF enregistré : " + fichier.getAbsolutePath());
                        ok.setHeaderText("Export PDF");
                        ok.showAndWait();
                    } catch (MaisonException ex) {
                        afficherErreur(ex.getMessage());
                    }
                }
            });
            barre.getChildren().add(2, exporterPdf);

            ListView<Piece> listePieces = new ListView<>();
            listePieces.setPrefWidth(250);
            listePieces.getItems().setAll(pieceDao.trouverParMaison(maison.getId()));

            ListView<Appareil> listeAppareils = new ListView<>();
            listeAppareils.setPrefWidth(350);

            // Commandes d'appareils : bascule, puis réglage du paramètre
            Button bascule = new Button("Allumer / Éteindre");
            bascule.setMaxWidth(Double.MAX_VALUE);

            TextField champParametre = new TextField();
            champParametre.setPromptText("Valeur (0-100, thermostat 10-30)");
            HBox.setHgrow(champParametre, Priority.ALWAYS);

            Button appliquer = new Button("Appliquer");
            appliquer.getStyleClass().add("button-principal");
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

            // Scénarios : liste et activation en un clic (RF12, RF14)
            ListView<Scenario> listeScenarios = new ListView<>();
            listeScenarios.setPrefHeight(150);
            listeScenarios.getItems().setAll(scenarioDao.trouverParMaison(maison.getId()));

            Button activerScenario = new Button("Activer le scénario");
            activerScenario.getStyleClass().add("button-principal");
            activerScenario.setMaxWidth(Double.MAX_VALUE);
            activerScenario.setDisable(true);

            listeScenarios.getSelectionModel().selectedItemProperty().addListener((obs, ancien, scenario) ->
                    activerScenario.setDisable(scenario == null));

            activerScenario.setOnAction(e -> {
                Scenario scenario = listeScenarios.getSelectionModel().getSelectedItem();
                try {
                    scenarioService.activer(scenario);
                    Piece piece = listePieces.getSelectionModel().getSelectedItem();
                    if (piece != null) {
                        listeAppareils.getItems().setAll(appareilDao.trouverParPiece(piece.getId()));
                    }
                    Alert ok = new Alert(Alert.AlertType.INFORMATION,
                            "Scénario « " + scenario.getNom() + " » activé.");
                    ok.setHeaderText("Scénario");
                    ok.showAndWait();
                } catch (MaisonException ex) {
                    afficherErreur(ex.getMessage());
                }
            });

            VBox gauche = new VBox(8, new Label("Pièces"), listePieces);
            VBox droite = new VBox(8, new Label("Appareils"), listeAppareils, bascule, ligneParametre);
            VBox bas = new VBox(8, new Label("Scénarios"), listeScenarios, activerScenario);

            HBox milieu = new HBox(15, gauche, droite);
            VBox contenu = new VBox(15, milieu, bas);
            racine.setCenter(contenu);
        }

        stage.setTitle("Maison connectée - " + utilisateur.getPrenom() + " " + utilisateur.getNom());
        Scene scene = new Scene(racine, 800, 650);
        scene.getStylesheets().add(feuilleStyle());
        stage.setScene(scene);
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
        alerte.setHeaderText("Opération impossible");
        alerte.showAndWait();
    }

    /** Arrête le moteur pour cette maison, puis vide la session et renvoie à la connexion. */
    private void seDeconnecter() {
        idMaisonSimulee = null; // le moteur ne traite plus la maison de l'utilisateur déconnecté
        Session.fermer();
        new LoginController(stage, this::afficherAccueil).afficher();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
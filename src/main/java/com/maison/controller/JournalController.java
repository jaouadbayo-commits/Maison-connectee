package com.maison.controller;

import com.maison.dao.JournalDao;
import com.maison.model.Evenement;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Fenêtre « Journal » : consultation filtrée des événements (RF28). */
public class JournalController {

    private static final String TOUS = "Tous";

    private final JournalDao journalDao = new JournalDao();
    private final Integer idUtilisateur; // null = journal global (administrateur)

    /** Journal global, réservé à l'administrateur. */
    public JournalController() {
        this.idUtilisateur = null;
    }

    /** Journal personnel d'un résident : ne contient que ses propres actions. */
    public JournalController(int idUtilisateur) {
        this.idUtilisateur = idUtilisateur;
    }

    public void afficher(Stage proprietaire) {
        Stage fenetre = new Stage();
        fenetre.initOwner(proprietaire);
        fenetre.setTitle(idUtilisateur == null ? "Journal d'événements" : "Mon journal");

        ComboBox<String> type = new ComboBox<>();
        type.getItems().setAll(TOUS, "CONNEXION", "COMMANDE", "SCENARIO", "REGLE", "CONFLIT", "ALERTE");
        type.setValue(TOUS);

        DatePicker debut = new DatePicker(LocalDate.of(2026, 12, 1));
        DatePicker fin = new DatePicker(LocalDate.of(2026, 12, 31));

        ListView<String> liste = new ListView<>();
        liste.setPrefHeight(450);

        Label compteur = new Label();

        Runnable chercher = () -> {
            String t = TOUS.equals(type.getValue()) ? null : type.getValue();
            LocalDateTime d = debut.getValue().atStartOfDay();
            LocalDateTime f = fin.getValue().plusDays(1).atStartOfDay();
            List<Evenement> evenements = idUtilisateur == null
                    ? journalDao.rechercher(t, d, f)
                    : journalDao.rechercherPourUtilisateur(idUtilisateur, t, d, f);
            liste.getItems().clear();
            for (Evenement ev : evenements) {
                liste.getItems().add(ev.dateHeure().toString().replace('T', ' ')
                        + "  [" + ev.type() + "]  " + ev.detail());
            }
            compteur.setText(evenements.size() + " événement(s) (500 maximum)");
        };

        Button actualiser = new Button("Filtrer");
        actualiser.setOnAction(e -> chercher.run());

        HBox filtres = new HBox(8, new Label("Type :"), type,
                new Label("Du :"), debut, new Label("Au :"), fin, actualiser);

        VBox contenu = new VBox(10, filtres, compteur, liste);
        contenu.setPadding(new Insets(15));

        fenetre.setScene(new Scene(contenu, 900, 580));
        fenetre.show();
        chercher.run();
    }
}
package com.maison.controller;

import com.maison.service.DashboardService.Tableau;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/** Fenêtre du tableau de bord (RF24, RF25). */
public class DashboardController {

    public static void afficher(Stage proprietaire, Tableau t) {
        Stage fenetre = new Stage();
        fenetre.initOwner(proprietaire);
        fenetre.setTitle("Tableau de bord");

        // LineChart : évolution par jour (ordre conservé par le DAO)
        LineChart<String, Number> courbe = new LineChart<>(new CategoryAxis(), new NumberAxis());
        courbe.setTitle("Consommation par jour (kWh)");
        courbe.setLegendVisible(false);
        XYChart.Series<String, Number> serieJour = new XYChart.Series<>();
        t.parJour().forEach((jour, kwh) -> serieJour.getData().add(new XYChart.Data<>(jour, kwh)));
        courbe.getData().add(serieJour);

        // BarChart : consommation par pièce
        BarChart<String, Number> barres = new BarChart<>(new CategoryAxis(), new NumberAxis());
        barres.setTitle("Consommation par pièce (kWh)");
        barres.setLegendVisible(false);
        XYChart.Series<String, Number> seriePiece = new XYChart.Series<>();
        t.parPiece().forEach((piece, kwh) -> seriePiece.getData().add(new XYChart.Data<>(piece, kwh)));
        barres.getData().add(seriePiece);

        // PieChart : répartition par appareil
        PieChart camembert = new PieChart();
        camembert.setTitle("Répartition par appareil");
        t.parAppareil().forEach((nom, kwh) -> camembert.getData().add(new PieChart.Data(nom, kwh)));

        // Indicateurs
        Label cout = new Label(String.format("Coût estimé : %.2f DH", t.coutEstime()));
        Label actifs = new Label("Appareils allumés : " + t.appareilsActifs());
        Label regles = new Label("Règles déclenchées : " + t.reglesDeclenchees());
        cout.setStyle("-fx-font-weight: bold;");

        // Alertes récentes (RF24)
        VBox alertes = new VBox(4, new Label("Alertes récentes"));
        for (String alerte : t.alertes()) {
            alertes.getChildren().add(new Label("• " + alerte));
        }

        HBox graphiques = new HBox(10, courbe, barres);
        VBox contenu = new VBox(12, new HBox(25, cout, actifs, regles), graphiques, camembert, alertes);
        contenu.setPadding(new Insets(15));

        ScrollPane defilement = new ScrollPane(contenu);
        defilement.setFitToWidth(true);

        fenetre.setScene(new Scene(defilement, 1000, 750));
        fenetre.show();
    }
}
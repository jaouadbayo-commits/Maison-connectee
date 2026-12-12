package com.maison.service;

import com.maison.dao.DashboardDao;
import com.maison.dao.MaisonDao;
import com.maison.model.Role;
import com.maison.model.Utilisateur;
import com.maison.util.Session;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/** Export des rapports de consommation en CSV (RF27). */
public class ExportService {

    private final DashboardDao dashboardDao = new DashboardDao();
    private final MaisonDao maisonDao = new MaisonDao();

    /** Écrit le rapport par pièce, par appareil et par jour dans un fichier CSV. */
    public void exporterConsommationCsv(int idMaison, Path fichier) {
        Utilisateur utilisateur = Session.getUtilisateur();
        if (utilisateur == null) {
            throw new AccesRefuseException("Vous devez être connecté pour exporter.");
        }
        // RG2 : un résident n'exporte que sa maison
        if (utilisateur.getRole() != Role.ADMIN) {
            int proprietaire = maisonDao.trouverParId(idMaison)
                    .orElseThrow(() -> new ElementIntrouvableException("Maison introuvable."))
                    .getIdProprietaire();
            if (proprietaire != utilisateur.getId()) {
                throw new AccesRefuseException("Cette maison ne vous appartient pas.");
            }
        }

        try (Writer writer = Files.newBufferedWriter(fichier, StandardCharsets.UTF_8);
             CSVPrinter csv = new CSVPrinter(writer, CSVFormat.DEFAULT.builder()
                     .setDelimiter(';')
                     .setHeader("Section", "Libellé", "Consommation (kWh)")
                     .build())) {

            ecrireSection(csv, "Par pièce", dashboardDao.consoParPiece(idMaison));
            ecrireSection(csv, "Par appareil", dashboardDao.consoParAppareil(idMaison));
            ecrireSection(csv, "Par jour", dashboardDao.consoParJour(idMaison));
        } catch (IOException e) {
            throw new MaisonException("Écriture du fichier CSV impossible", e);
        }
    }

    private void ecrireSection(CSVPrinter csv, String section, Map<String, Double> valeurs) throws IOException {
        for (Map.Entry<String, Double> e : valeurs.entrySet()) {
            csv.printRecord(section, e.getKey(), String.format("%.3f", e.getValue()).replace('.', ','));
        }
    }
}
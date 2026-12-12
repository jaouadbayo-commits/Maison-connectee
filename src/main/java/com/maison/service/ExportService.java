package com.maison.service;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.maison.dao.DashboardDao;
import com.maison.dao.MaisonDao;
import com.maison.model.Role;
import com.maison.model.Utilisateur;
import com.maison.util.Session;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;

import java.awt.Color;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/** Export des rapports de consommation en CSV et en PDF (RF27). */
public class ExportService {

    private final DashboardDao dashboardDao = new DashboardDao();
    private final MaisonDao maisonDao = new MaisonDao();

    /** Écrit le rapport par pièce, par appareil et par jour dans un fichier CSV. */
    public void exporterConsommationCsv(int idMaison, Path fichier) {
        verifierAcces(idMaison);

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

    /** Écrit le rapport de consommation (par pièce, appareil et jour) en PDF (RF27). */
    public void exporterConsommationPdf(int idMaison, Path fichier) {
        verifierAcces(idMaison);

        Document document = new Document();
        try (FileOutputStream sortie = new FileOutputStream(fichier.toFile())) {
            PdfWriter.getInstance(document, sortie);
            document.open();

            Font titre = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16);
            Font entete = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11);
            Font texte = FontFactory.getFont(FontFactory.HELVETICA, 10);

            document.add(new Paragraph("Rapport de consommation - Maison connectée", titre));
            document.add(new Paragraph(" "));

            ajouterTableau(document, "Consommation par pièce",
                    dashboardDao.consoParPiece(idMaison), "Pièce", entete, texte);
            ajouterTableau(document, "Consommation par appareil",
                    dashboardDao.consoParAppareil(idMaison), "Appareil", entete, texte);
            ajouterTableau(document, "Consommation par jour",
                    dashboardDao.consoParJour(idMaison), "Jour", entete, texte);
        } catch (Exception e) {
            throw new MaisonException("Écriture du fichier PDF impossible", e);
        } finally {
            if (document.isOpen()) {
                document.close();
            }
        }
    }

    /** RG2 : un résident n'exporte que les données de sa maison. */
    private void verifierAcces(int idMaison) {
        Utilisateur utilisateur = Session.getUtilisateur();
        if (utilisateur == null) {
            throw new AccesRefuseException("Vous devez être connecté pour exporter.");
        }
        if (utilisateur.getRole() != Role.ADMIN) {
            int proprietaire = maisonDao.trouverParId(idMaison)
                    .orElseThrow(() -> new ElementIntrouvableException("Maison introuvable."))
                    .getIdProprietaire();
            if (proprietaire != utilisateur.getId()) {
                throw new AccesRefuseException("Cette maison ne vous appartient pas.");
            }
        }
    }

    private void ecrireSection(CSVPrinter csv, String section, Map<String, Double> valeurs) throws IOException {
        for (Map.Entry<String, Double> e : valeurs.entrySet()) {
            csv.printRecord(section, e.getKey(), String.format("%.3f", e.getValue()).replace('.', ','));
        }
    }

    private void ajouterTableau(Document document, String titreSection, Map<String, Double> valeurs,
                                String colonne, Font entete, Font texte) throws Exception {
        document.add(new Paragraph(titreSection, entete));
        PdfPTable table = new PdfPTable(2);
        table.setWidthPercentage(100);
        table.setWidths(new float[] {3f, 1f});

        table.addCell(cellule(colonne, entete, true));
        table.addCell(cellule("Consommation (kWh)", entete, true));

        for (Map.Entry<String, Double> e : valeurs.entrySet()) {
            table.addCell(cellule(e.getKey(), texte, false));
            table.addCell(cellule(String.format("%.3f", e.getValue()), texte, false));
        }
        document.add(table);
        document.add(new Paragraph(" "));
    }

    private PdfPCell cellule(String texte, Font police, boolean fond) {
        PdfPCell cell = new PdfPCell(new Phrase(texte, police));
        cell.setPadding(5);
        if (fond) {
            cell.setBackgroundColor(new Color(230, 230, 230));
        }
        return cell;
    }
}
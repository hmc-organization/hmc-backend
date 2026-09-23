package ma.ensi.hmc.modules.prescriptions.service;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import ma.ensi.hmc.modules.prescriptions.model.Prescription;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;

class PrescriptionPdfGenerator {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private PrescriptionPdfGenerator() {
    }

    static byte[] generate(Prescription prescription) {
        Document document = new Document(PageSize.A4, 50, 50, 60, 50);
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        try {
            PdfWriter.getInstance(document, out);
            document.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, Color.DARK_GRAY);
            Font subtitleFont = FontFactory.getFont(FontFactory.HELVETICA, 11, Color.GRAY);
            Font labelFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.BLACK);
            Font valueFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.BLACK);
            Font sectionFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13, Color.DARK_GRAY);

            Paragraph header = new Paragraph("HMC - Health Medical Connect", titleFont);
            header.setAlignment(Element.ALIGN_CENTER);
            document.add(header);

            Paragraph subtitle = new Paragraph("Ordonnance Medicale", subtitleFont);
            subtitle.setAlignment(Element.ALIGN_CENTER);
            subtitle.setSpacingAfter(20);
            document.add(subtitle);

            PdfPTable infoTable = new PdfPTable(2);
            infoTable.setWidthPercentage(100);
            infoTable.setSpacingAfter(20);

            addInfoRow(infoTable, "Patient", prescription.getPatient().getFirstName() + " " + prescription.getPatient().getLastName(), labelFont, valueFont);
            addInfoRow(infoTable, "CIN", prescription.getPatient().getCin(), labelFont, valueFont);
            addInfoRow(infoTable, "Prescrit par", "Dr. " + prescription.getDoctor().getFirstName() + " " + prescription.getDoctor().getLastName()
                    + (prescription.getDoctor().getGrade() != null ? " (" + prescription.getDoctor().getGrade().getLabel() + ")" : ""), labelFont, valueFont);
            addInfoRow(infoTable, "Date", prescription.getCreatedAt() != null ? prescription.getCreatedAt().format(DATE_FORMAT) : "-", labelFont, valueFont);
            addInfoRow(infoTable, "Statut", prescription.getStatus() != null ? prescription.getStatus().name() : "-", labelFont, valueFont);
            document.add(infoTable);

            Paragraph medicationTitle = new Paragraph("Medicament prescrit", sectionFont);
            medicationTitle.setSpacingAfter(10);
            document.add(medicationTitle);

            PdfPTable medTable = new PdfPTable(2);
            medTable.setWidthPercentage(100);
            medTable.setWidths(new float[]{1, 2});
            medTable.setSpacingAfter(20);

            addInfoRow(medTable, "Medicament", prescription.getMedication(), labelFont, valueFont);
            addInfoRow(medTable, "Dosage", prescription.getDosage(), labelFont, valueFont);
            addInfoRow(medTable, "Duree", prescription.getDuration() != null ? prescription.getDuration() : "-", labelFont, valueFont);
            document.add(medTable);

            if (prescription.getInstructions() != null && !prescription.getInstructions().isBlank()) {
                Paragraph instructionsTitle = new Paragraph("Instructions", sectionFont);
                instructionsTitle.setSpacingAfter(8);
                document.add(instructionsTitle);
                document.add(new Paragraph(prescription.getInstructions(), valueFont));
            }

            Paragraph footer = new Paragraph("\n\nDocument genere automatiquement - HMC System", subtitleFont);
            footer.setSpacingBefore(40);
            footer.setAlignment(Element.ALIGN_CENTER);
            document.add(footer);

            document.close();
        } catch (DocumentException e) {
            throw new RuntimeException("Failed to generate prescription PDF", e);
        }

        return out.toByteArray();
    }

    private static void addInfoRow(PdfPTable table, String label, String value, Font labelFont, Font valueFont) {
        PdfPCell labelCell = new PdfPCell(new Phrase(label, labelFont));
        labelCell.setBorder(Rectangle.NO_BORDER);
        labelCell.setPaddingBottom(6);
        table.addCell(labelCell);

        PdfPCell valueCell = new PdfPCell(new Phrase(value != null ? value : "-", valueFont));
        valueCell.setBorder(Rectangle.NO_BORDER);
        valueCell.setPaddingBottom(6);
        table.addCell(valueCell);
    }
}

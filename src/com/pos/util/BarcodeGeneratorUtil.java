package com.pos.util;

import com.pos.model.Product;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.oned.Code128Writer;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Utility to generate Barcode PDF files.
 */
public class BarcodeGeneratorUtil {

    private static final String OUTPUT_DIR = "barcodes";

    public static String saveBarcodeToFile(Product product) {
        File dir = new File(OUTPUT_DIR);
        if (!dir.exists()) dir.mkdirs();

        String fileName = OUTPUT_DIR + "/" + product.getBarcode() + ".pdf";

        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage(new org.apache.pdfbox.pdmodel.common.PDRectangle(300, 200)); // Small label size
            document.addPage(page);

            // Generate Barcode Image using ZXing
            Code128Writer barcodeWriter = new Code128Writer();
            BitMatrix bitMatrix = barcodeWriter.encode(product.getBarcode(), BarcodeFormat.CODE_128, 200, 60);
            BufferedImage barcodeImage = MatrixToImageWriter.toBufferedImage(bitMatrix);

            // Convert to byte array for PDFBox
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(barcodeImage, "png", baos);
            PDImageXObject pdImage = PDImageXObject.createFromByteArray(document, baos.toByteArray(), "barcode");

            try (PDPageContentStream contentStream = new PDPageContentStream(document, page)) {
                // Draw text
                contentStream.beginText();
                contentStream.setFont(PDType1Font.HELVETICA_BOLD, 14);
                contentStream.newLineAtOffset(20, 170);
                contentStream.showText("ASKAR - " + product.getName());
                contentStream.endText();

                contentStream.beginText();
                contentStream.setFont(PDType1Font.HELVETICA, 10);
                contentStream.newLineAtOffset(20, 155);
                contentStream.showText("Category: " + (product.getCategoryName() != null ? product.getCategoryName() : "N/A"));
                contentStream.newLineAtOffset(120, 0);
                contentStream.showText("Price: $" + String.format("%.2f", product.getPrice()));
                contentStream.endText();

                // Draw Barcode Image
                contentStream.drawImage(pdImage, 50, 60, 200, 60);

                // Draw barcode text below image
                contentStream.beginText();
                contentStream.setFont(PDType1Font.COURIER, 12);
                contentStream.newLineAtOffset(100, 45);
                contentStream.showText(product.getBarcode());
                contentStream.endText();

                // Generated Date
                contentStream.beginText();
                contentStream.setFont(PDType1Font.HELVETICA, 8);
                contentStream.newLineAtOffset(20, 20);
                contentStream.showText("Generated: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
                contentStream.endText();
            }

            document.save(fileName);
            System.out.println("Barcode PDF saved: " + fileName);
            return fileName;

        } catch (Exception e) {
            System.err.println("Error saving barcode PDF: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }
}

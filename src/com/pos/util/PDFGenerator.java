package com.pos.util;

import com.pos.model.Invoice;
import com.pos.model.SaleItem;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;

import java.io.File;
import java.util.List;

/**
 * Generates true PDF invoice files using Apache PDFBox.
 */
public class PDFGenerator {

    private static final String OUTPUT_DIR = "invoices";

    public static String generateInvoicePDF(Invoice invoice, List<SaleItem> items) {
        File dir = new File(OUTPUT_DIR);
        if (!dir.exists()) dir.mkdirs();

        // Use a unique filename to prevent "File in use" errors when updating
        String fileName = OUTPUT_DIR + "/" + invoice.getInvoiceNumber() + "_" + System.currentTimeMillis() + ".pdf";

        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage();
            document.addPage(page);

            try (PDPageContentStream contentStream = new PDPageContentStream(document, page)) {
                
                float centerX = page.getMediaBox().getWidth() / 2;
                
                // Draw Header "ASKAR"
                contentStream.beginText();
                contentStream.setFont(PDType1Font.HELVETICA_BOLD, 28);
                float askarWidth = PDType1Font.HELVETICA_BOLD.getStringWidth("ASKAR") / 1000 * 28;
                contentStream.newLineAtOffset(centerX - (askarWidth / 2), 730);
                contentStream.showText("ASKAR");
                contentStream.endText();
                
                // Invoice Number
                contentStream.beginText();
                contentStream.setFont(PDType1Font.HELVETICA_BOLD, 14);
                String invStr = "Invoice: " + invoice.getInvoiceNumber();
                float invWidth = PDType1Font.HELVETICA_BOLD.getStringWidth(invStr) / 1000 * 14;
                contentStream.newLineAtOffset(centerX - (invWidth / 2), 690);
                contentStream.showText(invStr);
                contentStream.endText();

                // Format Date
                String dateStr = invoice.getCreatedAt() != null ? invoice.getCreatedAt().toString() : java.time.LocalDateTime.now().toString();
                try {
                    // Try to parse and format if it's a standard timestamp
                    java.time.LocalDateTime dt = java.time.LocalDateTime.parse(dateStr.replace(" ", "T"));
                    dateStr = dt.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd hh:mm a"));
                } catch (Exception ignored) {}

                // Details (Date, Cashier, Payment)
                contentStream.beginText();
                contentStream.setFont(PDType1Font.HELVETICA, 12);
                
                String dateLine = "Date: " + dateStr;
                float dateWidth = PDType1Font.HELVETICA.getStringWidth(dateLine) / 1000 * 12;
                contentStream.newLineAtOffset(centerX - (dateWidth / 2), 660);
                contentStream.showText(dateLine);
                contentStream.endText();
                
                contentStream.beginText();
                String cashierLine = "Cashier: " + (invoice.getCashierName() != null ? invoice.getCashierName() : "N/A");
                float cashierWidth = PDType1Font.HELVETICA.getStringWidth(cashierLine) / 1000 * 12;
                contentStream.newLineAtOffset(centerX - (cashierWidth / 2), 640);
                contentStream.showText(cashierLine);
                contentStream.endText();

                contentStream.beginText();
                String paymentLine = "Payment: " + (invoice.getPaymentMethod() != null ? invoice.getPaymentMethod().toUpperCase() : "CASH");
                float paymentWidth = PDType1Font.HELVETICA.getStringWidth(paymentLine) / 1000 * 12;
                contentStream.newLineAtOffset(centerX - (paymentWidth / 2), 620);
                contentStream.showText(paymentLine);
                contentStream.endText();

                // Top Line
                contentStream.moveTo(50, 590);
                contentStream.lineTo(550, 590);
                contentStream.setLineWidth(0.5f);
                contentStream.stroke();

                // Table Headers
                contentStream.beginText();
                contentStream.setFont(PDType1Font.HELVETICA_BOLD, 12);
                contentStream.newLineAtOffset(50, 560);
                contentStream.showText("Product");
                contentStream.newLineAtOffset(250, 0);
                contentStream.showText("Qty");
                contentStream.newLineAtOffset(80, 0);
                contentStream.showText("Price");
                contentStream.newLineAtOffset(80, 0);
                contentStream.showText("Subtotal");
                contentStream.endText();
                
                int y = 530;
                contentStream.setFont(PDType1Font.HELVETICA, 12);
                
                for (SaleItem item : items) {
                    contentStream.beginText();
                    
                    String name = item.getProductName() != null ? item.getProductName() : "Item";
                    if (name.length() > 25) name = name.substring(0, 22) + "...";
                    
                    contentStream.newLineAtOffset(50, y);
                    contentStream.showText(name);
                    contentStream.newLineAtOffset(250, 0);
                    contentStream.showText(String.valueOf(item.getQuantity()));
                    contentStream.newLineAtOffset(80, 0);
                    contentStream.showText(String.format("%.2f EGP", item.getUnitPrice()));
                    contentStream.newLineAtOffset(80, 0);
                    contentStream.showText(String.format("%.2f EGP", item.getSubtotal()));
                    contentStream.endText();
                    
                    y -= 30;
                    
                    if (y < 150) {
                        contentStream.close();
                        page = new PDPage();
                        document.addPage(page);
                        y = 700;
                    }
                }

                // Bottom Line
                contentStream.moveTo(50, y - 10);
                contentStream.lineTo(550, y - 10);
                contentStream.stroke();

                // Total
                contentStream.beginText();
                contentStream.setFont(PDType1Font.HELVETICA_BOLD, 20);
                String totalStr = String.format("TOTAL: %.2f EGP", invoice.getTotalAmount());
                float totalWidth = PDType1Font.HELVETICA_BOLD.getStringWidth(totalStr) / 1000 * 20;
                contentStream.newLineAtOffset(centerX - (totalWidth / 2), y - 50);
                contentStream.showText(totalStr);
                contentStream.endText();

                // Footer Text
                contentStream.beginText();
                contentStream.setFont(PDType1Font.HELVETICA, 12);
                String footerStr = "Thank you for your purchase!";
                float footerWidth = PDType1Font.HELVETICA.getStringWidth(footerStr) / 1000 * 12;
                contentStream.newLineAtOffset(centerX - (footerWidth / 2), y - 90);
                contentStream.showText(footerStr);
                contentStream.endText();
                
                // Add Barcode Image using ZXing
                try {
                    com.google.zxing.oned.Code128Writer barcodeWriter = new com.google.zxing.oned.Code128Writer();
                    com.google.zxing.common.BitMatrix bitMatrix = barcodeWriter.encode(invoice.getInvoiceNumber(), com.google.zxing.BarcodeFormat.CODE_128, 200, 50);
                    java.awt.image.BufferedImage barcodeImage = com.google.zxing.client.j2se.MatrixToImageWriter.toBufferedImage(bitMatrix);
                    
                    java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
                    javax.imageio.ImageIO.write(barcodeImage, "png", baos);
                    org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject pdImage = org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject.createFromByteArray(document, baos.toByteArray(), "barcode");
                    
                    // Draw Barcode Image centered at the bottom
                    contentStream.drawImage(pdImage, centerX - 100, y - 160, 200, 50);
                } catch (Exception e) {
                    System.err.println("Failed to generate barcode on invoice: " + e.getMessage());
                }
            }

            document.save(fileName);
            System.out.println("Invoice PDF saved: " + fileName);
            return fileName;

        } catch (Exception e) {
            System.err.println("Error generating PDF invoice: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }

    public static String generateReturnReceiptPDF(Invoice invoice, List<SaleItem> returnedItems, double refundAmount) {
        File dir = new File(OUTPUT_DIR);
        if (!dir.exists()) dir.mkdirs();

        String fileName = OUTPUT_DIR + "/RETURN-" + invoice.getInvoiceNumber() + ".pdf";

        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage();
            document.addPage(page);

            try (PDPageContentStream contentStream = new PDPageContentStream(document, page)) {
                float centerX = page.getMediaBox().getWidth() / 2;
                
                // Draw Header "ASKAR"
                contentStream.beginText();
                contentStream.setFont(PDType1Font.HELVETICA_BOLD, 28);
                float askarWidth = PDType1Font.HELVETICA_BOLD.getStringWidth("ASKAR") / 1000 * 28;
                contentStream.newLineAtOffset(centerX - (askarWidth / 2), 730);
                contentStream.showText("ASKAR");
                contentStream.endText();
                
                // Return Receipt Title
                contentStream.beginText();
                contentStream.setFont(PDType1Font.HELVETICA_BOLD, 14);
                String invStr = "RETURN RECEIPT: " + invoice.getInvoiceNumber();
                float invWidth = PDType1Font.HELVETICA_BOLD.getStringWidth(invStr) / 1000 * 14;
                contentStream.newLineAtOffset(centerX - (invWidth / 2), 690);
                contentStream.showText(invStr);
                contentStream.endText();

                // Format Date
                String dateStr = java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd hh:mm a"));

                // Details (Date, Cashier)
                contentStream.beginText();
                contentStream.setFont(PDType1Font.HELVETICA, 12);
                
                String dateLine = "Return Date: " + dateStr;
                float dateWidth = PDType1Font.HELVETICA.getStringWidth(dateLine) / 1000 * 12;
                contentStream.newLineAtOffset(centerX - (dateWidth / 2), 660);
                contentStream.showText(dateLine);
                contentStream.endText();
                
                contentStream.beginText();
                String cashierLine = "Original Cashier: " + (invoice.getCashierName() != null ? invoice.getCashierName() : "N/A");
                float cashierWidth = PDType1Font.HELVETICA.getStringWidth(cashierLine) / 1000 * 12;
                contentStream.newLineAtOffset(centerX - (cashierWidth / 2), 640);
                contentStream.showText(cashierLine);
                contentStream.endText();

                // Top Line
                contentStream.moveTo(50, 590);
                contentStream.lineTo(550, 590);
                contentStream.setLineWidth(0.5f);
                contentStream.stroke();

                // Table Headers
                contentStream.beginText();
                contentStream.setFont(PDType1Font.HELVETICA_BOLD, 12);
                contentStream.newLineAtOffset(50, 560);
                contentStream.showText("Returned Product");
                contentStream.newLineAtOffset(250, 0);
                contentStream.showText("Qty");
                contentStream.newLineAtOffset(80, 0);
                contentStream.showText("Price");
                contentStream.newLineAtOffset(80, 0);
                contentStream.showText("Subtotal");
                contentStream.endText();
                
                int y = 530;
                contentStream.setFont(PDType1Font.HELVETICA, 12);
                
                for (SaleItem item : returnedItems) {
                    contentStream.beginText();
                    
                    String name = item.getProductName() != null ? item.getProductName() : "Item";
                    if (name.length() > 25) name = name.substring(0, 22) + "...";
                    
                    contentStream.newLineAtOffset(50, y);
                    contentStream.showText(name);
                    contentStream.newLineAtOffset(250, 0);
                    contentStream.showText(String.valueOf(item.getQuantity()));
                    contentStream.newLineAtOffset(80, 0);
                    contentStream.showText(String.format("%.2f EGP", item.getUnitPrice()));
                    contentStream.newLineAtOffset(80, 0);
                    contentStream.showText(String.format("%.2f EGP", item.getQuantity() * item.getUnitPrice()));
                    contentStream.endText();
                    
                    y -= 30;
                }

                // Bottom Line
                contentStream.moveTo(50, y - 10);
                contentStream.lineTo(550, y - 10);
                contentStream.stroke();

                // Refund Amount
                contentStream.beginText();
                contentStream.setFont(PDType1Font.HELVETICA_BOLD, 20);
                String totalStr = String.format("REFUNDED: %.2f EGP", refundAmount);
                float totalWidth = PDType1Font.HELVETICA_BOLD.getStringWidth(totalStr) / 1000 * 20;
                contentStream.newLineAtOffset(centerX - (totalWidth / 2), y - 50);
                contentStream.showText(totalStr);
                contentStream.endText();

                // Footer Text
                contentStream.beginText();
                contentStream.setFont(PDType1Font.HELVETICA, 12);
                String footerStr = "Thank you! Return processed successfully.";
                float footerWidth = PDType1Font.HELVETICA.getStringWidth(footerStr) / 1000 * 12;
                contentStream.newLineAtOffset(centerX - (footerWidth / 2), y - 90);
                contentStream.showText(footerStr);
                contentStream.endText();
            }

            document.save(fileName);
            System.out.println("Return Receipt PDF saved: " + fileName);
            return fileName;

        } catch (Exception e) {
            System.err.println("Error generating PDF return receipt: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }

    public static String generateMonthlyReportPDF(java.util.List<com.pos.model.Sale> sales) {
        String dir = "reports";
        new java.io.File(dir).mkdirs();
        String fileName = dir + "/Monthly_Report_" + System.currentTimeMillis() + ".pdf";

        try (org.apache.pdfbox.pdmodel.PDDocument document = new org.apache.pdfbox.pdmodel.PDDocument()) {
            org.apache.pdfbox.pdmodel.PDPage page = new org.apache.pdfbox.pdmodel.PDPage();
            document.addPage(page);

            try (org.apache.pdfbox.pdmodel.PDPageContentStream contentStream = new org.apache.pdfbox.pdmodel.PDPageContentStream(document, page)) {
                contentStream.beginText();
                contentStream.setFont(org.apache.pdfbox.pdmodel.font.PDType1Font.HELVETICA_BOLD, 20);
                contentStream.newLineAtOffset(50, 700);
                contentStream.showText("ASKAR Monthly Sales Report");
                contentStream.endText();

                double totalRevenue = 0;
                for (com.pos.model.Sale s : sales) {
                    totalRevenue += s.getFinalAmount();
                }

                contentStream.beginText();
                contentStream.setFont(org.apache.pdfbox.pdmodel.font.PDType1Font.HELVETICA, 12);
                contentStream.newLineAtOffset(50, 650);
                contentStream.showText("Total Sales Transactions: " + sales.size());
                contentStream.newLineAtOffset(0, -20);
                contentStream.showText(String.format("Total Revenue: %.2f EGP", totalRevenue));
                contentStream.endText();
            }

            document.save(fileName);
            return fileName;

        } catch (Exception e) {
            System.err.println("Error generating monthly report PDF: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }
}

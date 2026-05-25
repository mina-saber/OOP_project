package com.pos.util;

/**
 * Generates unique barcodes in PRD-XXXXXX format.
 */
public class BarcodeGenerator {

    private static int counter = 0;

    /**
     * Generate the next barcode in sequence.
     * Format: PRD-XXXXXX (e.g., PRD-000001)
     */
    public static String generate() {
        counter++;
        return String.format("PRD-%06d", counter);
    }

    /**
     * Generate a barcode from a specific number.
     */
    public static String generate(int number) {
        return String.format("PRD-%06d", number);
    }

    /**
     * Set the counter (called during startup to sync with DB).
     */
    public static void setCounter(int value) {
        counter = value;
    }
}

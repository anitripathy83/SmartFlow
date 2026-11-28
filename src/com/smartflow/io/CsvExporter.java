package com.smartflow.io;

import com.smartflow.exception.DataPersistenceException;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

/**
 * Writes any list of {@link Exportable} objects to a CSV file that opens in
 * Excel or Google Sheets. The bounded generic type {@code <T extends Exportable>}
 * lets the same method export run records or anything else in future.
 */
public final class CsvExporter {

    private CsvExporter() {
    }

    public static <T extends Exportable> void export(List<T> items, File file) throws DataPersistenceException {
        if (items == null || items.isEmpty()) {
            throw new DataPersistenceException("There is nothing to export yet.", null);
        }
        try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(file.toPath(), StandardCharsets.UTF_8))) {
            out.println(join(items.get(0).getCsvHeader()));
            for (T item : items) {
                out.println(join(item.toCsvRow()));
            }
            if (out.checkError()) {
                throw new IOException("Write error while exporting CSV");
            }
        } catch (IOException e) {
            throw new DataPersistenceException("Could not export CSV to " + file.getName(), e);
        }
    }

    private static String join(String[] values) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(escape(values[i]));
        }
        return sb.toString();
    }

    /** Quotes a value if it contains a comma, quote or line break (RFC 4180). */
    static String escape(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}

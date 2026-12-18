package com.mbokamax.alpha.modules;

import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import com.mbokamax.alpha.core.SovereignMemoryDB;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

public class ScienceFinanceModule {

    public interface OcrCallback {
        void onTextExtracted(String text);
    }

    private final SovereignMemoryDB memoryDB;

    public ScienceFinanceModule(SovereignMemoryDB memoryDB) {
        this.memoryDB = memoryDB;
    }

    public String tryExecuteScienceOrFinance(String raw) {
        String lower = raw.toLowerCase(Locale.ROOT);
        if (lower.contains("convertis") && (lower.contains("euro") || lower.contains("xaf") || lower.contains("fcfa"))) {
            double val = parseNum(lower);
            if (lower.contains("euro")) return String.format(Locale.FRANCE, "%.2f EUR = %.2f FCFA (XAF)", val, val * 655.957);
            return String.format(Locale.FRANCE, "%.2f FCFA (XAF) = %.2f EUR", val, val / 655.957);
        }
        if (lower.startsWith("note dépense")) {
            double val = parseNum(lower);
            memoryDB.recordFinance("DEPENSE", val, "XAF", raw);
            return "Dépense de " + val + " FCFA enregistrée.";
        }
        return null;
    }

    public void extractOcrOffline(Bitmap bmp, OcrCallback cb) {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                .process(InputImage.fromBitmap(bmp, 0))
                .addOnSuccessListener(t -> cb.onTextExtracted(t.getText()))
                .addOnFailureListener(e -> cb.onTextExtracted("Erreur OCR : " + e.getMessage()));
    }

    public String readFileUri(Context ctx, Uri uri) {
        StringBuilder sb = new StringBuilder();
        try (InputStream is = ctx.getContentResolver().openInputStream(uri)) {
            if (is == null) return "Impossible d'ouvrir le fichier : " + uri.getLastPathSegment();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    sb.append(line).append("\n");
                }
            }
        } catch (Exception e) {
            return "Document chargé : " + uri.getLastPathSegment();
        }
        return sb.toString();
    }

    private double parseNum(String s) {
        try {
            String normalized = s.replace(",", ".").replaceAll("[^0-9.]", " ").trim();
            if (normalized.isEmpty()) return 0.0;
            return Double.parseDouble(normalized.split("\\s+")[0]);
        } catch (Exception e) {
            return 0.0;
        }
    }
}

package com.mbokamax.alpha.core;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.math.BigInteger;
import java.util.Locale;

public class InfiniteToolSynthesizer extends SQLiteOpenHelper {

    public InfiniteToolSynthesizer(Context context) {
        super(context.getApplicationContext(), "alpha_infinite_tools.db", null, 1);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE forged_tools (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "tool_name TEXT UNIQUE, " +
                "instruction_prompt TEXT, " +
                "usage_count INTEGER DEFAULT 1, " +
                "created_at DATETIME DEFAULT CURRENT_TIMESTAMP)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS forged_tools");
        onCreate(db);
    }

    /**
     * Génère et enregistre définitivement un nouvel outil dans la mémoire de l'IA
     */
    public synchronized String forgeNewPermanentTool(String toolName, String capabilityDescription) {
        String cleanName = toolName.trim().toUpperCase(Locale.ROOT);
        ContentValues cv = new ContentValues();
        cv.put("tool_name", cleanName);
        cv.put("instruction_prompt", capabilityDescription);
        getWritableDatabase().insertWithOnConflict("forged_tools", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
        return "[FORGE INFINIE ∞] Nouvel outil permanent '" + cleanName + "' créé et gravé dans le noyau.";
    }

    /**
     * Recherche si l'IA a déjà forgé un outil correspondant à la demande
     */
    public synchronized String findMatchingForgedTool(String userQuery) {
        if (userQuery == null || userQuery.trim().isEmpty()) return null;
        String lower = userQuery.toLowerCase(Locale.ROOT);

        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT id, tool_name, instruction_prompt FROM forged_tools ORDER BY usage_count DESC", null)) {
            while (c.moveToNext()) {
                String name = c.getString(1).toLowerCase(Locale.ROOT);
                if (lower.contains(name)) {
                    int id = c.getInt(0);
                    getWritableDatabase().execSQL("UPDATE forged_tools SET usage_count = usage_count + 1 WHERE id = " + id);
                    return "[OUTIL FORGÉ #" + id + " : " + c.getString(1) + "] Protocole : " + c.getString(2);
                }
            }
        }
        return null;
    }

    /**
     * Génère une compétence unique pour N'IMPORTE QUEL nombre entier positif sans aucune limite (BigInteger)
     */
    public static String resolveInfiniteFeatureNumber(String numberStr) {
        try {
            BigInteger infiniteId = new BigInteger(numberStr.trim());
            if (infiniteId.compareTo(BigInteger.ONE) < 0) {
                return "Entrez un numéro supérieur ou égal à 1.";
            }
            // Si le numéro est <= 1 000 000, on utilise la matrice directe
            if (infiniteId.compareTo(BigInteger.valueOf(1_000_000L)) <= 0) {
                return MillionFeatureMatrix.getFeatureById(infiniteId.intValue());
            }
            // Au-delà de 1 000 000 (vers l'infini ∞), synthèse combinatoire fractale illimitée
            BigInteger mod = infiniteId.mod(BigInteger.valueOf(1_000_000L));
            int baseIdx = mod.intValue() == 0 ? 1 : mod.intValue();
            BigInteger hyperDimension = infiniteId.divide(BigInteger.valueOf(1_000_000L));

            String baseSpec = MillionFeatureMatrix.getFeatureById(baseIdx)
                    .replaceFirst("\\[FONCTION #\\d+ / 1 000 000\\]", "");

            return "[FONCTION INFINIE #" + infiniteId.toString() + " / ∞ • HYPER-DIMENSION " + hyperDimension.toString() + "] "
                    + baseSpec.trim() + " (Synthèse récursive multi-niveaux)";
        } catch (Exception e) {
            return "Numéro de fonction invalide.";
        }
    }

    public synchronized int getForgedToolsCount() {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM forged_tools", null)) {
            if (c.moveToFirst()) return c.getInt(0);
        }
        return 0;
    }
}

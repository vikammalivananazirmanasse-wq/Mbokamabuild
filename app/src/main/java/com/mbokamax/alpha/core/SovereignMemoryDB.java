package com.mbokamax.alpha.core;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class SovereignMemoryDB extends SQLiteOpenHelper {

    public SovereignMemoryDB(Context context) {
        super(context.getApplicationContext(), "alpha_omega_293_1_3gb.db", null, 1);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE episodes (id INTEGER PRIMARY KEY AUTOINCREMENT, tag TEXT, content TEXT, ts DATETIME DEFAULT CURRENT_TIMESTAMP)");
        db.execSQL("CREATE TABLE secrets (id INTEGER PRIMARY KEY AUTOINCREMENT, label TEXT, encrypted_data TEXT)");
        db.execSQL("CREATE TABLE contact_styles (id INTEGER PRIMARY KEY AUTOINCREMENT, contact_name TEXT, phone TEXT, style_profile TEXT)");
        db.execSQL("CREATE TABLE finances (id INTEGER PRIMARY KEY AUTOINCREMENT, type TEXT, amount REAL, currency TEXT, note TEXT, ts DATETIME DEFAULT CURRENT_TIMESTAMP)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS episodes");
        db.execSQL("DROP TABLE IF EXISTS secrets");
        db.execSQL("DROP TABLE IF EXISTS contact_styles");
        db.execSQL("DROP TABLE IF EXISTS finances");
        onCreate(db);
    }

    public synchronized void logEpisode(String tag, String content) {
        ContentValues cv = new ContentValues();
        cv.put("tag", tag);
        cv.put("content", content);
        getWritableDatabase().insert("episodes", null, cv);
    }

    public synchronized void saveSecret(String label, String encryptedData) {
        ContentValues cv = new ContentValues();
        cv.put("label", label);
        cv.put("encrypted_data", encryptedData);
        getWritableDatabase().insert("secrets", null, cv);
    }

    public synchronized String getContactStyle(String name) {
        String style = "Style humain naturel et personnalisé";
        try (Cursor c = getReadableDatabase().rawQuery("SELECT style_profile FROM contact_styles WHERE contact_name LIKE ?", new String[]{"%" + name + "%"})) {
            if (c.moveToFirst()) {
                style = c.getString(0);
            }
        }
        return style;
    }

    public synchronized void recordFinance(String type, double amount, String currency, String note) {
        ContentValues cv = new ContentValues();
        cv.put("type", type);
        cv.put("amount", amount);
        cv.put("currency", currency);
        cv.put("note", note);
        getWritableDatabase().insert("finances", null, cv);
    }

    public synchronized String getRecentContext(int limit) {
        StringBuilder sb = new StringBuilder();
        try (Cursor c = getReadableDatabase().rawQuery("SELECT content FROM episodes ORDER BY id DESC LIMIT ?", new String[]{String.valueOf(limit)})) {
            while (c.moveToNext()) {
                sb.append(c.getString(0)).append(" | ");
            }
        }
        return sb.toString();
    }

    public synchronized String searchKnowledge(String keyword) {
        String res = "";
        try (Cursor c = getReadableDatabase().rawQuery("SELECT content FROM episodes WHERE content LIKE ? ORDER BY id DESC LIMIT 1", new String[]{"%" + keyword + "%"})) {
            if (c.moveToFirst()) {
                res = c.getString(0);
            }
        }
        return res;
    }
}

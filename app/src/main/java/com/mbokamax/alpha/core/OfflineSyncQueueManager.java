package com.mbokamax.alpha.core;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import androidx.annotation.NonNull;
import java.util.ArrayList;
import java.util.List;

public class OfflineSyncQueueManager extends SQLiteOpenHelper {

    public interface SyncListener {
        void onNetworkRestoredWithPendingItems(List<String> pendingTasks);
    }

    private final Context context;
    private ConnectivityManager.NetworkCallback networkCallback;

    public OfflineSyncQueueManager(Context context) {
        super(context.getApplicationContext(), "alpha_offline_queue.db", null, 1);
        this.context = context.getApplicationContext();
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE pending_tasks (id INTEGER PRIMARY KEY AUTOINCREMENT, task_type TEXT, query TEXT, created_at DATETIME DEFAULT CURRENT_TIMESTAMP)");
        db.execSQL("CREATE TABLE synced_results (id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT, content TEXT, synced_at DATETIME DEFAULT CURRENT_TIMESTAMP)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS pending_tasks");
        db.execSQL("DROP TABLE IF EXISTS synced_results");
        onCreate(db);
    }
    public synchronized void enqueueForNetworkReturn(String taskType, String query) {
        ContentValues cv = new ContentValues();
        cv.put("task_type", taskType);
        cv.put("query", query);
        getWritableDatabase().insert("pending_tasks", null, cv);
    }

    public synchronized List<String> popAllPendingTasks() {
        List<String> list = new ArrayList<>();
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try (Cursor c = db.rawQuery("SELECT id, task_type, query FROM pending_tasks ORDER BY id ASC", null)) {
            while (c.moveToNext()) {
                list.add("[" + c.getString(1) + "] " + c.getString(2));
            }
            if (!list.isEmpty()) {
                db.execSQL("DELETE FROM pending_tasks");
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        return list;
    }

    public synchronized void saveSyncedContent(String title, String content) {
        ContentValues cv = new ContentValues();
        cv.put("title", title);
        cv.put("content", content);
        getWritableDatabase().insert("synced_results", null, cv);
    }

    public synchronized String getAllCollectedUpdates() {
        StringBuilder sb = new StringBuilder("=== COLLECTE & ACTUALITÉS SYNCHRONISÉES ===\n");
        try (Cursor c = getReadableDatabase().rawQuery("SELECT title, content, synced_at FROM synced_results ORDER BY id DESC LIMIT 20", null)) {
            while (c.moveToNext()) {
                sb.append("[").append(c.getString(2)).append("] ")
                  .append(c.getString(0)).append(" :\n")
                  .append(c.getString(1)).append("\n\n");
            }
        }
        return sb.toString();
    }
    public void registerInstantNetworkRecovery(SyncListener listener) {
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return;

        unregisterNetworkRecovery();

        NetworkRequest request = new NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build();

        networkCallback = new ConnectivityManager.NetworkCallback() {
            @Override
            public void onAvailable(@NonNull Network network) {
                List<String> pending = popAllPendingTasks();
                if (!pending.isEmpty() && listener != null) {
                    listener.onNetworkRestoredWithPendingItems(pending);
                }
            }
        };

        try {
            cm.registerNetworkCallback(request, networkCallback);
        } catch (Exception ignored) {}
    }

    public void unregisterNetworkRecovery() {
        if (networkCallback != null) {
            ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm != null) {
                try {
                    cm.unregisterNetworkCallback(networkCallback);
                } catch (Exception ignored) {}
            }
            networkCallback = null;
        }
    }
}

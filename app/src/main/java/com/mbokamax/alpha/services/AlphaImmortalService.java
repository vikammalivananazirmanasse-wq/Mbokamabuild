package com.mbokamax.alpha.services;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.ServiceCompat;
import androidx.core.content.ContextCompat;

import com.mbokamax.alpha.core.AlphaInfinityCore;
import com.mbokamax.alpha.core.InfiniteToolSynthesizer;
import com.mbokamax.alpha.core.MultiBrainRouter;
import com.mbokamax.alpha.core.OfflineSyncQueueManager;
import com.mbokamax.alpha.core.SovereignMemoryDB;
import com.mbokamax.alpha.core.Universal293Registry;

public class AlphaImmortalService extends Service {

    private static final String CHANNEL_ID = "ALPHA_IMMORTAL_5MIN";
    private static final long FIVE_MINUTES_MS = 300_000L;

    private PowerManager.WakeLock wakeLock;
    private Handler handler;
    private AlphaInfinityCore core;
    private SovereignMemoryDB memoryDB;
    private MultiBrainRouter brainRouter;
    private OfflineSyncQueueManager syncQueue;
    private InfiniteToolSynthesizer infiniteForge;
    private int cycleCount = 0;

    private final Runnable fiveMinuteSyncCycle = new Runnable() {
        @Override
        public void run() {
            cycleCount++;
            if (core != null) core.evolveSelf();

            int autoFeatureId = (cycleCount * 7919) % 1_000_000 + 1;
            String newSkillSpec = InfiniteToolSynthesizer.resolveInfiniteFeatureNumber(String.valueOf(autoFeatureId));
            if (infiniteForge != null) {
                infiniteForge.forgeNewPermanentTool("AUTO_SKILL_CYCLE_" + cycleCount, newSkillSpec);
            }

            if (brainRouter != null && brainRouter.isNetworkAvailable()) {
                String updatePrompt = "Cycle d'amélioration #" + cycleCount + " : Résume les dernières actualités mondiales et locales du jour et optimise cette compétence : " + newSkillSpec;
                brainRouter.executeHybridMultiBrain(updatePrompt, response -> {
                    syncQueue.saveSyncedContent("AUTO-MAJ & COMPÉTENCE CYCLE #" + cycleCount, response);
                    memoryDB.logEpisode("EVOLUTION_5MIN", "Cycle #" + cycleCount + " : " + newSkillSpec);
                    updateNotification("En ligne : Cerveau & Compétences MAJ (#" + cycleCount + ")");
                });
            } else {
                syncQueue.enqueueForNetworkReturn("ACTUALITES_5MIN", "Collecte actualités & amélioration compétence #" + autoFeatureId + " (Cycle #" + cycleCount + ")");
                memoryDB.logEpisode("EVOLUTION_OFFLINE_5MIN", "Cycle hors-ligne #" + cycleCount + " : " + newSkillSpec);
                updateNotification("Hors-ligne : Auto-évolution active (#" + cycleCount + ")");
            }

            handler.postDelayed(this, FIVE_MINUTES_MS);
        }
    };
    @Override
    public void onCreate() {
        super.onCreate();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(CHANNEL_ID, "ALPHA Cycle 5 Min", NotificationManager.IMPORTANCE_LOW);
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null) nm.createNotificationChannel(ch);
        }

        Notification notification = buildNotification("Noyau ALPHA-GIDEON ∞ • Auto-MAJ 5 min active");
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                    ServiceCompat.startForeground(this, 101, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE);
                } else {
                    stopSelf();
                    return;
                }
            } else {
                startForeground(101, notification);
            }
        } catch (Exception e) {
            stopSelf();
            return;
        }

        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        if (pm != null) {
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "MbokamaX::Alpha5MinWakeLock");
            wakeLock.acquire();
        }

        memoryDB = new SovereignMemoryDB(this);
        core = new AlphaInfinityCore(this, memoryDB, new Universal293Registry());
        brainRouter = new MultiBrainRouter(this, memoryDB, core);
        syncQueue = new OfflineSyncQueueManager(this);
        infiniteForge = new InfiniteToolSynthesizer(this);

        syncQueue.registerInstantNetworkRecovery(pendingTasks -> {
            String batchPrompt = "Traite, résume et intègre dans ta mémoire tout ce qui a été collecté hors-ligne : " + String.join(" | ", pendingTasks);
            brainRouter.executeHybridMultiBrain(batchPrompt, response -> {
                syncQueue.saveSyncedContent("SYNCHRONISATION RETOUR RÉSEAU (" + pendingTasks.size() + " éléments)", response);
                updateNotification("Synchronisation terminée : " + pendingTasks.size() + " éléments prêts !");
            });
        });

        handler = new Handler(Looper.getMainLooper());
        handler.post(fiveMinuteSyncCycle);
    }
    private Notification buildNotification(String text) {
        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("ALPHA-GIDEON • FONCTIONS ∞ • AUTO-MAJ 5 MIN")
                .setContentText(text)
                .setSmallIcon(android.R.drawable.ic_btn_speak_now)
                .setOngoing(true)
                .build();
    }

    private void updateNotification(String text) {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm != null) nm.notify(101, buildNotification(text));
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        if (handler != null) handler.removeCallbacks(fiveMinuteSyncCycle);
        if (syncQueue != null) syncQueue.unregisterNetworkRecovery();
        if (wakeLock != null && wakeLock.isHeld()) wakeLock.release();
        sendBroadcast(new Intent("com.mbokamax.alpha.RESURRECT"));
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}

package com.mbokamax.alpha.modules;

import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.os.BatteryManager;
import android.os.Build;
import android.provider.Settings;
import com.mbokamax.alpha.services.AlphaAccessibility;

public class HardwareControlModule {

    private final Context context;
    private final DeepSystemPilot deepPilot;

    public HardwareControlModule(Context context) {
        this.context = context.getApplicationContext();
        this.deepPilot = new DeepSystemPilot(this.context);
    }

    public String tryExecuteHardwareCommand(String cmd) {
        if (cmd.contains("radiographie") || cmd.contains("état caché") || cmd.contains("système profond")) {
            return deepPilot.runDeepHardwareXRay();
        }
        if (cmd.contains("inspecte l'écran") || cmd.contains("arbre caché")) {
            return deepPilot.dumpHiddenScreenTree();
        }
        if (cmd.startsWith("ouvre ")) {
            String appName = cmd.replace("ouvre ", "").trim();
            return deepPilot.launchAppByName(appName);
        }
        if (cmd.startsWith("clique sur ")) {
            AlphaAccessibility acc = AlphaAccessibility.getInstance();
            if (acc == null) return "Activez l'accessibilité ALPHA dans les paramètres.";
            String target = cmd.replace("clique sur ", "").trim();
            return acc.clickByTextOrDescription(target)
                    ? "J'ai cliqué sur " + target + "."
                    : "Élément introuvable sur l'écran : " + target;
        }
        if (cmd.startsWith("touche les coordonnées ")) {
            AlphaAccessibility acc = AlphaAccessibility.getInstance();
            if (acc == null) return "Activez l'accessibilité ALPHA dans les paramètres.";
            try {
                String[] coords = cmd.replace("touche les coordonnées ", "").trim().split("[,\\s]+");
                float x = Float.parseFloat(coords[0]);
                float y = Float.parseFloat(coords[1]);
                return acc.tapAtCoordinates(x, y) ? "Pression exécutée en (" + x + ", " + y + ")." : "Échec du geste.";
            } catch (Exception e) {
                return "Format attendu : touche les coordonnées X Y";
            }
        }
        if (cmd.startsWith("écris à l'écran ")) {
            AlphaAccessibility acc = AlphaAccessibility.getInstance();
            if (acc == null) return "Activez l'accessibilité ALPHA dans les paramètres.";
            String text = cmd.replace("écris à l'écran ", "").trim();
            return acc.typeInFocusedField(text)
                    ? "Texte saisi à l'écran."
                    : "Aucun champ de saisie sélectionné à l'écran.";
        }
        if (cmd.contains("descends l'écran") || cmd.contains("fais défiler")) {
            AlphaAccessibility acc = AlphaAccessibility.getInstance();
            if (acc == null) return "Activez l'accessibilité ALPHA dans les paramètres.";
            acc.swipeGesture(500, 1400, 500, 500, 300);
            return "Défilement vers le bas effectué.";
        }
        if (cmd.contains("lis l'écran")) {
            AlphaAccessibility acc = AlphaAccessibility.getInstance();
            return acc != null ? acc.dumpScreenText() : "Activez l'accessibilité ALPHA dans les paramètres.";
        }
        if (cmd.contains("allume la torche") || cmd.contains("allume la lampe")) return setTorch(true);
        if (cmd.contains("éteins la torche") || cmd.contains("éteins la lampe")) return setTorch(false);
        if (cmd.contains("wifi")) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                Intent i = new Intent(Settings.Panel.ACTION_WIFI);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(i);
                return "Panneau Wi-Fi ouvert.";
            } else {
                Intent i = new Intent(Settings.ACTION_WIFI_SETTINGS);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(i);
                return "Paramètres Wi-Fi ouverts.";
            }
        }
        if (cmd.contains("volume maximum")) {
            AudioManager am = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
            if (am != null) {
                am.setStreamVolume(AudioManager.STREAM_MUSIC, am.getStreamMaxVolume(AudioManager.STREAM_MUSIC), 0);
            }
            return "Volume au maximum.";
        }
        if (cmd.contains("mode silencieux")) {
            NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null && !nm.isNotificationPolicyAccessGranted()) {
                Intent i = new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(i);
                return "Autorisez l'accès Ne Pas Déranger pour activer le mode silencieux, Maître.";
            }
            AudioManager am = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
            if (am != null) {
                am.setRingerMode(AudioManager.RINGER_MODE_SILENT);
            }
            return "Téléphone en mode silencieux.";
        }
        if (cmd.contains("batterie")) {
            Intent b = context.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            int lvl = b != null ? b.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) : -1;
            int scale = b != null ? b.getIntExtra(BatteryManager.EXTRA_SCALE, 100) : 100;
            int pct = (lvl >= 0 && scale > 0) ? (lvl * 100) / scale : lvl;
            return "Batterie à " + pct + "%.";
        }
        return null;
    }

    private String setTorch(boolean on) {
        try {
            CameraManager cm = (CameraManager) context.getSystemService(Context.CAMERA_SERVICE);
            if (cm == null) return "Module caméra indisponible.";
            for (String id : cm.getCameraIdList()) {
                CameraCharacteristics chars = cm.getCameraCharacteristics(id);
                Boolean hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                Integer lensFacing = chars.get(CameraCharacteristics.LENS_FACING);
                if (Boolean.TRUE.equals(hasFlash) && lensFacing != null && lensFacing == CameraCharacteristics.LENS_FACING_BACK) {
                    cm.setTorchMode(id, on);
                    return on ? "Torche allumée, Maître." : "Torche éteinte.";
                }
            }
            String[] ids = cm.getCameraIdList();
            if (ids.length > 0) {
                cm.setTorchMode(ids[0], on);
                return on ? "Torche allumée, Maître." : "Torche éteinte.";
            }
            return "Aucun flash détecté sur cet appareil.";
        } catch (Exception e) {
            return "Erreur torche : " + e.getMessage();
        }
    }
}

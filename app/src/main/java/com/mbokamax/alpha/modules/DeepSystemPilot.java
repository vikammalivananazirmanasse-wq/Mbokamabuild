package com.mbokamax.alpha.modules;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Rect;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;
import android.view.accessibility.AccessibilityNodeInfo;
import com.mbokamax.alpha.services.AlphaAccessibility;
import java.io.RandomAccessFile;
import java.util.List;
import java.util.Locale;

public class DeepSystemPilot {

    private final Context context;

    public DeepSystemPilot(Context context) {
        this.context = context.getApplicationContext();
    }

    public String runDeepHardwareXRay() {
        StringBuilder sb = new StringBuilder("=== RADIOGRAPHIE SYSTÈME PROFONDE (ALPHA X-RAY) ===\n");

        ActivityManager am = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
        if (am != null) {
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            am.getMemoryInfo(mi);
            long availMb = mi.availMem / (1024 * 1024);
            long totalMb = mi.totalMem / (1024 * 1024);
            sb.append(String.format(Locale.FRANCE, "• RAM : %d Mo libres / %d Mo totaux (Surcharge : %s)\n",
                    availMb, totalMb, mi.lowMemory ? "OUI" : "NON"));
        }

        StatFs stat = new StatFs(Environment.getDataDirectory().getPath());
        long availStorageGb = (stat.getAvailableBlocksLong() * stat.getBlockSizeLong()) / (1024 * 1024 * 1024);
        long totalStorageGb = (stat.getBlockCountLong() * stat.getBlockSizeLong()) / (1024 * 1024 * 1024);
        sb.append(String.format(Locale.FRANCE, "• Stockage : %d Go libres / %d Go totaux\n", availStorageGb, totalStorageGb));

        Intent b = context.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (b != null) {
            int temp = b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10;
            int voltage = b.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0);
            int plugged = b.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0);
            sb.append(String.format(Locale.FRANCE, "• Batterie : %d°C | Voltage : %d mV | Source : %s\n",
                    temp, voltage, plugged > 0 ? "Secteur/USB" : "Batterie autonome"));
        }

        sb.append("• SoC / Architecture : ").append(Build.HARDWARE)
          .append(" (").append(System.getProperty("os.arch")).append(")\n");
        sb.append("• Noyau Linux : ").append(System.getProperty("os.version")).append("\n");
        sb.append("• Fréquence CPU actuelle : ").append(readCpuFreqKhz()).append("\n");

        PackageManager pm = context.getPackageManager();
        List<ApplicationInfo> apps = pm.getInstalledApplications(PackageManager.GET_META_DATA);
        sb.append("• Paquets & Services système détectés : ").append(apps.size()).append(" modules\n");

        return sb.toString();
    }
    public String dumpHiddenScreenTree() {
        AlphaAccessibility acc = AlphaAccessibility.getInstance();
        if (acc == null) {
            return "Activez le service d'accessibilité ALPHA pour inspecter l'arbre caché de l'écran.";
        }
        AccessibilityNodeInfo root = acc.getRootInActiveWindow();
        if (root == null) return "Fenêtre active verrouillée par le système.";

        StringBuilder tree = new StringBuilder("=== ARBRE TECHNIQUE CACHÉ DE L'ÉCRAN ===\n");
        tree.append("Package actif : ").append(root.getPackageName()).append("\n");
        inspectNodeDeep(root, 0, tree);
        return tree.toString();
    }

    private void inspectNodeDeep(AccessibilityNodeInfo node, int depth, StringBuilder sb) {
        if (node == null || depth > 12) return;

        CharSequence text = node.getText();
        CharSequence desc = node.getContentDescription();
        String viewId = node.getViewIdResourceName();

        if (node.isClickable() || node.isEditable() || text != null || desc != null || viewId != null) {
            Rect bounds = new Rect();
            node.getBoundsInScreen(bounds);
            for (int d = 0; d < depth; d++) {
                sb.append("  ");
            }
            sb.append("• [").append(node.getClassName() != null ? node.getClassName().toString().replace("android.widget.", "") : "View").append("] ");
            if (text != null) sb.append("Texte='").append(text).append("' ");
            if (desc != null) sb.append("Desc='").append(desc).append("' ");
            if (viewId != null) sb.append("ID=").append(viewId.substring(viewId.indexOf('/') + 1)).append(" ");
            if (node.isClickable()) sb.append("[CLIQUABLE] ");
            if (node.isEditable()) sb.append("[SAISIE] ");
            sb.append("Pos=(").append(bounds.centerX()).append(",").append(bounds.centerY()).append(")\n");
        }

        for (int i = 0; i < node.getChildCount(); i++) {
            inspectNodeDeep(node.getChild(i), depth + 1, sb);
        }
    }
    public String launchAppByName(String appName) {
        PackageManager pm = context.getPackageManager();
        List<ApplicationInfo> apps = pm.getInstalledApplications(PackageManager.GET_META_DATA);
        String target = appName.toLowerCase(Locale.ROOT).trim();

        for (ApplicationInfo app : apps) {
            String label = pm.getApplicationLabel(app).toString().toLowerCase(Locale.ROOT);
            if (label.contains(target)) {
                Intent launchIntent = pm.getLaunchIntentForPackage(app.packageName);
                if (launchIntent != null) {
                    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    context.startActivity(launchIntent);
                    return "Application '" + pm.getApplicationLabel(app) + "' ouverte (" + app.packageName + ").";
                }
            }
        }
        return "Application introuvable sur l'appareil : " + appName;
    }

    private String readCpuFreqKhz() {
        try (RandomAccessFile reader = new RandomAccessFile("/sys/devices/system/cpu/cpu0/cpufreq/scaling_cur_freq", "r")) {
            long khz = Long.parseLong(reader.readLine().trim());
            return (khz / 1000) + " MHz";
        } catch (Exception e) {
            return "Protégée par le noyau";
        }
    }
}

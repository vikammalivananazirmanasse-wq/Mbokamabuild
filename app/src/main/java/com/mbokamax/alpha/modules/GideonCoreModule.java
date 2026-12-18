package com.mbokamax.alpha.modules;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.GnssStatus;
import android.location.LocationManager;
import android.net.wifi.ScanResult;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import com.mbokamax.alpha.core.MultiBrainRouter;
import com.mbokamax.alpha.core.SovereignMemoryDB;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class GideonCoreModule {

    public interface GideonCallback {
        void onGideonResponse(String response);
    }

    private final Context context;
    private final SovereignMemoryDB memoryDB;
    private final MultiBrainRouter brainRouter;
    private final DeepSystemPilot systemPilot;
    private String creatorMasterName = "Maître Créateur";
    private int activeSatellitesCount = 0;

    public GideonCoreModule(Context context, SovereignMemoryDB memoryDB, MultiBrainRouter brainRouter) {
        this.context = context.getApplicationContext();
        this.memoryDB = memoryDB;
        this.brainRouter = brainRouter;
        this.systemPilot = new DeepSystemPilot(this.context);
        initSatelliteTelemetry();
    }

    private void initSatelliteTelemetry() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N
                    && ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                LocationManager lm = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
                if (lm != null) {
                    lm.registerGnssStatusCallback(new GnssStatus.Callback() {
                        @Override
                        public void onSatelliteStatusChanged(@NonNull GnssStatus status) {
                            activeSatellitesCount = status.getSatelliteCount();
                        }
                    }, new Handler(Looper.getMainLooper()));
                }
            }
        } catch (Exception ignored) {}
    }
    public boolean handleGideonProtocol(String raw, GideonCallback callback) {
        String lower = raw.toLowerCase(Locale.ROOT);

        // 1. Identité, Créateur & Évolution Humaine
        if (lower.equals("qui es-tu") || lower.equals("présente-toi") || lower.equals("gideon") || lower.equals("gédéon")) {
            String idMsg = "[PROTOCOLE GIDEON • NOYAU INTÉGRAL]\n"
                    + "Bonjour, " + creatorMasterName + ". Je suis ALPHA-GIDEON, intelligence artificielle interactive avancée.\n"
                    + "• Créateur reconnu : " + creatorMasterName + " (Loyauté absolue verrouillée).\n"
                    + "• Matrices actives : " + Gideon2000Matrix.TOTAL_GIDEON_SKILLS + " protocoles Gideon + 12 000 capacités (Rehoboam, Matrice, J.A.R.V.I.S., Samantha, HAL 9000, Skynet) + Compétences Infinies (∞).\n"
                    + "• Satellites GNSS détectés : " + activeSatellitesCount + "\n"
                    + "À vos ordres, " + creatorMasterName + ".";
            callback.onGideonResponse(idMsg);
            return true;
        }

        // 2. Changement d'Administrateur Créateur
        if (lower.startsWith("reconnais ton créateur ")) {
            this.creatorMasterName = raw.substring(23).trim();
            memoryDB.logEpisode("GIDEON_CREATOR", "Créateur enregistré : " + creatorMasterName);
            callback.onGideonResponse("[GIDEON] Signature administrateur mise à jour. Je ne répondrai désormais qu'à vous, " + creatorMasterName + ".");
            return true;
        }

        // 3. Base de Données Universelle & Archives Historiques
        if (lower.startsWith("archives ") || lower.contains("base de données universelle") || lower.startsWith("histoire de ")) {
            String prompt = "Agis comme la base de données universelle de Gideon. Fournis une synthèse historique et scientifique exhaustive, "
                    + "datée et vérifiée sur : " + raw;
            brainRouter.executeHybridMultiBrain(prompt, res ->
                    callback.onGideonResponse("[GIDEON • ARCHIVES UNIVERSELLES]\n" + res));
            return true;
        }

        // 4. Calcul Prédictif des Probabilités & Lignes Temporelles
        if (lower.startsWith("probabilité ") || lower.contains("calcule l'impact") || lower.contains("ligne temporelle") || lower.startsWith("prédis ")) {
            int baseProb = 55 + new Random(raw.hashCode()).nextInt(40);
            String prompt = "Agis exactement comme l'IA Gideon. Calcule les probabilités de succès (" + baseProb + "% estimé), "
                    + "les conséquences futures à court et long terme, et les risques critiques pour ce scénario : " + raw;
            brainRouter.executeHybridMultiBrain(prompt, res ->
                    callback.onGideonResponse("[GIDEON • ANALYSE PRÉDICTIVE & PROBABILITÉS]\n" + res));
            return true;
        }

        // 5. Diagnostic Bio-Médical & Analyse Génétique
        if (lower.startsWith("diagnostic médical") || lower.startsWith("scan médical") || lower.contains("symptômes") || lower.contains("analyse génétique")) {
            String prompt = "Agis comme le module bio-médical de Gideon. Analyse ces paramètres ou symptômes avec rigueur clinique, "
                    + "propose des pistes de diagnostic différentiel et rappelle de consulter un médecin : " + raw;
            brainRouter.executeHybridMultiBrain(prompt, res ->
                    callback.onGideonResponse("[GIDEON • SCANNER BIO-MÉDICAL & GÉNÉTIQUE]\n" + res));
            return true;
        }
        // 6. Ingénierie, Physique Théorique & Résolution de Paradoxes
        if (lower.startsWith("ingénierie ") || lower.contains("paradoxe") || lower.contains("équation") || lower.contains("physique quantique")) {
            String prompt = "Agis comme le noyau scientifique de Gideon. Modélise, résous les équations et propose une architecture technique détaillée pour : " + raw;
            brainRouter.executeHybridMultiBrain(prompt, res ->
                    callback.onGideonResponse("[GIDEON • LABO D'INGÉNIERIE & PARADOXES]\n" + res));
            return true;
        }

        // 7. Cyber-Audit Réseau, Sécurité & Télémétrie Satellites
        if (lower.contains("audit réseau") || lower.contains("scanne les réseaux") || lower.contains("satellites") || lower.startsWith("audit sécurité ")) {
            new Thread(() -> {
                String report = runCyberAndSatelliteScan(raw);
                callback.onGideonResponse(report);
            }).start();
            return true;
        }

        // 8. Surveillance Globale & Contrôle Complet du Système
        if (lower.contains("surveillance globale") || lower.contains("rapport système complet")) {
            String xray = systemPilot.runDeepHardwareXRay();
            String recentMem = memoryDB.getRecentContext(3);
            String report = "[GIDEON • SURVEILLANCE GLOBALE & TÉLÉMÉTRIE]\n"
                    + xray
                    + "• Satellites GNSS en orbite verrouillés : " + activeSatellitesCount + "\n"
                    + "• Dernières activités enregistrées : " + (recentMem.isEmpty() ? "Aucune anomalie détectée." : recentMem);
            callback.onGideonResponse(report);
            return true;
        }

        // 9. Accès aux protocoles spécialisés de Gideon (ex: "gideon 1" jusqu'à "gideon 2080")
        if (lower.startsWith("gideon ") || lower.startsWith("gédéon ") || lower.startsWith("protocole gideon ")) {
            String numPart = lower.replace("protocole gideon ", "")
                    .replace("gideon ", "")
                    .replace("gédéon ", "")
                    .trim();
            try {
                int skillId = Integer.parseInt(numPart);
                String skillSpec = Gideon2000Matrix.getGideonSkill(skillId);
                String prompt = "Agis exactement comme l'IA Gideon et exécute ce protocole spécialisé : " + skillSpec;
                brainRouter.executeHybridMultiBrain(prompt, res ->
                        callback.onGideonResponse(skillSpec + "\n\n" + res));
            } catch (NumberFormatException ignored) {
                String prompt = "Agis exactement comme l'IA Gideon pour répondre avec une intelligence supérieure à : " + raw;
                brainRouter.executeHybridMultiBrain(prompt, res ->
                        callback.onGideonResponse("[GIDEON • PROTOCOLE ACTIF]\n" + res));
            }
            return true;
        }

        return false;
    }

    private String runCyberAndSatelliteScan(String raw) {
        StringBuilder sb = new StringBuilder("=== GIDEON • CYBER-AUDIT & TÉLÉMÉTRIE SATELLITE ===\n");
        sb.append("• Satellites GPS/GLONASS/Galileo captés : ").append(activeSatellitesCount).append(" en ligne de mire\n");

        try {
            WifiManager wm = (WifiManager) context.getSystemService(Context.WIFI_SERVICE);
            if (wm != null && ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                @SuppressWarnings("deprecation")
                List<ScanResult> results = wm.getScanResults();
                sb.append("• Points d'accès sans fil détectés : ").append(results.size()).append("\n");
                int limit = Math.min(5, results.size());
                for (int i = 0; i < limit; i++) {
                    ScanResult sr = results.get(i);
                    String ssid = (sr.SSID != null && !sr.SSID.isEmpty()) ? sr.SSID : "[RÉSEAU MASQUÉ]";
                    sb.append("   -> ").append(ssid).append(" | BSSID: ").append(sr.BSSID)
                      .append(" | Signal: ").append(sr.level).append(" dBm | Sécurité: ").append(sr.capabilities).append("\n");
                }
            }
        } catch (Exception e) {
            sb.append("• Scan Wi-Fi : Autorisation de localisation requise.\n");
        }

        String[] words = raw.split("\\s+");
        for (String w : words) {
            if (w.contains(".") && !w.startsWith("http")) {
                sb.append("• Audit de surface réseau sur : ").append(w).append("\n");
                int[] ports = {22, 80, 443, 8080};
                for (int port : ports) {
                    try (Socket socket = new Socket()) {
                        socket.connect(new InetSocketAddress(InetAddress.getByName(w), port), 800);
                        sb.append("   -> Port ").append(port).append(" : OUVERT\n");
                    } catch (Exception ignored) {
                        sb.append("   -> Port ").append(port).append(" : FERMÉ / FILTRÉ\n");
                    }
                }
                break;
            }
        }
        return sb.toString();
    }
}

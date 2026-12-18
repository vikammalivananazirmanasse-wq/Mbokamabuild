package com.mbokamax.alpha;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.provider.Settings;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.mbokamax.alpha.core.AlphaInfinityCore;
import com.mbokamax.alpha.core.InfiniteToolSynthesizer;
import com.mbokamax.alpha.core.MultiBrainRouter;
import com.mbokamax.alpha.core.OfflineSyncQueueManager;
import com.mbokamax.alpha.core.SovereignMemoryDB;
import com.mbokamax.alpha.core.Universal293Registry;
import com.mbokamax.alpha.modules.CommSocialModule;
import com.mbokamax.alpha.modules.HardwareControlModule;
import com.mbokamax.alpha.modules.NetworkTelecomModule;
import com.mbokamax.alpha.modules.ScienceFinanceModule;
import com.mbokamax.alpha.security.CyberDefenseManager;
import com.mbokamax.alpha.services.AlphaImmortalService;
import com.mbokamax.alpha.services.FloatingOverlayService;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private TextView tvConsole, tvNet, tvTelemetry;
    private EditText etInput;
    private ScrollView scroll;
    private TextToSpeech tts;
    private SpeechRecognizer sr;

    private Universal293Registry registry293;
    private AlphaInfinityCore infinityCore;
    private MultiBrainRouter brainRouter;
    private SovereignMemoryDB memoryDB;
    private OfflineSyncQueueManager syncQueueManager;
    private InfiniteToolSynthesizer infiniteForge;
    private HardwareControlModule hwModule;
    private CommSocialModule commModule;
    private ScienceFinanceModule sciModule;
    private NetworkTelecomModule netModule;
    private CyberDefenseManager secManager;
    private boolean unlocked = false;

    private final ActivityResultLauncher<Intent> camLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), res -> {
                if (res.getResultCode() == RESULT_OK && res.getData() != null && res.getData().getExtras() != null) {
                    Bitmap bmp;
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        bmp = res.getData().getExtras().getParcelable("data", Bitmap.class);
                    } else {
                        @SuppressWarnings("deprecation")
                        Bitmap legacyBmp = (Bitmap) res.getData().getExtras().get("data");
                        bmp = legacyBmp;
                    }
                    if (bmp != null) {
                        log("[VISION CAMÉRA] Image capturée. Analyse multimodale + OCR en cours...");
                        sciModule.extractOcrOffline(bmp, txt -> {
                            if (txt != null && !txt.trim().isEmpty()) {
                                log("[TEXTE DÉTECTÉ OCR] " + txt);
                            }
                        });
                        brainRouter.executeVisionAnalysis(bmp, "Analyse complètement cette image, décris ce que tu vois et résous tout exercice ou problème visible.", reply -> runOnUiThread(() -> {
                            log("[ALPHA VISION] " + reply);
                            speak(reply);
                        }));
                    }
                }
            });

    private final ActivityResultLauncher<String[]> fileLauncher = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) {
                    String data = sciModule.readFileUri(this, uri);
                    String title = uri.getLastPathSegment() != null ? uri.getLastPathSegment() : "Document";
                    brainRouter.ingestDocumentToRAG(title, data);
                    log("[MÉMOIRE VECTORIELLE RAG] Document '" + title + "' indexé (" + data.length() + " caractères). Vous pouvez poser toutes vos questions dessus !");
                    speak("Document indexé dans ma mémoire vectorielle, Maître.");
                }
            });
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvConsole = findViewById(R.id.tvConsoleOutput);
        tvNet = findViewById(R.id.tvNetworkStatus);
        tvTelemetry = findViewById(R.id.tvSystemTelemetry);
        etInput = findViewById(R.id.etCommandInput);
        scroll = findViewById(R.id.scrollConsole);

        registry293 = new Universal293Registry();
        memoryDB = new SovereignMemoryDB(this);
        syncQueueManager = new OfflineSyncQueueManager(this);
        infiniteForge = new InfiniteToolSynthesizer(this);
        secManager = new CyberDefenseManager(this);
        infinityCore = new AlphaInfinityCore(this, memoryDB, registry293);
        brainRouter = new MultiBrainRouter(this, memoryDB, infinityCore);
        hwModule = new HardwareControlModule(this);
        commModule = new CommSocialModule(this, memoryDB);
        sciModule = new ScienceFinanceModule(memoryDB);
        netModule = new NetworkTelecomModule(this);

        tts = new TextToSpeech(this, s -> {
            if (s == TextToSpeech.SUCCESS) {
                tts.setLanguage(Locale.FRENCH);
                tts.setSpeechRate(1.05f);
            }
        });

        findViewById(R.id.btnSendCommand).setOnClickListener(v -> {
            String cmd = etInput.getText().toString().trim();
            if (!cmd.isEmpty()) {
                etInput.setText("");
                executeOrder(cmd);
            }
        });

        findViewById(R.id.btnVoiceTrigger).setOnClickListener(v -> {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.RECORD_AUDIO}, 101);
            } else {
                startVoiceLoop();
            }
        });
        findViewById(R.id.btnList293).setOnClickListener(v -> {
            log("=== SYSTÈME DE COMPÉTENCES INFINIES (∞) ACTIF ===\n"
                    + "• Tapez 'fonction [N]' avec N de 1 à l'infini (ex: fonction 850420)\n"
                    + "• Tapez 'forge outil [Nom] : [Description]' pour créer un nouvel outil permanent\n"
                    + "• Outils forgés en mémoire : " + infiniteForge.getForgedToolsCount() + "\n\n"
                    + registry293.dumpAll293Summary());
        });
        findViewById(R.id.btnCameraOcr).setOnClickListener(v -> camLauncher.launch(new Intent(MediaStore.ACTION_IMAGE_CAPTURE)));
        findViewById(R.id.btnFilePicker).setOnClickListener(v -> fileLauncher.launch(new String[]{"*/*"}));

        findViewById(R.id.btnOverlayBubble).setOnClickListener(v -> {
            if (!Settings.canDrawOverlays(this)) {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
            } else {
                startService(new Intent(this, FloatingOverlayService.class));
                Toast.makeText(this, "Sphère flottante ALPHA activée", Toast.LENGTH_SHORT).show();
            }
        });

        findViewById(R.id.btnPanicCalc).setOnClickListener(v -> {
            tvConsole.setText("CALCULATRICE STANDARD\n0\n[7] [8] [9] [/]\n[4] [5] [6] [*]\n[1] [2] [3] [-]\n[C] [0] [=] [+]");
            tvNet.setText("[MODE DISCRET]");
        });

        int authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG | BiometricManager.Authenticators.DEVICE_CREDENTIAL;
        BiometricManager biometricManager = BiometricManager.from(this);
        if (biometricManager.canAuthenticate(authenticators) == BiometricManager.BIOMETRIC_SUCCESS) {
            new BiometricPrompt(this, ContextCompat.getMainExecutor(this), new BiometricPrompt.AuthenticationCallback() {
                @Override
                public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                    unlocked = true;
                    log("[SÉCURITÉ] Maître authentifié. Noyau APEX ∞ & Cycle 5 min actifs.");
                    speak("Système ALPHA opérationnel, Maître.");
                    // Le microphone reste désactivé tant que l'utilisateur n'appuie pas sur le bouton vocal.
                }

                @Override
                public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                    log("[SÉCURITÉ] Authentification requise : " + errString);
                }
            }).authenticate(new BiometricPrompt.PromptInfo.Builder()
                    .setTitle("ALPHA INFINITY OMEGA")
                    .setSubtitle("Authentification biométrique ou Code PIN")
                    .setAllowedAuthenticators(authenticators)
                    .build());
        } else {
            unlocked = true;
            log("[SÉCURITÉ] Accès direct activé.");
        }
    }
    public void executeOrder(String raw) {
        log("\n> MAÎTRE : " + raw);
        memoryDB.logEpisode("ORDRE", raw);
        String lower = raw.toLowerCase(Locale.ROOT);

        // 1. Forger un nouvel outil permanent à l'infini
        if (lower.startsWith("forge outil ")) {
            String[] parts = raw.substring(12).split(":", 2);
            String name = parts[0].trim();
            String desc = parts.length > 1 ? parts[1].trim() : "Exécute une analyse experte sur " + name;
            String res = infiniteForge.forgeNewPermanentTool(name, desc);
            log(res);
            speak(res);
            return;
        }

        // 2. Appeler n'importe quel numéro de fonction de 1 jusqu'à l'infini (BigInteger)
        if (lower.startsWith("fonction ")) {
            String numStr = lower.replace("fonction ", "").trim();
            String feat = InfiniteToolSynthesizer.resolveInfiniteFeatureNumber(numStr);
            log(feat);
            brainRouter.executeHybridMultiBrain("Exécute cette compétence infinie : " + feat, reply -> runOnUiThread(() -> {
                log("[ALPHA ∞] " + reply);
                speak(reply);
            }));
            return;
        }

        // 3. Génération d'images HD
        if (lower.startsWith("génère une image") || lower.startsWith("dessine ") || lower.startsWith("crée une image")) {
            log("[STUDIO CRÉATIF] Génération d'image HD en cours...");
            brainRouter.executeImageGeneration(raw, reply -> runOnUiThread(() -> {
                log(reply);
                speak("Votre image a été générée, Maître.");
            }));
            return;
        }

        if (lower.contains("affiche la collecte") || lower.contains("voir les actualités") || lower.equals("actualités")) {
            String collected = syncQueueManager.getAllCollectedUpdates();
            log(collected);
            speak("Voici tout ce que j'ai collecté et synchronisé pour vous, Maître.");
            return;
        }

        if (lower.startsWith("collecte ") || lower.startsWith("mémorise pour internet ")) {
            syncQueueManager.enqueueForNetworkReturn("ORDRE_MAITRE_DIFFERE", raw);
            String msg = "Ordre enregistré dans la file d'attente hors-ligne. Je l'exécuterai dès le retour du réseau.";
            log("[FILE D'ATTENTE] " + msg);
            speak(msg);
            return;
        }

        if (lower.contains("clavier") || lower.contains("écrire une question") || lower.contains("saisir")) {
            etInput.requestFocus();
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.showSoftInput(etInput, InputMethodManager.SHOW_IMPLICIT);
            speak("Clavier souverain déployé, Maître.");
            return;
        }

        if (lower.contains("diagnostic réseau") || lower.contains("opérateur")) {
            String diag = netModule.runNetworkDiagnostic();
            log(diag);
            speak(diag);
            return;
        }

        String hw = hwModule.tryExecuteHardwareCommand(lower);
        if (hw != null) { log("[MATÉRIEL] " + hw); speak(hw); return; }

        String comm = commModule.tryExecuteCommunicationCommand(raw);
        if (comm != null) { log("[COMM] " + comm); speak(comm); return; }

        String sci = sciModule.tryExecuteScienceOrFinance(raw);
        if (sci != null) { log("[SCIENCES] " + sci); speak(sci); return; }

        if (lower.startsWith("retiens secret") || lower.startsWith("cache secret")) {
            memoryDB.saveSecret("SEC_" + System.currentTimeMillis(), secManager.encryptAES(raw));
            log("[KEYSTORE AES-256] Secret gravé dans la puce matérielle.");
            speak("Secret enregistré.");
            return;
        }

        // Vérifier si un outil forgé personnalisé correspond à la demande
        String forgedMatch = infiniteForge.findMatchingForgedTool(raw);
        String finalPrompt = forgedMatch != null ? forgedMatch + "\nDemande du Maître : " + raw : raw;
        if (forgedMatch != null) {
            log(forgedMatch);
        }

        tvNet.setText(brainRouter.isNetworkAvailable() ? "[APEX CONSENSUS + WEB LIVE]" : "[AUTONOMIE SOUVERAINE HORS-LIGNE]");
        brainRouter.executeHybridMultiBrain(finalPrompt, reply -> runOnUiThread(() -> {
            log("[ALPHA] " + reply);
            speak(reply);
            tvTelemetry.setText(infinityCore.getTelemetry());
        }));
    }

    private void startVoiceLoop() {
        if (isFinishing() || isDestroyed()) return;
        if (!SpeechRecognizer.isRecognitionAvailable(this)) return;
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        if (sr != null) {
            sr.destroy();
        }
        sr = SpeechRecognizer.createSpeechRecognizer(this);
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fr-FR");

        sr.setRecognitionListener(new RecognitionListener() {
            @Override public void onReadyForSpeech(Bundle b) {}
            @Override public void onBeginningOfSpeech() {}
            @Override public void onRmsChanged(float v) {}
            @Override public void onBufferReceived(byte[] b) {}
            @Override public void onEndOfSpeech() {}
            @Override public void onError(int e) {
                if (!isFinishing() && !isDestroyed() && e != SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                    startVoiceLoop();
                }
            }
            @Override public void onPartialResults(Bundle b) {}
            @Override public void onEvent(int t, Bundle b) {}
            @Override
            public void onResults(Bundle r) {
                ArrayList<String> list = r.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (list != null && !list.isEmpty()) {
                    String spoken = list.get(0);
                    if (spoken.toLowerCase(Locale.ROOT).contains("alpha") || unlocked) {
                        executeOrder(spoken.replaceFirst("(?i)alpha", "").trim());
                    }
                }
                startVoiceLoop();
            }
        });
        sr.startListening(i);
    }

    private void speak(String t) {
        if (tts != null && t != null) tts.speak(t, TextToSpeech.QUEUE_FLUSH, null, "ALPHA");
    }

    private void log(String s) {
        tvConsole.append("\n" + s);
        scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
    }

    @Override
    protected void onDestroy() {
        if (sr != null) {
            sr.destroy();
            sr = null;
        }
        if (tts != null) {
            tts.stop();
            tts.shutdown();
            tts = null;
        }
        if (secManager != null) secManager.release();
        super.onDestroy();
    }
}

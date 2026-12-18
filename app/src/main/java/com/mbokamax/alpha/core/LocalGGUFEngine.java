package com.mbokamax.alpha.core;

import android.content.Context;
import androidx.annotation.Keep;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.concurrent.TimeUnit;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class LocalGGUFEngine {
    private static final boolean NATIVE_AVAILABLE;
    static {
        boolean loaded;
        try {
            System.loadLibrary("alpha_native_brain");
            loaded = true;
        } catch (UnsatisfiedLinkError | SecurityException error) {
            loaded = false;
            android.util.Log.e("MbokamaX", "Moteur natif indisponible ; le mode cloud reste utilisable.", error);
        }
        NATIVE_AVAILABLE = loaded;
    }

    public interface ModelProgressListener {
        void onProgress(String status);
    }

    private static final String MODEL_FILENAME = "alpha_sovereign_brain_q4_k_m.gguf";
    private static final String MODEL_URL = "https://huggingface.co" + "/Qwen/Qwen2.5-1.5B-Instruct-GGUF/resolve/main/qwen2.5-1.5b-instruct-q4_k_m.gguf";

    private final Context context;
    private volatile boolean isReady = false;
    private volatile boolean isDownloading = false;
    private volatile String statusMessage = "[NOYAU LOCAL] En attente d'initialisation...";

    public LocalGGUFEngine(Context context) {
        this.context = context.getApplicationContext();
    }

    @Keep
    public native boolean nativeLoadModel(String modelPath, int nThreads);

    @Keep
    public native String nativeGenerateResponse(String prompt, int maxTokens);
    public void initializeSovereignModel(ModelProgressListener listener) {
        if (isReady || isDownloading) return;
        if (!NATIVE_AVAILABLE) {
            updateStatus(listener, "[NOYAU LOCAL] Moteur natif indisponible dans cette version ; utilisez le mode cloud.");
            return;
        }

        new Thread(() -> {
            File outFile = new File(context.getFilesDir(), MODEL_FILENAME);
            try {
                if (!outFile.exists() || outFile.length() < 10_000_000L) {
                    isDownloading = true;
                    updateStatus(listener, "[NOYAU LOCAL] Téléchargement du cerveau IA en cours (0%)...");

                    OkHttpClient client = new OkHttpClient.Builder()
                            .connectTimeout(30, TimeUnit.SECONDS)
                            .readTimeout(120, TimeUnit.SECONDS)
                            .followRedirects(true)
                            .build();

                    Request request = new Request.Builder().url(MODEL_URL).build();
                    try (Response response = client.newCall(request).execute()) {
                        if (!response.isSuccessful() || response.body() == null) {
                            throw new Exception("Erreur serveur HTTP " + response.code());
                        }

                        long totalBytes = response.body().contentLength();
                        try (InputStream is = response.body().byteStream();
                             FileOutputStream fos = new FileOutputStream(outFile)) {
                            byte[] buf = new byte[64 * 1024];
                            long downloaded = 0;
                            int len;
                            int lastPercent = -1;

                            while ((len = is.read(buf)) != -1) {
                                fos.write(buf, 0, len);
                                downloaded += len;
                                if (totalBytes > 0) {
                                    int percent = (int) ((downloaded * 100) / totalBytes);
                                    if (percent != lastPercent && percent % 5 == 0) {
                                        lastPercent = percent;
                                        updateStatus(listener, "[NOYAU LOCAL] Téléchargement du cerveau IA : " + percent + "%");
                                    }
                                }
                            }
                            fos.flush();
                        }
                    }
                }

                updateStatus(listener, "[NOYAU LOCAL] Montage des tenseurs en mémoire...");
                int threads = Math.max(2, Math.min(6, Runtime.getRuntime().availableProcessors()));
                isReady = nativeLoadModel(outFile.getAbsolutePath(), threads);

                if (isReady) {
                    updateStatus(listener, "[NOYAU LOCAL] Cerveau souverain actif et prêt hors-ligne.");
                } else {
                    updateStatus(listener, "[NOYAU LOCAL] Échec du montage natif du modèle.");
                }
            } catch (Exception e) {
                if (outFile.exists()) {
                    //noinspection ResultOfMethodCallIgnored
                    outFile.delete();
                }
                updateStatus(listener, "[NOYAU LOCAL] Téléchargement en pause (réseau requis au 1er lancement) : " + e.getMessage());
            } finally {
                isDownloading = false;
            }
        }).start();
    }
    private void updateStatus(ModelProgressListener listener, String msg) {
        statusMessage = msg;
        if (listener != null) listener.onProgress(msg);
    }

    public String inferOffline(String prompt) {
        if (!NATIVE_AVAILABLE || !isReady) return statusMessage;
        try {
            return nativeGenerateResponse(prompt, 512);
        } catch (UnsatisfiedLinkError error) {
            isReady = false;
            statusMessage = "[NOYAU LOCAL] Moteur natif indisponible ; basculez vers le cloud.";
            return statusMessage;
        }
    }

    public boolean isModelReady() {
        return isReady;
    }
}

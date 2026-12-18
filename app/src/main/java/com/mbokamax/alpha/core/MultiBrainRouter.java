package com.mbokamax.alpha.core;

import android.content.Context;
import com.mbokamax.alpha.BuildConfig;
import android.graphics.Bitmap;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.util.Base64;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class MultiBrainRouter {

    public interface BrainCallback {
        void onResponseReady(String response);
    }

    private final Context context;
    private final SovereignMemoryDB memoryDB;
    private final AlphaInfinityCore infinityCore;
    private final LocalGGUFEngine localGGUFEngine;
    private final LocalVectorRAG vectorRAG;
    private final DeepReasoningEngine reasoningEngine;
    private final AutonomousAgentOrchestrator agentOrchestrator;
    private final OkHttpClient httpClient;
    private final ExecutorService inferenceExecutor = Executors.newSingleThreadExecutor();

    // Service Cloud FastAPI relié à alpha_brain_server.py
    private static final String BASE_CLOUD_URL = BuildConfig.ALPHA_API_BASE_URL;

    public MultiBrainRouter(Context context, SovereignMemoryDB memoryDB, AlphaInfinityCore infinityCore) {
        this.context = context.getApplicationContext();
        this.memoryDB = memoryDB;
        this.infinityCore = infinityCore;
        // Cloud-first : aucun gros modèle n’est téléchargé au premier démarrage.
        // Le moteur local reste disponible sur activation explicite via prepareOfflineMode().
        this.localGGUFEngine = new LocalGGUFEngine(this.context);

        this.vectorRAG = new LocalVectorRAG();
        this.reasoningEngine = new DeepReasoningEngine(localGGUFEngine);
        this.agentOrchestrator = new AutonomousAgentOrchestrator(vectorRAG, reasoningEngine, memoryDB);

        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .writeTimeout(20, TimeUnit.SECONDS)
                .build();
    }

    /** Active volontairement le modèle GGUF hors-ligne (téléchargement potentiellement volumineux). */
    public void prepareOfflineMode(LocalGGUFEngine.ModelProgressListener listener) {
        localGGUFEngine.initializeSovereignModel(listener);
    }

    public void ingestDocumentToRAG(String title, String content) {
        vectorRAG.ingestDocument(title, content);
    }

    public boolean isNetworkAvailable() {
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return false;
        NetworkCapabilities cap = cm.getNetworkCapabilities(cm.getActiveNetwork());
        return cap != null && (cap.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
                || cap.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
                || cap.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET));
    }

    public void executeVisionAnalysis(Bitmap bitmap, String prompt, BrainCallback callback) {
        inferenceExecutor.execute(() -> {
            if (!isNetworkAvailable()) {
                callback.onResponseReady("[VISION HORS-LIGNE] Connexion requise pour la vision HD. Lecture OCR hors-ligne effectuée.");
                return;
            }
            try {
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                bitmap.compress(Bitmap.CompressFormat.JPEG, 85, baos);
                String base64Image = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP);

                JSONObject json = new JSONObject();
                json.put("prompt", prompt);
                json.put("mode", "VISION_APEX");
                json.put("image_base64", base64Image);

                sendCloudRequest(BASE_CLOUD_URL + "/v1/alpha/transcend", json, "[VISION] Analyse cloud indisponible.", callback);
            } catch (Exception e) {
                callback.onResponseReady("[ERREUR VISION] " + e.getMessage());
            }
        });
    }

    public void executeImageGeneration(String prompt, BrainCallback callback) {
        inferenceExecutor.execute(() -> {
            if (!isNetworkAvailable()) {
                callback.onResponseReady("[IMAGE HORS-LIGNE] Connexion internet requise pour générer des images HD.");
                return;
            }
            try {
                JSONObject json = new JSONObject();
                json.put("prompt", prompt);
                json.put("mode", "IMAGINE");

                RequestBody body = RequestBody.create(json.toString(), MediaType.parse("application/json; charset=utf-8"));
                Request request = new Request.Builder().url(BASE_CLOUD_URL + "/v1/alpha/imagine").post(body).build();

                httpClient.newCall(request).enqueue(new Callback() {
                    @Override
                    public void onFailure(Call call, IOException e) {
                        callback.onResponseReady("[STUDIO CRÉATIF] Échec de génération : " + e.getMessage());
                    }

                    @Override
                    public void onResponse(Call call, Response response) throws IOException {
                        try (Response resObj = response) {
                            if (resObj.isSuccessful() && resObj.body() != null) {
                                JSONObject res = new JSONObject(resObj.body().string());
                                String imgUrl = res.optString("image_url", "");
                                if (!imgUrl.isEmpty()) {
                                    callback.onResponseReady("[IMAGE GÉNÉRÉE HD] Voici le lien de votre création :\n" + imgUrl);
                                } else {
                                    callback.onResponseReady("[STUDIO CRÉATIF] " + res.optString("message", "Erreur inconnue"));
                                }
                            } else {
                                callback.onResponseReady("[STUDIO CRÉATIF] Erreur serveur : " + resObj.code());
                            }
                        } catch (Exception ex) {
                            callback.onResponseReady("[STUDIO CRÉATIF] Erreur lecture réponse.");
                        }
                    }
                });
            } catch (Exception e) {
                callback.onResponseReady("[STUDIO CRÉATIF] " + e.getMessage());
            }
        });
    }

    public void executeHybridMultiBrain(String prompt, BrainCallback callback) {
        inferenceExecutor.execute(() -> {
            String agentObservation = agentOrchestrator.executeAutonomousMission(prompt);
            if (!isNetworkAvailable()) {
                String localResult = agentObservation.isEmpty()
                        ? localGGUFEngine.inferOffline(prompt)
                        : agentObservation;
                callback.onResponseReady("[MODE HORS-LIGNE]\n" + localResult);
                return;
            }

            // Priorité au véritable service IA cloud. Le modèle local n’est jamais
            // téléchargé ni exécuté en arrière-plan lorsque le réseau est disponible.
            try {
                JSONObject json = new JSONObject();
                json.put("prompt", prompt);
                json.put("mode", "ALPHA_ORCHESTRATION");
                json.put("context_memory", memoryDB.getRecentContext(5) + "\n" + agentObservation);
                json.put("dimension_axis", "ALPHA_REASONING");

                final String cloudUnavailable = "__ALPHA_CLOUD_UNAVAILABLE__";
                sendCloudRequest(BASE_CLOUD_URL + "/v1/alpha/transcend", json, cloudUnavailable, result -> {
                    if (!cloudUnavailable.equals(result)) {
                        callback.onResponseReady(result);
                        return;
                    }
                    inferenceExecutor.execute(() -> {
                        String localResult = agentObservation.isEmpty()
                                ? localGGUFEngine.inferOffline(prompt)
                                : agentObservation;
                        callback.onResponseReady("[REPLI LOCAL — SERVICE CLOUD INDISPONIBLE]\n" + localResult);
                    });
                });
            } catch (Exception e) {
                String localResult = localGGUFEngine.inferOffline(prompt);
                callback.onResponseReady("[REPLI LOCAL] " + localResult);
            }
        });
    }

    private void sendCloudRequest(String endpoint, JSONObject json, String fallbackResponse, BrainCallback callback) {
        RequestBody body = RequestBody.create(json.toString(), MediaType.parse("application/json; charset=utf-8"));
        Request request = new Request.Builder().url(endpoint).post(body).build();

        httpClient.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                callback.onResponseReady(fallbackResponse);
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                try (Response resObj = response) {
                    if (resObj.isSuccessful() && resObj.body() != null) {
                        JSONObject res = new JSONObject(resObj.body().string());
                        String consensus = res.optString("consensus_response", fallbackResponse);
                        callback.onResponseReady("[ALPHA APEX • CONSENSUS MONDIAL]\n" + consensus);
                    } else {
                        callback.onResponseReady(fallbackResponse);
                    }
                } catch (Exception ex) {
                    callback.onResponseReady(fallbackResponse);
                }
            }
        });
    }
}


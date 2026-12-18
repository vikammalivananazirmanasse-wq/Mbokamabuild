#include <jni.h>
#include <string>
#include <vector>
#include <mutex>
#include <android/log.h>
#include "llama.h"

#define LOG_TAG "ALPHA_LLAMA_1_3GB"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)

static llama_model* g_model = nullptr;
static llama_context* g_ctx = nullptr;
static std::mutex g_llama_mutex;

static std::string sanitize_utf8(const std::string& str) {
    std::string clean = str;
    size_t len = clean.size();
    if (len == 0) return clean;

    size_t i = len;
    while (i > 0 && (static_cast<unsigned char>(clean[i - 1]) & 0xC0) == 0x80) {
        i--;
    }
    if (i > 0) {
        unsigned char lead = static_cast<unsigned char>(clean[i - 1]);
        size_t expected_len = 1;
        if ((lead & 0xE0) == 0xC0) expected_len = 2;
        else if ((lead & 0xF0) == 0xE0) expected_len = 3;
        else if ((lead & 0xF8) == 0xF0) expected_len = 4;

        if (len - (i - 1) < expected_len) {
            clean.resize(i - 1);
        }
    }
    return clean;
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_mbokamax_alpha_core_LocalGGUFEngine_nativeLoadModel(
        JNIEnv* env, jobject, jstring modelPath, jint nThreads) {
    if (!modelPath) return JNI_FALSE;

    std::lock_guard<std::mutex> lock(g_llama_mutex);
    const char* path = env->GetStringUTFChars(modelPath, nullptr);
    if (!path) return JNI_FALSE;

    if (g_ctx) {
        llama_free(g_ctx);
        g_ctx = nullptr;
    }
    if (g_model) {
        llama_model_free(g_model);
        g_model = nullptr;
    }

    llama_backend_init();
    llama_model_params mparams = llama_model_default_params();
    g_model = llama_model_load_from_file(path, mparams);

    if (!g_model) {
        LOGI("Échec chargement tenseurs GGUF : %s", path);
        env->ReleaseStringUTFChars(modelPath, path);
        return JNI_FALSE;
    }

    llama_context_params cparams = llama_context_default_params();
    cparams.n_ctx = 2048;
    cparams.n_threads = nThreads;
    cparams.n_threads_batch = nThreads;

    g_ctx = llama_init_from_model(g_model, cparams);
    env->ReleaseStringUTFChars(modelPath, path);

    if (!g_ctx) {
        llama_model_free(g_model);
        g_model = nullptr;
        return JNI_FALSE;
    }

    LOGI("Tenseurs neuronaux 1.3 Go actifs sur %d cœurs ARM64.", nThreads);
    return JNI_TRUE;
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_mbokamax_alpha_core_LocalGGUFEngine_nativeGenerateResponse(
        JNIEnv* env, jobject, jstring prompt, jint maxTokens) {
    if (!prompt) {
        return env->NewStringUTF("[ERREUR PROMPT VIDE]");
    }

    std::lock_guard<std::mutex> lock(g_llama_mutex);
    const char* userPrompt = env->GetStringUTFChars(prompt, nullptr);
    if (!userPrompt) {
        return env->NewStringUTF("[ERREUR MÉMOIRE JNI]");
    }
    std::string input(userPrompt);
    env->ReleaseStringUTFChars(prompt, userPrompt);

    if (!g_model || !g_ctx) {
        return env->NewStringUTF("[CERVEAU LOCAL] Initialisation des tenseurs 1.3 Go en cours...");
    }

    llama_memory_clear(llama_get_memory(g_ctx), true);

    const llama_vocab* vocab = llama_model_get_vocab(g_model);
    std::string formatted = "<|im_start|>system\nTu es ALPHA, assistant IA souverain.<|im_end|>\n<|im_start|>user\n" + input + "<|im_end|>\n<|im_start|>assistant\n";

    std::vector<llama_token> tokens(formatted.size() + 32);
    int n_tokens = llama_tokenize(
            vocab,
            formatted.c_str(),
            static_cast<int32_t>(formatted.size()),
            tokens.data(),
            static_cast<int32_t>(tokens.size()),
            true,
            true
    );
    if (n_tokens < 0) return env->NewStringUTF("[ERREUR TOKENISATION]");
    tokens.resize(n_tokens);

    llama_batch batch = llama_batch_get_one(tokens.data(), static_cast<int32_t>(tokens.size()));
    if (llama_decode(g_ctx, batch) != 0) {
        return env->NewStringUTF("[ERREUR DÉCODAGE NEURONAL]");
    }

    llama_sampler* smpl = llama_sampler_chain_init(llama_sampler_chain_default_params());
    llama_sampler_chain_add(smpl, llama_sampler_init_top_k(40));
    llama_sampler_chain_add(smpl, llama_sampler_init_top_p(0.9f, 1));
    llama_sampler_chain_add(smpl, llama_sampler_init_temp(0.7f));
    llama_sampler_chain_add(smpl, llama_sampler_init_dist(LLAMA_DEFAULT_SEED));

    std::string output;
    int limit = maxTokens > 256 ? 256 : (maxTokens > 0 ? maxTokens : 64);

    for (int i = 0; i < limit; i++) {
        llama_token id = llama_sampler_sample(smpl, g_ctx, -1);
        if (llama_vocab_is_eog(vocab, id)) break;

        std::vector<char> buf(256);
        int n = llama_token_to_piece(vocab, id, buf.data(), static_cast<int32_t>(buf.size()), 0, true);
        if (n < 0) {
            buf.resize(-n);
            n = llama_token_to_piece(vocab, id, buf.data(), static_cast<int32_t>(buf.size()), 0, true);
        }
        if (n > 0) output.append(buf.data(), n);

        llama_batch next_batch = llama_batch_get_one(&id, 1);
        if (llama_decode(g_ctx, next_batch) != 0) break;
    }

    llama_sampler_free(smpl);

    std::string safeOutput = sanitize_utf8(output);
    return env->NewStringUTF(safeOutput.c_str());
}

#include <jni.h>
#include <android/log.h>
#include <atomic>
#include <string>
#include <vector>
#include <cstring>
#include "llama.h"

#define LOG_TAG "LlamaAndroid"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

struct LlamaState {
    llama_model * model = nullptr;
    llama_context * ctx = nullptr;
    int n_threads = 4;
};

static std::atomic<bool> g_stop_requested{false};

static bool is_valid_utf8_char_start(unsigned char c) {
    return (c & 0x80) == 0 || (c & 0xE0) == 0xC0 || (c & 0xF0) == 0xE0 || (c & 0xF8) == 0xF0;
}

static size_t utf8_complete_prefix_len(const std::string & s) {
    size_t i = 0;
    size_t n = s.size();
    while (i < n) {
        unsigned char c = static_cast<unsigned char>(s[i]);
        size_t char_len = 1;
        if ((c & 0x80) == 0) {
            char_len = 1;
        } else if ((c & 0xE0) == 0xC0) {
            char_len = 2;
        } else if ((c & 0xF0) == 0xE0) {
            char_len = 3;
        } else if ((c & 0xF8) == 0xF0) {
            char_len = 4;
        } else {
            // Invalid leading byte; skip it to avoid getting stuck
            i += 1;
            continue;
        }
        if (i + char_len > n) {
            break;
        }
        i += char_len;
    }
    return i;
}

extern "C" {

JNIEXPORT jlong JNICALL
Java_com_vietzhong_offline_engine_LlamaBridge_initModel(
        JNIEnv * env,
        jobject /* thiz */,
        jstring modelPath,
        jint nThreads) {

    const char * path = env->GetStringUTFChars(modelPath, nullptr);
    if (!path) return 0;

    llama_backend_init();

    llama_model_params model_params = llama_model_default_params();
    model_params.n_gpu_layers = 0;

    llama_model * model = llama_model_load_from_file(path, model_params);
    env->ReleaseStringUTFChars(modelPath, path);

    if (!model) {
        LOGE("Failed to load model");
        return 0;
    }

    llama_context_params ctx_params = llama_context_default_params();
    ctx_params.n_ctx = 1024;
    ctx_params.n_batch = 512;
    ctx_params.n_threads = nThreads > 0 ? nThreads : 4;
    ctx_params.n_threads_batch = ctx_params.n_threads;

    llama_context * ctx = llama_init_from_model(model, ctx_params);
    if (!ctx) {
        LOGE("Failed to create llama_context");
        llama_model_free(model);
        return 0;
    }

    auto * state = new LlamaState();
    state->model = model;
    state->ctx = ctx;
    state->n_threads = ctx_params.n_threads;

    LOGI("Model initialized successfully with %d threads", state->n_threads);
    return reinterpret_cast<jlong>(state);
}

JNIEXPORT void JNICALL
Java_com_vietzhong_offline_engine_LlamaBridge_freeModel(
        JNIEnv * /* env */,
        jobject /* thiz */,
        jlong handle) {
    auto * state = reinterpret_cast<LlamaState *>(handle);
    if (!state) return;
    if (state->ctx) llama_free(state->ctx);
    if (state->model) llama_model_free(state->model);
    delete state;
    llama_backend_free();
}

JNIEXPORT void JNICALL
Java_com_vietzhong_offline_engine_LlamaBridge_stopGeneration(
        JNIEnv * /* env */,
        jobject /* thiz */) {
    g_stop_requested.store(true);
}

JNIEXPORT jint JNICALL
Java_com_vietzhong_offline_engine_LlamaBridge_generateStream(
        JNIEnv * env,
        jobject /* thiz */,
        jlong handle,
        jstring jPrompt,
        jint maxTokens,
        jobject callback) {

    auto * state = reinterpret_cast<LlamaState *>(handle);
    if (!state || !state->ctx || !state->model) return -1;

    g_stop_requested.store(false);
    llama_kv_cache_clear(state->ctx);

    const char * prompt_cstr = env->GetStringUTFChars(jPrompt, nullptr);
    if (!prompt_cstr) return -2;
    std::string prompt(prompt_cstr);
    env->ReleaseStringUTFChars(jPrompt, prompt_cstr);

    const llama_vocab * vocab = llama_model_get_vocab(state->model);

    int n_prompt = -llama_tokenize(vocab, prompt.c_str(), static_cast<int>(prompt.size()), nullptr, 0, true, true);
    if (n_prompt <= 0) {
        LOGE("Tokenization failed");
        return -3;
    }

    std::vector<llama_token> prompt_tokens(n_prompt);
    if (llama_tokenize(vocab, prompt.c_str(), static_cast<int>(prompt.size()), prompt_tokens.data(), n_prompt, true, true) < 0) {
        LOGE("Tokenization failed (pass 2)");
        return -3;
    }

    llama_batch batch = llama_batch_get_one(prompt_tokens.data(), static_cast<int32_t>(prompt_tokens.size()));
    if (llama_decode(state->ctx, batch) != 0) {
        LOGE("llama_decode failed on prompt");
        return -4;
    }

    auto sparams = llama_sampler_chain_default_params();
    llama_sampler * smpl = llama_sampler_chain_init(sparams);
    llama_sampler_chain_add(smpl, llama_sampler_init_temp(0.15f));
    llama_sampler_chain_add(smpl, llama_sampler_init_top_p(0.90f, 1));
    llama_sampler_chain_add(smpl, llama_sampler_init_dist(LLAMA_DEFAULT_SEED));

    jclass cbClass = env->GetObjectClass(callback);
    jmethodID onTokenBytes = env->GetMethodID(cbClass, "onTokenBytes", "([B)V");

    std::string pending_utf8;
    int generated = 0;

    while (generated < maxTokens && !g_stop_requested.load()) {
        llama_token new_token_id = llama_sampler_sample(smpl, state->ctx, -1);

        if (llama_vocab_is_eog(vocab, new_token_id)) {
            break;
        }

        char buf[256];
        int n = llama_token_to_piece(vocab, new_token_id, buf, sizeof(buf), 0, true);
        if (n > 0) {
            pending_utf8.append(buf, n);
            size_t valid_len = utf8_complete_prefix_len(pending_utf8);
            if (valid_len > 0 && onTokenBytes != nullptr) {
                jbyteArray jbytes = env->NewByteArray(static_cast<jsize>(valid_len));
                env->SetByteArrayRegion(jbytes, 0, static_cast<jsize>(valid_len),
                                        reinterpret_cast<const jbyte *>(pending_utf8.data()));
                env->CallVoidMethod(callback, onTokenBytes, jbytes);
                env->DeleteLocalRef(jbytes);
                pending_utf8.erase(0, valid_len);
            }
        }

        llama_batch next_batch = llama_batch_get_one(&new_token_id, 1);
        if (llama_decode(state->ctx, next_batch) != 0) {
            LOGE("llama_decode failed during generation");
            break;
        }
        generated++;
    }

    if (!pending_utf8.empty() && onTokenBytes != nullptr) {
        jbyteArray jbytes = env->NewByteArray(static_cast<jsize>(pending_utf8.size()));
        env->SetByteArrayRegion(jbytes, 0, static_cast<jsize>(pending_utf8.size()),
                                reinterpret_cast<const jbyte *>(pending_utf8.data()));
        env->CallVoidMethod(callback, onTokenBytes, jbytes);
        env->DeleteLocalRef(jbytes);
    }

    llama_sampler_free(smpl);
    env->DeleteLocalRef(cbClass);
    return 0;
}

} // extern "C"

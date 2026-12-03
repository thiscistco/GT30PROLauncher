// Compile/link probe only. Not registered or packaged by the launcher.
// This does not implement a chat API and is not a privacy-audited runtime.
#include "llama.h"
#include <jni.h>
#include <vector>

// Call only from a dedicated test harness, never with a user conversation.
// Returns 0 if a model loads and one fixed token batch decodes; negatives are errors.
extern "C" JNIEXPORT jint JNICALL
Java_com_gt30pro_launcher_LocalAiProbe_nativeTest(JNIEnv *env, jclass, jstring path) {
    if (!path) return -1;
    const char *name = env->GetStringUTFChars(path, nullptr);
    if (!name) return -1;
    llama_backend_init();
    auto model_params = llama_model_default_params();
    model_params.n_gpu_layers = 0;
    llama_model *model = llama_model_load_from_file(name, model_params);
    env->ReleaseStringUTFChars(path, name);
    if (!model) return -2;
    auto ctx_params = llama_context_default_params();
    ctx_params.n_ctx = 128;
    ctx_params.n_batch = 128;
    ctx_params.n_threads = 2;
    ctx_params.n_threads_batch = 2;
    llama_context *ctx = llama_init_from_model(model, ctx_params);
    if (!ctx) { llama_model_free(model); return -3; }
    const char prompt[] = "Hello";
    const llama_vocab *vocab = llama_model_get_vocab(model);
    const int count = -llama_tokenize(vocab, prompt, sizeof(prompt)-1, nullptr, 0, true, true);
    int result = -4;
    if (count > 0 && count <= 128) {
        std::vector<llama_token> tokens(count);
        if (llama_tokenize(vocab, prompt, sizeof(prompt)-1, tokens.data(), count, true, true) == count) {
            result = llama_decode(ctx, llama_batch_get_one(tokens.data(), count)) == 0 ? 0 : -5;
        }
    }
    llama_free(ctx);
    llama_model_free(model);
    return result;
}

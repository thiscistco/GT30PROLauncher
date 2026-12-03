// Local, CPU-only Qwen3 inference. No prompt, tokens or answers are logged.
#include "llama.h"
#include "ggml.h"
#include <jni.h>
#include <atomic>
#include <string>
#include <vector>
#include <algorithm>
#include <memory>
#include <new>

static std::atomic<bool> cancelled{false};
static void silent(ggml_log_level, const char *, void *) {}
static bool keep_loading(float, void *) { return !cancelled.load(); }
static bool stop_decode(void *) { return cancelled.load(); }
static void error(JNIEnv *env, const char *message) {
    jclass c=env->FindClass("java/lang/IllegalStateException");
    if(c)env->ThrowNew(c,message);
}
static bool add_tokens(const llama_vocab *v, const std::string &s, bool special, std::vector<llama_token> &out) {
    int n=llama_tokenize(v,s.data(),(int)s.size(),nullptr,0,false,special);
    if(n>=0) return n==0;
    n=-n;if(n>1600 || out.size()+n>1600)return false;
    std::vector<llama_token> tmp(n);
    int got=llama_tokenize(v,s.data(),(int)s.size(),tmp.data(),n,false,special);
    if(got!=n)return false;
    out.insert(out.end(),tmp.begin(),tmp.end());return true;
}
extern "C" JNIEXPORT void JNICALL Java_com_gt30pro_launcher_LocalChatRuntime_nativeReset(JNIEnv *, jclass) {cancelled.store(false);}
extern "C" JNIEXPORT void JNICALL Java_com_gt30pro_launcher_LocalChatRuntime_nativeCancel(JNIEnv *, jclass) {cancelled.store(true);}
extern "C" JNIEXPORT jbyteArray JNICALL
Java_com_gt30pro_launcher_LocalChatRuntime_nativeGenerate(JNIEnv *env,jclass,jstring path,jobjectArray turns,jobject listener,jint limit) {
    try {
    if(!path || !turns || !listener || limit<1 || limit>256) {error(env,"Input chat tidak valid.");return nullptr;}
    const jsize count=env->GetArrayLength(turns);
    if(count<1 || count>7 || count%2==0) {error(env,"Riwayat chat tidak valid.");return nullptr;}
    llama_log_set(silent,nullptr);ggml_log_set(silent,nullptr);
    const char *p=env->GetStringUTFChars(path,nullptr);if(!p)return nullptr;
    auto mp=llama_model_default_params();mp.n_gpu_layers=0;mp.progress_callback=keep_loading;
    llama_model *model=llama_model_load_from_file(p,mp);env->ReleaseStringUTFChars(path,p);
    if(!model){if(!cancelled.load())error(env,"Model gagal dimuat atau memori tidak cukup.");return nullptr;}
    std::unique_ptr<llama_model,decltype(&llama_model_free)> owned_model(model,llama_model_free);
    std::unique_ptr<llama_context,decltype(&llama_free)> owned_ctx(nullptr,llama_free);
    std::unique_ptr<llama_sampler,decltype(&llama_sampler_free)> owned_sampler(nullptr,llama_sampler_free);
    llama_context *ctx=nullptr;llama_sampler *sampler=nullptr;jbyteArray result=nullptr;
    do {
        if(cancelled.load())break;
        const llama_vocab *v=llama_model_get_vocab(model);std::vector<llama_token> tokens;
        bool good=add_tokens(v,"<|im_start|>system\nAnda adalah asisten yang membantu. Jawab dengan jelas dan ringkas dalam bahasa pengguna.<|im_end|>\n",true,tokens);
        for(int i=0;good && i<count;i++) {
            jbyteArray arr=(jbyteArray)env->GetObjectArrayElement(turns,i);if(!arr){good=false;break;}
            jsize len=env->GetArrayLength(arr);if(len>8192){env->DeleteLocalRef(arr);good=false;break;}
            std::string text((size_t)len,'\0');if(len)env->GetByteArrayRegion(arr,0,len,reinterpret_cast<jbyte*>(&text[0]));env->DeleteLocalRef(arr);
            good=add_tokens(v,i%2==0?"<|im_start|>user\n":"<|im_start|>assistant\n",true,tokens)
                && add_tokens(v,text,false,tokens);
            if(i==count-1)good=good && add_tokens(v," /no_think",false,tokens);
            good=good && add_tokens(v,"<|im_end|>\n",true,tokens);
        }
        good=good && add_tokens(v,"<|im_start|>assistant\n",true,tokens);
        if(!good || tokens.empty() || tokens.size()+limit>2048){error(env,"Pertanyaan atau riwayat terlalu panjang.");break;}
        auto cp=llama_context_default_params();cp.n_ctx=2048;cp.n_batch=512;cp.n_ubatch=512;
        cp.n_threads=4;cp.n_threads_batch=4;cp.abort_callback=stop_decode;
        ctx=llama_init_from_model(model,cp);owned_ctx.reset(ctx);if(!ctx){error(env,"Konteks model gagal dibuat atau memori tidak cukup.");break;}
        for(size_t pos=0;pos<tokens.size() && !cancelled.load();pos+=512) {
            int n=(int)std::min<size_t>(512,tokens.size()-pos);
            if(llama_decode(ctx,llama_batch_get_one(tokens.data()+pos,n))!=0){good=false;break;}
        }
        if(cancelled.load())break;
        if(!good){error(env,"Pemrosesan pertanyaan gagal.");break;}
        sampler=llama_sampler_chain_init(llama_sampler_chain_default_params());owned_sampler.reset(sampler);
        if(!sampler){error(env,"Sampler tidak tersedia.");break;}
        llama_sampler_chain_add(sampler,llama_sampler_init_greedy());
        jclass cls=env->GetObjectClass(listener);jmethodID callback=env->GetMethodID(cls,"onNativeBytes","([B)V");env->DeleteLocalRef(cls);
        if(!callback){error(env,"Callback chat tidak tersedia.");break;}
        std::string output;
        for(int i=0;i<limit && !cancelled.load();i++) {
            llama_token token=llama_sampler_sample(sampler,ctx,-1);
            if(llama_vocab_is_eog(v,token))break;
            char piece[256];int n=llama_token_to_piece(v,token,piece,sizeof(piece),0,false);
            if(n<0 || output.size()+(size_t)n>16384){good=false;break;}
            output.append(piece,(size_t)n);
            jbyteArray update=env->NewByteArray((jsize)output.size());if(!update){good=false;break;}
            env->SetByteArrayRegion(update,0,(jsize)output.size(),reinterpret_cast<const jbyte*>(output.data()));
            env->CallVoidMethod(listener,callback,update);env->DeleteLocalRef(update);
            if(env->ExceptionCheck()) {good=false;break;}
            if(llama_decode(ctx,llama_batch_get_one(&token,1))!=0){good=false;break;}
        }
        if(cancelled.load())break;
        if(!good){if(!env->ExceptionCheck())error(env,"Pembuatan jawaban gagal.");break;}
        result=env->NewByteArray((jsize)output.size());if(result)env->SetByteArrayRegion(result,0,(jsize)output.size(),reinterpret_cast<const jbyte*>(output.data()));
    } while(false);
    return result;
    } catch(const std::bad_alloc &) {if(!env->ExceptionCheck())error(env,"Memori tidak cukup untuk chat lokal.");return nullptr;}
      catch(...) {if(!env->ExceptionCheck())error(env,"Runtime chat gagal.");return nullptr;}
}

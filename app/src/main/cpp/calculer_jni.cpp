#include "pari_engine.h"

#include <jni.h>

#include <memory>
#include <mutex>
#include <string>

namespace {

std::mutex g_mu;
std::unique_ptr<PariEngine> g_engine;

PariEngine& engine() {
    std::lock_guard<std::mutex> lock(g_mu);
    if (!g_engine) {
        g_engine = std::make_unique<PariEngine>();
        g_engine->start();
    }
    return *g_engine;
}

jstring to_jstring(JNIEnv* env, const std::string& value) {
    return env->NewStringUTF(value.c_str());
}

jobject make_eval_result(JNIEnv* env, const PariEvalResult& result) {
    jclass cls = env->FindClass("local/paricalc/pari/EvalResult");
    jmethodID ctor = env->GetMethodID(
        cls,
        "<init>",
        "(ZZJLjava/lang/String;Ljava/lang/String;)V");
    jstring output = to_jstring(env, result.output);
    jstring error = result.error.empty() ? nullptr : to_jstring(env, result.error);
    return env->NewObject(
        cls,
        ctor,
        result.ok ? JNI_TRUE : JNI_FALSE,
        result.interrupted ? JNI_TRUE : JNI_FALSE,
        static_cast<jlong>(result.history_index),
        output,
        error);
}

}  // namespace

extern "C" JNIEXPORT void JNICALL
Java_local_paricalc_pari_PariEngine_nativeInit(JNIEnv*, jobject) {
    engine();
}

extern "C" JNIEXPORT jstring JNICALL
Java_local_paricalc_pari_PariEngine_nativeVersion(JNIEnv* env, jobject) {
    return to_jstring(env, engine().version());
}

extern "C" JNIEXPORT jobject JNICALL
Java_local_paricalc_pari_PariEngine_nativeEvaluate(JNIEnv* env, jobject, jstring expr) {
    const char* chars = env->GetStringUTFChars(expr, nullptr);
    std::string input = chars != nullptr ? chars : "";
    if (chars != nullptr) {
        env->ReleaseStringUTFChars(expr, chars);
    }
    return make_eval_result(env, engine().evaluate(input));
}

extern "C" JNIEXPORT void JNICALL
Java_local_paricalc_pari_PariEngine_nativeInterrupt(JNIEnv*, jobject) {
    engine().interrupt();
}

extern "C" JNIEXPORT void JNICALL
Java_local_paricalc_pari_PariEngine_nativeReset(JNIEnv*, jobject) {
    engine().reset();
}

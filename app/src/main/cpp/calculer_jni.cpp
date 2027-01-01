#include "pari_engine.h"

#include <jni.h>

#include <memory>
#include <mutex>
#include <string>
#include <vector>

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

jobjectArray to_jstring_array(JNIEnv* env, const std::vector<std::string>& values) {
    jclass string_cls = env->FindClass("java/lang/String");
    jobjectArray array = env->NewObjectArray(static_cast<jsize>(values.size()), string_cls, nullptr);
    for (size_t i = 0; i < values.size(); ++i) {
        jstring item = to_jstring(env, values[i]);
        env->SetObjectArrayElement(array, static_cast<jsize>(i), item);
        env->DeleteLocalRef(item);
    }
    env->DeleteLocalRef(string_cls);
    return array;
}

jobject make_eval_result(JNIEnv* env, const PariEvalResult& result) {
    jclass cls = env->FindClass("local/paricalc/pari/EvalResult");
    jmethodID ctor = env->GetMethodID(
        cls,
        "<init>",
        "(ZZJLjava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;DII[Ljava/lang/String;[Ljava/lang/String;Ljava/lang/String;)V");
    jstring output = to_jstring(env, result.output);
    jstring error = result.error.empty() ? nullptr : to_jstring(env, result.error);
    jstring type_name = to_jstring(env, result.type_name);
    jstring raw = to_jstring(env, result.raw);
    jstring pretty = to_jstring(env, result.pretty);
    jstring approx = to_jstring(env, result.approx);
    jobjectArray cells = to_jstring_array(env, result.matrix_cells);
    jobjectArray plots = to_jstring_array(env, result.plot_svgs);
    jstring tex = result.tex.empty() ? nullptr : to_jstring(env, result.tex);
    jobject object = env->NewObject(
        cls,
        ctor,
        result.ok ? JNI_TRUE : JNI_FALSE,
        result.interrupted ? JNI_TRUE : JNI_FALSE,
        static_cast<jlong>(result.history_index),
        output,
        error,
        type_name,
        raw,
        pretty,
        approx,
        result.elapsed_ms,
        static_cast<jint>(result.matrix_rows),
        static_cast<jint>(result.matrix_cols),
        cells,
        plots,
        tex);
    env->DeleteLocalRef(output);
    if (error != nullptr) {
        env->DeleteLocalRef(error);
    }
    env->DeleteLocalRef(type_name);
    env->DeleteLocalRef(raw);
    env->DeleteLocalRef(pretty);
    env->DeleteLocalRef(approx);
    env->DeleteLocalRef(cells);
    env->DeleteLocalRef(plots);
    if (tex != nullptr) {
        env->DeleteLocalRef(tex);
    }
    env->DeleteLocalRef(cls);
    return object;
}

std::string from_jstring(JNIEnv* env, jstring value) {
    if (value == nullptr) {
        return "";
    }
    const char* chars = env->GetStringUTFChars(value, nullptr);
    std::string input = chars != nullptr ? chars : "";
    if (chars != nullptr) {
        env->ReleaseStringUTFChars(value, chars);
    }
    return input;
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
    return make_eval_result(env, engine().evaluate(from_jstring(env, expr)));
}

extern "C" JNIEXPORT void JNICALL
Java_local_paricalc_pari_PariEngine_nativeInterrupt(JNIEnv*, jobject) {
    engine().interrupt();
}

extern "C" JNIEXPORT void JNICALL
Java_local_paricalc_pari_PariEngine_nativeReset(JNIEnv*, jobject) {
    engine().reset();
}

extern "C" JNIEXPORT void JNICALL
Java_local_paricalc_pari_PariEngine_nativeSetPrecision(JNIEnv*, jobject, jint digits) {
    engine().set_precision(digits);
}

extern "C" JNIEXPORT void JNICALL
Java_local_paricalc_pari_PariEngine_nativeSetParisizeMax(JNIEnv*, jobject, jlong bytes) {
    engine().set_parisize_max(static_cast<long>(bytes));
}

extern "C" JNIEXPORT void JNICALL
Java_local_paricalc_pari_PariEngine_nativeSetDataDir(JNIEnv* env, jobject, jstring path) {
    engine().set_data_dir(from_jstring(env, path));
}

extern "C" JNIEXPORT jint JNICALL
Java_local_paricalc_pari_PariEngine_nativePrecision(JNIEnv*, jobject) {
    return static_cast<jint>(engine().precision());
}

extern "C" JNIEXPORT jlong JNICALL
Java_local_paricalc_pari_PariEngine_nativeHistoryIndex(JNIEnv*, jobject) {
    return static_cast<jlong>(engine().history_index());
}

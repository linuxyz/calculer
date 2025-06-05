#include <jni.h>
#include <string>

extern "C" JNIEXPORT jstring JNICALL
Java_local_paricalc_MainActivity_stringFromJNI(JNIEnv *env,
                                               jobject /* this */) {
  std::string hello = "Hello from C++";
  return env->NewStringUTF(hello.c_str());
}

// A simple function to demonstrate native math operations
extern "C" JNIEXPORT jdouble JNICALL
Java_local_paricalc_MainActivity_addNumbers(JNIEnv *env, jobject /* this */,
                                            jdouble a, jdouble b) {
  return a + b;
}
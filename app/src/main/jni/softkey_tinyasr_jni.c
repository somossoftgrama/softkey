// SPDX-License-Identifier: GPL-3.0-only
#include <jni.h>
#include <stdlib.h>
#include <string.h>
#include <android/log.h>
#include "tinyasr.h"

#define LOG_TAG "SoftKeyTinyASR"
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)

JNIEXPORT jlong JNICALL
Java_helium314_keyboard_latin_voice_SoftKeyVoiceEngine_nativeLoad(
        JNIEnv *env, jobject thiz, jstring jAsrPath, jstring jVadPath, jint threads) {
    (void)thiz;
    const char *asrPath = (*env)->GetStringUTFChars(env, jAsrPath, NULL);
    const char *vadPath = (*env)->GetStringUTFChars(env, jVadPath, NULL);
    char err[512] = {0};
    tinyasr_models *m = tinyasr_load_file(asrPath, vadPath, err, sizeof(err));
    (*env)->ReleaseStringUTFChars(env, jAsrPath, asrPath);
    (*env)->ReleaseStringUTFChars(env, jVadPath, vadPath);
    if (m == NULL) {
        LOGE("tinyasr_load_file failed: %s", err);
        return 0;
    }
    if (threads > 1) {
        tinyasr_set_threads(m, (uint32_t)threads);
    }
    LOGI("tinyasr loaded ok, api v%u, langs=%u", tinyasr_version(), tinyasr_lang_count(m));
    return (jlong)(uintptr_t)m;
}

JNIEXPORT void JNICALL
Java_helium314_keyboard_latin_voice_SoftKeyVoiceEngine_nativeFree(
        JNIEnv *env, jobject thiz, jlong modelsPtr) {
    (void)env;
    (void)thiz;
    if (modelsPtr != 0) {
        tinyasr_free((tinyasr_models *)(uintptr_t)modelsPtr);
    }
}

JNIEXPORT jlong JNICALL
Java_helium314_keyboard_latin_voice_SoftKeyVoiceEngine_nativeSessionNew(
        JNIEnv *env, jobject thiz, jlong modelsPtr, jstring jLang) {
    (void)thiz;
    if (modelsPtr == 0) return 0;
    const char *lang = (*env)->GetStringUTFChars(env, jLang, NULL);
    char err[512] = {0};
    tinyasr_session *s = tinyasr_session_new(
            (const tinyasr_models *)(uintptr_t)modelsPtr,
            lang, NULL, 0, 0, err, sizeof(err));
    (*env)->ReleaseStringUTFChars(env, jLang, lang);
    if (s == NULL) {
        LOGE("tinyasr_session_new failed: %s", err);
        return 0;
    }
    return (jlong)(uintptr_t)s;
}

JNIEXPORT jstring JNICALL
Java_helium314_keyboard_latin_voice_SoftKeyVoiceEngine_nativeSessionPush(
        JNIEnv *env, jobject thiz, jlong sessionPtr, jfloatArray jPcm, jint length) {
    (void)thiz;
    if (sessionPtr == 0 || jPcm == NULL || length <= 0) return NULL;
    jfloat *pcm = (*env)->GetFloatArrayElements(env, jPcm, NULL);
    if (pcm == NULL) return NULL;
    const char *json = tinyasr_session_push(
            (tinyasr_session *)(uintptr_t)sessionPtr, pcm, (size_t)length);
    (*env)->ReleaseFloatArrayElements(env, jPcm, pcm, JNI_ABORT);
    return json ? (*env)->NewStringUTF(env, json) : NULL;
}

JNIEXPORT jstring JNICALL
Java_helium314_keyboard_latin_voice_SoftKeyVoiceEngine_nativeSessionFinish(
        JNIEnv *env, jobject thiz, jlong sessionPtr) {
    (void)thiz;
    if (sessionPtr == 0) return NULL;
    const char *json = tinyasr_session_finish((tinyasr_session *)(uintptr_t)sessionPtr);
    return json ? (*env)->NewStringUTF(env, json) : NULL;
}

JNIEXPORT void JNICALL
Java_helium314_keyboard_latin_voice_SoftKeyVoiceEngine_nativeSessionFree(
        JNIEnv *env, jobject thiz, jlong sessionPtr) {
    (void)env;
    (void)thiz;
    if (sessionPtr != 0) {
        tinyasr_session_free((tinyasr_session *)(uintptr_t)sessionPtr);
    }
}

// SPDX-License-Identifier: GPL-3.0-only
#include <jni.h>
#include <stdlib.h>
#include <string.h>
#include <android/asset_manager.h>
#include <android/asset_manager_jni.h>
#include <android/log.h>
#include "tinyasr.h"

#define LOG_TAG "SoftKeyTinyASR"
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)

static tinyasr_models *load_from_paths(const char *asrPath, const char *vadPath, jint threads) {
    char err[512] = {0};
    tinyasr_models *m = tinyasr_load_file(asrPath, vadPath, err, sizeof(err));
    if (m == NULL) {
        LOGE("tinyasr_load_file failed: %s", err);
        return NULL;
    }
    if (threads > 1) {
        tinyasr_set_threads(m, (uint32_t)threads);
    }
    LOGI("tinyasr loaded ok, api v%u, langs=%u", tinyasr_version(), tinyasr_lang_count(m));
    return m;
}

JNIEXPORT jlong JNICALL
Java_helium314_keyboard_latin_voice_SoftKeyVoiceEngine_nativeLoad(
        JNIEnv *env, jobject thiz, jstring jAsrPath, jstring jVadPath, jint threads) {
    (void)thiz;
    const char *asrPath = (*env)->GetStringUTFChars(env, jAsrPath, NULL);
    const char *vadPath = (*env)->GetStringUTFChars(env, jVadPath, NULL);
    tinyasr_models *m = load_from_paths(asrPath, vadPath, threads);
    (*env)->ReleaseStringUTFChars(env, jAsrPath, asrPath);
    (*env)->ReleaseStringUTFChars(env, jVadPath, vadPath);
    return (jlong)(uintptr_t)m;
}

JNIEXPORT jlong JNICALL
Java_helium314_keyboard_latin_voice_SoftKeyVoiceEngine_nativeLoadFromAssets(
        JNIEnv *env, jobject thiz, jobject assetManager, jstring jAsrAsset, jstring jVadAsset, jint threads) {
    (void)thiz;
    if (assetManager == NULL || jAsrAsset == NULL || jVadAsset == NULL) return 0;
    AAssetManager *mgr = AAssetManager_fromJava(env, assetManager);
    if (mgr == NULL) return 0;

    const char *asrName = (*env)->GetStringUTFChars(env, jAsrAsset, NULL);
    const char *vadName = (*env)->GetStringUTFChars(env, jVadAsset, NULL);
    AAsset *asrAsset = AAssetManager_open(mgr, asrName, AASSET_MODE_BUFFER);
    AAsset *vadAsset = AAssetManager_open(mgr, vadName, AASSET_MODE_BUFFER);
    (*env)->ReleaseStringUTFChars(env, jAsrAsset, asrName);
    (*env)->ReleaseStringUTFChars(env, jVadAsset, vadName);

    if (asrAsset == NULL || vadAsset == NULL) {
        LOGE("failed to open TinyASR assets");
        if (asrAsset) AAsset_close(asrAsset);
        if (vadAsset) AAsset_close(vadAsset);
        return 0;
    }

    const void *asrBuf = AAsset_getBuffer(asrAsset);
    const void *vadBuf = AAsset_getBuffer(vadAsset);
    off_t asrLen = AAsset_getLength(asrAsset);
    off_t vadLen = AAsset_getLength(vadAsset);
    if (asrBuf == NULL || vadBuf == NULL || asrLen <= 0 || vadLen <= 0) {
        LOGE("TinyASR assets are compressed or empty; buffer load unavailable");
        AAsset_close(asrAsset);
        AAsset_close(vadAsset);
        return 0;
    }

    char err[512] = {0};
    tinyasr_models *m = tinyasr_load(
            (const uint8_t *)asrBuf, (size_t)asrLen,
            (const uint8_t *)vadBuf, (size_t)vadLen,
            err, sizeof(err));
    AAsset_close(asrAsset);
    AAsset_close(vadAsset);
    if (m == NULL) {
        LOGE("tinyasr_load from assets failed: %s", err);
        return 0;
    }
    if (threads > 1) {
        tinyasr_set_threads(m, (uint32_t)threads);
    }
    LOGI("tinyasr loaded from assets, api v%u, langs=%u", tinyasr_version(), tinyasr_lang_count(m));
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

// Between Java and the Blood library: bytes in, bytes out. What the library may do is decided in api.blood.
#include <jni.h>
#include <limits.h>
#include <stdint.h>
#include <stdlib.h>

#include "oriel_core.h"

static void raise(JNIEnv *env, const char *type, const char *what) {
    jclass c = (*env)->FindClass(env, type);
    if (c) (*env)->ThrowNew(env, c, what);
}

JNIEXPORT jbyteArray JNICALL Java_org_oriel_app_Core_call(JNIEnv *env, jclass self, jbyteArray request) {
    (void)self;
    if (!request) {
        raise(env, "java/lang/NullPointerException", "request");
        return NULL;
    }
    const jsize n = (*env)->GetArrayLength(env, request);
    jbyte *in = (*env)->GetByteArrayElements(env, request, NULL);
    if (!in) return NULL;  // Java has the exception already

    jbyteArray answer = NULL;
    size_t room = (size_t)n + 4096;  // most answers are not longer than what was asked
    for (int tries = 0; tries < 2; ++tries) {
        uint8_t *out = malloc(room);
        if (!out) {
            raise(env, "java/lang/OutOfMemoryError", "core");
            break;
        }
        const int64_t got = oriel_call((const uint8_t *)in, (size_t)n, out, room);
        const uint32_t trap = blood_last_trap_code();
        if (trap) {
            free(out);
            raise(env, "java/lang/IllegalStateException", "the core stopped at a fault of its own");
            break;
        }
        if (got >= 0 && got <= INT_MAX) {
            answer = (*env)->NewByteArray(env, (jsize)got);
            if (answer) (*env)->SetByteArrayRegion(env, answer, 0, (jsize)got, (const jbyte *)out);
            free(out);
            break;
        }
        free(out);
        if (got > 0 || got < -INT_MAX || tries) {
            raise(env, "java/lang/IllegalStateException", "the core's answer is too long");
            break;
        }
        room = (size_t)-got;
    }
    (*env)->ReleaseByteArrayElements(env, request, in, JNI_ABORT);
    return answer;
}

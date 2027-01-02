// Erkennung auf dem Grafikchip: rechnet das NanoDet-Netz mit ncnn (BSD-3-Clause) ueber Vulkan.
// Nur das Netz selbst laeuft hier. Bild vorbereiten und Ergebnis auswerten bleibt in Java (Erkenner),
// damit Prozessor und Grafikchip dieselbe Eingabe bekommen und sich ihre Ergebnisse direkt vergleichen lassen.
// Java-Seite: de.duml.Grafik. Nur aus einem Thread zugleich benutzen.
#include <jni.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <android/log.h>
#include "gpu.h"
#include "net.h"

#define MELDE(...) __android_log_print(ANDROID_LOG_WARN, "duml_gpu", __VA_ARGS__)

static int zustand = -1;   // -1 noch nicht versucht, 0 kein brauchbarer Grafikchip, 1 bereit
static int geraet = -1;

// Sucht einen echten Grafikchip. Ein Vulkan-Treiber, der nur auf dem Prozessor rechnet (Typ 3), zaehlt nicht.
static int starte() {
    if (zustand >= 0) return zustand;
    zustand = 0;
    if (ncnn::create_gpu_instance() != 0) return 0;
    int n = ncnn::get_gpu_count(), d = ncnn::get_default_gpu_index();
    if (n <= 0) return 0;
    if (d < 0 || d >= n || ncnn::get_gpu_info(d).type() == 3) {
        d = -1;
        for (int i = 0; i < n; i++) if (ncnn::get_gpu_info(i).type() != 3) { d = i; break; }
    }
    if (d < 0) return 0;
    geraet = d; zustand = 1;
    return 1;
}

struct Netz { ncnn::Net net; unsigned char* gewichte; int w, h; };

extern "C" {

// "Name|Typ|Vulkan-Version|fp16" oder null, wenn es keinen brauchbaren Grafikchip gibt. Typ: 0 eigene Karte, 1 im Chip, 2 virtuell.
JNIEXPORT jstring JNICALL Java_de_duml_Grafik_geraet(JNIEnv* env, jclass) {
    if (!starte()) return 0;
    const ncnn::GpuInfo& g = ncnn::get_gpu_info(geraet);
    uint32_t v = g.api_version();
    char t[256];
    snprintf(t, sizeof t, "%s|%d|%u.%u|%d", g.device_name(), g.type(), v >> 22, (v >> 12) & 1023, g.support_fp16_arithmetic() ? 1 : 0);
    return env->NewStringUTF(t);
}

// Netz laden und fuer den Grafikchip vorbereiten (dauert einige Sekunden). Ergebnis: Griff oder 0.
JNIEXPORT jlong JNICALL Java_de_duml_Grafik_oeffne(JNIEnv* env, jclass, jbyteArray param, jbyteArray bin, jint w, jint h) {
    if (!starte() || !param || !bin || w <= 0 || h <= 0) return 0;
    jsize np = env->GetArrayLength(param), nb = env->GetArrayLength(bin);
    char* p = (char*)malloc(np + 1);
    unsigned char* b = 0;
    if (!p || posix_memalign((void**)&b, 16, nb + 16) != 0) { free(p); return 0; }
    env->GetByteArrayRegion(param, 0, np, (jbyte*)p); p[np] = 0;
    env->GetByteArrayRegion(bin, 0, nb, (jbyte*)b);
    Netz* z = new Netz(); z->gewichte = b; z->w = w; z->h = h;
    z->net.opt.use_vulkan_compute = true;
    // Volle Genauigkeit: Mit halber (fp16) weicht der Mali-G72 an einzelnen Rahmenkanten um 0,1 bis 0,3 Rasterschritte ab, mit voller um 0,000 (Galaxy S9, 2027-01-02, rund 20 % langsamer).
    // Der Grafikchip soll dasselbe liefern wie der Prozessor, sonst ist der Vergleich in Rechenwahl nichts wert.
    z->net.opt.use_fp16_packed = false; z->net.opt.use_fp16_storage = false; z->net.opt.use_fp16_arithmetic = false;
    z->net.opt.num_threads = 2;
    z->net.set_vulkan_device(geraet);
    int r = z->net.load_param_mem(p);
    free(p);
    if (r != 0 || z->net.load_model(b) == 0) { MELDE("Netz laedt nicht (%d)", r); z->net.clear(); free(b); delete z; return 0; }
    return (jlong)(intptr_t)z;
}

// Ein Bild rechnen. ein: 3*w*h Werte (drei Farbebenen hintereinander), aus: genau so viele Werte, wie das Netz liefert. 0 = gut.
JNIEXPORT jint JNICALL Java_de_duml_Grafik_rechne(JNIEnv* env, jclass, jlong griff, jobject ein, jobject aus) {
    Netz* z = (Netz*)(intptr_t)griff;
    if (!z) return -1;
    float* e = (float*)env->GetDirectBufferAddress(ein);
    float* a = (float*)env->GetDirectBufferAddress(aus);
    jlong ne = env->GetDirectBufferCapacity(ein), na = env->GetDirectBufferCapacity(aus);
    if (!e || !a || ne != (jlong)3 * z->w * z->h) return -2;
    ncnn::Mat bild(z->w, z->h, 3, (void*)e);
    ncnn::Extractor ex = z->net.create_extractor();
    if (ex.input("in0", bild) != 0) return -3;
    ncnn::Mat erg;
    if (ex.extract("out0", erg) != 0 || erg.empty()) return -4;
    if (erg.elemsize != 4 || erg.c != 1 || (jlong)erg.w * erg.h != na) return -5;
    memcpy(a, erg.data, (size_t)na * 4);
    return 0;
}

JNIEXPORT void JNICALL Java_de_duml_Grafik_zu(JNIEnv*, jclass, jlong griff) {
    Netz* z = (Netz*)(intptr_t)griff;
    if (!z) return;
    z->net.clear(); free(z->gewichte); delete z;
}

}

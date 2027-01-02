// Ersatz fuer die OpenMP-Laufzeit: Jeder parallele Abschnitt laeuft einmal im aufrufenden Thread.
// Grund: Die OpenMP-Laufzeit des NDK (libomp, statisch gebunden) bricht in einer App mit abort() ab, wenn beim ersten parallelen Abschnitt
// nicht alle Kerne wach sind (kmp_affinity: __kmp_avail_proc == hw_threads; gesehen am Tab A7, 2027-01-02, auch mit KMP_AFFINITY=disabled).
// Auf dem Grafikchip-Weg rechnet der Prozessor nur das Umpacken von Ein- und Ausgabe, mehrere Threads bringen dort nichts.
// Es sind genau die Eintrittspunkte, die libncnn.a (clang) braucht.
#include <stdarg.h>
#include <stdint.h>

extern "C" {

typedef void (*Abschnitt)(int32_t* gtid, int32_t* btid, ...);
#define MEHR 48

void __kmpc_fork_call(void*, int32_t argc, Abschnitt f, ...) {
    void* a[MEHR] = {0};
    if (argc > MEHR) __builtin_trap();      // kommt in ncnn nicht vor; lieber sofort auffallen als falsch rechnen
    va_list v; va_start(v, f);
    for (int i = 0; i < argc; i++) a[i] = va_arg(v, void*);
    va_end(v);
    int32_t g = 0, b = 0;
    // Ueberzaehlige Argumente stoeren nach der Aufrufregel von arm64 nicht: Der Aufrufer raeumt auf.
    f(&g, &b, a[0], a[1], a[2], a[3], a[4], a[5], a[6], a[7], a[8], a[9], a[10], a[11], a[12], a[13], a[14], a[15],
      a[16], a[17], a[18], a[19], a[20], a[21], a[22], a[23], a[24], a[25], a[26], a[27], a[28], a[29], a[30], a[31],
      a[32], a[33], a[34], a[35], a[36], a[37], a[38], a[39], a[40], a[41], a[42], a[43], a[44], a[45], a[46], a[47]);
}
int32_t __kmpc_global_thread_num(void*) { return 0; }
void __kmpc_push_num_threads(void*, int32_t, int32_t) {}
// Ein Thread bekommt die ganze Schleife: Grenzen bleiben, die Schrittweite ueber Bloecke ist die ganze Spanne.
void __kmpc_for_static_init_4(void*, int32_t, int32_t, int32_t* letzter, int32_t* unten, int32_t* oben, int32_t* schritt, int32_t incr, int32_t) {
    if (letzter) *letzter = 1;
    *schritt = incr > 0 ? *oben - *unten + 1 : -(*unten - *oben + 1);
}
void __kmpc_for_static_init_4u(void*, int32_t, int32_t, int32_t* letzter, uint32_t* unten, uint32_t* oben, int32_t* schritt, int32_t incr, int32_t) {
    if (letzter) *letzter = 1;
    *schritt = incr > 0 ? (int32_t)(*oben - *unten + 1) : -(int32_t)(*unten - *oben + 1);
}
void __kmpc_for_static_init_8(void*, int32_t, int32_t, int32_t* letzter, int64_t* unten, int64_t* oben, int64_t* schritt, int64_t incr, int64_t) {
    if (letzter) *letzter = 1;
    *schritt = incr > 0 ? *oben - *unten + 1 : -(*unten - *oben + 1);
}
void __kmpc_for_static_fini(void*, int32_t) {}
void omp_set_num_threads(int) {}
void omp_set_dynamic(int) {}
int omp_get_dynamic() { return 0; }
int omp_get_thread_num() { return 0; }
int omp_get_num_threads() { return 1; }
void kmp_set_blocktime(int) {}
int kmp_get_blocktime() { return 0; }

}

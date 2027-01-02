package de.duml;

/** Das Erkennungsnetz auf dem Grafikchip: ncnn ueber Vulkan, in libduml_gpu.so (Quelltext app/gpu/jni/gpu.cpp).
 *  Eigenes Paket, damit die Bibliothek in jeder Fassung der App dieselben Namen findet. Nur aus einem Thread zugleich benutzen.
 *  Wer diese Klasse anfasst, laedt die Bibliothek: Fehlt sie oder passt sie nicht zum Geraet, gibt es einen UnsatisfiedLinkError. */
public final class Grafik {
    static { System.loadLibrary("duml_gpu"); }
    private Grafik(){}
    /** "Name|Typ|Vulkan-Version|fp16" oder null, wenn es keinen brauchbaren Grafikchip gibt. */
    public static native String geraet();
    /** Netz laden und vorbereiten, dauert einige Sekunden. Ergebnis: Griff oder 0. */
    public static native long oeffne(byte[] param,byte[] bin,int w,int h);
    /** Ein Bild rechnen, beide Puffer direkt. 0 = gut. */
    public static native int rechne(long griff,java.nio.FloatBuffer ein,java.nio.FloatBuffer aus);
    public static native void zu(long griff);
}

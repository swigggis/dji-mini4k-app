package de.mini4k.bruecke;

/** Rechnet die Erkennung auf dem Prozessor oder auf dem Grafikchip (seit 6.3)? Ohne Android, damit pruefbar.
 *  Der Prozessor (ONNX Runtime) ist der geflogene Weg und bleibt der Massstab. Der Grafikchip (ncnn ueber Vulkan) darf nur rechnen, wenn er auf denselben Bildern dasselbe liefert und deutlich schneller ist:
 *  1. Vergleich: RUNDEN Bilder rechnen beide, es gilt das Ergebnis des Prozessors. Weicht der Grafikchip einmal zu weit ab, bleibt er aus.
 *  2. Probe: PROBEN Bilder rechnet der Grafikchip allein. Nur wenn seine mittlere Zeit unter VORTEIL mal der des Prozessors liegt, uebernimmt er.
 *     Jeder Weg wird fuer sich im Dauerbetrieb gemessen: Rechnen beide abwechselnd, stoeren sie sich (Galaxy S9: Prozessor 82 ms statt 37 ms).
 *     Gemessen am 2.1.2027: Tab A7 (Adreno 610) 177 ms gegen 75 bis 100 ms, Galaxy S9 (Mali-G72) 47 bis 70 ms gegen 34 bis 44 ms. Auf beiden bleibt also der Prozessor.
 *  3. Im Betrieb rechnet jedes STICH-te Bild wieder beide, auch im Flug; es gilt dann der Prozessor. Eine Abweichung oder ein Fehler schaltet sofort auf den Prozessor zurueck.
 *     Rechnet der Grafikchip erst im Betrieb falsch, gelten seine Ergebnisse also hoechstens STICH Bilder lang (rund 2 s).
 *  Waehrend ein Flugprogramm laeuft, beginnt kein Vergleich und nichts wechselt auf den Grafikchip; zurueck auf den Prozessor geht immer. */
final class Rechenwahl {
    interface Netz { /** Ein Bild rechnen, 0 = gut. */ int rechne(java.nio.FloatBuffer ein,java.nio.FloatBuffer aus); }
    /** Ein Erkenner, der beide Wege kann. */
    interface Rechner { Rechenwahl wahl(); void grafik(Netz n); void imFlug(boolean f); }
    /** Plan fuer ein Bild. */ static final int NUR_CPU=0, BEIDE=1, NUR_GPU=2;
    /** Stand. Ab LANGSAMER rechnet nur noch der Prozessor. */ static final int OFFEN=0, PRUEFT=1, GPU=2, LANGSAMER=3, ANDERS=4, FEHLER=5, AUS=6, KEINER=7, ABSTURZ=8, PROBE=9;
    static final int RUNDEN=8, PROBEN=12, WARM=4, STICH=30;
    /** So weit duerfen die Klassenwerte (0..1) abweichen und die Rahmenkanten aller Zellen mit einem Klassenwert ueber 0,1 (in Rasterschritten, ein Schritt sind je nach Stufe 8 bis 64 Bildpunkte von 416).
     *  Der Grafikchip rechnet mit voller Genauigkeit (siehe gpu.cpp); gemessen sind damit 0,0000 und 0,000 am Mali-G72. Mit halber waeren es 0,019 und bis 0,34, das faellt hier zu Recht durch. */
    static final double GRENZE_K=0.03, GRENZE_R=0.1, VORTEIL=0.85;
    private int stand=OFFEN, n=0, seit=0, nc=0; private final double[] tc=new double[RUNDEN], tg=new double[PROBEN];
    volatile double msCpu=0, msGpu=0, abwK=0, abwR=0; volatile String fehler="";

    synchronized int stand(){ return stand; }
    /** Kann gerade Code des Grafiktreibers laufen? */
    synchronized boolean rechnet(){ return stand==PRUEFT||stand==PROBE||stand==GPU; }
    /** Der Grafikchip ist vorbereitet: Der Vergleich kann beginnen. */
    synchronized void bereit(){ if(stand==OFFEN){ stand=PRUEFT; n=0; } }
    /** Ohne Grafikchip weiter: ausgeschaltet, keiner da, nach Abstuerzen gesperrt oder ein frueheres Ergebnis. */
    synchronized void sperre(int warum){ stand=warum; }
    /** Noch einmal von vorn (Einstellung wieder auf Automatisch). */
    synchronized void neu(){ stand=OFFEN; n=0; seit=0; }

    /** Wer rechnet dieses Bild? */
    synchronized int plan(boolean flug){ if(stand==PRUEFT) return flug||nc<RUNDEN?NUR_CPU:BEIDE; if(stand==PROBE) return flug?NUR_CPU:NUR_GPU; if(stand!=GPU) return NUR_CPU; if(++seit>=STICH){ seit=0; return BEIDE; } return NUR_GPU; }
    /** Der Prozessor hat ein Bild allein gerechnet: die letzten RUNDEN Zeiten sind sein Massstab. */
    synchronized void cpuAllein(double ms){ tc[nc%RUNDEN]=ms; if(++nc>=2*RUNDEN) nc-=RUNDEN; }
    /** Der Grafikchip hat ein Bild allein gerechnet. In der Probe entscheidet das, ob er uebernimmt. */
    synchronized void gpuAllein(double ms){ if(stand!=PROBE) return; tg[n]=ms; if(++n<PROBEN) return; msCpu=mitte(tc,0); msGpu=mitte(tg,WARM); stand=msGpu<VORTEIL*msCpu?GPU:LANGSAMER; seit=0; }
    /** Beide haben dasselbe Bild gerechnet: groesste Abweichung der Klassenwerte und der Rahmenkanten. */
    synchronized void doppelt(double dK,double dR){ if(stand!=PRUEFT&&stand!=GPU) return; abwK=dK; abwR=dR; if(!(dK<=GRENZE_K&&dR<=GRENZE_R)){ stand=ANDERS; return; } if(stand==PRUEFT&&++n>=RUNDEN){ stand=PROBE; n=0; } }
    /** Der Grafikchip hat einen Fehler gemeldet. */
    synchronized void fehler(String was){ if(!rechnet()) return; fehler=was; stand=FEHLER; }
    /** Mittlere Zeit; beim Grafikchip ohne die ersten Bilder, in denen er noch einrichtet. */
    private static double mitte(double[] t,int ab){ double[] s=java.util.Arrays.copyOfRange(t,ab,t.length); java.util.Arrays.sort(s); return (s[(s.length-1)/2]+s[s.length/2])/2; }

    /** Fuer die Anzeige. */
    static String text(int stand){ switch(stand){ case GPU: return "Grafikchip"; case OFFEN: case PRUEFT: case PROBE: return "Prozessor, Grafikchip wird geprüft"; case LANGSAMER: return "Prozessor (Grafikchip langsamer)"; case ANDERS: return "Prozessor (Grafikchip rechnet anders)";
        case FEHLER: return "Prozessor (Fehler am Grafikchip)"; case AUS: return "Prozessor (Grafikchip ausgeschaltet)"; case KEINER: return "Prozessor (kein Grafikchip nutzbar)"; case ABSTURZ: return "Prozessor (Grafikchip gesperrt)"; default: return "Prozessor"; } }
    /** Zum Merken ueber den Neustart: nur was sich am Geraet nicht aendert. */
    static String kurz(int stand){ return stand==GPU?"gpu":stand==LANGSAMER?"cpu":stand==ANDERS?"anders":stand==FEHLER?"fehler":stand==KEINER?"keiner":stand==ABSTURZ?"absturz":""; }
    static int ausKurz(String k){ for(int s:new int[]{GPU,LANGSAMER,ANDERS,FEHLER,KEINER,ABSTURZ}) if(kurz(s).equals(k)) return s; return OFFEN; }
}

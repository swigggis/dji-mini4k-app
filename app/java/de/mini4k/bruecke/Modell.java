package de.mini4k.bruecke;

/** Welche Drohne haengt am Controller, und was darf die App mit ihr (seit 5.5)? Ohne Android, damit pruefbar.
 *  Anstoss: die Mini-2- und Air-3-Zweige von dennisahlqvist (Fork von dji-mini4k-app, GPL-3.0). Hier neu geschrieben: eine App fuer alle Modelle statt je Modell eine.
 *  Erkannt wird nur am Typ-Byte der Flugdaten (03/43, Byte 48, gueltig ab Byte 47 >= 2). In allen eigenen Aufnahmen der Mini 4K steht dort 107 (rund 32000 Saetze), genau wie in der oeffentlichen Liste (dji-log-parser, MIT).
 *  Der Text aus der Versionsabfrage (00/01) taugt dafuer nicht: Auch die Mini 4K meldet dort WM161, den Code der Mini 2. */
final class Modell {
    /** Nur Anzeige: Was diese Drohne an Befehlen annimmt, hat niemand aufgezeichnet. Die App schickt ihr keine. */ static final int ANZEIGE=0;
    /** Gleiche Baureihe, aber noch nie mit dieser App geflogen: erst Banktest, dann Knueppelprobe (siehe Erprobung). */ static final int ERPROBUNG=1;
    static final int GEFLOGEN=2, UNBEKANNT=-1, MINI4K=107, MINI2=63, MINI2SE=88;
    /** Was die Erprobung schon freigegeben hat: nichts, die Bildschirmknueppel, alles. */ static final int ZU=0, KNUEPPEL=1, ALLES=2;

    private volatile int typ=UNBEKANNT; private int neu=UNBEKANNT, mal=0;
    int typ(){ return typ; } int stufe(){ return stufe(typ); } String name(){ return name(typ); }
    /** Flugdaten 03/43 auswerten. true = eben erkannt oder eine andere Drohne. Erst drei gleiche Meldungen nacheinander zaehlen. */
    synchronized boolean lies(byte[] d){ int t=typ(d); if(t<0) return false; if(t==typ){ mal=0; return false; } if(t==neu) mal++; else { neu=t; mal=1; } if(mal<3) return false; typ=t; mal=0; return true; }
    synchronized void vergiss(){ typ=neu=UNBEKANNT; mal=0; }

    static int typ(byte[] d){ return d==null||d.length<=48||(d[47]&0xff)<2||d[48]==0?UNBEKANNT:d[48]&0xff; }
    static int stufe(int t){ return t==MINI4K?GEFLOGEN:t==MINI2||t==MINI2SE?ERPROBUNG:t<0?UNBEKANNT:ANZEIGE; }
    /** Hoechstes Tempo laut Datenblatt (m/s), fuer die Bildschirmknueppel. Die Mini 4K behaelt ihre eigene Einstellung. */
    static float sport(int t){ return t==MINI4K?99:t==MINI2||t==MINI2SE?16:0; }
    /** Groesse des Livebilds als Anhalt fuer den Decoder; massgeblich ist, was im Videostrom steht. */
    static int[] bild(int t){ return t==90||t==105||t==93||t==112||t==68||t==77||t==84||t==86||t==108?new int[]{1920,1080}:new int[]{1280,720}; }
    static String name(int t){ switch(t){
        case 1: return "DJI Inspire 1"; case 2: return "DJI Phantom 3 Advanced"; case 3: return "DJI Phantom 3 Pro"; case 4: return "DJI Phantom 3 Standard"; case 11: return "DJI Phantom 4"; case 14: return "DJI Matrice 600"; case 15: return "DJI Phantom 3 4K"; case 16: return "DJI Mavic Pro";
        case 17: return "DJI Inspire 2"; case 18: return "DJI Phantom 4 Pro"; case 21: return "DJI Spark"; case 23: return "DJI Matrice 600 Pro"; case 24: return "DJI Mavic Air"; case 25: return "DJI Matrice 200"; case 27: return "DJI Phantom 4 Advanced"; case 28: case 33: return "DJI Matrice 210"; case 29: return "DJI Phantom 3 SE";
        case 30: return "DJI Matrice 210 RTK"; case 36: return "DJI Phantom 4 Pro V2"; case 39: return "Ryze Tello"; case 40: return "DJI Phantom 4 RTK"; case 41: return "DJI Mavic 2"; case 44: return "DJI Matrice 200 V2"; case 45: return "DJI Matrice 210 V2"; case 46: return "DJI Matrice 210 RTK V2"; case 51: return "DJI Mavic 2 Enterprise";
        case 53: return "DJI Mavic Mini"; case 58: return "DJI Mavic Air 2"; case 59: return "DJI Phantom 4 Multispectral"; case 60: return "DJI Matrice 300 RTK"; case 61: return "DJI FPV"; case MINI2: return "DJI Mini 2"; case 66: return "DJI Air 2S"; case 67: return "DJI Matrice 30"; case 68: return "DJI Mavic 3"; case 69: return "DJI Mavic 2 Enterprise Advanced";
        case 70: return "DJI Mini SE"; case 73: return "DJI Mini 3 Pro"; case 75: return "DJI Avata"; case 76: return "DJI Inspire 3"; case 77: return "DJI Mavic 3 Enterprise"; case 84: return "DJI Mavic 3 Pro"; case 86: return "DJI Mavic 3 Classic"; case 87: return "DJI Mini 3"; case MINI2SE: return "DJI Mini 2 SE"; case 89: return "DJI Matrice 350 RTK";
        case 90: return "DJI Air 3"; case 91: return "DJI Matrice 3TD"; case 93: return "DJI Mini 4 Pro"; case 94: return "DJI Avata 2"; case 99: return "DJI Matrice 4"; case 100: return "DJI Matrice 4D"; case 102: return "DJI Flip"; case 103: return "DJI Matrice 400"; case 104: return "DJI Neo"; case 105: return "DJI Air 3S"; case MINI4K: return "DJI Mini 4K";
        case 108: return "DJI Mavic 4 Pro"; case 112: return "DJI Mini 5 Pro"; case 124: return "DJI Neo 2"; case 127: return "DJI Avata 360";
        default: return t<0?"–":"Drohnentyp "+t; } }

    // ---- Die Schranke vor dem USB-Schreiben ----
    /** Verbindung halten, Funkkanal lesen, Schluesselbild anfordern, Version lesen: geht an jede Drohne. */
    private static boolean harmlos(int set,int id){ return set==0x00&&(id==0x00||id==0x01)||set==0x01&&id==0x01||set==0x09&&id==0x21||set==0x02&&id==0xb3; }
    /** Alles, was STOPP, LANDEN und SOFORT LANDEN senden (siehe Notfall): Steuerung abgeben, Mission und Kreis abbrechen, landen, Landung oder Heimflug abbrechen. */
    static boolean halt(int set,int id,int w){ return set==0x03&&(id==0x80&&w==2||(id==0x86||id==0x8b)&&w==1||id==0x2a&&(w==2||w==12||w==14||w==30)); }
    /** Darf dieser Befehl hinaus? Letzte Schranke, gleich wer ihn schickt: Eine vergessene Abfrage in der Bedienung kann so keiner fremden Drohne Befehle schicken.
     *  frei = Stand der Erprobung, hat = die App hat die Steuerung gerade, bank = der Banktest laeuft. */
    static boolean darf(int typ,int frei,boolean hat,boolean bank,int set,int id,byte[] d){
        int st=stufe(typ), w=d==null||d.length==0?-1:d[0]&0xff; if(st==GEFLOGEN||harmlos(set,id)) return true;
        boolean abgeben=set==0x03&&id==0x80&&w==2, halt=halt(set,id,w);
        if(st==UNBEKANNT) return halt;                             // z. B. nach einem USB-Wackler im Flug: STOPP und Landen gehen immer
        if(st==ANZEIGE) return false;
        if(set==0x02||set==0x04||abgeben||set==0x03&&id==0xf8) return true;       // Kamera, Kameraneigung, Steuerung abgeben, Grenze lesen
        if(halt) return hat||frei>=KNUEPPEL;
        if(bank&&(set==0x03&&(id==0x80||id==0xda||id==0x20)||set==0x01&&id==0x0a)) return true;       // Uebernahme im Banktest, mit denselben Lebenszeichen wie im Flug
        if(set==0x03&&id==0x2a) return frei>=ALLES;                // Start durch die App
        return frei>=KNUEPPEL; }                                   // Knueppel 03/8e und was sonst noch zum Fliegen gehoert
    /** Warum sich die App hier nicht entsichern laesst, oder null. */
    static String sperre(int typ,int frei){ int st=stufe(typ); return st==GEFLOGEN||st==ERPROBUNG&&frei>=KNUEPPEL?null:st==UNBEKANNT?"Noch keine Drohne erkannt: einschalten und kurz warten":st==ANZEIGE?name(typ)+": nur Anzeige, die App steuert diese Drohne nicht":name(typ)+": erst den Banktest machen (Menü Info, Drohne)"; }
    /** Warum hier noch keine Automatik geht, oder null. */
    static String autoSperre(int typ,int frei){ String s=sperre(typ,frei); return s!=null?s:stufe(typ)==ERPROBUNG&&frei<ALLES?name(typ)+": Automatik erst nach der Knüppelprobe (Menü Info, Drohne)":null; }
    /** Kurz fuer die Anzeige. */
    static String stand(int typ,int frei){ int st=stufe(typ); return st==GEFLOGEN?"alle Funktionen":st==UNBEKANNT?"–":st==ANZEIGE?"nur Anzeige":frei>=ALLES?"alle Funktionen, selbst geprüft":frei>=KNUEPPEL?"Bildschirmknüppel, Knüppelprobe offen":"Banktest offen"; }
}

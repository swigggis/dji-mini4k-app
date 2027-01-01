package de.mini4k.bruecke;

/** Selbsttest fuer Drohnen, mit denen diese App noch nie geflogen ist (seit 5.5). Statt anzunehmen, dass sie dieselben Befehle verstehen wie die Mini 4K, misst die App es nach. Ohne Android, damit pruefbar.
 *  1. Banktest am Boden, Propeller ab, Motoren aus: Flugdaten stimmen, der Controller meldet seine Knueppel, die Steuerung laesst sich holen und wieder abgeben. Danach gehen die Bildschirmknueppel, langsam und niedrig.
 *  2. Knueppelprobe in der Luft: Erst wenn vor, seitlich, hoch und drehen in Richtung und Tempo zum Befehl passen, gibt es die Automatik. */
final class Erprobung {
    static final int OFFEN=0, LAEUFT=1, GUT=2, SCHLECHT=3;
    static final String[] SCHRITT={"Flugdaten","Akku","Knüppel am Controller","Steuerung übernehmen","Steuerung abgeben"};
    interface Bank { long jetzt(); void warte(long ms) throws InterruptedException; boolean verbunden(); /** so viele Flugdaten kamen bisher an */ int osdZahl(); long osdMs(); boolean motoren(); double hoehe(); double nick(); double roll(); double kurs(); int sats(); int akku();
        /** Ausschlag am Controller 0..1, -1 = unbekannt */ double knueppel(); int steuert(); /** 03/80: 1 holen, 2 abgeben. 0 = bestaetigt */ int steuerung(int w); void stand(int schritt,int wie,String text); boolean abbruch(); }

    private static void halt(Bank b) throws Exception { if(b.abbruch()) throw new Exception("Banktest abgebrochen"); if(!b.verbunden()) throw new Exception("Verbindung verloren"); if(b.motoren()) throw new Exception("Motoren laufen: Banktest nur mit stehenden Motoren"); }
    /** Laeuft in einem eigenen Thread. null = bestanden, sonst der Grund. Die Steuerung ist danach in jedem Fall wieder beim Controller, oder der Grund sagt es. */
    static String banktest(Bank b) throws InterruptedException { int s=0; boolean geholt=false; for(int i=0;i<SCHRITT.length;i++) b.stand(i,OFFEN,"");
        try {
            b.stand(0,LAEUFT,""); long t=b.jetzt(); int n=b.osdZahl(); while(b.jetzt()-t<3000){ halt(b); if(b.osdZahl()>n){ if(Math.abs(b.nick())>60||Math.abs(b.roll())>60||Math.abs(b.kurs())>181||Math.abs(b.hoehe())>20||b.sats()<0||b.sats()>60) throw new Exception("Flugdaten ergeben keinen Sinn: Diese Drohne sendet sie anders"); } b.warte(50); }
            int k=b.osdZahl()-n; if(k<15) throw new Exception("Zu wenige Flugdaten: "+k+" in 3 s"); b.stand(0,GUT,Math.round(k/3.0)+" je Sekunde");
            s=1; b.stand(1,LAEUFT,""); int a=b.akku(); if(a<1||a>100) throw new Exception("Kein Akkustand"); b.stand(1,GUT,a+" %");
            s=2; b.stand(2,LAEUFT,"Einen Knüppel kurz zur Seite bewegen und loslassen"); t=b.jetzt(); boolean ruhe=false, weg=false; while(true){ halt(b); double q=b.knueppel(); if(q>=0&&q<0.1){ if(weg) break; ruhe=true; } if(ruhe&&q>0.3) weg=true; if(b.jetzt()-t>30000) throw new Exception(q<0?"Der Controller meldet seine Knüppel nicht: Die App würde nicht merken, wenn du eingreifst":"Kein Knüppelausschlag gesehen"); b.warte(50); }
            b.stand(2,GUT,"wird erkannt");
            s=3; b.stand(3,LAEUFT,""); halt(b); geholt=true; int c=b.steuerung(1); if(c!=0) throw new Exception(c<0?"Keine Antwort auf die Übernahme":"Drohne lehnt die App ab (Code "+c+")"); t=b.jetzt(); while(b.steuert()!=1){ halt(b); if(b.jetzt()-t>2000) throw new Exception("Drohne bestätigt die App nicht als Steuernden"); b.warte(50); } b.stand(3,GUT,"App steuert");
            s=4; b.stand(4,LAEUFT,""); String r=zurueck(b); geholt=false; if(r!=null) throw new Exception(r); b.stand(4,GUT,"Controller steuert"); return null;
        } catch(InterruptedException e){ throw e; } catch(Exception e){ String g=e.getMessage(); b.stand(s,SCHLECHT,g); if(geholt){ String r=zurueck(b); if(r!=null){ b.stand(4,SCHLECHT,r); return r; } } return g; } }
    /** Steuerung sicher abgeben: bis zu fuenfmal, und die Drohne muss es auch melden. */
    private static String zurueck(Bank b) throws InterruptedException { for(int v=0;v<5;v++){ int c=b.steuerung(2); long t=b.jetzt(); while(b.steuert()==1&&b.jetzt()-t<1000) b.warte(50); if(c==0&&b.steuert()!=1) return null; b.warte(200); } return "Drohne gibt die Steuerung nicht zurück: Drohne ausschalten und mit dieser App nicht fliegen"; }

    // ---- Knueppelprobe ----
    /** Hoechstens so hoch (m) steigt die App, solange die Knueppelprobe laeuft. */ static final double HOCH=15;
    /** Vergleicht Knueppelbefehl und gemessene Bewegung, je Achse: 0 vor, 1 rechts, 2 hoch, 3 drehen. */
    static final class Probe {
        static final String[] ACHSE={"vor und zurück","seitlich","hoch und runter","drehen"};
        /** So viel muss mindestens befohlen sein, damit die Messung etwas sagt. */ private static final double[] AB={1.0,1.0,0.45,9};
        final int[] stand=new int[4]; private final double[] c=new double[4], m=new double[4]; private final long[] gut=new long[4], schlecht=new long[4]; private long alt=0, osdAlt=0; private double kursAlt=Double.NaN, rate=0;
        /** Andere Drohne oder zurueckgesetzt: alles von vorn. */ void neu(){ java.util.Arrays.fill(stand,0); pause(); }
        /** Nach jeder Unterbrechung (Knueppel aus, Flugdaten weg) neu einschwingen. */
        void pause(){ alt=0; osdAlt=0; kursAlt=Double.NaN; rate=0; for(int k=0;k<4;k++){ c[k]=m[k]=0; gut[k]=schlecht[k]=0; } }
        /** Alle 50 ms, solange die Bildschirmknueppel die Drohne steuern. w = gesendeter Befehl. Liefert die Achse, die sich eben entschieden hat, sonst -1. */
        int schritt(long t,float[] w,double vNord,double vOst,double vHoch,double kurs,long osdMs){
            if(t-osdMs>500||alt!=0&&t-alt>400){ pause(); return -1; } double dt=alt==0?0.05:(t-alt)/1000.0; alt=t;
            if(osdMs!=osdAlt){ if(!Double.isNaN(kursAlt)&&osdAlt!=0){ double r=Flieger.diff(kurs,kursAlt)/Math.max(0.03,(osdMs-osdAlt)/1000.0); rate+=(r-rate)*Math.min(1,(osdMs-osdAlt)/400.0); } kursAlt=kurs; osdAlt=osdMs; }
            double a=Math.toRadians(kurs); double[] ist={vNord*Math.cos(a)+vOst*Math.sin(a),-vNord*Math.sin(a)+vOst*Math.cos(a),vHoch,rate}; int neu=-1;
            for(int k=0;k<4;k++){ c[k]+=(w[k]-c[k])*Math.min(1,dt/1.0); m[k]+=(ist[k]-m[k])*Math.min(1,dt/0.6); if(stand[k]!=0) continue;             // der Befehl wird laenger geglaettet: So liegt er etwa so weit zurueck wie Funk und Traegheit
                boolean klar=Math.abs(c[k])>=AB[k]&&Math.signum(w[k])==Math.signum(c[k])&&Math.abs(w[k]-c[k])<0.35*Math.abs(c[k])+0.1*AB[k]; double q=klar?m[k]/c[k]:0;
                boolean allein=k>1||Math.abs(c[1-k])<0.3*Math.abs(c[k])&&Math.abs(w[1-k])<0.3*Math.abs(c[k]);          // schraeg gesteuert saehen vertauschte Achsen richtig aus
                if(klar&&allein&&q>0.5&&q<1.6){ if(gut[k]==0) gut[k]=t; } else gut[k]=0; if(klar&&(q<0.25||q>2)){ if(schlecht[k]==0) schlecht[k]=t; } else schlecht[k]=0;
                if(gut[k]!=0&&t-gut[k]>=1000){ stand[k]=1; neu=k; } else if(schlecht[k]!=0&&t-schlecht[k]>=1800){ stand[k]=-1; neu=k; } }
            return neu; }
        int offen(){ int n=0; for(int s:stand) if(s==0) n++; return n; } boolean falsch(){ for(int s:stand) if(s<0) return true; return false; } boolean fertig(){ return offen()==0&&!falsch(); }
    }
}

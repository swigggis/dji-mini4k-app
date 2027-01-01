package de.mini4k.bruecke;

import android.graphics.*;
import android.view.View;
import java.util.Locale;

/** Zeichnet Statusleiste (oben), Flugdaten mit Radar und die Kamerawerte. Unbekannte oder veraltete Werte erscheinen als "–".
 *  Zeile H = Hoehe mit Steigen/Sinken, Zeile D = Entfernung zum Startpunkt mit Fahrt ueber Grund: nie vertauschen.
 *  Der Ring oben rechts ist der Akku der Drohne mit der Restflugzeit, die kleine Zahl neben dem Controller-Symbol der Akku des Controllers. */
final class Anzeige extends View {
    static final int WEISS=Stil.WEISS, LEISE=Stil.LEISE, HELL=Stil.HELL, GUT=Stil.GUT, WARN=Stil.WARN, SCHLECHT=Stil.ROT, BLAU=Stil.BLAU;
    static final int LEISTE=0, DATEN=1, KAMERA=2; private final MainActivity m; private final int art; private final boolean klein; private final float d;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Typeface fett=Schrift.FETT, normal=Schrift.NORMAL!=null?Schrift.NORMAL:Typeface.create("sans-serif",0), stark=Schrift.STARK;
    private final Stil.Glas glas, rund, pille, pilleOhne; private final Stil.Leuchte leuchte=new Stil.Leuchte(), punkt=new Stil.Leuchte(); private final Stil.Pfeil pfeil=new Stil.Pfeil();
    Anzeige(MainActivity m,int art){ super(m); setDefaultFocusHighlightEnabled(false); this.m=m; this.art=art; klein=m.flach(); d=getResources().getDisplayMetrics().density; Schrift.ziffern(p);
        glas=Stil.glas(d,klein?14:18); rund=Stil.glas(d,-1).kante(0,0,0,1); pille=Stil.glas(d,-1); pilleOhne=Stil.glas(d,-1).kante(0,0,0,1); akkuBogen=(c,q) -> { q.setStyle(Paint.Style.STROKE); q.setStrokeCap(Paint.Cap.ROUND); q.setStrokeWidth((this.klein?2.6f:3)*this.d); q.setColor(akkuFarbe); c.drawArc(ax-ar,ay-ar,ax+ar,ay+ar,-90,3.6f*Math.min(akkuWert,100),false,q); }; statusPunkt=(c,q) -> { q.setStyle(Paint.Style.FILL); q.setColor(pkF); c.drawCircle(10*this.d,10*this.d,4.2f*this.d,q); }; gruen=(c,q) -> { float e=this.d; q.setStyle(Paint.Style.STROKE); q.setStrokeCap(Paint.Cap.ROUND); q.setStrokeWidth((this.klein?2.6f:3.4f)*e); q.setColor(GUT); c.drawLine(10*e,10*e,10*e,10*e+balkenL,q); }; }

    @Override protected void onDraw(Canvas c){ p.setShader(null); p.setPathEffect(null); if(art==LEISTE) leiste(c); else if(art==KAMERA) kamera(c); else if(klein) datenKlein(c); else daten(c); }
    private float t(Canvas c,String s,float x,float y,float gr,int col,Typeface f,Paint.Align a){ p.setShader(null); p.setStyle(Paint.Style.FILL); p.setTypeface(f); p.setTextSize(gr*d); p.setColor(col); p.setTextAlign(a); c.drawText(s,x,y,p); return p.measureText(s); }
    private float breite(String s,float gr,Typeface f){ p.setTypeface(f); p.setTextSize(gr*d); return p.measureText(s); }
    static int stufe(int v,int warn,int rot){ return v<0?LEISE:v<rot?SCHLECHT:v<warn?WARN:WEISS; }

    /** Zustand fuer die Pille links oben: Text und Farbe. */
    private int zFarbe; private String zustand(){
        zFarbe=SCHLECHT; if(!m.linkAuf) return "Controller getrennt"; if(!m.frisch(m.osdMs)) return "Drohne nicht verbunden";
        if(m.frisch(m.akkuMs)&&m.akku<20) return "Akku fast leer"; zFarbe=WARN;
        if(!m.motoren){ if(m.startFail!=0) return "Start gesperrt"; if(m.sats<8) return "Bereit · schwaches GPS"; if(m.gesperrt()) return "Nicht freigegeben: 30 m hoch, 50 m weit"; zFarbe=GUT; return m.scharf?"Startbereit":"Bereit"; }
        if(m.modus==12||m.modus==33) return "Landung"; if(m.modus==15) return "Rückkehr zum Startpunkt"; if(m.sats<8) return "Im Flug · schwaches GPS"; if(m.akku<30&&m.frisch(m.akkuMs)) return "Im Flug · Akku niedrig";
        boolean zu=m.gesperrt(), selbst=m.sicht.programm!=null||m.flieger.fliegt; if(zu&&!selbst&&m.modus!=10&&m.modus!=11&&m.modus!=41) return (m.modus==17?"V-Stick":"Im Flug")+" · nicht freigegeben";
        zFarbe=GUT; switch(m.modus){ case 17: if(m.sicht.programm!=null){ Flieger.Programm q=m.sicht.programm; return q instanceof Verfolger?"Folgt: "+Sicht.name(q):Sicht.name(q); } return m.flieger.fliegt?(m.flieger.erreicht>0?"Mission "+m.flieger.erreicht+" von "+m.missionZahl():m.flieger.runden>0?"Kreis, Runde "+(m.flieger.runden+1):"Mission läuft"):"Im Flug · V-Stick"; case 10: case 11: case 41: return "Startet"; default: return "Im Flug"; } }

    /** Steht oben gerade etwas Kritisches (weiss auf rotem Grund)? Dann bleibt die Leiste auch in der Ansicht "nur das Bild" stehen. */
    boolean kritisch(){ zustand(); if(zFarbe==SCHLECHT) return true; boolean o=m.frisch(m.osdMs); return o&&m.motoren&&m.sats<8||m.frisch(m.funkAbMs)&&m.funkAb<35||m.frisch(m.funkAufMs)&&m.funkAuf<35||m.frisch(m.rcAkkuMs)&&m.rcAkku<12; }
    /** So breit sind die Anzeigen rechts in der Leiste hoechstens, und so viel brauchen Zeichen, Abstaende und Raender der Pille links: dp. */
    static float leisteFest(boolean klein){ return klein?28+50+12+300:70+50+12+345; }
    /** Um wie viel die Statusmeldung schrumpft, damit sie neben die Anzeigen rechts passt (1 = gar nicht). Die Pille mit dem Flugmodus weicht vorher. */
    static float statusPass(Paint q,String text,float breite,float d,boolean klein){ q.setTypeface(Schrift.STARK); q.setTextSize((klein?13:15)*d); return Math.min(1,(breite-leisteFest(klein)*d)/q.measureText(text)); }

    private Shader pilleKante; private float pkX=-1, pkW=-1; private int pkF=0; private int akkuWert=-2, akkuFarbe=0; private float ax, ay, ar;
    private final Stil.Leuchte.Form akkuBogen;
    private final Stil.Leuchte.Form statusPunkt;

    private void leiste(Canvas c){
        float w=getWidth(), h=getHeight(), y=h/2; String z=Sprache.t(zustand()); boolean o=m.frisch(m.osdMs), pulsiert=false; float gt=klein?12.5f:14;
        // ---- rechts, von rechts nach links: Restflugzeit, Akku der Drohne, Satelliten, Bildfunk, Steuerfunk, Akku des Controllers ----
        float x=w-d; if(!klein){ strich(c,x,y); x-=12*d; }
        int a=m.frisch(m.akkuMs)?m.akku:-1; float r=(klein?13.5f:17.5f)*d;
        if(a>0&&m.motoren) x-=t(c,Math.round(Reserve.minuten(a,Math.max(0,m.entfernung()),m.hoehe))+" min",x,y+gt*.36f*d,gt,WEISS,fett,Paint.Align.RIGHT)+8.5f*d;
        int ac=a<0?LEISE:a<20?SCHLECHT:a<30?WARN:GUT; x-=r; p.setStyle(Paint.Style.FILL); float puls=a>=0&&a<20?Stil.puls(m):1; if(a>=0&&a<20) pulsiert=true;
        p.setColor(a>=0&&a<20?Stil.alpha(Stil.KRITISCH,puls):0x59000000); c.drawCircle(x,y,r,p); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth((klein?2.6f:3)*d); p.setColor(0x38ffffff); c.drawCircle(x,y,r,p);
        if(a>0){ ax=r+8*d; ay=ax; ar=r; akkuWert=a; akkuFarbe=ac; int fl=Math.round(2*r+16*d); leuchte.male(c,a*7L+ac*31L+fl,x-r-8*d,y-r-8*d,fl,fl,5*d,akkuBogen); p.setStrokeCap(Paint.Cap.ROUND); p.setColor(a<20?WEISS:ac); c.drawArc(x-r,y-r,x+r,y+r,-90,3.6f*Math.min(a,100),false,p); p.setStrokeCap(Paint.Cap.BUTT); }
        t(c,a<0?"–":""+a,x,y+(klein?11.5f:14)*.36f*d,klein?11.5f:14,WEISS,stark,Paint.Align.CENTER); x-=r+12.5f*d; if(!klein){ strich(c,x,y); x-=12*d; }

        int s=o?m.sats:-1, sc=stufe(s,10,8); String st=s<0?"–":""+s; float sg=klein?12.5f:14.5f, sw=breite(st,sg,fett), ix=x-sw-(klein?12.5f:14)*d, kh=(klein?24:28)*d;
        if(sc==SCHLECHT){ Stil.kritisch(c,p,ix-(klein?16:20)*d,y,x+(klein?7:10)*d,kh,d,1); sc=WEISS; }
        t(c,st,x,y+sg*.36f*d,sg,sc,fett,Paint.Align.RIGHT); satellit(c,ix,y,sc,klein?.85f:1); x=ix-40*d;

        int b=m.frisch(m.funkAbMs)?m.funkAb:-1, bc=stufe(b,60,35); float hg=klein?11.5f:13.5f, hw=breite("HD",hg,fett), bm=klein?.85f:1;
        if(bc==SCHLECHT){ Stil.kritisch(c,p,x-(klein?5:6)*d-hw-8*d,y,x+19*bm*d+5*d,kh,d,1); bc=WEISS; }
        balken(c,x,y,b,bc,bm); x-=(klein?5:6)*d; x-=t(c,"HD",x,y+hg*.36f*d,hg,bc,fett,Paint.Align.RIGHT)+31*d;

        int f=m.frisch(m.funkAufMs)?m.funkAuf:-1, fc=stufe(f,60,35), rc=m.frisch(m.rcAkkuMs)?m.rcAkku:-1, rk=stufe(rc,25,12); String rt=rc<0?"–":Sprache.z(rc+" %");
        float fx=x-(klein?19:18)*d, rx=fx-(klein?14:16)*d, rw=breite(rt,12.5f,rk==SCHLECHT?stark:normal);
        if(fc==SCHLECHT||rk==SCHLECHT){ Stil.kritisch(c,p,rk==SCHLECHT?rx-rw-(klein?8:10)*d:fx-14*d,y,fc==SCHLECHT?x+19*bm*d+5*d:x-(klein?6:4)*d,kh,d,1); if(fc==SCHLECHT) fc=WEISS; }
        balken(c,x,y,f,fc,bm); Symbol.male(c,p,Symbol.FUNK,fx,y,(klein?17:20)*d,rk==SCHLECHT?WEISS:fc);
        t(c,rt,rx,y+4.5f*d,12.5f,rk==SCHLECHT?WEISS:rk==WEISS?HELL:rk,rk==SCHLECHT?stark:normal,Paint.Align.RIGHT); x=rx-rw-(klein?14:18)*d;
        if(m.live.an()){ String l="LIVE "+m.live.zuschauer(); float lw=breite(l,12,fett); p.setStyle(Paint.Style.FILL); p.setColor(Stil.KRITISCH); c.drawRoundRect(x-lw-16*d,y-11*d,x,y+11*d,11*d,11*d,p); t(c,l,x-8*d,y+4.3f*d,12,WEISS,fett,Paint.Align.RIGHT); x-=lw+26*d; }

        // ---- links: unser Zeichen, Zustand, Flugmodus ----
        float l=klein?28*d:70*d, ph=(klein?28:36)*d, zg=klein?13:15, tg=klein?12.5f:15; if(!klein){ Symbol.male(c,p,Symbol.MARKE,32*d,y,26*d,Stil.MINT); strich(c,58*d,y); }
        String tm=Sprache.t(m.tempo.name+(m.berg?" · Berg":"")); float tw=breite(tm,tg,fett)+50*d, zw=breite(z,zg,zFarbe==GUT?fett:stark), rand=32*d+(zFarbe==GUT?18*d:0), frei=x-l-rand-(klein?8:10)*d;
        boolean mitTempo=zw<=frei-tw; if(!mitTempo&&zw>frei){ zg*=Math.max(.55f,frei/zw); zw=breite(z,zg,zFarbe==GUT?fett:stark); }
        float pw=zw+rand;
        if(zFarbe==GUT){ if(pkX!=l||pkW!=pw){ pkX=l; pkW=pw; pilleKante=new LinearGradient(l,0,l+pw,0,Stil.alpha(GUT,.95f),Stil.alpha(Stil.MINT,.55f),Shader.TileMode.CLAMP); }
            pilleOhne.male(c,l,y-ph/2,l+pw,y+ph/2); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.6f*d); p.setColor(WEISS); p.setShader(pilleKante); c.drawRoundRect(l+.8f*d,y-ph/2+.8f*d,l+pw-.8f*d,y+ph/2-.8f*d,ph/2,ph/2,p); p.setShader(null);
            pkF=GUT; punkt.male(c,GUT,l+10*d,y-10*d,Math.round(20*d),Math.round(20*d),5*d,statusPunkt); p.setStyle(Paint.Style.FILL); p.setColor(GUT); c.drawCircle(l+20*d,y,(klein?4.2f:5)*d,p); t(c,z,l+34*d,y+zg*.36f*d,zg,WEISS,fett,Paint.Align.LEFT); }
        else { p.setStyle(Paint.Style.FILL); p.setColor(zFarbe==SCHLECHT?Stil.KRITISCH:WARN); c.drawRoundRect(l,y-ph/2,l+pw,y+ph/2,ph/2,ph/2,p); t(c,z,l+16*d,y+zg*.36f*d,zg,zFarbe==SCHLECHT?WEISS:Stil.AUF_GELB,stark,Paint.Align.LEFT); }
        if(mitTempo){ float tx=l+pw+(klein?8:10)*d; pille.male(c,tx,y-ph/2,tx+tw,y+ph/2); t(c,tm,tx+16*d,y+tg*.36f*d,tg,WEISS,fett,Paint.Align.LEFT);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.9f*d); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND); p.setColor(WEISS); float wx=tx+tw-26*d, wy=y-2.4f*d; c.drawLine(wx,wy,wx+4.6f*d,wy+4.8f*d,p); c.drawLine(wx+4.6f*d,wy+4.8f*d,wx+9.2f*d,wy,p); p.setStrokeCap(Paint.Cap.BUTT); }
        if(pulsiert&&Stil.bewegt(m)) postInvalidateDelayed(66);
    }
    private void strich(Canvas c,float x,float y){ p.setShader(null); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(d); p.setColor(0x40ffffff); c.drawLine(x,y-10*d,x,y+10*d,p); }
    /** Vier Balken, x = linke Kante. */
    private void balken(Canvas c,float x,float y,int v,int col,float g){ int n=v<0?0:Math.min(4,(v+15)/25); p.setShader(null); p.setStyle(Paint.Style.FILL);
        for(int i=0;i<4;i++){ p.setColor(i<n?col:0x4dffffff); float h=(4.5f+i*3.6f)*g*d; c.drawRoundRect(x+i*4.8f*g*d,y+7.5f*g*d-h,x+i*4.8f*g*d+3.2f*g*d,y+7.5f*g*d,g*d,g*d,p); } }
    private void satellit(Canvas c,float x,float y,int col,float g){ float e=g*d; c.save(); c.rotate(-45,x,y); p.setShader(null); p.setStyle(Paint.Style.FILL); p.setColor(col);
        c.drawRoundRect(x-2.8f*e,y-3.9f*e,x+2.8f*e,y+3.9f*e,e,e,p); c.drawRoundRect(x-10.4f*e,y-2.9f*e,x-4.4f*e,y+2.9f*e,.6f*e,.6f*e,p); c.drawRoundRect(x+4.4f*e,y-2.9f*e,x+10.4f*e,y+2.9f*e,.6f*e,.6f*e,p); c.restore(); }

    /** Wert und Einheit so, wie sie angezeigt werden: Komma oder Punkt, Meter oder Fuss. */
    private String zahl, einheit; private void teil(String wert,String e){ boolean leer=wert.equals("–"); String s=Sprache.z(leer?"0 "+e:wert+" "+e); int i=s.lastIndexOf(' '); zahl=leer?"–":i<0?s:s.substring(0,i); einheit=i<0?e:s.substring(i+1); }
    private float balkenL; private final Stil.Leuchte.Form gruen;
    private void leuchtbalken(Canvas c,float x,float o,float u){ balkenL=u-o; leuchte.male(c,(long)(balkenL*8),x-10*d,o-10*d,Math.round(20*d),Math.round(balkenL+20*d),7*d,gruen); p.setShader(null); p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeWidth((klein?2.6f:3.4f)*d); p.setColor(GUT); c.drawLine(x,o,x,u,p); p.setStrokeCap(Paint.Cap.BUTT); }

    // ---- Flugdaten am Tablet: Radar (Norden oben) und eine Tabelle mit zwei Zeilen: H mit Steigen/Sinken, D mit Fahrt ueber Grund ----
    // Alles in einer Zeile steht auf derselben Grundlinie. Die Zahlen sind rechtsbuendig, die Einheiten stehen untereinander; so bleibt die Tabelle ruhig, wenn Werte laenger oder kuerzer werden.
    /** Nur zum Ausmessen der Spalte fuer die Einheiten: So heisst die lange Strecke, wenn die App in Fuss rechnet (Einheit.java). */ private static final String MEILE="mi";
    private void daten(Canvas c){
        boolean o=m.frisch(m.osdMs), breit=getWidth()>=370*d, alles=m.ansicht==MainActivity.ALLES&&breit; float hh=getHeight(), r=hh/2, bw=breit?getWidth()-2*r-12*d:getWidth(), x=alles?2*r+12*d:0, y=8*d, w=bw, h=hh-y; double e=m.entfernung();       // zu schmal (kleines Tablet mit Bildschirmknueppeln): nur der Kasten       // ohne Radar und Karte (knappe Ansicht) rueckt der Kasten an deren Platz
        if((!m.karteSichtbar||m.minikarte.gross)&&alles) radar(c,r,r,r,o);
        glas.male(c,x,y,x+w,y+h); leuchtbalken(c,x+4*d,y+h*.2f,y+h*.8f); float tx=x+w*.585f; p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(d); p.setColor(0x38ffffff); c.drawLine(tx,y+h*.16f,tx,y+h*.84f,p);
        int steigt=o&&Math.abs(m.vRunter)>=0.1?(m.vRunter<0?1:-1):0;
        teil(o?String.format(Locale.GERMANY,"%.1f",m.hoehe):"–","m"); String hz=zahl, he=einheit; teil(e<0?"–":e<1000?""+Math.round(e):String.format(Locale.GERMANY,"%.2f",e/1000),e<1000?"m":"km"); String dz=zahl, de=einheit;
        teil(o?String.format(Locale.GERMANY,"%.1f",Math.abs(m.vRunter)):"–","m/s"); String sz=zahl, se=einheit; teil(o?String.format(Locale.GERMANY,"%.1f",Math.hypot(m.vNord,m.vOst)):"–","m/s"); String fz=zahl, fe=einheit;
        float ew=Math.max(breite(Sprache.fuss?MEILE:"km",14,normal),Math.max(breite(he,14,normal),breite(de,14,normal))), zr=tx-9*d-ew-5*d, pass=Math.min(1,(zr-(x+38*d))/Math.max(breite(hz,28,stark),breite(dz,28,stark)));       // zr = rechte Kante der grossen Zahlen
        float tw=Math.max(breite(se,11,normal),breite(fe,11,normal)), tr=x+w-10*d-tw-4*d, tp=Math.min(1,(tr-(tx+33*d))/Math.max(breite(sz,19,fett),breite(fz,19,fett)));                                                             // tr = rechte Kante der Geschwindigkeiten
        zeile(c,x,y+50*d,"H",hz,he,zr,pass,tx,steigt<0?Symbol.RUNTER:Symbol.HOCH,steigt<0?WARN:steigt>0?GUT:WEISS,sz,se,tr,tp);
        zeile(c,x,y+104*d,"D",dz,de,zr,pass,tx,Symbol.VOR,WEISS,fz,fe,tr,tp);
    }
    /** b = gemeinsame Grundlinie der Zeile. */
    private void zeile(Canvas c,float x,float b,String n,String v,String e,float zr,float pass,float tx,int sym,int farbe,String t,String te,float tr,float tp){
        t(c,n,x+18*d,b,15,HELL,fett,Paint.Align.LEFT); t(c,v,zr,b,28*pass,WEISS,stark,Paint.Align.RIGHT); t(c,e,zr+5*d,b,14,HELL,normal,Paint.Align.LEFT);
        Symbol.male(c,p,sym,tx+20*d,b-7*d,17*d,farbe,2.6f); t(c,t,tr,b,19*tp,WEISS,fett,Paint.Align.RIGHT); t(c,te,tr+4*d,b,11,HELL,normal,Paint.Align.LEFT); }

    // ---- Handy: Radar und daneben zwei gleich breite Spalten, unten H und D, darueber klein Steigen und Fahrt ----
    // Jede Spalte ist ein Block: Pfeil und Buchstabe stehen links untereinander, Zahl und Einheit schliessen rechts buendig ab.
    private void datenKlein(Canvas c){
        boolean o=m.frisch(m.osdMs), alles=m.ansicht==MainActivity.ALLES; float h=getHeight(), r=h/2, w=getWidth()-h-8*d, x=alles?h+4*d:0, mi=x+w/2; double e=m.entfernung(); if((!m.karteSichtbar||m.minikarte.gross)&&alles) radar(c,r,r,r,o);
        glas.male(c,x,0,x+w,h); leuchtbalken(c,x+3*d,h*.2f,h*.8f); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(d); p.setColor(0x33ffffff); c.drawLine(mi,h*.18f,mi,h*.82f,p);
        int steigt=o&&Math.abs(m.vRunter)>=0.1?(m.vRunter<0?1:-1):0;
        spalte(c,x+11*d,mi-7*d,h,"H",o?String.format(Locale.GERMANY,"%.1f",m.hoehe):"–","m",o?String.format(Locale.GERMANY,"%.1f",Math.abs(m.vRunter)):"–",steigt<0?Symbol.RUNTER:Symbol.HOCH,steigt<0?WARN:steigt>0?GUT:WEISS);
        spalte(c,mi+8*d,x+w-7*d,h,"D",e<0?"–":e<1000?""+Math.round(e):String.format(Locale.GERMANY,"%.2f",e/1000),e<1000?"m":"km",o?String.format(Locale.GERMANY,"%.1f",Math.hypot(m.vNord,m.vOst)):"–",Symbol.VOR,WEISS);
    }
    /** a = linke, bis = rechte Kante der Spalte. */
    private void spalte(Canvas c,float a,float bis,float h,String n,String wert,String e,String tempo,int sym,int farbe){ float b=h-14*d, b2=b-25*d; float nb=t(c,n,a,b,12.5f,HELL,fett,Paint.Align.LEFT); teil(wert,e);
        float ew=breite(einheit,11.5f,normal), pass=Math.min(1,(bis-ew-2*d-(a+nb+3.5f*d))/breite(zahl,18.5f,stark)); t(c,einheit,bis,b,11.5f,HELL,normal,Paint.Align.RIGHT); t(c,zahl,bis-ew-2*d,b,18.5f*pass,WEISS,stark,Paint.Align.RIGHT);
        teil(tempo,"m/s"); Symbol.male(c,p,sym,a+nb/2,b2-5*d,13*d,farbe,2.8f); ew=breite(einheit,11,normal); pass=Math.min(1,(bis-ew-3*d-(a+nb+3.5f*d))/breite(zahl,14.5f,fett)); t(c,einheit,bis,b2,11,HELL,normal,Paint.Align.RIGHT); t(c,zahl,bis-ew-3*d,b2,14.5f*pass,WEISS,fett,Paint.Align.RIGHT); }

    // ---- Kamerawerte als Pille am rechten Rand, Beschriftung in hellen Kaestchen. Was nicht mehr passt, faellt links weg ----
    private final float[] kb=new float[8], kv=new float[8]; private final String[] kl=new String[8], kw=new String[8];
    private void kamera(Canvas c){ String[][] f=m.kamera.felder(m.kameraModus==1); int n=f.length; if(n==0||n>6) return; float g=klein?.86f:1, hh=(klein?38:44)*d, u=getHeight(), o=u-hh, wg=klein?13:14, lg=10.5f, luft=(klein?12:18)*d;
        int z=0;
        for(int i=0;i<n;i++,z++){ String a=f[i][0], b=f[i][1]; kl[z]=a.equals("Zeit")?"S":a.equals("ISO")||a.equals("EV")?a:a.equals("Modus")?b:""; kw[z]=a.equals("Modus")?"":Sprache.t(b); }
        float ges=14*g*d-(klein?0:4*d); int ab=z; for(int i=z-1;i>=0;i--){ kb[i]=kl[i].isEmpty()?0:breite(kl[i],lg,stark)+9*d; kv[i]=kw[i].isEmpty()?0:breite(kw[i],wg,fett); float q=kb[i]+(kb[i]>0&&kv[i]>0?6*g*d:0)+kv[i]+luft; if(ges+q>getWidth()) break; ges+=q; ab=i; }
        if(ab>=z) return; float x=getWidth()-ges; pille.male(c,x,o,getWidth(),u); x+=14*g*d; float mi=o+hh/2;
        for(int i=ab;i<z;i++){ if(kb[i]>0){ p.setStyle(Paint.Style.FILL); p.setColor(0xebffffff); c.drawRoundRect(x,mi-9*g*d,x+kb[i],mi+9*g*d,4.5f*g*d,4.5f*g*d,p); t(c,kl[i],x+kb[i]/2,mi+3.8f*d,lg,0xff10181c,stark,Paint.Align.CENTER); x+=kb[i]+(kv[i]>0?6*g*d:0); }
            if(kv[i]>0) t(c,kw[i],x,mi+wg*.36f*d,wg,WEISS,fett,Paint.Align.LEFT); x+=kv[i]+luft; } }

    // ---- Radar: Norden oben, Drohne in der Mitte, Blickfeld als Faecher, H = Startpunkt ----
    private Shader rRand, rFeld; private float rx=-1, ry=-1, rr=-1; private final Path route=new Path(); private DashPathEffect gestrichelt;
    private void radar(Canvas c,float x,float y,float r,boolean o){ boolean mini=r<45*d; float g=mini?0.72f:1;
        if(x!=rx||y!=ry||r!=rr){ rx=x; ry=y; rr=r; rRand=new RadialGradient(x,y,r,new int[]{0,0x1a000000,0x73000000},new float[]{0,.7f,1},Shader.TileMode.CLAMP); rFeld=new RadialGradient(x,y,r-1.5f*d,Stil.alpha(GUT,.10f),Stil.alpha(GUT,.42f),Shader.TileMode.CLAMP); }
        rund.male(c,x-r,y-r,x+r,y+r); p.setStyle(Paint.Style.FILL); p.setColor(WEISS); p.setShader(rRand); c.drawCircle(x,y,r-.5f*d,p); p.setShader(null);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(d); p.setColor(0x33ffffff); c.drawCircle(x,y,r*.36f,p); c.drawCircle(x,y,r*.68f,p); p.setColor(0x24ffffff); c.drawLine(x-r+2*d,y,x+r-2*d,y,p); c.drawLine(x,y-r+18*g*d,x,y+r-2*d,p);
        if(o&&!Double.isNaN(m.kurs)){ p.setStyle(Paint.Style.FILL); p.setColor(WEISS); p.setShader(rFeld); float q=r-1.5f*d; c.drawArc(x-q,y-q,x+q,y+q,(float)m.kurs-90-36,72,true,p); p.setShader(null); }
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.2f*d); p.setColor(0x80ffffff); c.drawCircle(x,y,r-.6f*d,p);
        t(c,"N",x,y-r+(mini?11:14)*d,mini?10.5f:12,WEISS,stark,Paint.Align.CENTER);
        boolean ort=o&&m.sats>=6&&(m.lat!=0||m.lon!=0); double[][] w=m.missionPunkte;
        if(ort){                                                              // Drohne in der Mitte, Massstab so, dass Startpunkt und Mission hineinpassen
            double weit=20; boolean heim=m.heimOk&&(m.heimLat!=0||m.heimLon!=0); double hx=0, hy=0; if(heim){ hx=ost(m.heimLon); hy=nord(m.heimLat); weit=Math.max(weit,Math.hypot(hx,hy)); }
            if(w!=null&&w.length>0&&Math.hypot(ost(w[0][1]),nord(w[0][0]))<3000) for(double[] q:w) weit=Math.max(weit,Math.hypot(ost(q[1]),nord(q[0]))); else w=null;
            double f=(r-(mini?12:28)*d)/weit;       // der Startpunkt bleibt ueber der Massangabe am unteren Rand
            if(w!=null){ route.rewind(); for(int i=0;i<w.length;i++){ float a=(float)(x+ost(w[i][1])*f), b=(float)(y-nord(w[i][0])*f); if(i==0) route.moveTo(a,b); else route.lineTo(a,b); } p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.6f*d); p.setColor(BLAU); c.drawPath(route,p); }
            if(heim){ float a=(float)(x+hx*f), b=(float)(y-hy*f); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.4f*d); p.setColor(Stil.alpha(Stil.HEIM,.6f)); if(gestrichelt==null) gestrichelt=new DashPathEffect(new float[]{3*d,3*d},0); p.setPathEffect(gestrichelt); c.drawLine(x,y,a,b,p); p.setPathEffect(null); Stil.heim(c,p,a,b,10*g*d); }
            double e=m.entfernung(); if(heim&&e>=0&&Math.hypot(hx,hy)>=weit-.5) weit=e;       // steht der Startpunkt am weitesten weg: dieselbe Zahl wie in Zeile D
            if(!mini) t(c,Sprache.z(weit<1000?Math.round(weit)+" m":String.format(Locale.GERMANY,"%.1f km",weit/1000)),x,y+r-7*d,10.5f,HELL,normal,Paint.Align.CENTER);
        }
        if(o&&!Double.isNaN(m.kurs)) pfeil.male(c,p,x,y,(float)m.kurs,g*d);
    }
    /** Lage relativ zur Drohne in Metern. */
    private double ost(double lo){ return (lo-m.lon)*111320*Math.cos(Math.toRadians(m.lat)); } private double nord(double la){ return (la-m.lat)*110540; }
}

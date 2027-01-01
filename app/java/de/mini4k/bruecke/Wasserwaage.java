package de.mini4k.bruecke;

import android.graphics.*;
import android.view.View;

/** Lageanzeige ueber dem Livebild, nur Anzeige.
 *  Bogen oben = Querlage der Drohne (Roll, kein Kurs): Das Dreieck wandert mit, der gruene Bereich reicht bis 12 Grad, darueber wird die Anzeige gelb.
 *  Linie in der Bildmitte = Horizont, dreht mit der Querlage; der kleine Ring bleibt stehen. Die Bildmitte gehoert sonst dem Motiv.
 *  Skala links = Kameraneigung (Gimbal, 0 Grad geradeaus, -90 senkrecht nach unten).
 *  Ab-/zuschaltbar ueber m.zeigeWaage. Werte werden weich nachgezogen, damit nichts zittert; solange sich nichts aendert, wird nur viermal je Sekunde gezeichnet. */
final class Wasserwaage extends View {
    private final MainActivity m; private final float d; private final boolean klein;
    /** Lage in dp, von lage() gesetzt: Skala (x, oberes Ende, dp je Grad) und die Groesse von Skala, Bogen und Horizont (1 = Tablet). */ private float skalaX=162, skalaOben=212, jeGrad=2.5f, gS=1, gB=1, gH=1; /** Bogen: Scheitel unter der Bildoberkante, Radius, Winkel fuer 30 Grad Querlage; halbe Laenge der Horizontlinie: dp. */ private float bogenOben=79, bogenR=420, bogenGrad=22, horizontL=172; /** false = nur Horizont und Bogen, wenn fuer die Skala kein Platz ist */ private boolean mitSkala=true;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Typeface fett=Schrift.FETT, stark=Schrift.STARK;
    private double rollA=Double.NaN, nickA=Double.NaN; private long letzt=0;   // geglaettete Anzeigewerte
    /** Dreht sich die Roll-Linie falsch herum, hier das Vorzeichen tauschen (nach dem ersten Flug pruefen). */
    static final double ROLL_VZ=1;
    private final Stil.Glas kasten; private final Stil.Leuchte leuchte=new Stil.Leuchte(); private final Path dreieck=new Path(), zeiger=new Path(); private Shader bogenWeiss, bogenGruen, streifen; private float sx0=-1, sr=-1, sk=-1; private float dg=-1, zg=-1;
    private float lcx, lm, lr; private final Stil.Leuchte.Form gruen;
    private int rollZahl=Integer.MIN_VALUE, nickZahl=Integer.MIN_VALUE; private String rollText="", nickText="";

    Wasserwaage(MainActivity m){ super(m); setDefaultFocusHighlightEnabled(false); this.m=m; d=getResources().getDisplayMetrics().density; klein=m.flach(); kasten=Stil.glas(d,10); Schrift.ziffern(p); setClickable(false); gruen=(c,q) -> { q.setStyle(Paint.Style.STROKE); q.setStrokeWidth(3*this.d); q.setShader(bogenGruen); float w=bogenGrad*12/30; c.drawArc(lcx-lr,lm-lr,lcx+lr,lm+lr,-90-w,2*w,false,q); q.setShader(null); }; }
    /** Masse nach dem Zielbild: Tablet oder Handy. */
    void form(boolean handy){ if(handy){ gS=.82f; jeGrad=1.62f; gB=.72f; bogenOben=70; bogenR=300; bogenGrad=19; gH=.78f; horizontL=112; } else { gS=1; jeGrad=2.5f; gB=1; bogenOben=79; bogenR=420; bogenGrad=22; gH=1; horizontL=172; } }
    /** Ort der Skala: x und oberes Ende in dp des Schirms; bis = tiefste Stelle, die sie erreichen darf (0 = frei), dann wird sie kuerzer. */
    void ort(float x,float oben,boolean skala){ ort(x,oben,0,skala); }
    void ort(float x,float oben,float bis,boolean skala){ skalaX=x; skalaOben=oben; if(bis>oben) jeGrad=Math.min(jeGrad,(bis-oben)/120); mitSkala=skala; invalidate(); }

    private boolean nickFrisch(){ return MainActivity.uhr()-m.gimbalMs<2000; }
    private boolean rollFrisch(){ return m.frisch(m.osdMs); }

    @Override protected void onDraw(Canvas c){
        if(!m.zeigeWaage||!m.linkAuf){ rollA=nickA=Double.NaN; return; }
        float W=getWidth(), H=getHeight(), cx=W/2, cy=H/2, bb=Math.min(W,H*16/9), bo=(H-bb*9/16)/2;        // bo = Oberkante des Livebilds
        long t=MainActivity.uhr(); double dt=letzt==0?0:Math.min(0.2,(t-letzt)/1000.0); letzt=t;
        boolean bewegt=false; p.setShader(null); p.setPathEffect(null);

        // ---- Querlage der Drohne: Bogen oben und Horizontlinie ----
        if(rollFrisch()){
            double ziel=m.roll*ROLL_VZ; if(Double.isNaN(rollA)) rollA=ziel; else { double a=1-Math.exp(-dt/0.12); rollA+=(ziel-rollA)*a; if(Math.abs(ziel-rollA)>0.05) bewegt=true; }
            boolean schief=Math.abs(m.roll)>12; int rc=schief?Stil.WARN:Stil.WEISS; float g=gB, R=bogenR*d, oben=bo+bogenOben*d, mi=oben+R, rl=horizontL*d;
            float gw=bogenGrad*12/30, gR=R-8*d, gb=(float)(gR*Math.sin(Math.toRadians(gw))), fb=2*gb+24*d, fh=(float)(gR*(1-Math.cos(Math.toRadians(gw))))+24*d;         // gruener Bereich: unauffaellig bis 12 Grad. fb, fh = Feld fuer sein Leuchten
            if(cx!=sx0||R!=sr){ sx0=cx; sr=R; float hb=(float)(R*Math.sin(Math.toRadians(bogenGrad)));
                bogenWeiss=new LinearGradient(cx-hb,0,cx+hb,0,new int[]{0x00ffffff,0xe6ffffff,0xe6ffffff,0x00ffffff},new float[]{0,.22f,.78f,1},Shader.TileMode.CLAMP);
                bogenGruen=new LinearGradient(12*d,0,12*d+2*gb,0,new int[]{Stil.alpha(Stil.GUT,0),Stil.GUT,Stil.GUT,Stil.alpha(Stil.GUT,0)},new float[]{0,.3f,.7f,1},Shader.TileMode.CLAMP); leuchte.vergiss(); }
            p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.BUTT); p.setStrokeWidth(5*d); p.setColor(0x47000000); c.drawArc(cx-R,mi-R,cx+R,mi+R,-90-bogenGrad,2*bogenGrad,false,p);
            p.setStrokeWidth(2.4f*d); p.setColor(Stil.WEISS); p.setShader(bogenWeiss); c.drawArc(cx-R,mi-R,cx+R,mi+R,-90-bogenGrad,2*bogenGrad,false,p); p.setShader(null);
            lcx=fb/2; lr=gR; lm=12*d+gR; leuchte.male(c,(long)(R*4)+((long)(cx*2)<<24),cx-fb/2,oben-4*d,Math.round(fb),Math.round(fh),8*d,gruen);
            c.save(); c.translate(cx-fb/2,oben-4*d); p.setStrokeWidth(3*d); p.setShader(bogenGruen); c.drawArc(lcx-gR,lm-gR,lcx+gR,lm+gR,-90-gw,2*gw,false,p); p.setShader(null); c.restore();
            p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeWidth(1.6f*d); p.setColor(0xbfffffff); for(int a=-20;a<=20;a+=10){ if(a==0) continue; double w=Math.toRadians(a/30.0*bogenGrad); float s=(float)Math.sin(w), k=(float)Math.cos(w); c.drawLine(cx+(R-d)*s,mi-(R-d)*k,cx+(R-7*d)*s,mi-(R-7*d)*k,p); }
            double zr=Math.max(-32,Math.min(32,rollA)), w=Math.toRadians(zr/30*bogenGrad); float px=cx+(float)(R*Math.sin(w)), py=mi-(float)(R*Math.cos(w));
            if(g!=dg){ dg=g; dreieck.rewind(); dreieck.moveTo(0,-15*g*d); dreieck.lineTo(9.5f*g*d,g*d); dreieck.lineTo(-9.5f*g*d,g*d); dreieck.close(); }
            c.save(); c.translate(px,py); c.rotate((float)(zr/30*bogenGrad)); p.setStyle(Paint.Style.FILL_AND_STROKE); p.setStrokeJoin(Paint.Join.ROUND); p.setStrokeWidth(4*d); p.setColor(0x47000000); c.drawPath(dreieck,p); p.setStrokeWidth(1.5f*d); p.setColor(rc); c.drawPath(dreieck,p); c.restore();
            int rz=(int)Math.round(Math.abs(rollA)); if(rz!=rollZahl){ rollZahl=rz; rollText=rz+"°"; }
            p.setShadowLayer(3*d,0,0,0xbf000000); t(c,rollText,px,py-22*g*d,20*g,rc,stark,Paint.Align.CENTER); p.clearShadowLayer();

            g=gH; c.save(); c.rotate((float)rollA,cx,cy); p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
            for(int i=0;i<2;i++){ p.setStrokeWidth((i==0?5:2.4f)*g*d); p.setColor(i==0?0x54000000:rc); c.drawLine(cx-rl,cy,cx-30*g*d,cy,p); c.drawLine(cx+30*g*d,cy,cx+rl,cy,p); }
            c.restore();
            p.setStrokeWidth(5.4f*g*d); p.setColor(0x54000000); c.drawCircle(cx,cy,13*g*d,p); p.setStrokeWidth(2.8f*g*d); p.setColor(Stil.WEISS); c.drawCircle(cx,cy,13*g*d,p);     // fester Ring: Der Winkel zwischen Ring und Linie ist die Querlage
        } else rollA=Double.NaN;

        // ---- Kameraneigung (Gimbal) als senkrechte Skala, +25 Grad oben bis -95 unten ----
        if(nickFrisch()&&mitSkala){
            double ziel=Math.max(-95,Math.min(25,m.gimbal)); if(Double.isNaN(nickA)) nickA=ziel; else { double a=1-Math.exp(-dt/0.10); nickA+=(ziel-nickA)*a; if(Math.abs(ziel-nickA)>0.05) bewegt=true; }
            float g=gS, sx=skalaX*d, k=jeGrad*d, yT=skalaOben*d, yB=yT+120*k;
            if(sx!=sk){ sk=sx; streifen=new LinearGradient(sx,0,sx+40*g*d,0,0x6b000000,0x00000000,Shader.TileMode.CLAMP); }
            p.setStyle(Paint.Style.FILL); p.setColor(Stil.WEISS); p.setShader(streifen); c.drawRect(sx,yT,sx+40*g*d,yB,p); p.setShader(null);
            p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeWidth(5*g*d); p.setColor(0x40000000); c.drawLine(sx,yT,sx,yB,p); p.setStrokeWidth(2.4f*g*d); p.setColor(Stil.WEISS); c.drawLine(sx,yT,sx,yB,p);
            for(int a=20;a>=-90;a-=10){ float y=yT+(25-a)*k; boolean b=a==0||a==-90; p.setStrokeWidth((b?2.4f:1.5f)*g*d); p.setColor(b?Stil.WEISS:0xb8ffffff); c.drawLine(sx,y,sx+(b?15:9)*g*d,y,p); }
            p.setShadowLayer(3*d,0,0,0xbf000000); float tg=Math.max(10.5f,12.5f*g); t(c,"0°",sx+21*g*d,yT+25*k+4.4f*g*d,tg,Stil.WEISS,fett,Paint.Align.LEFT); t(c,"−45°",sx+21*g*d,yT+70*k+4.4f*g*d,tg,Stil.HELL,fett,Paint.Align.LEFT); t(c,"−90°",sx+21*g*d,yT+115*k+4.4f*g*d,tg,Stil.WEISS,fett,Paint.Align.LEFT); p.clearShadowLayer();
            // Zeiger auf den aktuellen Wert; gruen, wenn die Kamera genau geradeaus oder senkrecht nach unten schaut
            float y=yT+(25-(float)nickA)*k, bw=52*g*d; int nc=Math.abs(m.gimbal)<1||Math.abs(m.gimbal+90)<1?Stil.GUT:Stil.WEISS;
            kasten.male(c,sx-16*g*d-bw,y-16*g*d,sx-16*g*d,y+16*g*d);
            int nz=(int)Math.round(nickA); if(nz!=nickZahl){ nickZahl=nz; nickText=(nz<0?"−"+(-nz):""+nz)+"°"; }
            t(c,nickText,sx-16*g*d-bw/2,y+5.6f*g*d,15.5f*g,nc,stark,Paint.Align.CENTER);
            if(g!=zg){ zg=g; zeiger.rewind(); zeiger.moveTo(-13*g*d,-8*g*d); zeiger.lineTo(-2*g*d,0); zeiger.lineTo(-13*g*d,8*g*d); zeiger.close(); }
            c.save(); c.translate(sx,y); p.setStyle(Paint.Style.FILL_AND_STROKE); p.setStrokeJoin(Paint.Join.ROUND); p.setStrokeWidth(3.5f*d); p.setColor(0x47000000); c.drawPath(zeiger,p); p.setStrokeWidth(d); p.setColor(nc); c.drawPath(zeiger,p); c.restore();
        } else if(!nickFrisch()) nickA=Double.NaN;

        if(bewegt) postInvalidateOnAnimation();
    }
    private void t(Canvas c,String s,float x,float y,float gr,int col,Typeface f,Paint.Align a){ p.setStyle(Paint.Style.FILL); p.setTypeface(f); p.setTextSize(gr*d); p.setColor(col); p.setTextAlign(a); c.drawText(s,x,y,p); }
}

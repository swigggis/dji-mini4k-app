package de.mini4k.bruecke;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Farben, Masse und gemeinsame Zeichenhilfen der Oberflaeche (seit 6.0). Jede Farbe auf dem Schirm kommt von hier.
 *  Rot gehoert STOPP, SOFORT LANDEN, einer laufenden Aufnahme und kritischen Werten. Kritische Werte stehen weiss auf rotem Grund: Rote Schrift auf dunklem Grund ist draussen kaum zu lesen.
 *  Keine Angabe steckt nur in der Farbe, es steht immer auch ein Text oder ein Symbol da. */
final class Stil {
    /** Auswahl, Leuchtkanten, Hauptaktion */ static final int MINT=0xff5bebd3; /** in Ordnung, Ziel verfolgt */ static final int GUT=0xff21e87a; /** Warnung, Scharf, Anhalten */ static final int WARN=0xffffb52e;
    static final int ROT=0xfff23a40; /** Drohne und Route */ static final int BLAU=0xff2db4ff; /** Startpunkt, Zeichen H */ static final int HEIM=0xffffc61a;
    /** Wert, Beschriftung, Nebensache */ static final int WEISS=0xffffffff, HELL=0xffd5dee4, LEISE=0xff9aa9b3;
    /** Glas: Verlauf von oben (50 %) nach unten (70 %), weisse Kante von 42 % auf 12 % */ static final int GLAS_OBEN=0x80121b20, GLAS_UNTEN=0xb305090c, KANTE_OBEN=0x6bffffff, KANTE_MITTE=0x33ffffff, KANTE_UNTEN=0x1fffffff;
    /** Blaetter, Rueckfragen und Meldungen decken fast ganz */ static final int BLATT_OBEN=0xd10e1519, BLATT_UNTEN=0xe6070b0e, MELDUNG=0xf00b1114, DUNKEL=0xff0b1114;
    /** Grund hinter einem kritischen Wert und die Schriftfarben auf Mint, Gelb, Gruen und dem Startpunkt */ static final int KRITISCH=0xffde2b33, AUF_MINT=0xff06231d, AUF_GELB=0xff1f1300, AUF_GRUEN=0xff04240f, AUF_HEIM=0xff1b1400;
    /** Rollen eines Knopfs in den Menues: zweite Wahl, Karte in einem Blatt. Hauptaktion ist MINT, Anhalten von etwas Laufendem ist ROT und erscheint gelb umrandet. */ static final int FELD=0x17ffffff, KARTE=0x0effffff, KARTENRAND=0x14ffffff;
    /** Dauern in ms: Blatt, Druck, Farbwechsel */ static final int T_BLATT=180, T_DRUCK=80, T_FARBE=200;

    static int alpha(int farbe,float a){ return (farbe&0xffffff)|(Math.round(Math.max(0,Math.min(1,a))*255)<<24); }
    /** Zwischen zwei Farben, t von 0 bis 1. */
    static int misch(int a,int b,float t){ float s=1-t; return Math.round((a>>>24)*s+(b>>>24)*t)<<24|Math.round((a>>16&255)*s+(b>>16&255)*t)<<16|Math.round((a>>8&255)*s+(b>>8&255)*t)<<8|Math.round((a&255)*s+(b&255)*t); }

    private static long bewegtMs=0; private static boolean bewegt=true;
    /** Sind Animationen im System eingeschaltet? Ausgeschaltet entfallen sie auch hier. Hoechstens einmal je Sekunde nachgesehen. */
    static boolean bewegt(Context c){ long t=android.os.SystemClock.uptimeMillis(); if(t-bewegtMs>1000||bewegtMs==0){ bewegtMs=t; try { bewegt=android.provider.Settings.Global.getFloat(c.getContentResolver(),android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,1f)>0; } catch(RuntimeException e){ bewegt=true; } } return bewegt; }
    /** Langsames Pulsieren fuer kritische Werte, etwa einmal je Sekunde: 0.62 bis 1. */
    static float puls(Context c){ if(!bewegt(c)) return 1; double f=(android.os.SystemClock.uptimeMillis()%1100)/1100.0; return (float)(0.81+0.19*Math.cos(2*Math.PI*f)); }

    /** Glasflaeche mit heller Kante, als Hintergrund einer Ansicht oder direkt mit male(). Die Verlaeufe entstehen nur neu, wenn sich die Hoehe aendert.
     *  ecke in dp, negativ = ganz rund. */
    static final class Glas extends Drawable {
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG); private final float d; private float ecke, breit=1, randX=0, randY=0; private int oben=GLAS_OBEN, unten=GLAS_UNTEN, k1=KANTE_OBEN, k2=KANTE_MITTE, k3=KANTE_UNTEN, deckung=255;
        private Shader fuell, kante; private float so=Float.NaN, su=Float.NaN; private boolean nurLinks=false; private final Path weg=new Path(); private final RectF q=new RectF(); private final float[] rr=new float[8];
        Glas(float dichte,float eckeDp){ d=dichte; ecke=eckeDp; }
        Glas farben(int o,int u){ oben=o; unten=u; so=Float.NaN; return this; }
        /** Kante von oben nach unten; 0, 0, 0 = keine. */
        Glas kante(int a,int b,int c,float breiteDp){ k1=a; k2=b; k3=c; breit=breiteDp; so=Float.NaN; return this; }
        /** Die Flaeche ist um so viele dp kleiner als die Ansicht. */ Glas rand(float xDp,float yDp){ randX=xDp; randY=yDp; return this; }
        /** Nur die linken Ecken rund: Flaeche am rechten Schirmrand. */ Glas links(){ nurLinks=true; return this; }
        void male(Canvas c,float l,float o,float r,float u){ if(r<=l||u<=o) return; if(o!=so||u!=su){ so=o; su=u; fuell=new LinearGradient(0,o,0,u,oben,unten,Shader.TileMode.CLAMP); kante=k1==0&&k2==0&&k3==0?null:new LinearGradient(0,o,0,u,new int[]{k1,k2,k3},new float[]{0,.35f,1},Shader.TileMode.CLAMP); }
            float e=ecke<0?Math.min(r-l,u-o)/2:Math.min(ecke*d,Math.min(r-l,u-o)/2), h=breit*d/2; p.setAlpha(deckung); p.setStyle(Paint.Style.FILL); p.setShader(fuell);
            if(nurLinks){ rr[0]=rr[1]=rr[6]=rr[7]=e; q.set(l,o,r+2*e,u); weg.rewind(); weg.addRoundRect(q,rr,Path.Direction.CW); c.drawPath(weg,p); if(kante!=null){ p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(breit*d); p.setShader(kante); q.set(l+h,o+h,r+2*e,u-h); weg.rewind(); weg.addRoundRect(q,rr,Path.Direction.CW); c.drawPath(weg,p); } return; }
            c.drawRoundRect(l,o,r,u,e,e,p); if(kante!=null){ p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(breit*d); p.setShader(kante); c.drawRoundRect(l+h,o+h,r-h,u-h,Math.max(0,e-h),Math.max(0,e-h),p); } }
        @Override public void draw(Canvas c){ Rect b=getBounds(); male(c,b.left+randX*d,b.top+randY*d,b.right-randX*d,b.bottom-randY*d); }
        @Override public void getOutline(Outline o){ Rect b=getBounds(); int l=Math.round(b.left+randX*d), ob=Math.round(b.top+randY*d), re=Math.round(b.right-randX*d), u=Math.round(b.bottom-randY*d); float e=ecke<0?Math.min(re-l,u-ob)/2f:Math.min(ecke*d,Math.min(re-l,u-ob)/2f); o.setRoundRect(l,ob,nurLinks?re+Math.round(e):re,u,e); }
        @Override public void setAlpha(int a){ deckung=a; invalidateSelf(); } @Override public void setColorFilter(ColorFilter f){} @Override public int getOpacity(){ return PixelFormat.TRANSLUCENT; }
    }
    static Glas glas(float dichte,float eckeDp){ return new Glas(dichte,eckeDp); }
    /** Blatt, Rueckfrage, Planerfeld: deckt fast ganz. */
    static Glas blatt(float dichte,float eckeDp){ return new Glas(dichte,eckeDp).farben(BLATT_OBEN,BLATT_UNTEN).kante(KANTE_OBEN,0x29ffffff,0x1affffff,1); }
    /** Karte in einem Blatt. */
    static Glas karte(float dichte){ return new Glas(dichte,16).farben(KARTE,KARTE).kante(KARTENRAND,KARTENRAND,KARTENRAND,1); }

    /** Weiches Leuchten hinter einer Form. Das Bild dazu entsteht einmal und wird erst neu gerechnet, wenn sich der Schluessel aendert (Form, Farbe, Groesse).
     *  Geht auf jedem Android gleich, auch wo die Grafikkarte keine weichen Schatten fuer Formen kann. */
    static final class Leuchte { interface Form { void male(Canvas c,Paint p); }
        private Bitmap b; private Canvas cv; private long schluessel=Long.MIN_VALUE; private float weichheit=-1; private BlurMaskFilter weich; private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG), bild=new Paint(Paint.FILTER_BITMAP_FLAG);
        /** x, y = linke obere Ecke des Felds in der Ansicht, w, h = seine Groesse in Bildpunkten; die Form zeichnet in Koordinaten des Felds. */
        void male(Canvas c,long key,float x,float y,int w,int h,float radius,Form f){ if(w<=0||h<=0||radius<=0) return; if(b==null||b.getWidth()!=w||b.getHeight()!=h){ b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888); cv=new Canvas(b); schluessel=Long.MIN_VALUE; }
            if(key!=schluessel||radius!=weichheit){ schluessel=key; if(radius!=weichheit){ weichheit=radius; weich=new BlurMaskFilter(radius,BlurMaskFilter.Blur.NORMAL); } b.eraseColor(0); p.reset(); p.setAntiAlias(true); p.setMaskFilter(weich); f.male(cv,p); f.male(cv,p); }
            c.drawBitmap(b,x,y,bild); }
        void vergiss(){ schluessel=Long.MIN_VALUE; }
    }

    /** Kurzes Nachgeben beim Druecken (80 ms). wert laeuft von 0 auf 1 und zurueck. */
    static final class Druck { float wert=0; private android.animation.ValueAnimator a;
        void setze(final android.view.View v,boolean unten){ float ziel=unten?1:0; if(a!=null) a.cancel(); if(wert==ziel) return; if(!bewegt(v.getContext())){ wert=ziel; v.invalidate(); return; }
            a=android.animation.ValueAnimator.ofFloat(wert,ziel); a.setDuration(T_DRUCK); a.addUpdateListener(x -> { wert=(Float)x.getAnimatedValue(); v.invalidate(); }); a.start(); } }

    /** Pille hinter einem kritischen Wert: roter Grund, zarte helle Kante. */
    static void kritisch(Canvas c,Paint p,float l,float m,float r,float h,float d,float puls){ p.setShader(null); p.setStyle(Paint.Style.FILL); p.setColor(alpha(KRITISCH,puls)); c.drawRoundRect(l,m-h/2,r,m+h/2,h/2,h/2,p); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(d); p.setColor(0x59ffffff); c.drawRoundRect(l+d/2,m-h/2+d/2,r-d/2,m+h/2-d/2,h/2,h/2,p); p.setStyle(Paint.Style.FILL); }
    /** Zeichen der Drohne auf Radar und Karten: blauer Pfeil mit heller Kante, Spitze nach oben, x, y = Mitte, g = Groesse (1 = 26 dp hoch). */
    static final class Pfeil { private final Path weg=new Path(); private Shader blau; private float gr=-1;
        void male(Canvas c,Paint p,float x,float y,float kurs,float g){ if(g!=gr){ gr=g; weg.rewind(); weg.moveTo(0,-15*g); weg.lineTo(10.5f*g,11*g); weg.lineTo(0,5.5f*g); weg.lineTo(-10.5f*g,11*g); weg.close(); blau=new LinearGradient(0,-15*g,0,11*g,0xff6fd2ff,0xff0a93ee,Shader.TileMode.CLAMP); }
            c.save(); c.translate(x,y); c.rotate(kurs); p.setPathEffect(null); p.setStyle(Paint.Style.FILL); p.setColor(WEISS); p.setShader(blau); c.drawPath(weg,p); p.setShader(null); p.setStyle(Paint.Style.STROKE); p.setStrokeJoin(Paint.Join.ROUND); p.setStrokeWidth(1.3f*g); p.setColor(WEISS); c.drawPath(weg,p); p.setStyle(Paint.Style.FILL); c.restore(); } }
    /** Zeichen des Startpunkts: gelbe Scheibe mit H. r = Radius in Bildpunkten. */
    static void heim(Canvas c,Paint p,float x,float y,float r){ p.setShader(null); p.setPathEffect(null); p.setStyle(Paint.Style.FILL); p.setColor(HEIM); c.drawCircle(x,y,r,p); p.setColor(AUF_HEIM); p.setTypeface(Schrift.STARK); p.setTextSize(r*1.2f); p.setTextAlign(Paint.Align.CENTER); c.drawText("H",x,y+r*0.43f,p); }
}

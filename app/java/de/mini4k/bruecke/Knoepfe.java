package de.mini4k.bruecke;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

/** Runder Symbolknopf mit Beschriftung. Drei Formen: frei stehender Glaskreis, Zelle in einer Kapsel (die Kapsel ist nur der Hintergrund, jeder Knopf bleibt eine eigene Ansicht) und Kachel mit der Schrift innen.
 *  farbe: GLAS = in Ruhe, 0 = ganz ohne Grund, sonst die Farbe, in der der Knopf als eingeschaltet leuchtet. */
class RundKnopf extends View implements Sprache.Neu {
    static final int GLAS=0x8c0c0f13; /** frei stehender Glaskreis | Zelle einer Kapsel, Schrift darunter | Glaskachel, Schrift innen | Zelle einer Kapsel, Schrift innen, ausgewaehlt mit Ring */ static final int KREIS=0, ZELLE=1, KACHEL=2, INNEN=3;
    protected final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG); protected final float d; private int sym, farbe=GLAS, symFarbe=0xffffffff, form=KREIS; /** deutsch, und wie es auf dem Schirm steht */ private String text, schild; private final boolean klein;
    private final Stil.Glas glas; private final Stil.Leuchte leuchte=new Stil.Leuchte(); private final Stil.Druck druck=new Stil.Druck(); private float lx, ly, lr;
    private final Stil.Leuchte.Form ring;
    RundKnopf(Context c,int sym,String text,OnClickListener l){ super(c); setDefaultFocusHighlightEnabled(false); d=getResources().getDisplayMetrics().density; klein=c instanceof MainActivity&&((MainActivity)c).flach(); glas=Stil.glas(d,-1).kante(0x4dffffff,0x4dffffff,0x4dffffff,1); this.sym=sym; this.text=text; schild=Sprache.t(text); Sprache.sag(this,text); setOnClickListener(l); ring=(cv,q) -> { float e=this.d; q.setStyle(Paint.Style.STROKE); q.setStrokeWidth(1.8f*e); q.setColor(farbe); if(form==KACHEL) cv.drawRoundRect(lx-lr,ly-lr,lx+lr,ly+lr,22*e,22*e,q); else cv.drawCircle(lx,ly,lr,q); q.setStyle(Paint.Style.FILL); q.setColor(Stil.alpha(farbe,.17f)); if(form==KACHEL) cv.drawRoundRect(lx-lr,ly-lr,lx+lr,ly+lr,22*e,22*e,q); else cv.drawCircle(lx,ly,lr,q); }; }
    /** Schriftgroesse der Beschriftung in sp, fuer Tablet und Handy. */ static float schrift(boolean klein){ return klein?10.5f:11.5f; }
    /** Platz der Beschriftung in Bildpunkten: bei Schrift innen der Kreis oder die Kachel, sonst die Breite der Ansicht. */
    private float platz(){ float w=getWidth(), h=getHeight(); if(form==KACHEL) return 2*Math.min(Math.min(w,h)/2-d,30*d)-8*d; if(form==INNEN) return 2*Math.min(26.5f*d,Math.min(w/2,h/2)-2.5f*d)-8*d; return w-2*d; }
    /** Um wie viel die Beschriftung schrumpft, damit sie passt (1 = gar nicht). Die Pruefung der Texte fragt das ab. */
    float passt(){ if(text.isEmpty()||getWidth()==0) return 1; p.setTypeface(Schrift.FETT); p.setTextSize((form==INNEN?10.5f:schrift(klein))*d); return Math.min(1,platz()/p.measureText(schild)); }
    RundKnopf form(int f){ form=f; if(f==KACHEL) glas.kante(Stil.KANTE_OBEN,Stil.KANTE_MITTE,Stil.KANTE_UNTEN,1); invalidate(); return this; }
    void setze(int s,String t,int f,int sf){ if(s==sym&&t.equals(text)&&f==farbe&&sf==symFarbe) return; sym=s; text=t; schild=Sprache.t(t); farbe=f; symFarbe=sf; if(!t.isEmpty()) Sprache.sag(this,t); invalidate(); }
    public void neu(){ schild=Sprache.t(text); }
    @Override protected void drawableStateChanged(){ super.drawableStateChanged(); druck.setze(this,isPressed()); }
    @Override protected void onDraw(Canvas c){ float w=getWidth(), h=getHeight(), x=w/2; boolean txt=!text.isEmpty(), an=farbe!=GLAS&&farbe!=0; float r, y, zeile, gs=schrift(klein)*d, sg=(klein?22:25)*d;
        if(form==KACHEL){ r=Math.min(Math.min(w,h)/2-d,30*d); y=h/2; glas.male(c,x-r,y-r,x+r,y+r); zeile=y+r-9*d; }
        else if(form==INNEN){ r=Math.min(26.5f*d,Math.min(x,h/2)-2.5f*d); y=h/2; zeile=y+15*d; gs=10.5f*d; }
        else if(form==ZELLE){ r=Math.min((klein?19:22)*d,Math.min(x-d,(h-16*d)/2)); y=txt?h/2-(klein?7:8)*d:h/2; zeile=y+r+(klein?10.5f:13)*d; }
        else { r=Math.min(26*d,x-d); if(txt) r=Math.min(r,(h-20*d)/2); y=txt?r+d:h/2; zeile=y+r+15*d; if(farbe!=0) glas.male(c,x-r,y-r,x+r,y+r); }
        p.setShader(null);
        if(an){ lx=x; ly=y; lr=form==KACHEL?r-d:r; leuchte.male(c,((long)farbe<<20)^(long)(r*16)^((long)form<<60)^((long)getWidth()<<40),0,0,getWidth(),getHeight(),8*d,ring);
            p.setStyle(Paint.Style.FILL); p.setColor(Stil.alpha(farbe,.17f)); if(form==KACHEL) c.drawRoundRect(x-r,y-r,x+r,y+r,22*d,22*d,p); else c.drawCircle(x,y,r,p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.8f*d); p.setColor(farbe); if(form==KACHEL) c.drawRoundRect(x-r+d,y-r+d,x+r-d,y+r-d,21*d,21*d,p); else c.drawCircle(x,y,r,p); }
        if(druck.wert>0){ p.setStyle(Paint.Style.FILL); p.setColor(Stil.alpha(0xffffff,.22f*druck.wert)); if(form==KACHEL) c.drawRoundRect(x-r,y-r,x+r,y+r,22*d,22*d,p); else c.drawCircle(x,y,r,p); }
        boolean innen=form==KACHEL||form==INNEN; int sf=an&&farbe!=Stil.ROT&&form!=INNEN&&symFarbe==0xffffffff?farbe:symFarbe; Symbol.male(c,p,sym,x,innen&&txt?y-6*d:y,innen?Math.min(klein||form==INNEN?21*d:23*d,r*.8f):Math.min(sg,r*1.25f),sf);
        if(txt){ p.setStyle(Paint.Style.FILL); p.setTypeface(Schrift.FETT); p.setTextSize(gs); float pass=Math.min(1,platz()/p.measureText(schild)); p.setTextSize(gs*pass); p.setTextAlign(Paint.Align.CENTER); p.setColor(an||form==KREIS?Stil.WEISS:Stil.HELL);
            if(!innen) p.setShadowLayer(3*d,0,0,0xcc000000); c.drawText(schild,x,zeile,p); p.clearShadowLayer(); } }
}

/** Ausloeser: weisse Scheibe = Foto oder Reihe, Scheibe mit rotem Punkt = Video bereit, rotes Quadrat = Aufnahme laeuft. */
final class Ausloeser extends View {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG); private final float d; private boolean video, laeuft; private final Stil.Druck druck=new Stil.Druck(); private Shader weiss; private float wr=-1;
    Ausloeser(Context c,OnClickListener l){ super(c); setDefaultFocusHighlightEnabled(false); d=getResources().getDisplayMetrics().density; Sprache.sag(this,"Auslöser"); setOnClickListener(l); }
    void setze(boolean v,boolean l){ if(v==video&&l==laeuft) return; video=v; laeuft=l; invalidate(); }
    @Override protected void drawableStateChanged(){ super.drawableStateChanged(); druck.setze(this,isPressed()); }
    @Override protected void onDraw(Canvas c){ float x=getWidth()/2f, y=getHeight()/2f, r=Math.min(x,y)-2.5f*d; if(r!=wr){ wr=r; weiss=new RadialGradient(x-r*.2f,y-r*.3f,r*1.3f,0xffffffff,0xffd9e0e4,Shader.TileMode.CLAMP); }
        p.setShader(null); p.setStyle(Paint.Style.FILL); p.setColor(0x5c000000); c.drawCircle(x,y,r,p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(r*.09f); p.setColor(0x52000000); c.drawCircle(x,y,r+r*.05f,p); p.setColor(0xffffffff); c.drawCircle(x,y,r,p); p.setStyle(Paint.Style.FILL);
        float s=1-.08f*druck.wert; if(laeuft){ float q=r*.33f*s; p.setColor(Stil.ROT); c.drawRoundRect(x-q,y-q,x+q,y+q,r*.13f,r*.13f,p); return; }
        p.setShader(weiss); c.drawCircle(x,y,r*.8f*s,p); p.setShader(null); if(video){ p.setColor(Stil.ROT); c.drawCircle(x,y,r*.27f*s,p); } }
}

/** Loest erst aus, wenn der Finger eine Sekunde liegen bleibt; loslassen bricht ab. Der Knopf fuellt sich dabei von links. */
final class HaltKnopf extends View {
    private static final long DAUER=1000; private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG); private final float d; private final String text; private final int farbe; private final Runnable tat; private long ab=0;
    HaltKnopf(Context c,String t,int f,Runnable tat){ super(c); setDefaultFocusHighlightEnabled(false); d=getResources().getDisplayMetrics().density; text=t; farbe=f; this.tat=tat; Sprache.sag(this,t); }
    @Override public boolean onTouchEvent(MotionEvent e){ int a=e.getActionMasked();
        if(a==MotionEvent.ACTION_DOWN){ ab=MainActivity.uhr(); postInvalidateOnAnimation(); }
        else if(a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_CANCEL||(a==MotionEvent.ACTION_MOVE&&(e.getX()<0||e.getY()<0||e.getX()>getWidth()||e.getY()>getHeight()))){ ab=0; invalidate(); }
        return true; }
    @Override protected void onDetachedFromWindow(){ super.onDetachedFromWindow(); ab=0; }
    @Override protected void onDraw(Canvas c){ float w=getWidth(),h=getHeight(),r=h/2; float teil=ab==0?0:Math.min(1,(MainActivity.uhr()-ab)/(float)DAUER);
        p.setStyle(Paint.Style.FILL); p.setColor(Stil.alpha(farbe,.16f)); c.drawRoundRect(0,0,w,h,r,r,p); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.6f*d); p.setColor(farbe); c.drawRoundRect(d,d,w-d,h-d,r-d,r-d,p); p.setStyle(Paint.Style.FILL);
        p.setTypeface(Schrift.FETT); p.setTextSize(15*d); p.setTextAlign(Paint.Align.CENTER); String s=Sprache.t(text); float pass=Math.min(1,(w-20*d)/p.measureText(s)); p.setTextSize(15*d*pass); float zeile=h/2+5.3f*d*pass;
        p.setColor(Stil.WEISS); c.drawText(s,w/2,zeile,p);
        if(teil>0){ c.save(); c.clipRect(0,0,w*teil,h); p.setColor(farbe); c.drawRoundRect(0,0,w,h,r,r,p); p.setColor(Stil.AUF_MINT); c.drawText(s,w/2,zeile,p); c.restore(); }
        if(ab!=0){ if(teil>=1){ ab=0; performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); post(tat); } else postInvalidateOnAnimation(); } }
}

/** Hintergrund eines Knopfs in Menues und Leisten. Die Art legt fest, wie er aussieht; gedrueckt hellt er kurz auf. */
final class Tastenbild extends Drawable {
    /** ohne Grund | zweite Wahl (Glas) | Hauptaktion eines Blatts (Mint) | etwas Laufendes anhalten (gelb umrandet) | ausgewaehlt (Mint-Rand, zarte Fuellung) | ausgewaehlter Reiter | STOPP | SOFORT LANDEN | Schiene unter einer Auswahlreihe */
    static final int LEER=0, FELD=1, AKTION=2, HALT=3, WAHL=4, REITER=5, STOPP=6, SOFORT=7, SCHIENE=8;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG); private final float d; private final int art; private boolean unten=false; private final Stil.Druck druck=new Stil.Druck(); private Shader rot; private float rh=-1; private final boolean sofort;
    Tastenbild(float dichte,int art){ d=dichte; this.art=art; sofort=art==STOPP||art==SOFORT; }
    @Override public boolean isStateful(){ return art!=SCHIENE; }
    @Override protected boolean onStateChange(int[] s){ boolean u=false; for(int x:s) if(x==android.R.attr.state_pressed) u=true; if(u==unten) return false; unten=u;
        if(sofort){ druck.wert=u?1:0; invalidateSelf(); return true; }                 // STOPP und SOFORT LANDEN zeigen den Druck ohne Uebergang
        Callback cb=getCallback(); if(cb instanceof View) druck.setze((View)cb,u); else { druck.wert=u?1:0; invalidateSelf(); } return true; }
    @Override public void draw(Canvas c){ Rect b=getBounds(); float l=b.left, o=b.top, r=b.right, u=b.bottom; if(art==REITER){ float h=Math.min(u-o,34*d); o=(o+u-h)/2; u=o+h; l+=2*d; r-=2*d; } float e=(u-o)/2, h=.8f*d; p.setShader(null); p.setStyle(Paint.Style.FILL);
        switch(art){
            case FELD: p.setColor(0x17ffffff); c.drawRoundRect(l,o,r,u,e,e,p); rand(c,l,o,r,u,e,0x47ffffff,1); break;
            case AKTION: p.setColor(Stil.MINT); c.drawRoundRect(l,o,r,u,e,e,p); break;
            case HALT: p.setColor(Stil.alpha(Stil.WARN,.16f)); c.drawRoundRect(l,o,r,u,e,e,p); rand(c,l,o,r,u,e,Stil.WARN,1.6f); break;
            case WAHL: case REITER: p.setColor(Stil.alpha(Stil.MINT,.17f)); c.drawRoundRect(l,o,r,u,e,e,p); rand(c,l-d,o-d,r+d,u+d,e+d,Stil.alpha(Stil.MINT,.22f),2.4f); rand(c,l,o,r,u,e,Stil.MINT,1.7f); break;
            case STOPP: if(rh!=u-o||rot==null){ rh=u-o; rot=new LinearGradient(0,o,0,u,0xffff5257,0xffd8232a,Shader.TileMode.CLAMP); } p.setColor(0xffffffff); p.setShader(rot);       // die Deckkraft der Farbe gilt auch fuer den Verlauf: ohne diese Zeile wuerde STOPP nach dem ersten Neuzeichnen blass
                c.drawRoundRect(l,o,r,u,e,e,p); p.setShader(null); rand(c,l+.7f*d,o+.7f*d,r-.7f*d,u-.7f*d,e-.7f*d,0x61ffffff,1.2f); break;
            case SOFORT: p.setColor(0xe04a0f14); c.drawRoundRect(l+h,o+h,r-h,u-h,e-h,e-h,p); rand(c,l+h,o+h,r-h,u-h,e-h,0xffff6468,1.6f); break;
            case SCHIENE: p.setColor(0x57000000); c.drawRoundRect(l,o,r,u,e,e,p); break;
        }
        if(druck.wert>0){ p.setStyle(Paint.Style.FILL); p.setColor(Stil.alpha(0xffffff,(art==AKTION?.30f:.16f)*druck.wert)); c.drawRoundRect(l,o,r,u,e,e,p); } }
    private void rand(Canvas c,float l,float o,float r,float u,float e,int farbe,float breit){ float h=breit*d/2; p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(breit*d); p.setColor(farbe); c.drawRoundRect(l+h,o+h,r-h,u-h,Math.max(0,e-h),Math.max(0,e-h),p); p.setStyle(Paint.Style.FILL); }
    @Override public void setAlpha(int a){} @Override public void setColorFilter(ColorFilter f){} @Override public int getOpacity(){ return PixelFormat.TRANSLUCENT; }
}

/** Schalter in den Blaettern: Schiene in Mint mit dunklem Knopf = an, graue Schiene mit weissem Knopf = aus. */
final class Schalter extends android.widget.CompoundButton {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG); private final float d; private float lage=0; private android.animation.ValueAnimator a;
    Schalter(Context c){ super(c); d=getResources().getDisplayMetrics().density; setBackground(null); setMinWidth(0); setMinimumWidth(0); setPadding(0,0,0,0); setClickable(true); setFocusable(true); }
    @Override public CharSequence getAccessibilityClassName(){ return android.widget.Switch.class.getName(); }
    @Override protected void onMeasure(int w,int h){ setMeasuredDimension(Math.round(58*d),Math.round(40*d)); }
    @Override public void setChecked(boolean an){ boolean war=isChecked(); super.setChecked(an); float ziel=an?1:0; if(a!=null) a.cancel(); if(d==0||war==an&&lage==ziel) return; if(!isLaidOut()||!Stil.bewegt(getContext())){ lage=ziel; invalidate(); return; }
        a=android.animation.ValueAnimator.ofFloat(lage,ziel); a.setDuration(Stil.T_FARBE); a.addUpdateListener(x -> { lage=(Float)x.getAnimatedValue(); invalidate(); }); a.start(); }
    @Override protected void onDraw(Canvas c){ float w=getWidth(), m=getHeight()/2f, b=46*d, h=27*d, l=w-b-6*d, r=h/2; p.setStyle(Paint.Style.FILL);
        p.setColor(Stil.misch(0x29ffffff,0xf25bebd3,lage)); c.drawRoundRect(l,m-r,l+b,m+r,r,r,p); p.setColor(Stil.misch(0xffffffff,Stil.AUF_MINT,lage)); c.drawCircle(l+r+(b-h)*lage,m,10.5f*d,p); }
}

/** Inhalt eines Blatts: Jede Ueberschrift beginnt eine Karte, alles danach kommt hinein. So bleibt der Aufbau der Blaetter, wie er ist, und sie sind trotzdem in Karten gegliedert.
 *  Zeilen mit Wert oder Schalter bekommen untereinander einen feinen Strich. */
final class Kartenstapel extends LinearLayout {
    /** Marke an einer Ansicht: Ueberschrift (beginnt eine Karte) oder Zeile (Strich zur Zeile darueber). */ static final int ART=0x7f7f0011; static final String TITEL="titel", ZEILE="zeile";
    private Karte karte; private final float d;
    Kartenstapel(Context c){ super(c); setOrientation(VERTICAL); d=getResources().getDisplayMetrics().density; }
    @Override public void addView(View v,int index,ViewGroup.LayoutParams lp){ if(karte==null||TITEL.equals(v.getTag(ART))){ boolean erste=getChildCount()==0; karte=new Karte(getContext(),d); LayoutParams k=new LayoutParams(-1,-2); k.topMargin=Math.round((erste?0:12)*d); super.addView(karte,-1,k); }
        karte.addView(v,-1,lp instanceof LayoutParams?lp:lp==null?new LayoutParams(-1,-2):new LayoutParams(lp)); }
    @Override public void removeAllViews(){ super.removeAllViews(); karte=null; }
    static final class Karte extends LinearLayout { private final Paint p=new Paint(); private final float d;
        Karte(Context c,float d){ super(c); this.d=d; setOrientation(VERTICAL); setBackground(Stil.karte(d)); setPadding(Math.round(14*d),Math.round(4*d),Math.round(14*d),Math.round(12*d)); p.setColor(0x14ffffff); p.setStrokeWidth(Math.max(1,d)); }
        @Override protected void dispatchDraw(Canvas c){ super.dispatchDraw(c); for(int i=1;i<getChildCount();i++){ View a=getChildAt(i-1), b=getChildAt(i); if(b.getVisibility()==VISIBLE&&ZEILE.equals(a.getTag(ART))&&ZEILE.equals(b.getTag(ART))) c.drawLine(getPaddingLeft(),b.getTop(),getWidth()-getPaddingRight(),b.getTop(),p); } } }
}

/** Trapezsockel unter STOPP und SOFORT LANDEN am Tablet. Nur Hintergrund, nimmt keine Beruehrung an. */
final class Sockel extends View {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG); private final float d; private final Path weg=new Path(); private Shader fuell, kante, glut; private int gw=-1, gh=-1; private final Stil.Leuchte leuchte=new Stil.Leuchte();
    private final Stil.Leuchte.Form linie;
    Sockel(Context c){ super(c); d=getResources().getDisplayMetrics().density; setClickable(false); setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO); linie=(cv,q) -> { float e=this.d; q.setStyle(Paint.Style.STROKE); q.setStrokeWidth(2.6f*e); q.setStrokeCap(Paint.Cap.ROUND); q.setShader(glut); cv.drawLine(40*e,gh-8*e,gw-40*e,gh-8*e,q); q.setShader(null); }; }
    /** Um so viel ist der Sockel breiter als die Knopfreihe (je Seite), so viel hoeher (oben, unten), und so viel Platz braucht das Leuchten darunter: alles dp. */ static final int SEITE=60, OBEN=13, UNTEN=15, LICHT=8;
    @Override protected void onDraw(Canvas c){ int w=getWidth(), h=getHeight(); float u=h-LICHT*d, bu=w/2f-14*d, bo=bu-44*d, cx=w/2f, r=18*d; if(w!=gw||h!=gh){ gw=w; gh=h; weg.rewind(); weg.moveTo(cx-bu,u); weg.lineTo(cx-bo-r*.42f,r*.55f); weg.quadTo(cx-bo,0,cx-bo+r,0); weg.lineTo(cx+bo-r,0); weg.quadTo(cx+bo,0,cx+bo+r*.42f,r*.55f); weg.lineTo(cx+bu,u); weg.close();
            fuell=new LinearGradient(0,0,0,u,Stil.GLAS_OBEN,Stil.GLAS_UNTEN,Shader.TileMode.CLAMP); kante=new LinearGradient(0,0,0,u,0x73ffffff,Stil.alpha(Stil.MINT,.55f),Shader.TileMode.CLAMP); glut=new LinearGradient(cx-bu+26*d,0,cx+bu-26*d,0,new int[]{Stil.alpha(Stil.MINT,0),Stil.MINT,Stil.alpha(Stil.MINT,0)},null,Shader.TileMode.CLAMP); leuchte.vergiss(); }
        p.setColor(0xffffffff); p.setStyle(Paint.Style.FILL); p.setShader(fuell); c.drawPath(weg,p); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.2f*d); p.setShader(kante); c.drawPath(weg,p);
        leuchte.male(c,w*31L+h,0,0,w,h,8*d,linie); p.setStrokeWidth(2.6f*d); p.setStrokeCap(Paint.Cap.ROUND); p.setShader(glut); c.drawLine(cx-bu+26*d,u,cx+bu-26*d,u,p); p.setShader(null); }
}

/** Blatt, das beim Erscheinen kurz einblendet (180 ms) und dabei von rechts oder von unten heranrueckt. Verschwinden geht sofort. Sind Animationen im System aus, entfaellt das.
 *  wechsel wird gerufen, sobald es erscheint oder verschwindet. */
final class Blatt extends LinearLayout {
    private final boolean seitlich; Runnable wechsel;
    Blatt(Context c,boolean seitlich){ super(c); this.seitlich=seitlich; }
    @Override public void setVisibility(int v){ boolean war=getVisibility()==VISIBLE; super.setVisibility(v); if(war==(v==VISIBLE)) return; animate().cancel(); float d=getResources().getDisplayMetrics().density;
        if(v==VISIBLE&&Stil.bewegt(getContext())){ setAlpha(0); if(seitlich) setTranslationX(20*d); else setTranslationY(12*d); animate().alpha(1).translationX(0).translationY(0).setDuration(Stil.T_BLATT).start(); } else { setAlpha(1); setTranslationX(0); setTranslationY(0); }
        if(wechsel!=null) wechsel.run(); }
}

/** Reihe der Reiter eines Blatts: Jeder Reiter bekommt Breite nach der Laenge seines Texts. So muss auch in Sprachen mit langen Woertern keiner unnoetig schrumpfen. */
final class Reiterleiste extends LinearLayout {
    private final Paint p=new Paint();
    Reiterleiste(Context c){ super(c); }
    @Override public void addView(View v,int index,ViewGroup.LayoutParams lp){ if(v instanceof android.widget.Button&&lp instanceof LayoutParams){ android.widget.Button b=(android.widget.Button)v; p.setTypeface(b.getTypeface()); p.setTextSize(b.getTextSize()); ((LayoutParams)lp).weight=p.measureText(b.getText().toString())+22*getResources().getDisplayMetrics().density; } super.addView(v,index,lp); }
}

/** Zwei Texte: nebeneinander (der zweite rechtsbuendig auf derselben Grundlinie), wenn beide in eine Zeile passen, sonst untereinander wie bisher. */
final class Kopfzeile extends ViewGroup {
    private final int luecke; private boolean eine;
    Kopfzeile(Context c,int luecke){ super(c); this.luecke=luecke; }
    @Override protected void onMeasure(int ws,int hs){ View a=getChildAt(0), b=getChildAt(1); int frei=MeasureSpec.makeMeasureSpec(0,MeasureSpec.UNSPECIFIED); a.measure(frei,frei); b.measure(frei,frei);
        int w=MeasureSpec.getMode(ws)==MeasureSpec.UNSPECIFIED?a.getMeasuredWidth()+luecke+b.getMeasuredWidth():MeasureSpec.getSize(ws); eine=a.getMeasuredWidth()+luecke+b.getMeasuredWidth()<=w;
        if(eine){ setMeasuredDimension(w,Math.max(a.getMeasuredHeight(),b.getMeasuredHeight())); return; }
        int voll=MeasureSpec.makeMeasureSpec(w,MeasureSpec.AT_MOST); a.measure(voll,frei); b.measure(voll,frei); setMeasuredDimension(w,a.getMeasuredHeight()+b.getMeasuredHeight()); }
    @Override protected void onLayout(boolean neu,int l,int t,int r,int u){ View a=getChildAt(0), b=getChildAt(1); int w=r-l; a.layout(0,0,a.getMeasuredWidth(),a.getMeasuredHeight());
        if(eine){ int y=Math.max(0,a.getBaseline()-b.getBaseline()); b.layout(w-b.getMeasuredWidth(),y,w,y+b.getMeasuredHeight()); } else b.layout(0,a.getMeasuredHeight(),b.getMeasuredWidth(),a.getMeasuredHeight()+b.getMeasuredHeight()); }
}

package de.mini4k.bruecke;

import android.content.Context;
import android.graphics.*;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import java.io.File;
import java.util.Locale;

/** Live-Positionskarte wie in DJI Fly: kleine Karte unten links, Antippen vergroessert sie (dann verschieb- und zoombar).
 *  Zeigt Drohne (Pfeil dreht mit dem Kurs), Startpunkt und den geflogenen Weg; im Missionsflug zusaetzlich die Solllinie.
 *  Eigene Kartendaten, aber derselbe Plattenordner wie der Planer: einmal geladene Kacheln sind draussen ohne Internet da. */
final class Minikarte extends FrameLayout implements KartenView.Gast {
    final MainActivity m; final Kartendaten daten; final KartenView karte; private final float d;
    private final Paint q=new Paint(Paint.ANTI_ALIAS_FLAG); private final Stil.Pfeil pfeil=new Stil.Pfeil(); private final Path weg=new Path(), keil=new Path(); private final float ecke;
    boolean gross=false, folgt=true; private final boolean handy; private final double zoomKlein, zoomGross=18;
    private final LinearLayout knoepfe; private final RundKnopf bEbene;

    Minikarte(MainActivity m){ super(m); this.m=m; d=getResources().getDisplayMetrics().density; handy=m.flach(); zoomKlein=handy?16.4:17;
        daten=new Kartendaten(new File(m.getFilesDir(),"karten"),()->m.ui.post(this::ladeFertig));
        karte=new KartenView(m,daten,this); karte.ebene=Kartendaten.KARTE; karte.zoom=zoomKlein; karte.knapp=true; if(handy) karte.quelleX=30;       // klein ohne Massstab und Quelle, beides steht in der grossen
        karte.beiZug=()->{ if(gross) setzeFolgt(false); };
        addView(karte,new LayoutParams(LayoutParams.MATCH_PARENT,LayoutParams.MATCH_PARENT));
        setClipToOutline(true); ecke=(handy?14:18)*d; setWillNotDraw(false);
        setOutlineProvider(new ViewOutlineProvider(){ public void getOutline(View v,android.graphics.Outline o){ o.setRoundRect(0,0,v.getWidth(),v.getHeight(),ecke); } });

        knoepfe=new LinearLayout(m); knoepfe.setOrientation(LinearLayout.VERTICAL); knoepfe.setVisibility(GONE);
        bEbene=knopf(Symbol.EBENE,"Karte oder Luftbild",v -> { karte.ebene=karte.ebene==Kartendaten.LUFT?Kartendaten.KARTE:Kartendaten.LUFT; ebeneText(); karte.invalidate(); });
        knopf(Symbol.ZIEL,"Auf Drohne zentrieren",v -> { setzeFolgt(true); zentriere(); });
        knopf(Symbol.KREUZ,"Karte verkleinern",v -> setzeGross(false));
        ebeneText(); addView(knoepfe,new LayoutParams(LayoutParams.WRAP_CONTENT,LayoutParams.WRAP_CONTENT,Gravity.TOP|Gravity.RIGHT));
    }
    private RundKnopf knopf(int sym,String t,OnClickListener l){ RundKnopf b=new RundKnopf(m,sym,t,l); b.setze(sym,"",RundKnopf.GLAS,0xffffffff); LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(46),dp(46)); p.setMargins(dp(5),dp(5),dp(5),0); knoepfe.addView(b,p); return b; }
    private void ebeneText(){ bEbene.setze(Symbol.EBENE,"",RundKnopf.GLAS,karte.ebene==Kartendaten.LUFT?Stil.MINT:0xffffffff); }
    private int dp(int v){ return (int)(v*d); }
    void ende(){ daten.ende(); }
    private void ladeFertig(){ if(getVisibility()==VISIBLE) karte.invalidate(); }

    /** Drohnenort, oder null ohne brauchbares GPS. */
    private double[] ort(){ return m.frisch(m.osdMs)&&m.sats>=6&&(m.lat!=0||m.lon!=0)?new double[]{m.lat,m.lon}:null; }
    private void zentriere(){ double[] o=ort(); if(o!=null) karte.hin(o[0],o[1],Math.max(karte.zoom,15)); }
    private void setzeFolgt(boolean f){ folgt=f; }

    void setzeGross(boolean g){ if(g==gross) return; gross=g; karte.knapp=!g; knoepfe.setVisibility(g?VISIBLE:GONE); if(g){ setzeFolgt(true); karte.zoom=Math.max(karte.zoom,zoomGross); } else karte.zoom=zoomKlein; zentriere(); m.lage(); invalidate(); }

    /** 4x/s aus frischeUI: der Karte folgen und neu zeichnen. */
    void takt(){ if(getVisibility()!=VISIBLE) return; if(folgt){ double[] o=ort(); if(o!=null) karte.hin(o[0],o[1],karte.zoom); else karte.invalidate(); } else karte.invalidate(); }

    /** Dieselbe helle Kante wie das Radar, ueber Karte und Knoepfen. */
    @Override protected void dispatchDraw(Canvas c){ super.dispatchDraw(c); q.setStyle(Paint.Style.STROKE); q.setStrokeWidth(1.2f*d); q.setColor(0x80ffffff); c.drawRoundRect(.6f*d,.6f*d,getWidth()-.6f*d,getHeight()-.6f*d,ecke-.6f*d,ecke-.6f*d,q); }

    // ---- Beruehrung: klein = Antippen vergroessert, kein Verschieben ----
    private float ax,ay; private long ad;
    @Override public boolean onInterceptTouchEvent(MotionEvent e){ return !gross; }
    @Override public boolean onTouchEvent(MotionEvent e){ if(gross) return false;
        switch(e.getActionMasked()){ case MotionEvent.ACTION_DOWN: ax=e.getX(); ay=e.getY(); ad=MainActivity.uhr(); return true;
            case MotionEvent.ACTION_UP: if(MainActivity.uhr()-ad<400&&Math.hypot(e.getX()-ax,e.getY()-ay)<12*d) setzeGross(true); return true; } return true; }

    // ---- Overlay (von KartenView.onDraw gerufen) ----
    @Override public void male(Canvas c,Paint p){ float dd=karte.d*(handy&&!gross?0.72f:1); p.setShader(null); p.setPathEffect(null);
        // geflogener Weg
        double[][] w=m.sicht.weg.zurueck(); if(w.length>1){ weg.rewind(); for(int i=0;i<w.length;i++){ float x=karte.px(w[i][1]), y=karte.py(w[i][0]); if(i==0) weg.moveTo(x,y); else weg.lineTo(x,y); } p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.2f*dd); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND); p.setColor(Stil.alpha(Stil.GUT,.6f)); c.drawPath(weg,p); }

        // Solllinie der Mission
        double[][] mp=m.missionPunkte;
        if(m.zeigeSoll&&mp!=null&&mp.length>0){ int done=Math.max(0,Math.min(mp.length,m.flieger.erreicht)); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.6f*dd); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND);
            for(int i=0;i+1<mp.length;i++){ boolean erledigt=i+1<=done; p.setColor(erledigt?Stil.alpha(Stil.BLAU,.4f):Stil.BLAU); c.drawLine(karte.px(mp[i][1]),karte.py(mp[i][0]),karte.px(mp[i+1][1]),karte.py(mp[i+1][0]),p); }
            p.setStyle(Paint.Style.FILL); for(int i=0;i<mp.length;i++){ float x=karte.px(mp[i][1]), y=karte.py(mp[i][0]); boolean erledigt=i<done; p.setColor(0xaa0b1114); c.drawCircle(x,y,3.4f*dd,p); p.setColor(erledigt?0x80ffffff:Stil.BLAU); c.drawCircle(x,y,2.4f*dd,p);
                if(i==done&&m.flieger.fliegt){ p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2f*dd); p.setColor(0xffffffff); c.drawCircle(x,y,7*dd,p); p.setStyle(Paint.Style.FILL); } } }

        // Startpunkt
        { double[] fk=m.freigabeKreis(); if(fk!=null){ float x=karte.px(fk[1]), y=karte.py(fk[0]); MainActivity.maleKreis(c,p,x,y,Math.abs(karte.px(fk[1]+fk[2]/(111320*Math.cos(Math.toRadians(fk[0]))))-x),dd); } }
        if(m.heimOk&&(m.heimLat!=0||m.heimLon!=0)){ float x=karte.px(m.heimLon), y=karte.py(m.heimLat); p.setStyle(Paint.Style.FILL); p.setColor(0xaa0b1114); c.drawCircle(x,y,10*dd,p); Stil.heim(c,p,x,y,8.5f*dd); }

        // Drohne: dasselbe Zeichen wie im Radar, davor das Blickfeld
        double[] o=ort(); if(o!=null){ float x=karte.px(m.lon), y=karte.py(m.lat); boolean kurs=!Double.isNaN(m.kurs);
            if(kurs){ c.save(); c.rotate((float)m.kurs,x,y); keil.rewind(); keil.moveTo(x,y); keil.lineTo(x-24*dd,y-34*dd); keil.lineTo(x+24*dd,y-34*dd); keil.close(); p.setStyle(Paint.Style.FILL); p.setColor(Stil.alpha(Stil.GUT,.30f)); c.drawPath(keil,p); c.restore(); pfeil.male(c,p,x,y,(float)m.kurs,.8f*dd); }
            else { p.setStyle(Paint.Style.FILL); p.setColor(0xffffffff); c.drawCircle(x,y,7.5f*dd,p); p.setColor(Stil.BLAU); c.drawCircle(x,y,5.8f*dd,p); } }

        // Norden ist oben
        p.setStyle(Paint.Style.FILL); p.setColor(0x990b1114); float nx=14*dd, ny=14*dd; c.drawCircle(nx,ny,9.5f*dd,p); p.setColor(0xffffffff); p.setTypeface(Schrift.STARK); p.setTextSize(11*dd); p.setTextAlign(Paint.Align.CENTER); c.drawText("N",nx,ny+4*dd,p);
    }
    @Override public void tipp(double la,double lo){}
    @Override public int griff(float x,float y){ return -1; }
    @Override public void zieh(int g,double la,double lo){}
    @Override public void los(){}
}

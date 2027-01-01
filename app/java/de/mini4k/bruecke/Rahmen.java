package de.mini4k.bruecke;

import android.graphics.*;
import android.view.MotionEvent;
import android.view.View;
import java.util.List;

/** Rahmen ueber dem Livebild. Tippen waehlt ein erkanntes Objekt, Aufziehen eines Rahmens waehlt auch Unbekanntes.
 *  Das Ziel traegt gruene Eckwinkel und ein Schild mit Name und Abstand daneben; ist die App unsicher, wird beides gelb. */
final class Rahmen extends View {
    static final int GRUEN=Stil.GUT, GELB=Stil.WARN, ROT=Stil.WARN; private final MainActivity m; private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG); private final float d; private float x0,y0,x1,y1; private boolean zieht=false; private final DashPathEffect strich; private final Path weg=new Path();
    Rahmen(MainActivity m){ super(m); this.m=m; d=getResources().getDisplayMetrics().density; strich=new DashPathEffect(new float[]{8*d,6*d},0); Schrift.ziffern(p); Sprache.sag(this,"Livebild: Ziel antippen oder Rahmen aufziehen"); }
    @Override public boolean onTouchEvent(MotionEvent e){ Sehen s=m.sicht.sehen; if(!m.sicht.an||s==null||m.joyStrom&&!m.spot) return false; float x=Math.max(0,Math.min(getWidth(),e.getX())), y=Math.max(0,Math.min(getHeight(),e.getY())); int a=e.getActionMasked();
        if(a==MotionEvent.ACTION_DOWN){ x0=x1=x; y0=y1=y; zieht=true; } else if(a==MotionEvent.ACTION_MOVE&&zieht){ x1=x; y1=y; } else if(a==MotionEvent.ACTION_POINTER_DOWN||a==MotionEvent.ACTION_CANCEL) zieht=false;
        else if(a==MotionEvent.ACTION_UP&&zieht){ zieht=false; float w=getWidth(),h=getHeight(), bw=Math.abs(x-x0), bh=Math.abs(y-y0); if(bw<14*d&&bh<14*d) s.waehle(x0/w,y0/h,0,0); else if(bw>=16*d&&bh>=16*d) s.waehle(Math.min(x,x0)/w,Math.min(y,y0)/h,bw/w,bh/h); else m.sys("Rahmen zu klein"); }
        invalidate(); return true; }
    @Override protected void onDraw(Canvas c){ Sicht si=m.sicht; Sehen s=si.sehen; if(!si.an||s==null||m.joyStrom&&!m.spot) return; float W=getWidth(), H=getHeight(); long jetzt=MainActivity.uhr(); int zu=s.spuren.zustand(); Spuren.Spur ziel=s.spuren.ziel(); Verfolger v=si.verfolger(); p.setShader(null);
        if(jetzt-m.livebild.letztesMs<1500) for(Spuren.Spur q:s.spuren.sichtbar(s.letztesBild)) if(q!=ziel){ kasten(c,q,W,H,zu==Spuren.UNSICHER?GELB:0xe6ffffff,1.6f*d,false); schild(c,Sprache.t(Fund.NAME[q.art]+" "+q.nr),q,W,H,0xb30b1114,0xffffffff,false); }
        if(ziel!=null){ int f=zu==Spuren.VERFOLGT?GRUEN:GELB; kasten(c,ziel,W,H,f,2.6f*d,true); double ab=v!=null?v.abstand:0; schild(c,Sprache.t(Fund.NAME[ziel.art]+" "+ziel.nr)+(ab>0?" · "+Sprache.z(Math.round(ab)+" m"):""),ziel,W,H,f,f==GRUEN?Stil.AUF_GRUEN:Stil.AUF_GELB,true); }
        else if(zu==Spuren.SUCHT||zu==Spuren.UNSICHER){ float[] q=s.spuren.erwartet(); if(q[0]>0&&q[0]<1&&q[1]>0&&q[1]<1){ p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2*d); p.setColor(GELB); p.setPathEffect(strich); float w=Math.max(24*d,q[2]*W), h=Math.max(24*d,q[3]*H); c.drawRoundRect(q[0]*W-w/2,q[1]*H-h/2,q[0]*W+w/2,q[1]*H+h/2,8*d,8*d,p); p.setPathEffect(null); } }
        if(zieht&&(Math.abs(x1-x0)>6*d||Math.abs(y1-y0)>6*d)){ p.setStyle(Paint.Style.FILL); p.setColor(Stil.alpha(Stil.MINT,.16f)); c.drawRoundRect(Math.min(x0,x1),Math.min(y0,y1),Math.max(x0,x1),Math.max(y0,y1),4*d,4*d,p); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2*d); p.setColor(Stil.MINT); c.drawRoundRect(Math.min(x0,x1),Math.min(y0,y1),Math.max(x0,x1),Math.max(y0,y1),4*d,4*d,p); } }
    /** Nur die Ecken: verdeckt vom Objekt so wenig wie moeglich. */
    private void kasten(Canvas c,Spuren.Spur q,float W,float H,int f,float b,boolean dick){ float x1=(q.x-q.w/2)*W, y1=(q.y-q.h/2)*H, x2=(q.x+q.w/2)*W, y2=(q.y+q.h/2)*H, l=Math.max(6*d,Math.min(dick?22*d:14*d,Math.min(x2-x1,y2-y1)*0.3f)); p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND);
        weg.rewind(); ecke(x1,y1,l,l); ecke(x2,y1,-l,l); ecke(x1,y2,l,-l); ecke(x2,y2,-l,-l); p.setStrokeWidth(b+2.4f*d); p.setColor(0x66000000); c.drawPath(weg,p); p.setStrokeWidth(b); p.setColor(f); c.drawPath(weg,p); }
    private void ecke(float x,float y,float a,float b){ weg.moveTo(x+a,y); weg.lineTo(x,y); weg.lineTo(x,y+b); }
    /** Schild rechts neben dem Rahmen; ist dort kein Platz, links davon, sonst darueber. */
    private void schild(Canvas c,String t,Spuren.Spur q,float W,float H,int grund,int schrift,boolean ziel){ p.setTypeface(ziel?Schrift.STARK:Schrift.FETT); p.setTextSize((ziel?12.5f:11.5f)*d); p.setTextAlign(Paint.Align.LEFT); float b=p.measureText(t)+18*d, h=(ziel?24:20)*d, x1=(q.x-q.w/2)*W, x2=(q.x+q.w/2)*W, y=q.y*H-h/2, x=x2+8*d;
        if(!ziel){ x=Math.max(2*d,Math.min(getWidth()-b-2*d,x1)); y=(q.y-q.h/2)*H-h-5*d; if(y<54*d) y=(q.y+q.h/2)*H+5*d; } else if(x+b>getWidth()-2*d){ x=x1-8*d-b; if(x<2*d){ x=Math.max(2*d,Math.min(getWidth()-b-2*d,x1)); y=(q.y-q.h/2)*H-h-6*d; if(y<54*d) y=(q.y+q.h/2)*H+6*d; } }
        y=Math.max(54*d,Math.min(getHeight()-h-2*d,y)); p.setStyle(Paint.Style.FILL); p.setColor(grund); c.drawRoundRect(x,y,x+b,y+h,h/2,h/2,p); p.setColor(schrift); c.drawText(t,x+9*d,y+h/2+(ziel?4.5f:4.1f)*d,p); }
}

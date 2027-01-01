package de.mini4k.bruecke;

import android.graphics.*;

/** Eigene Liniensymbole auf einem 24er-Raster. Jede Form wird einmal gebaut und dann nur noch gezeichnet. */
final class Symbol {
    static final int START=1, LANDEN=2, STICK=3, ROUTE=4, ZU=5, OFFEN=6, MEHR=7, KREUZ=8, FOTO=9, VIDEO=10, REIHE=11, FUNK=12, SOFORT=13, EBENE=14, ZIEL=15, SICHERN=16, FOLGEN=17, MESSEN=18;
    /** Seit 6.0: unser Zeichen (vier Rotoren), Zahnrad, Pfeile fuer Steigen, Sinken und Fahrt, Gelaende. */ static final int MARKE=19, RAD=20, HOCH=21, RUNTER=22, VOR=23, BERG=24; /** Ansicht: nur das Bild, knapp, alles. Das Zeichen zeigt einen Schirm mit entsprechend viel darauf. */ static final int SCHIRM0=25, SCHIRM1=26, SCHIRM2=27;
    private static final int ZAHL=28; private static final Path[] LINIE=new Path[ZAHL], VOLL=new Path[ZAHL];
    static void male(Canvas c,Paint p,int sym,float x,float y,float s,int col){ male(c,p,sym,x,y,s,col,1.9f); }
    /** x, y = Mitte, s = Kantenlaenge in Bildpunkten, breite = Strichstaerke im 24er-Raster. */
    static void male(Canvas c,Paint p,int sym,float x,float y,float s,int col,float breite){ if(sym<=0||sym>=ZAHL) return; if(LINIE[sym]==null) baue(sym);
        c.save(); c.translate(x-s/2,y-s/2); c.scale(s/24,s/24);
        p.setShader(null); p.setPathEffect(null); p.setColor(col); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(breite); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND);
        c.drawPath(LINIE[sym],p); if(VOLL[sym]!=null){ p.setStyle(Paint.Style.FILL); c.drawPath(VOLL[sym],p); }
        c.restore(); }
    private static synchronized void baue(int sym){ Path l=new Path(), v=null;
        switch(sym){
            case START: zug(l,5,20.5f,19,20.5f); zug(l,12,16,12,3.5f); zug(l,7,8.5f,12,3.5f,17,8.5f); break;
            case LANDEN: zug(l,5,20.5f,19,20.5f); zug(l,12,3.5f,12,16); zug(l,7,11,12,16,17,11); break;
            case SOFORT: zug(l,5,21,19,21); zug(l,7,4,12,9,17,4); zug(l,7,11,12,16,17,11); break;
            case STICK: zug(l,9,4.6f,12,1.8f,15,4.6f); zug(l,9,19.4f,12,22.2f,15,19.4f); zug(l,4.6f,9,1.8f,12,4.6f,15); zug(l,19.4f,9,22.2f,12,19.4f,15); v=new Path(); v.addCircle(12,12,4.8f,Path.Direction.CW); break;
            case ROUTE: l.addCircle(4.8f,18,2.3f,Path.Direction.CW); l.addCircle(19.2f,6,2.3f,Path.Direction.CW); l.moveTo(7.5f,18); l.lineTo(16,18); l.cubicTo(20.5f,18,20.5f,12,16,12); l.lineTo(8,12); l.cubicTo(3.5f,12,3.5f,6,8,6); l.lineTo(16.5f,6); break;
            case ZU: case OFFEN: l.addRoundRect(new RectF(4.5f,11,19.5f,21),2.5f,2.5f,Path.Direction.CW); l.moveTo(8,11); l.lineTo(8,7.5f); l.cubicTo(8,2,16,2,16,sym==ZU?7.5f:6.5f); if(sym==ZU) l.lineTo(16,11); break;
            case EBENE: zug(l,12,3,21,8,12,13,3,8,12,3); zug(l,3,12.2f,12,17.2f,21,12.2f); zug(l,3,16.4f,12,21.4f,21,16.4f); break;
            case ZIEL: l.addCircle(12,12,6.5f,Path.Direction.CW); zug(l,12,2,12,5.5f); zug(l,12,18.5f,12,22); zug(l,2,12,5.5f,12); zug(l,18.5f,12,22,12); v=new Path(); v.addCircle(12,12,2.2f,Path.Direction.CW); break;
            case SICHERN: zug(l,12,3,12,15); zug(l,7,10,12,15,17,10); zug(l,4,16.5f,4,20.5f,20,20.5f,20,16.5f); break;
            case FOLGEN: zug(l,3,7.5f,3,3,7.5f,3); zug(l,16.5f,3,21,3,21,7.5f); zug(l,3,16.5f,3,21,7.5f,21); zug(l,16.5f,21,21,21,21,16.5f); l.addCircle(12,8.6f,2.3f,Path.Direction.CW); zug(l,8.2f,17.5f,8.2f,15.2f,9.8f,13.6f,14.2f,13.6f,15.8f,15.2f,15.8f,17.5f); break;
            case MESSEN: zug(l,2.5f,12,6.5f,12,9,5,13,19.5f,16,9,17.5f,12,21.5f,12); break;
            case MEHR: v=new Path(); for(int i=0;i<3;i++) v.addCircle(5+7*i,12,1.9f,Path.Direction.CW); break;
            case KREUZ: zug(l,6,6,18,18); zug(l,18,6,6,18); break;
            case FOTO: l.addRoundRect(new RectF(2.5f,7,21.5f,20),2.5f,2.5f,Path.Direction.CW); l.addCircle(12,13.4f,3.8f,Path.Direction.CW); zug(l,8,7,9.7f,4,14.3f,4,16,7); break;
            case VIDEO: l.addRoundRect(new RectF(2.5f,6.5f,15.5f,17.5f),2.5f,2.5f,Path.Direction.CW); zug(l,15.5f,10.5f,21.5f,7.5f,21.5f,16.5f,15.5f,13.5f); break;
            case REIHE: l.addRoundRect(new RectF(7.5f,3,21,16.5f),2.5f,2.5f,Path.Direction.CW); zug(l,3,8,3,21,16,21); break;
            case FUNK: l.addRoundRect(new RectF(3,9.5f,21,19.5f),3.5f,3.5f,Path.Direction.CW); l.addCircle(8,14.5f,1.6f,Path.Direction.CW); l.addCircle(16,14.5f,1.6f,Path.Direction.CW); zug(l,8,9.5f,6,4); zug(l,16,9.5f,18,4); break;
            case MARKE: zug(l,7.6f,7.6f,10,10); zug(l,16.4f,7.6f,14,10); zug(l,7.6f,16.4f,10,14); zug(l,16.4f,16.4f,14,14); l.addRoundRect(new RectF(9.4f,9.4f,14.6f,14.6f),1.6f,1.6f,Path.Direction.CW); for(int i=0;i<4;i++) l.addCircle(i%2==0?5.4f:18.6f,i<2?5.4f:18.6f,3,Path.Direction.CW); break;
            case RAD: { float r=10.3f; double[][] z={{-.30,.76},{-.19,1},{.19,1},{.30,.76}}; for(int i=0;i<8;i++){ double a=i*Math.PI/4; for(double[] q:z){ float x=(float)(12+r*q[1]*Math.cos(a+q[0])), y=(float)(12+r*q[1]*Math.sin(a+q[0])); if(i==0&&q==z[0]) l.moveTo(x,y); else l.lineTo(x,y); } } l.close(); l.addCircle(12,12,r*.34f,Path.Direction.CW); break; }
            case HOCH: zug(l,12,20,12,4); zug(l,6.5f,9.5f,12,4,17.5f,9.5f); break;
            case RUNTER: zug(l,12,4,12,20); zug(l,6.5f,14.5f,12,20,17.5f,14.5f); break;
            case VOR: zug(l,4,12,20,12); zug(l,14.5f,6.5f,20,12,14.5f,17.5f); break;
            case SCHIRM0: case SCHIRM1: case SCHIRM2: l.addRoundRect(new RectF(2.5f,4.5f,21.5f,19.5f),3,3,Path.Direction.CW); if(sym!=SCHIRM0){ zug(l,6,8.5f,18,8.5f); zug(l,6,15.5f,10,15.5f); } if(sym==SCHIRM2){ zug(l,13.5f,15.5f,18,15.5f); zug(l,12,11,12,13); } break;
            case BERG: zug(l,2.5f,19,9,7.5f,13,14,15.5f,10.5f,21.5f,19,2.5f,19); break;
        }
        VOLL[sym]=v; LINIE[sym]=l; }
    private static void zug(Path q,float... k){ q.moveTo(k[0],k[1]); for(int i=2;i<k.length;i+=2) q.lineTo(k[i],k[i+1]); }
}

package de.mini4k.bruecke;

import ai.onnxruntime.*;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Objekterkennung ohne Netz: NanoDet-Plus-m (Apache 2.0, COCO) ueber ONNX Runtime (MIT). Laeuft auf PC und Android gleich. Nur aus einem Thread benutzen. */
final class Erkenner implements Rechenwahl.Rechner {
    final int W,H; private final OrtSession s; private final OrtEnvironment env; private final FloatBuffer ein; private final float[] zeile; private final OnnxTensor te, ta; private final FloatBuffer aus; private final float[] a; private final int[] s1,s2;
    /** COCO-Klasse -> unsere Art, -1 = egal */
    private static final int[] ART=new int[80]; static { java.util.Arrays.fill(ART,-1); ART[0]=Fund.PERSON; ART[1]=ART[3]=Fund.RAD; ART[2]=ART[5]=ART[7]=Fund.AUTO; for(int i=14;i<=23;i++) ART[i]=Fund.TIER; }
    volatile long letzteMs=0; static boolean xnn=false;
    /** Seit 6.3: derselbe Rechengang auf dem Grafikchip, wenn er dort richtig und schneller laeuft (siehe Rechenwahl). */
    private final Rechenwahl wahl=new Rechenwahl(); private volatile Rechenwahl.Netz grafik; private volatile boolean flug=false; private FloatBuffer aus2; private float[] a2;
    public Rechenwahl wahl(){ return wahl; } public void imFlug(boolean f){ flug=f; }
    public void grafik(Rechenwahl.Netz n){ if(aus2==null){ aus2=ByteBuffer.allocateDirect(4*a.length).order(ByteOrder.nativeOrder()).asFloatBuffer(); a2=new float[a.length]; } grafik=n; wahl.bereit(); }
    /** Das Netz rechnen; das Ergebnis steht danach in aus. Rechnen beide, gilt der Prozessor. */
    private void rechne() throws OrtException { Rechenwahl.Netz g=grafik; int p=g==null?Rechenwahl.NUR_CPU:wahl.plan(flug);
        if(p==Rechenwahl.NUR_GPU){ long t0=System.nanoTime(); int r; try{ ein.rewind(); aus.clear(); r=g.rechne(ein,aus); }catch(Throwable e){ r=-99; } if(r==0){ wahl.gpuAllein((System.nanoTime()-t0)/1e6); return; } wahl.fehler("Rechnen "+r); p=Rechenwahl.NUR_CPU; }
        long t0=System.nanoTime(); s.run(Collections.singletonMap("data",te),Collections.singletonMap(ergebnis,ta)).close(); if(p==Rechenwahl.NUR_CPU){ if(g!=null) wahl.cpuAllein((System.nanoTime()-t0)/1e6); return; }
        int r; try{ ein.rewind(); aus2.clear(); r=g.rechne(ein,aus2); }catch(Throwable e){ r=-99; } if(r!=0){ wahl.fehler("Rechnen "+r); return; }
        aus.rewind(); aus.get(a); aus2.rewind(); aus2.get(a2); double dk=0, dr=0; for(int i=0;i<a.length;i+=112){ float m1=0, m2=0; for(int k=0;k<80;k++){ float x=a[i+k], y=a2[i+k]; double d=Math.abs(x-y); if(d!=d) d=1e9; if(d>dk) dk=d; if(x>m1) m1=x; if(y>m2) m2=y; }
            if(m1>0.1f||m2>0.1f) for(int q=0;q<4;q++){ double d=Math.abs(kante(a,i+80+q*8)-kante(a2,i+80+q*8)); if(d!=d) d=1e9; if(d>dr) dr=d; } } wahl.doppelt(dk,dr); }
    /** Abstand einer Rahmenkante vom Zellpunkt in Rasterschritten (0..7), so wie finde ihn aus den acht rohen Werten bildet. */
    private static double kante(float[] v,int o){ float m=-1e9f; for(int j=0;j<8;j++) m=Math.max(m,v[o+j]); double s=0, w=0; for(int j=0;j<8;j++){ double e=Math.exp(v[o+j]-m); s+=e; w+=e*j; } return w/s; }

    Erkenner(byte[] modell,int w,int h,int kerne) throws OrtException { W=w; H=h; env=OrtEnvironment.getEnvironment(); OrtSession.SessionOptions o=new OrtSession.SessionOptions(); o.setIntraOpNumThreads(kerne); o.setInterOpNumThreads(1); o.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT); try{ o.addConfigEntry("session.intra_op.allow_spinning","0"); }catch(Throwable e){} if(xnn) try{ o.setIntraOpNumThreads(1); o.addXnnpack(Collections.singletonMap("intra_op_num_threads",""+kerne)); }catch(Throwable e){ o.setIntraOpNumThreads(kerne); } s=env.createSession(modell,o); ein=ByteBuffer.allocateDirect(4*3*w*h).order(ByteOrder.nativeOrder()).asFloatBuffer(); zeile=new float[3*w*h]; te=OnnxTensor.createTensor(env,ein,new long[]{1,3,h,w}); int n=0; for(int st:STUFEN) n+=((w+st-1)/st)*((h+st-1)/st); a=new float[112*n]; aus=ByteBuffer.allocateDirect(4*a.length).order(ByteOrder.nativeOrder()).asFloatBuffer(); ta=OnnxTensor.createTensor(env,aus,new long[]{1,n,112}); ergebnis=s.getOutputNames().iterator().next(); s1=new int[w]; s2=new int[w]; }
    private final String ergebnis; private static final int[] STUFEN={8,16,32,64};
    /** Farbsumme aus vier Bildpunkten (0..1020) auf den Wertebereich des Modells, einmal vorgerechnet. */
    private static final float[] TB=new float[1021], TG=new float[1021], TR=new float[1021]; static { for(int i=0;i<1021;i++){ TB[i]=(i*0.25f-103.53f)/57.375f; TG[i]=(i*0.25f-116.28f)/57.12f; TR[i]=(i*0.25f-123.675f)/58.395f; } }
    void zu(){ try{ te.close(); ta.close(); s.close(); }catch(Exception e){} }

    /** px = ARGB, bw x bh. teil = untersuchter Ausschnitt {x,y,w,h} als Anteil oder null fuer alles. Rahmen im Ergebnis immer bezogen auf das ganze Bild. */
    List<Fund> finde(int[] px,int bw,int bh,float[] teil,float schwelle,boolean[] arten) throws OrtException {
        long t0=System.nanoTime(); float ax=teil==null?0:teil[0]*bw, ay=teil==null?0:teil[1]*bh, aw=teil==null?bw:teil[2]*bw, ah=teil==null?bh:teil[3]*bh, f=Math.max(aw/W,ah/H); int nw=Math.min(W,Math.round(aw/f)), nh=Math.min(H,Math.round(ah/f)), n=W*H; float[] z=zeile;
        java.util.Arrays.fill(z,0,n,-1.80f); java.util.Arrays.fill(z,n,2*n,-2.03f); java.util.Arrays.fill(z,2*n,3*n,-2.11f); boolean fein=f>1.3f; int[] s1=this.s1, s2=this.s2; for(int x=0;x<nw;x++){ float p=ax+(x+0.5f)*f; s1[x]=grenz((int)(fein?p-f/4:p),bw); s2[x]=grenz((int)(p+f/4),bw); }
        for(int y=0;y<nh;y++){ float q=ay+(y+0.5f)*f; int y1=grenz((int)(q-(fein?f/4:0)),bh)*bw, y2=grenz((int)(q+(fein?f/4:0)),bh)*bw, i=y*W; for(int x=0;x<nw;x++,i++){ int r,g,b; if(fein){ int x1=s1[x], x2=s2[x], a1=px[y1+x1],a2=px[y1+x2],a3=px[y2+x1],a4=px[y2+x2]; r=((a1>>16&255)+(a2>>16&255)+(a3>>16&255)+(a4>>16&255)); g=((a1>>8&255)+(a2>>8&255)+(a3>>8&255)+(a4>>8&255)); b=((a1&255)+(a2&255)+(a3&255)+(a4&255)); } else { int a=px[y1+s1[x]]; r=(a>>16&255)*4; g=(a>>8&255)*4; b=(a&255)*4; } z[i]=TB[b]; z[i+n]=TG[g]; z[i+2*n]=TR[r]; } }
        ein.clear(); ein.put(z); ein.rewind(); rechne(); aus.rewind(); aus.get(this.a); float[] a=this.a;
        List<Fund> roh=new ArrayList<>(); int p=0; for(int st:STUFEN){ int gw=(W+st-1)/st, gh=(H+st-1)/st; for(int y=0;y<gh;y++) for(int x=0;x<gw;x++,p+=112){ int k=-1; float b=schwelle; for(int c=0;c<24;c++) if(ART[c]>=0&&arten[ART[c]]){ float v=a[p+c]; if(v>b){ b=v; k=c; } } if(k<0) continue; float[] d=new float[4]; for(int i=0;i<4;i++){ float m=-1e9f, sum=0, w=0; for(int j=0;j<8;j++) m=Math.max(m,a[p+80+i*8+j]); for(int j=0;j<8;j++){ float v=(float)Math.exp(a[p+80+i*8+j]-m); sum+=v; w+=v*j; } d[i]=w/sum*st; }
            float x1=Math.max(0,x*st-d[0]), y1=Math.max(0,y*st-d[1]), x2=Math.min(nw,x*st+d[2]), y2=Math.min(nh,y*st+d[3]); if(x2-x1<2||y2-y1<2) continue; roh.add(new Fund(ART[k],b,(ax+(x1+x2)/2*f)/bw,(ay+(y1+y2)/2*f)/bh,(x2-x1)*f/bw,(y2-y1)*f/bh)); } }
        Collections.sort(roh,(u,v)->Float.compare(v.guete,u.guete)); List<Fund> gut=new ArrayList<>(); for(Fund q:roh){ boolean neu=true; for(Fund g:gut) if(g.art!=q.art&&Fund.iou(g.x,g.y,g.w,g.h,q.x,q.y,q.w,q.h)>(g.art+q.art==1?0.7f:0.4f) /* Fahrer auf dem Rad sind zwei, Hund und Person im selben Rahmen einer */){ neu=false; break; } else if(g.art==q.art&&(Fund.iou(g.x,g.y,g.w,g.h,q.x,q.y,q.w,q.h)>0.55f||drin(g,q)>0.85f)){ neu=false; break; } if(neu){ gut.add(q); if(gut.size()>=40) break; } }
        for(Fund q:gut) q.merkmal=farben(px,bw,bh,q.x,q.y,q.w,q.h); letzteMs=(System.nanoTime()-t0)/1000000; return gut; }
    private static int grenz(int v,int n){ return v<0?0:v>=n?n-1:v; }
    /** Anteil der kleineren Flaeche, der in der anderen liegt (Rumpf in der ganzen Person ist kein zweiter Mensch). */
    private static float drin(Fund a,Fund b){ float w=Math.min(a.x+a.w/2,b.x+b.w/2)-Math.max(a.x-a.w/2,b.x-b.w/2), h=Math.min(a.y+a.h/2,b.y+b.h/2)-Math.max(a.y-a.h/2,b.y-b.h/2); if(w<=0||h<=0||b.w*b.h>0.7f*a.w*a.h&&b.w*b.h<1.4f*a.w*a.h) return 0; return w*h/Math.min(a.w*a.h,b.w*b.h); }

    /** Farbverteilung der oberen und unteren Haelfte (Oberteil, Hose), aus der Mitte des Rahmens: je 20 Farbtoene/Helligkeiten + 4 Graustufen. */
    static float[] farben(int[] px,int bw,int bh,float x,float y,float w,float h){ float[] m=new float[48]; int nx=12, ny=24; double ges=0;
        for(int j=0;j<ny;j++){ float v=0.10f+0.80f*j/(ny-1); int py=grenz((int)((y-h/2+v*h)*bh),bh)*bw, teil=v<0.52f?0:24; for(int i=0;i<nx;i++){ float u=0.28f+0.44f*i/(nx-1); int c=px[py+grenz((int)((x-w/2+u*w)*bw),bw)]; int r=c>>16&255,g=c>>8&255,b=c&255, ma=Math.max(r,Math.max(g,b)), mi=Math.min(r,Math.min(g,b)); float s=ma==0?0:(ma-mi)/(float)ma, k=1-Math.abs(u-0.5f)*1.6f; if(ma-mi<14) s=0; float bunt=Math.max(0,Math.min(1,(s-0.12f)/0.16f)); if(bunt>0){ float d=ma-mi, t=ma==r?((g-b)/d+6)%6:ma==g?(b-r)/d+2:(r-g)/d+4; float p=t/6*10; int a=(int)p%10, z=(a+1)%10; float f=p-(int)p, hell=Math.max(0,Math.min(1,(ma-70)/80f)); m[teil+a]+=k*bunt*(1-f)*hell; m[teil+z]+=k*bunt*f*hell; m[teil+10+a]+=k*bunt*(1-f)*(1-hell); m[teil+10+z]+=k*bunt*f*(1-hell); } if(bunt<1){ float p=Math.min(2.999f,ma/85f); int a=(int)p; float f=p-a; m[teil+20+a]+=k*(1-bunt)*(1-f); m[teil+21+a]+=k*(1-bunt)*f; } ges+=k; } }
        for(int i=0;i<48;i++) m[i]/=ges; return m; }
}

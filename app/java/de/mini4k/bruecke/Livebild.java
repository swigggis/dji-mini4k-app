package de.mini4k.bruecke;

import android.media.MediaCodec;
import android.media.MediaFormat;
import android.view.Surface;
import java.nio.ByteBuffer;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/** Hardware-Decoder fuer das Livebild. Laeuft in eigenem Thread, damit Steuerung und Telemetrie nie auf das Bild warten. */
final class Livebild {
    private final ArrayBlockingQueue<BildTeiler.Bild> q=new ArrayBlockingQueue<>(45);
    private volatile Thread th; volatile int bilder=0, verworfen=0, neustarts=0; /** Ankunft des zuletzt gezeigten Bildes in der App: Danach richtet sich die Verfolgung, auch wenn der Decoder im Rueckstand ist. */ volatile long letztesAn=0; volatile long letztesMs=0; /** Zeit im Decoder in ms, gleitend */ volatile double decMs=0;

    private final Object neu=new Object();
    /** Schlaeft, bis ein anderes Bild als das mit der Nummer alt gezeigt wurde, hoechstens ms. Liefert die Nummer des juengsten Bildes. */
    int warte(int alt,long ms) throws InterruptedException { synchronized(neu){ if(bilder==alt) neu.wait(ms); return bilder; } }
    void bild(BildTeiler.Bild b){ b.an=MainActivity.uhr(); Rekorder.zahlen('V',b.daten.length,b.schluessel?1:0,q.size()); if(th!=null && !q.offer(b)){ verworfen++; q.poll(); q.offer(b); } }
    synchronized void start(Surface s){ stopp(); q.clear(); Thread t=new Thread(()->lauf(s),"livebild"); th=t; t.start(); }
    synchronized void stopp(){ Thread t=th; th=null; if(t!=null){ t.interrupt(); try{ t.join(800); }catch(InterruptedException e){} } }

    /** Erwartete Bildgroesse fuer den Decoder, je Drohne (seit 5.5); was wirklich kommt, steht in echt. */ volatile int breite=1280, hoehe=720; volatile String echt="1280 × 720";
    /** Laeuft das Geraet mit den schnellen Einstellungen nicht an, geht es ohne sie weiter. */
    private volatile boolean einfach=false;
    /** H.265 lief mit dem Hardware-Decoder nicht an: Software-Decoder versuchen (wechselt bei jedem Fehlstart). */
    private volatile boolean weich=false;
    /** Der Decoder meldet sich selbst, sobald ein Eingangsplatz frei oder ein Bild fertig ist: Es wird nirgends im Takt nachgefragt. */
    private void lauf(Surface s){ android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_DISPLAY); long pts=0; BildTeiler.Bild b=null;
        // 30 Bilder/s laesst Android sonst mit halbem Schirmtakt laufen: Jedes fertige Bild wartet dann bis zu einem Bildabstand laenger (gemessen 48 statt 24 ms).
        if(android.os.Build.VERSION.SDK_INT>=30) try{ s.setFrameRate(60f,Surface.FRAME_RATE_COMPATIBILITY_DEFAULT); }catch(Exception e){}
        android.os.HandlerThread ht=new android.os.HandlerThread("livebild-aus",android.os.Process.THREAD_PRIORITY_DISPLAY); ht.start(); android.os.Handler h=new android.os.Handler(ht.getLooper());
        while(th==Thread.currentThread()){
            MediaCodec c=null; final Lauf l=new Lauf(); boolean schnell=!einfach;
            try { while(b==null||!b.schluessel) b=q.take();
                final boolean avc=b.h264; String art=avc?"video/avc":"video/hevc"; byte[] vor=b.vorspann;
                final boolean sw=!avc&&weich;                 // H.265 ohne Schluesselbild: Manche Hardware-Decoder (MediaTek) liefern dann nie ein Bild, der Software-Decoder vielleicht schon
                if(sw) for(String n:new String[]{"c2.android.hevc.decoder","OMX.google.hevc.decoder"}) try{ c=MediaCodec.createByCodecName(n); break; }catch(Exception e){ c=null; }
                if(c==null) c=MediaCodec.createDecoderByType(art);
                MediaFormat f=MediaFormat.createVideoFormat(art,breite,hoehe); f.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE,1<<20);
                if(schnell){ if(android.os.Build.VERSION.SDK_INT>=30) f.setInteger("low-latency",1); f.setInteger(MediaFormat.KEY_PRIORITY,0); f.setInteger(MediaFormat.KEY_OPERATING_RATE,240); }   // hoeherer Takt: 16 -> 9 ms je Bild
                c.setCallback(l,h); c.configure(f,s,null,0); c.start(); Protokoll.i(MainActivity.TAG,"LIVEBILD Decoder "+c.getName()+(schnell?"":" (einfach)")); l.seit=MainActivity.uhr();
                while(th==Thread.currentThread()&&l.fehler==null){
                    if(b!=null&&b.h264!=avc) break;                 // Drohne hat das Videoformat gewechselt: Decoder neu
                    if(b!=null){ Integer i=l.frei.poll(200,TimeUnit.MILLISECONDS);
                        if(i!=null){ ByteBuffer z=c.getInputBuffer(i); z.clear(); byte[] d=vor!=null?vor:b.daten; int n=Math.min(z.remaining(),d.length); z.put(d,0,n);
                            pts=Math.max(pts+1,b.an*1000); if(vor==null) l.offen.incrementAndGet(); c.queueInputBuffer(i,0,n,pts,0); if(vor!=null) vor=null; else b=null; } }
                    long warte=avc?2000:sw?5000:12000; int stau=avc?60:sw?150:400;   // H.265 (nach DJI Fly) laeuft als GDR ohne IDR: dem Decoder mehr Zeit zur schrittweisen Auffrischung geben, statt gleich neu zu starten
                    if(MainActivity.uhr()-l.seit>warte&&(l.offen.get()>stau||avc&&b!=null&&l.offen.get()>0)){ neustarts++; if(!l.lief){ einfach=true; if(!avc) weich=!weich; } Protokoll.i(MainActivity.TAG,"LIVEBILD Decoder liefert nichts, Neustart "+neustarts+(!avc&&!l.lief?(weich?", weiter mit Software-Decoder":", weiter mit Hardware-Decoder"):"")); b=null; break; }
                    if(b==null) b=q.poll(200,TimeUnit.MILLISECONDS);
                }
                if(l.fehler!=null) throw l.fehler;
            } catch(InterruptedException e){ } catch(Exception e){ Protokoll.i(MainActivity.TAG,"LIVEBILD Fehler "+e); if(!l.lief) einfach=true; b=null; try{ Thread.sleep(300); }catch(InterruptedException x){} }
            finally { l.zu=true; if(c!=null){ try{ c.stop(); }catch(Exception e){} c.release(); } }
        }
        ht.quitSafely();
    }

    /** Rueckrufe eines Decoderlaufs, im eigenen Thread: Ein fertiges Bild geht sofort auf den Schirm. Mit Zeitstempel darf die Anzeige Veraltetes auslassen. */
    private final class Lauf extends MediaCodec.Callback {
        final LinkedBlockingQueue<Integer> frei=new LinkedBlockingQueue<>(); final AtomicInteger offen=new AtomicInteger(); volatile long seit; volatile Exception fehler; volatile boolean zu, lief;
        @Override public void onInputBufferAvailable(MediaCodec c,int i){ frei.add(i); }
        @Override public void onOutputBufferAvailable(MediaCodec c,int o,MediaCodec.BufferInfo bi){ if(zu) return;
            try{ long j=MainActivity.uhr(); if(q.size()<12||j-letztesMs>60) c.releaseOutputBuffer(o,System.nanoTime()); else c.releaseOutputBuffer(o,false);
                synchronized(neu){ letztesMs=seit=j; letztesAn=bi.presentationTimeUs/1000; bilder++; neu.notifyAll(); } Rekorder.zahlen('D',letztesAn,q.size(),verworfen); lief=true; offen.set(0); decMs+=(Math.max(0,j-letztesAn)-decMs)*0.05;
            }catch(IllegalStateException e){ if(!zu) fehler=e; } }
        @Override public void onError(MediaCodec c,MediaCodec.CodecException e){ fehler=e; }
        @Override public void onOutputFormatChanged(MediaCodec c,MediaFormat f){ try { int b=f.containsKey("crop-right")?f.getInteger("crop-right")-f.getInteger("crop-left")+1:f.getInteger(MediaFormat.KEY_WIDTH), h=f.containsKey("crop-bottom")?f.getInteger("crop-bottom")-f.getInteger("crop-top")+1:f.getInteger(MediaFormat.KEY_HEIGHT); echt=b+" × "+h; } catch(RuntimeException e){} }
    }
}

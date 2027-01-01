package de.mini4k.bruecke;

import java.io.Closeable;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;

/** PC-Anbindung (seit 5.5): gibt Livebild und Flugdaten an ein Programm auf einem Computer, nur lesend. Nach ObservationBridge.java und Observation.java aus Project Icarus (WebWalker3D, Fork von dji-mini4k-app, GPL-3.0); Format ICARUS1 unveraendert, damit deren Werkzeug passt.
 *  Lauscht nur auf 127.0.0.1 (Weg nach draussen: adb forward), verlangt den Sitzungsschluessel, nimmt genau einen Leser. Nichts hier kann etwas an die Drohne senden, und ein langsamer Leser haelt den USB-Empfang nicht auf. Ohne Android, damit pruefbar. */
final class Beobachter implements Closeable {
    static final int PORT=18091;
    /** Was die App beim Eintreffen eines Bildes ueber den Flug weiss. Zeiten in ms der App-Uhr, 0 = nie gekommen. */
    static final class Lage { long jetzt, osd, akkuZeit, kippZeit; double la, lo, hoehe, kurs, nick, roll, nord, ost, runter, kipp; int sats, akku; boolean motoren; String modell="";
        private static String zahl(double v){ return Double.isNaN(v)||Double.isInfinite(v)?"null":Double.toString(v); } private String alter(long t){ return t>0&&t<=jetzt?Long.toString(jetzt-t):"null"; } private boolean frisch(long t,long bis){ return t>0&&t<=jetzt&&jetzt-t<=bis; }
        /** Veraltetes wird null statt falsch: Flugdaten nach 600 ms, Kameraneigung nach 500 ms, Akku nach 5 s. */
        String json(){ boolean ort=Math.abs(la)<=90&&Math.abs(lo)<=180&&(la!=0||lo!=0)&&sats>0;
            return "{\"arrival_ms\":"+jetzt+",\"model\":\""+modell.replaceAll("[^A-Za-z0-9 .-]","")+"\",\"flight_age_ms\":"+alter(osd)+",\"flight\":"+(!frisch(osd,600)?"null":"{\"lat_deg\":"+(ort?zahl(la):"null")+",\"lon_deg\":"+(ort?zahl(lo):"null")+",\"height_m\":"+zahl(hoehe)+",\"heading_deg\":"+zahl(kurs)+",\"pitch_deg\":"+zahl(nick)+",\"roll_deg\":"+zahl(roll)
                +",\"north_mps\":"+zahl(nord)+",\"east_mps\":"+zahl(ost)+",\"down_mps\":"+zahl(runter)+",\"satellites\":"+sats+",\"motors\":"+motoren+"}")+",\"battery_age_ms\":"+alter(akkuZeit)+",\"battery_pct\":"+(frisch(akkuZeit,5000)&&akku>=0&&akku<=100?Integer.toString(akku):"null")+",\"tilt_age_ms\":"+alter(kippZeit)+",\"tilt_deg\":"+(frisch(kippZeit,500)?zahl(kipp):"null")+"}"; } }

    private static final class Stueck { final long nr; final BildTeiler.Bild b; final Lage l; Stueck(long nr,BildTeiler.Bild b,Lage l){ this.nr=nr; this.b=b; this.l=l; } }
    private final ServerSocket tuer=new ServerSocket(); private final ArrayBlockingQueue<Stueck> q=new ArrayBlockingQueue<>(30); private final String schluessel; private volatile Socket leser; private volatile boolean da=false; private long nr=0; private volatile long ausgelassen=0;
    /** port 0 = irgendeiner (Test). */
    Beobachter(int port) throws IOException { byte[] z=new byte[16]; new SecureRandom().nextBytes(z); StringBuilder k=new StringBuilder(); for(byte x:z) k.append(Integer.toHexString(256+(x&255)).substring(1)); schluessel=k.toString();
        try { tuer.bind(new InetSocketAddress("127.0.0.1",port),1); } catch(IOException e){ close(); throw e; } Thread t=new Thread(this::bediene,"beobachter"); t.setDaemon(true); t.start(); }
    int port(){ return tuer.getLocalPort(); } String schluessel(){ return schluessel; } boolean verbunden(){ return da; } long ausgelassen(){ return ausgelassen; }
    /** Aus dem USB-Empfang: nur einreihen. Ist die Reihe voll, faellt das Bild weg. */
    void bild(BildTeiler.Bild b,Lage l){ if(da&&!q.offer(new Stueck(++nr,b,l))) ausgelassen++; }

    private void bediene(){
        try { while(!tuer.isClosed()){ Socket s=null;
                try { s=tuer.accept(); leser=s; if(tuer.isClosed()) break; s.setSoTimeout(5000); byte[] k=new byte[32]; new DataInputStream(s.getInputStream()).readFully(k); if(!MessageDigest.isEqual(k,schluessel.getBytes(StandardCharsets.US_ASCII))) continue;
                    q.clear(); da=true; sende(s,new DataOutputStream(new java.io.BufferedOutputStream(s.getOutputStream(),1<<16))); }
                catch(IOException e){ if(s==null) break; }                 // Leser weg oder falscher Gruss: naechster
                finally { da=false; leser=null; zu(s); q.clear(); } } }
        catch(InterruptedException e){ Thread.currentThread().interrupt(); } finally { close(); } }
    /** Je Bild: Laenge der Beschreibung, Laenge der Daten (je 4 Byte), JSON, Annex-B-Video. Laenge 0 = Lebenszeichen. Nach einer Luecke geht es erst mit einem Schluesselbild weiter. */
    private void sende(Socket s,DataOutputStream o) throws IOException, InterruptedException { o.writeBytes("ICARUS1\n"); o.flush(); long letzt=-1; boolean avc=false;
        while(!tuer.isClosed()&&!s.isClosed()){ Stueck x=q.poll(1,TimeUnit.SECONDS); if(x==null){ o.writeInt(0); o.flush(); continue; } BildTeiler.Bild b=x.b; boolean neu=b.schluessel&&b.vorspann==null||letzt<0||x.nr!=letzt+1||avc!=b.h264; if(neu&&!b.schluessel) continue; avc=b.h264; letzt=x.nr; int vor=neu&&b.vorspann!=null?b.vorspann.length:0;
            byte[] j=("{\"id\":"+x.nr+",\"codec\":\""+(avc?"h264":"hevc")+"\",\"restart\":"+neu+",\"prefix_bytes\":"+vor+",\"dropped\":"+ausgelassen+",\"observation\":"+x.l.json()+"}").getBytes(StandardCharsets.UTF_8);
            o.writeInt(j.length); o.writeInt(vor+b.daten.length); o.write(j); if(vor>0) o.write(b.vorspann); o.write(b.daten); o.flush(); } }
    private static void zu(Closeable c){ if(c!=null) try { c.close(); } catch(IOException e){} }
    @Override public void close(){ da=false; zu(tuer); zu(leser); q.clear(); }
}

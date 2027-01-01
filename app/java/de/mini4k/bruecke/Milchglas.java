package de.mini4k.bruecke;

import android.graphics.RectF;
import android.view.SurfaceView;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/** Echtes Milchglas hinter den Glasflaechen (seit 6.0): Ab Android 17 zeichnet das System Bereiche des Livebilds selbst weich (SurfaceView.setBlurRegions mit RoundedRectBlurRegion).
 *  Das Livebild bleibt dabei in der SurfaceView, es gibt keine Bildkopien und keine TextureView. Gebaut wird gegen Android 13, darum ueber Reflection; aeltere Geraete zeigen den Schalter gar nicht.
 *  An einem Geraet noch nicht gemessen: Vorgabe aus (Einstellungen, Flug, Anzeige). Zur Vorgabe wird es erst, wenn das Livebild damit hoechstens 3 ms spaeter erscheint und die Erkennung gleich schnell bleibt. */
final class Milchglas {
    /** Weichheit in dp. */ static final float RADIUS=20;
    private static Boolean da; private static Constructor<?> bau; private static Method setze;
    /** Kann dieses Android das? */
    static boolean da(){ if(da==null){ try { Class<?> k=Class.forName("android.view.RoundedRectBlurRegion"); bau=k.getConstructor(RectF.class,float[].class,float.class,float.class); setze=SurfaceView.class.getMethod("setBlurRegions",java.util.Collection.class); da=true; } catch(ReflectiveOperationException|RuntimeException|LinkageError e){ da=false; } } return da; }
    /** flaechen: je {links, oben, rechts, unten, Eckradius} in Bildpunkten des Livebilds; leer = kein Milchglas. radius in Bildpunkten. false = hat nicht geklappt. */
    static boolean setze(SurfaceView bild,List<float[]> flaechen,float radius){ if(!da()) return false; try { ArrayList<Object> l=new ArrayList<>(); for(float[] f:flaechen){ float e=f[4]; l.add(bau.newInstance(new RectF(f[0],f[1],f[2],f[3]),new float[]{e,e,e,e,e,e,e,e},1f,radius)); } setze.invoke(bild,l); return true; }
        catch(ReflectiveOperationException|RuntimeException e){ Protokoll.i(MainActivity.TAG,"MILCHGLAS geht hier nicht: "+e); return false; } }
}

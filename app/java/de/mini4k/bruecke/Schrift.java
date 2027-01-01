package de.mini4k.bruecke;

import android.content.Context;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.widget.TextView;

/** Die Schriften der Oberflaeche an einer Stelle. Seit 6.0 ist es Inter (assets/Inter.ttf, SIL Open Font License) in drei Staerken, mit gleich breiten Ziffern, damit Werte nicht zappeln.
 *  Vor lade() und unter Android 8 (dort lassen sich die Staerken der Datei nicht waehlen) gilt die Schrift des Geraets. */
final class Schrift {
    /** 600 fuer Werte und Knoepfe, 500 fuer Fliesstext, 700 fuer Hervorgehobenes */ static Typeface FETT=Typeface.create("sans-serif-medium",0), NORMAL=null, STARK=Typeface.DEFAULT_BOLD; static final String ZIFFERN="tnum"; private static boolean geladen=false;
    static void lade(Context c){ if(geladen||android.os.Build.VERSION.SDK_INT<26) return; try { Typeface f=inter(c,600), n=inter(c,500), s=inter(c,700); FETT=f; NORMAL=n; STARK=s; geladen=true; } catch(RuntimeException e){ Protokoll.i(MainActivity.TAG,"SCHRIFT Inter fehlt, es bleibt die Schrift des Geraets: "+e); } }
    private static Typeface inter(Context c,int gewicht){ Typeface t=new Typeface.Builder(c.getAssets(),"Inter.ttf").setFontVariationSettings("'wght' "+gewicht).build(); if(t==null) throw new IllegalStateException("Inter.ttf"); return t; }
    /** Frueher die Ausweichschrift fuer MIUI, das alle Staerken seiner eigenen Schrift gleich duenn zeichnet. Mit der mitgelieferten Schrift entfaellt das. */
    static void handy(){}
    /** Gleich breite Ziffern fuer eine Textansicht. */
    static TextView ziffern(TextView t){ t.setFontFeatureSettings(ZIFFERN); return t; }
    static Paint ziffern(Paint p){ p.setFontFeatureSettings(ZIFFERN); return p; }
}

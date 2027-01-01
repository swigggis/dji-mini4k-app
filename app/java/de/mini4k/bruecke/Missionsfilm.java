package de.mini4k.bruecke;

/** Wem gehoert die Videoaufnahme waehrend einer Mission (seit 5.5)? Nach MissionVideo.java aus Project Icarus (WebWalker3D, Fork von dji-mini4k-app, GPL-3.0).
 *  Behebt einen Fehler der Fassung von 5.3: Startete der Pilot zwischen Losfliegen und erstem Punkt selbst eine Aufnahme, hat die App sie am letzten Punkt beendet.
 *  Regel: Die App beendet nur, was sie selbst gestartet hat. Ohne Android, damit pruefbar. */
final class Missionsfilm {
    enum Tat { NICHTS, START, STOPP, WARNUNG }
    private enum Stand { AUS, WARTET, VERLANGT, LAEUFT }
    private Stand s=Stand.AUS; private int von; private boolean bisEnde; private long seit;
    synchronized void aus(){ s=Stand.AUS; } synchronized boolean an(){ return s!=Stand.AUS; }
    /** Mission fliegt los. erreicht = Stand der Punkte jetzt, kreis = Aufnahme bis zum Ende des Flugs, sofort = nicht erst am naechsten Punkt beginnen. */
    synchronized Tat los(int erreicht,boolean kreis,boolean sofort,boolean filmt,long t){ von=erreicht; bisEnde=kreis; s=Stand.WARTET; return sofort?start(filmt,t):Tat.NICHTS; }
    private Tat start(boolean filmt,long t){ if(filmt){ s=Stand.AUS; return Tat.NICHTS; } s=Stand.VERLANGT; seit=t; return Tat.START; }
    /** Im Sendetakt. filmt = die Kamera meldet eine laufende Aufnahme. */
    synchronized Tat takt(boolean fliegt,int erreicht,int punkte,boolean filmt,long t){
        if(s==Stand.AUS) return Tat.NICHTS;
        if(s==Stand.WARTET){ if(!fliegt||filmt) s=Stand.AUS; else if(erreicht!=von) return start(false,t); return Tat.NICHTS; }      // der Pilot filmt schon selbst: seine Aufnahme
        if(filmt) s=Stand.LAEUFT; else if(s==Stand.LAEUFT){ s=Stand.AUS; return Tat.NICHTS; }                                            // beendet: Eine spaetere Aufnahme gehoert dem Piloten
        if(s==Stand.VERLANGT&&t-seit>4000){ s=Stand.AUS; return Tat.WARNUNG; }
        if(!fliegt||!bisEnde&&erreicht>=punkte){ s=Stand.AUS; return Tat.STOPP; }
        return Tat.NICHTS; }
}

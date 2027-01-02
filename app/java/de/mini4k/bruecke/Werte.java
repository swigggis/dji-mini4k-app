package de.mini4k.bruecke;

import java.util.LinkedHashMap;
import java.util.Map;

/** Alle Einstellungen der Verfolgung: Vorgabe, Grenzen, Schrittweite, Erklaerung. Unbekannte und unmoegliche Werte werden beim Lesen berichtigt. */
final class Werte {
    static final class Wert { final String id,name,einheit,gruppe,hilfe; final double min,max,schritt,vorgabe; final boolean einfach; final String[] wahl;
        Wert(String g,String id,String name,String e,double min,double max,double s,double v,boolean einfach,String hilfe,String... wahl){ gruppe=g; this.id=id; this.name=name; einheit=e; this.min=min; this.max=max; schritt=s; vorgabe=v; this.einfach=einfach; this.hilfe=hilfe; this.wahl=wahl.length==0?null:wahl; }
        int stufen(){ return (int)Math.round((max-min)/schritt); }
        double fest(double v){ if(Double.isNaN(v)) return vorgabe; return Math.max(min,Math.min(max,min+Math.round((v-min)/schritt)*schritt)); }
        String text(double v){ if(wahl!=null) return wahl[(int)Math.round(v)]; String z=schritt<1?String.format(java.util.Locale.GERMANY,schritt<0.1?"%.2f":"%.1f",v):String.valueOf(Math.round(v)); return einheit.isEmpty()?z:einheit.equals("°")?z+"°":z+" "+einheit; } }
    static final String[] JANEIN={"Aus","An"};
    static final Wert[] ALLE={
        new Wert("Folgen","abstand","Abstand","m",4,60,1,12,true,"Waagerechter Abstand zum Ziel."),
        new Wert("Folgen","hoehe","Höhe","m",1,60,1,6,true,"Höhe über dem Startpunkt der Drohne. Unter 3 m geht es nur im Tiefflug."),
        new Wert("Folgen","tempo","Höchsttempo","m/s",1,10,0.5,5,true,"Schneller fliegt die Verfolgung nie. Gehen 1,5 – Laufen 4 – Rad 7."),
        new Wert("Folgen","kamerafolgt","Kamera folgt","",0,1,1,1,true,"An: Die Kamera kippt mit und hält das Ziel auf der gewünschten Bildhöhe, die Drohne hält Abstand und Höhe. Drehen am Rädchen geht vor. Aus: Die Kamera bleibt, wie sie steht.",JANEIN),
        new Wert("Folgen","sanft","Glättung","%",0,100,10,50,true,"Mehr = weicher, reagiert aber später."),
        new Wert("Folgen","seite","Seite","",0,1,1,1,false,"Beim seitlichen Begleiten.","Links vom Ziel","Rechts vom Ziel"),
        new Wert("Folgen","himmel","Himmelsrichtung","°",0,350,10,0,false,"Von hier aus schaut die Drohne aufs Ziel: 0 = steht nördlich, 90 = östlich."),
        new Wert("Folgen","kreistempo","Tempo im Kreis","m/s",0.5,5,0.5,2,false,"Beim Umkreisen."),
        new Wert("Folgen","kreisrichtung","Drehsinn","",0,1,1,1,false,"Von oben gesehen.","Gegen Uhrzeiger","Im Uhrzeiger"),
        new Wert("Folgen","tempoabstand","Abstand wächst mit dem Tempo","",0,1,1,1,false,"Bei schnellen Zielen mehr Abstand, damit die Drohne rechtzeitig anhalten kann und das Ziel nicht unter ihr verschwindet.",JANEIN),
        new Wert("Folgen","beschl","Beschleunigung","m/s²",0.5,2.5,0.1,1.5,false,"Anfahren."),
        new Wert("Folgen","bremse","Bremsen","m/s²",1.5,3,0.1,2.5,false,"Abbremsen im Normalflug."),
        new Wert("Folgen","gier","Drehrate","°/s",15,60,5,45,false,"So schnell darf sich die Drohne höchstens drehen."),
        new Wert("Folgen","bildx","Ziel im Bild, seitlich","%",-30,30,5,0,false,"0 = Mitte, positiv = weiter rechts."),
        new Wert("Folgen","bildy","Ziel im Bild, senkrecht","%",-25,25,5,0,false,"0 = Mitte, positiv = weiter unten. Folgt die Kamera nicht, passt die Drohne dafür den Abstand an, wenn „Abstand anpassen“ an ist."),
        new Wert("Folgen","bildfuehrt","Abstand anpassen","",0,1,1,0,false,"Nur ohne „Kamera folgt“. An: Der Abstand folgt der Kameraneigung, damit das Ziel an der gewünschten Bildhöhe bleibt.",JANEIN),
        new Wert("Erkennung","schwelle","Erkennungsschwelle","%",20,80,5,35,false,"Niedriger findet mehr, meldet aber auch mehr Falsches."),
        new Wert("Erkennung","personen","Personen","",0,1,1,1,false,"",JANEIN),
        new Wert("Erkennung","raeder","Fahrräder, Motorräder","",0,1,1,1,false,"",JANEIN),
        new Wert("Erkennung","autos","Autos, Busse, Lkw","",0,1,1,1,false,"",JANEIN),
        new Wert("Erkennung","tiere","Tiere","",0,1,1,1,false,"",JANEIN),
        new Wert("Erkennung","aehnlich","Wiedererkennen","%",20,60,5,35,false,"So stark darf das Aussehen abweichen. Niedriger ist strenger: lieber nachfragen als verwechseln."),
        new Wert("Erkennung","grafik","Grafikchip","",0,1,1,1,false,"Automatisch: Die App misst beim Einschalten der Erkennung, ob Grafikchip oder Prozessor schneller rechnet, und nimmt den schnelleren. Aus und wieder Automatisch misst neu.","Aus","Automatisch"),
        new Wert("Zielverlust","verlust","Bei Zielverlust","",0,2,1,1,true,"Gebremst wird immer sofort. Danach: stehen bleiben, auf der Stelle umschauen oder denselben Weg zurückfliegen (ohne Livebild auf Rückkehrhöhe).","Schweben","Umschauen","Weg zurück"),
        new Wert("Zielverlust","suchzeit","Wartezeit","s",3,60,1,15,false,"So lange wartet oder sucht die Drohne, dann bekommt der Controller die Steuerung zurück."),
        new Wert("Sicherheit","minabstand","Mindestabstand","m",3,30,1,4,true,"Luftlinie zum Ziel. Kommt es näher, weicht die Drohne aus."),
        new Wert("Sicherheit","minhoehe","Mindesthöhe","m",2,30,1,2,false,"Über dem Startpunkt."),
        new Wert("Sicherheit","maxhoehe","Höchsthöhe","m",5,118,1,40,false,"Über dem Startpunkt. Die 118 m der App und DJIs Grenzen gelten immer zusätzlich."),
        new Wert("Sicherheit","rueckkehr","Rückkehrhöhe ohne Bild","m",20,115,5,100,true,"Bleibt beim „Weg zurück“ das Livebild weg, steigt die Drohne senkrecht auf diese Höhe über dem Startpunkt und fliegt dort heim. Höher als alle Hindernisse wählen."),
        new Wert("Sicherheit","weit","Entfernung zum Start","m",20,500,10,150,true,"Weiter weg fliegt die Automatik nicht. Bleib in Sichtweite."),
        new Wert("Sicherheit","rest","Akku-Reserve","%",5,50,5,20,false,"Bleibt nach dem Rückweg übrig. Unter 15 % ist bei weiten oder hohen Flügen kaum Puffer, falls der Wind zunimmt."),
        new Wert("Sicherheit","autostopp","Akku-Stopp Automatik","%",5,50,5,30,false,"Nur der automatische Flug (Mission, Verfolgung) hält hier an. Handflug am Controller begrenzt die App nicht. Unter 15 % ist bei Wind oder weit/hoch draußen echte Absturzgefahr."),
        new Wert("Kamera","neigungart","Kameraneigung","",0,1,1,0,false,"Die Drohne meldet ihre Neigung. Stimmt sie nicht, von Hand eintragen.","Von der Drohne","Von Hand"),
        new Wert("Kamera","neigung","Neigung von Hand","°",0,90,1,20,false,"0 = waagerecht, 90 = senkrecht nach unten."),
        new Wert("Kamera","bildwinkel","Bildwinkel waagerecht","°",50,85,1,71,false,"Des Livebilds. Gerechnet aus DJIs 83° Diagonale, nicht nachgemessen."),
        new Wert("Kamera","verzug","Bildverzögerung","ms",0,800,10,100,false,"So viel später als die Flugdaten kommt das Bild an. Am 29.12.2026 im Flug gemessen: rund 100 ms."),
        new Wert("Kamera","autofoto","Foto, wenn das Ziel gut im Bild ist","",0,1,1,0,false,"",JANEIN),
        new Wert("Kamera","autovideo","Video, solange das Ziel verfolgt wird","",0,1,1,0,false,"",JANEIN),
        new Wert("Kamera","fototakt","Fotoabstand","s",4,60,1,10,false,"Für automatische Fotos und den Zeitraffer."),
        new Wert("Kurzvideos","kvweite","Strecke","m",5,80,5,25,true,"Wegfliegen, Spirale, Bumerang: so weit. Rakete: so hoch."),
        new Wert("Kurzvideos","kvtempo","Tempo","m/s",1,8,0.5,3,true,""),
        new Wert("Kurzvideos","kvrunden","Runden","",1,5,1,1,false,"Kreis und Spirale."),
        new Wert("Kurzvideos","panofotos","Fotos im Panorama","",6,24,1,10,false,"Bei 71° Bildwinkel überlappen 10 Fotos etwa zur Hälfte."),
        new Wert("Zeitraffer","zrrichtung","Richtung","",0,4,1,0,true,"Der Blick bleibt, wie er beim Start ist.","Vorwärts","Rückwärts","Nach rechts","Nach links","Hoch"),
        new Wert("Zeitraffer","zrweite","Strecke","m",5,200,5,30,true,""),
        new Wert("Zeitraffer","zrtempo","Tempo","m/s",0.3,3,0.1,0.5,true,"Fotoabstand: siehe Kamera. 30 m mit 0,5 m/s und einem Foto alle 10 s ergeben 6 Fotos."),
        new Wert("Suche","suchbreite","Breite der Fläche","m",10,150,5,40,true,"Quer zur Blickrichtung, die Drohne startet in der Mitte der Vorderkante."),
        new Wert("Suche","suchlaenge","Tiefe der Fläche","m",10,200,5,40,true,"In Blickrichtung."),
        new Wert("Suche","suchtempo","Tempo","m/s",1,8,0.5,3,true,"Langsamer findet mehr."),
        new Wert("Kurzvideos","kreisfotos","Fotos beim Umkreisen","",4,72,2,16,false,""),
    };
    static Wert finde(String id){ for(Wert w:ALLE) if(w.id.equals(id)) return w; throw new IllegalArgumentException(id); }

    private final Map<String,Double> v=new LinkedHashMap<>();
    /** Tiefflug beim Folgen, hoechstens so schnell (m/s); ohne Bodensensor mindestens so hoch (m). */ static final double TIEF_TEMPO=4, OHNE_BODEN=3;
    /** Tiefflug: vom Piloten bestaetigt, wird nie gespeichert und ist nach jedem Start der App aus. */ volatile boolean tief=false; synchronized void setzeTief(boolean an){ tief=an; if(!an) nah=false; passeAn(""); }
    /** Im Tiefflug der eingestellte Abstand ohne Zuschlag: nur nach eigener gehaltener Warnung, nie gespeichert, mit dem Tiefflug wieder aus. */ volatile boolean nah=false; void setzeNah(boolean an){ nah=an&&tief; }
    /** Mindestabstand, der gerade gilt. Im Tiefflug fehlt die Hoehe als Schutz und die Entfernung ist schlechter zu schaetzen: 2 m mehr, nie unter 6 m. Mit "nah" ohne den Zuschlag, aber nie unter 4 m: darunter beruehrte die Drohne in der Simulation die Person. */ double schutz(){ double m=g("minabstand"); return tief?Math.max(4,m)+(nah?0:2):m; }
    /** Abstand, der gerade gilt: im Tiefflug mindestens 3 m ueber dem Mindestabstand. */ double abstandGilt(){ double a=g("abstand"); return tief?Math.max(a,schutz()+(nah?2:3)):a; }
    Werte(){ zurueck(); }
    synchronized void zurueck(){ for(Wert w:ALLE) v.put(w.id,w.vorgabe); }
    synchronized double g(String id){ Double x=v.get(id); if(x==null) throw new IllegalArgumentException(id); return x; }
    boolean an(String id){ return g(id)>0.5; }
    synchronized void setze(String id,double x){ v.put(id,finde(id).fest(x)); passeAn(id); }
    /** Werte, die einander widersprechen: der zuletzt geaenderte gewinnt, der andere rueckt nach. Sicherheitswerte geben dabei nie nach. */
    private void passeAn(String id){
        double minA=v.get("minabstand"), minH=v.get("minhoehe"), maxH=v.get("maxhoehe"); if(maxH<minH+3){ maxH=Math.min(118,minH+3); v.put("maxhoehe",maxH); }
        if(v.get("abstand")<minA+1) v.put("abstand",minA+1); if(!tief&&v.get("hoehe")<minH+0.5) v.put("hoehe",Math.ceil(minH+0.5)); if(v.get("hoehe")>maxH-1) v.put("hoehe",Math.floor(maxH-1)); }
    synchronized String alsText(){ StringBuilder b=new StringBuilder(); for(Map.Entry<String,Double> e:v.entrySet()) b.append(e.getKey()).append('=').append(e.getValue()).append(';'); return b.toString(); }
    synchronized void ausText(String s){ zurueck(); if(s==null) return; for(String t:s.split(";")){ int i=t.indexOf('='); if(i<1) continue; String k=t.substring(0,i); if(!v.containsKey(k)) continue; try{ double x=Double.parseDouble(t.substring(i+1)); if(!Double.isInfinite(x)) v.put(k,finde(k).fest(x)); }catch(NumberFormatException e){} } if(!s.contains("kamerafolgt=")&&v.get("verzug")==250) v.put("verzug",finde("verzug").vorgabe);       // bis 4.8 war die Vorgabe nur geschaetzt
        passeAn(""); }
    /** Fertige Profile; Sicherheitswerte, die der Nutzer enger gestellt hat, muss er danach selbst wieder setzen. */
    static final String[] PROFIL={"Fußgänger","Fahrrad","Auto"};
    void profil(int n){ double rk=g("rueckkehr"); zurueck(); setze("rueckkehr",rk); String[] k={"abstand","hoehe","tempo","minabstand","sanft","beschl","weit"}; double[][] w={{12,6,4,4,50,1.5,150},{16,8,8,6,40,2,250},{25,15,10,10,40,2.5,300}}; for(String x:new String[]{"weit","minabstand"}) for(int i=0;i<k.length;i++) if(k[i].equals(x)) setze(x,w[n][i]); for(int i=0;i<k.length;i++) setze(k[i],w[n][i]); }
}

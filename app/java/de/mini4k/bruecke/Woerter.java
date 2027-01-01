package de.mini4k.bruecke;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Woerterbuch einer Anzeigesprache, reines Java. Im Quelltext steht alles deutsch, auch Protokoll und Tests; uebersetzt wird erst,
 *  wenn ein Text auf den Schirm geht. Datei sprachen.txt, je Zeile deutsch|en|es|fr|it|pt:
 *  Zahlen stehen als # (oder wie im Deutschen, mit Komma) und werden in derselben Reihenfolge eingesetzt, {2} = die zweite Zahl.
 *  * steht fuer einen beliebigen Teil, der selbst wieder uebersetzt wird. Zusammengesetztes wird an Zeilen, Saetzen, " · ", ": ", ", " und Klammern zerlegt.
 *  Unbekanntes bleibt, wie es ist (Namen, Fehlertexte des Systems). Hat ein deutsches Wort zwei Bedeutungen, steht im Quelltext eine Marke dahinter, die nie erscheint: Laden§Profil. */
final class Woerter {
    static final String[] KURZ={"de","en","es","fr","it","pt"}, NAME={"Deutsch","English","Español","Français","Italiano","Português"};
    private static final String Z="0x[0-9a-fA-F]+|(?:(?<![\\p{L}\\d])[-\u2212+±])?\\d+(?:[.,:]\\d+)*";
    private static final Pattern ZAHL=Pattern.compile(Z), STELLE=Pattern.compile("\\{\\d\\}|"+Z), WORT=Pattern.compile("\\p{L}+"), SATZ=Pattern.compile("(?<=[.!?…])\\s(?=[\\p{Lu}\\d(])");
    /** In allen Sprachen gleich, nie als fehlend melden. */
    private static final Set<String> GLEICH=new HashSet<>(Arrays.asList(("m km cm s ms min h GB MB kB K V f x Hz Mbit WP ISO EV RAW JPEG J M HD SD USB GPS ATTI LIVE RC APP ONBOARD CAM CE FCC VLC DJI Fly Mini App http live ts p REC AEB ARM STOP OPEN CLOSE GS Deutsch English Español Français Italiano Português N H D S Air Mavic Phantom Matrice Inspire Avata Neo Flip Spark Ryze Tello Pro SE Enterprise Advanced Classic Standard Multispectral RTK FPV TD").split(" ")));
    private final Map<String,String> fest=new HashMap<>(), merk=new ConcurrentHashMap<>(); private final List<Object[]> muster=new ArrayList<>(); private final boolean punkt, franz, eng;
    /** Nur im Test gefuellt: Teile ohne Uebersetzung. */ Set<String> fehlt=null; int zeilen=0;

    Woerter(BufferedReader r,int nr) throws IOException { punkt=nr==1; franz=nr==3; eng=nr==1||nr>3; String z; while((z=r.readLine())!=null){ if(z.isEmpty()||z.startsWith("//")) continue; String[] t=z.split("\\|",-1); if(t.length!=KURZ.length) throw new IOException("sprachen.txt: "+z); zeilen++; String k=t[0].replace("\\n","\n"), w=t[nr].replace("\\n","\n");
            if(franz) w=w.replaceAll(" (?=[:?!;%»])","\u00a0").replace("« ","«\u00a0"); if(k.indexOf('*')>=0) muster.add(new Object[]{Pattern.compile(regel(k),Pattern.DOTALL),stellen(w)}); else fest.put(ZAHL.matcher(k).replaceAll("#"),stellen(w)); } }
    private static String stellen(String w){ Matcher m=STELLE.matcher(w); StringBuffer b=new StringBuffer(); while(m.find()) m.appendReplacement(b,m.group().startsWith("{")?Matcher.quoteReplacement(m.group()):"#"); return m.appendTail(b).toString(); }
    private static String regel(String k){ StringBuilder b=new StringBuilder(); k=ZAHL.matcher(k).replaceAll("#"); for(char c:k.toCharArray()) b.append(c=='*'?"(.+?)":c=='#'?"("+Z+")":Character.isLetterOrDigit(c)||c==' '?""+c:Pattern.quote(""+c)); return b.toString(); }

    /** Uebersetzung oder, wo keine da ist, der deutsche Text. */
    String t(String s){ if(s==null||s.isEmpty()) return s; String r=merk.get(s); if(r!=null) return r; Erg e=suche(s,0); if(fehlt!=null) fehlt.addAll(e.fehlt); if(merk.size()>800) merk.clear(); merk.put(s,e.text); return e.text; }
    /** Zahlen in der Schreibweise der Sprache: Englisch 1.5 statt 1,5; Prozent ohne Abstand in Englisch, Italienisch, Portugiesisch. */
    String zahlen(String s){ if(eng&&s.indexOf(" %")>0) s=s.replace(" %","%"); if(!punkt||s.indexOf(',')<0) return s; Matcher m=ZAHL.matcher(s); StringBuffer b=new StringBuffer(); while(m.find()) m.appendReplacement(b,Matcher.quoteReplacement(zahl(m.group()))); return m.appendTail(b).toString(); }
    private String zahl(String z){ return punkt&&z.indexOf('.')<0?z.replace(',','.'):z; }

    private static final class Erg { final String text; final List<String> fehlt; int offen=0; Erg(String t,List<String> f){ text=t; fehlt=f; for(String x:f) offen+=x.length(); } }
    private static boolean egal(String s){ Matcher m=WORT.matcher(s); while(m.find()) if(!GLEICH.contains(m.group())) return false; return true; }
    private Erg gut(String t){ return new Erg(t,Collections.<String>emptyList()); }
    private Erg suche(String s,int tief){ int a=0, e=s.length(); while(a<e&&s.charAt(a)<=' ') a++; while(e>a&&s.charAt(e-1)<=' ') e--; if(a>0||e<s.length()){ if(a==e) return gut(s); Erg i=suche(s.substring(a,e),tief); return new Erg(s.substring(0,a)+i.text+s.substring(e),i.fehlt); }
        String w=genau(s); if(w!=null) return gut(w); if(egal(s)) return gut(zahlen(s)); if(tief>8) return new Erg(zahlen(s),Collections.singletonList(s));
        char l=s.charAt(s.length()-1); if(s.length()>2&&".:…!?".indexOf(l)>=0){ w=genau(s.substring(0,s.length()-1).trim()); if(w!=null) return gut(w+(franz&&":!?".indexOf(l)>=0?"\u00a0":"")+l); }
        Erg best=new Erg(zahlen(s),Collections.singletonList(s)); Erg q;
        for(Object[] x:muster){ Matcher m=((Pattern)x[0]).matcher(s); if(!m.matches()) continue; List<String> n=new ArrayList<>(), teile=new ArrayList<>(), f=new ArrayList<>(); for(int i=1;i<=m.groupCount();i++){ String g=m.group(i); if(g==null) continue; if(ZAHL.matcher(g).matches()) n.add(g); else { Erg i2=suche(g,tief+1); teile.add(i2.text); f.addAll(i2.fehlt); } } q=new Erg(fuelle((String)x[1],n,teile),f); if(q.offen<best.offen) best=q; if(best.offen==0) return best; }
        q=teile(s,s.split("\n",-1),"\n",tief); if(q!=null) return q.offen<best.offen?q:best; q=teile(s,SATZ.split(s)," ",tief); if(q!=null&&q.offen<best.offen) best=q; if(best.offen==0) return best;
        for(String t:new String[]{" · ",": ",", "}){ q=teile(s,t.equals(": ")?s.split(": ",2):s.split(Pattern.quote(t),-1),t,tief); if(q!=null&&q.offen<best.offen) best=q; if(best.offen==0) return best; }
        int k=s.lastIndexOf(" ("), z=s.indexOf(')',Math.max(0,k)); if(k>0&&z>k){ Erg i=suche(s.substring(0,k),tief+1), j=suche(s.substring(k+2,z),tief+1); String rest=s.substring(z+1); Erg h=rest.isEmpty()||egal(rest)?gut(rest):suche(rest,tief+1); List<String> f=new ArrayList<>(i.fehlt); f.addAll(j.fehlt); f.addAll(h.fehlt); q=new Erg(i.text+" ("+j.text+")"+h.text,f); if(q.offen<best.offen) best=q; }
        return best; }
    private Erg teile(String s,String[] p,String fuge,int tief){ if(p.length<2) return null; StringBuilder b=new StringBuilder(); List<String> f=new ArrayList<>(); for(int i=0;i<p.length;i++){ Erg e=p[i].isEmpty()?gut(""):suche(p[i],tief+1); String t=e.text; if(i>0&&(fuge.equals(": ")||fuge.equals(", "))&&e.fehlt.isEmpty()&&t.length()>1&&Character.isLowerCase(t.charAt(1))) t=Character.toLowerCase(t.charAt(0))+t.substring(1);        // nach Doppelpunkt und Komma geht es klein weiter
            b.append(i==0?"":franz&&fuge.equals(": ")?"\u00a0: ":fuge).append(t); f.addAll(e.fehlt); } return new Erg(b.toString(),f); }
    private String genau(String s){ List<String> n=new ArrayList<>(); Matcher m=ZAHL.matcher(s); StringBuffer b=new StringBuffer(); while(m.find()){ n.add(m.group()); m.appendReplacement(b,"#"); } String w=fest.get(m.appendTail(b).toString()); return w==null?null:fuelle(w,n,Collections.<String>emptyList()); }
    private String fuelle(String w,List<String> n,List<String> teile){ StringBuilder b=new StringBuilder(); int i=0, t=0; for(int j=0;j<w.length();j++){ char c=w.charAt(j); if(c=='#'&&i<n.size()) b.append(zahl(n.get(i++))); else if(c=='*'&&t<teile.size()) b.append(teile.get(t++)); else if(c=='{'&&j+2<w.length()&&w.charAt(j+2)=='}'){ int k=w.charAt(j+1)-'1'; if(k>=0&&k<n.size()) b.append(zahl(n.get(k))); j+=2; } else b.append(c); } return b.toString(); }
}

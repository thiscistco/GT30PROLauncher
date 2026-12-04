package com.gt30pro.launcher;

import java.util.ArrayList;
import java.util.List;

/** Local spelling-based Indonesian syllable approximation, not a phonetic parser. */
final class VoiceSpeechSyllables {
    static final class Unit {
        final int start,end; final char vowel;
        Unit(int start,int end,char vowel){this.start=start;this.end=end;this.vowel=vowel;}
    }
    static final class Step {
        final char vowel;final boolean partial;
        Step(char vowel,boolean partial){this.vowel=vowel;this.partial=partial;}
    }
    static char vowel(char c){
        switch(Character.toLowerCase(c)){
            case 'a': case 'á': case 'à': case 'â': return 'a';
            case 'e': case 'é': case 'è': case 'ê': return 'e';
            case 'i': case 'í': case 'ì': return 'i';
            case 'o': case 'ó': case 'ò': return 'o';
            case 'u': case 'ú': case 'ù': return 'u';
            default:return 0;
        }
    }
    static boolean letter(char c){return Character.isLetterOrDigit(c);}
    static List<Unit> split(String text){
        ArrayList<Unit> out=new ArrayList<>();if(text==null)return out;
        int n=text.length(),pos=0;
        while(pos<n){
            int start=pos;boolean word=letter(text.charAt(pos));
            while(pos<n && letter(text.charAt(pos))==word)pos++;
            if(!word){out.add(new Unit(start,pos,' '));continue;}
            int unitStart=start,at=start;char nucleus=0;
            while(at<pos){
                if(vowel(text.charAt(at))==0){at++;continue;}
                int vowelStart=at;char v=vowel(text.charAt(at++));
                if(nucleus!=0){
                    int gapStart=unitStart;
                    // Find the end of the previous vowel nucleus, including a diphthong.
                    while(gapStart<vowelStart && vowel(text.charAt(gapStart))==0)gapStart++;
                    while(gapStart<vowelStart && vowel(text.charAt(gapStart))!=0)gapStart++;
                    int split=vowelStart;
                    if(gapStart<vowelStart){
                        split=vowelStart-1;
                        if(vowelStart-gapStart>=2){String digraph=text.substring(vowelStart-2,vowelStart).toLowerCase(java.util.Locale.ROOT);
                            if(digraph.equals("ng")||digraph.equals("ny")||digraph.equals("sy")||digraph.equals("kh"))split=vowelStart-2;}
                    }
                    out.add(new Unit(unitStart,split,nucleus));unitStart=split;
                }
                nucleus=v;
                while(at<pos){char next=vowel(text.charAt(at));if(next==0)break;
                    if(next==v || (v=='a' && (next=='i'||next=='u')) || (v=='o' && next=='i'))at++;else break;
                }
            }
            out.add(new Unit(unitStart,pos,nucleus==0?' ':nucleus));
        }
        return out;
    }
    /** Two frames per syllable; TTS range bounds prevent running ahead of a word. */
    static final class Cursor {
        final List<Unit> units;int index,phase,limit;boolean bounded,hold;
        Cursor(String text){units=split(text);limit=units.size()-1;}
        void seek(int start,int end){
            index=0;while(index<units.size() && units.get(index).end<=Math.max(0,start))index++;
            phase=0;hold=false;bounded=end>start && index<units.size();limit=units.size()-1;
            if(bounded){limit=index;while(limit+1<units.size() && units.get(limit+1).start<end)limit++;}
        }
        Step next(){
            if(index>=units.size())return null;
            Unit u=units.get(index);if(hold)return new Step(u.vowel,false);
            boolean partial=phase==1;phase=1-phase;
            if(partial){if(bounded && index>=limit)hold=true;else index++;}
            return new Step(u.vowel,partial);
        }
    }
}

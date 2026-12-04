package com.gt30pro.launcher;
import java.util.List;
public final class VoiceSpeechSyllablesTest {
 static void expect(String text,String[] syllables,char[] vowels){
  List<VoiceSpeechSyllables.Unit> units=VoiceSpeechSyllables.split(text);if(units.size()!=syllables.length)throw new AssertionError("count "+text+" "+units.size());
  int end=0;for(int i=0;i<units.size();i++){VoiceSpeechSyllables.Unit u=units.get(i);if(u.start!=end || !text.substring(u.start,u.end).equals(syllables[i]) || u.vowel!=vowels[i])throw new AssertionError("split "+text+" at "+i);end=u.end;}
  if(end!=text.length())throw new AssertionError("coverage");
 }
 static void step(VoiceSpeechSyllables.Cursor c,char vowel,boolean partial){VoiceSpeechSyllables.Step s=c.next();if(s==null || s.vowel!=vowel || s.partial!=partial)throw new AssertionError("rhythm "+vowel);}
 public static void main(String[] args){
  expect("pripun ndoro",new String[]{"pri","pun"," ","ndo","ro"},new char[]{'i','u',' ','o','o'});
  expect("senang membantu!",new String[]{"se","nang"," ","mem","ban","tu","!"},new char[]{'e','a',' ','e','a','u',' '});
  expect("bangun sayang",new String[]{"ba","ngun"," ","sa","yang"},new char[]{'a','u',' ','a','a'});
  expect("air rumah",new String[]{"air"," ","ru","mah"},new char[]{'a',' ','u','a'});
  expect("MÉJA 12",new String[]{"MÉ","JA"," ","12"},new char[]{'e','a',' ',' '});
  expect("",new String[]{},new char[]{});
  VoiceSpeechSyllables.Cursor c=new VoiceSpeechSyllables.Cursor("pripun ndoro");
  step(c,'i',false);step(c,'i',true);step(c,'u',false);step(c,'u',true);step(c,' ',false);
  c.seek(0,6);step(c,'i',false);step(c,'i',true);step(c,'u',false);step(c,'u',true);step(c,'u',false);step(c,'u',false);
  c.seek(7,12);step(c,'o',false);step(c,'o',true);step(c,'o',false);step(c,'o',true);step(c,'o',false);
  c.seek(12,12);if(c.next()!=null)throw new AssertionError("end");
  c.seek(1,0);step(c,'i',false);step(c,'i',true);step(c,'u',false);
  System.out.println("Syllable segmentation, rhythm, punctuation and bounded TTS range OK");
 }
}

package com.gt30pro.launcher;
import java.text.Collator;
import java.util.Locale;
public class SuperAppOrderTest {
 public static void main(String[] args) {
  Collator c=Collator.getInstance(new Locale("id","ID"));c.setStrength(Collator.PRIMARY);
  ok(SuperAppOrder.compare(c,false,"Zebra","z",999,"apel","a",0)>0,"alphabetical ignores counts");
  ok(SuperAppOrder.compare(c,true,"Zebra","z",2,"apel","a",1)<0,"frequent descending");
  ok(SuperAppOrder.compare(c,true,"Zebra","z",2,"apel","a",2)>0,"frequency tie alphabetical");
  ok(SuperAppOrder.compare(c,true,"apel","z",0,"Apel","a",0)>0,"stable id tie");
  ok(SuperAppOrder.compare(c,true,"x","x",Long.MAX_VALUE,"y","y",0)<0,"large counts");
  ok(SuperAppOrder.compare(c,true,"x","x",-10,"y","y",0)<0,"negative treated as zero");
  System.out.println("Super App order: alphabetical, counts, ties and bounds OK");
 }
 static void ok(boolean v,String msg){if(!v)throw new AssertionError(msg);}
}

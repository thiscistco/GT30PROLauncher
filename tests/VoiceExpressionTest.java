package com.gt30pro.launcher;
public final class VoiceExpressionTest {
 public static void main(String[] args) {
  String[][] pairs={{"","neutral"},{"Apa kabar?","thinking"},{"Aku senang dan bahagia","happy"},{"Saya sedih","sad"},{"selamat, dia meninggal","sad"},{"kesedihan","neutral"},{"TERSENANGI","neutral"},{"Terima kasih!","happy"}};
  for(String[] p:pairs) if(!VoiceExpression.fromText(p[0]).equals(p[1])) throw new AssertionError(p[0]);
  System.out.println("Expression keyword heuristic and precedence OK");
 }
}

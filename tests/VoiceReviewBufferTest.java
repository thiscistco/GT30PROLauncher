package com.gt30pro.launcher;
public class VoiceReviewBufferTest {
    static void eq(Object a,Object b){if(a==null ? b!=null : !a.equals(b))throw new AssertionError(a+" != "+b);}
    public static void main(String[] x){VoiceReviewBuffer b=new VoiceReviewBuffer();
        eq("",b.finalText());eq(null,b.approvedText());b.partial(" ketik rapat ");eq("ketik rapat",b.display());eq("",b.finalText());eq(true,b.hasPartial());
        b.finish("ketik rapat");b.partial(" kelas");eq("ketik rapat kelas",b.display());eq("ketik rapat",b.finalText());
        b.finish("kelas");eq("ketik rapat kelas",b.finalText());eq(false,b.hasPartial());eq(null,b.approvedText());b.requestApproval();eq("ketik rapat kelas",b.approvedText());b.partial("lanjutan");eq(null,b.approvedText());b.discardPartial();
        b.partial("sementara");b.discardPartial();eq("ketik rapat kelas",b.finalText());
        StringBuilder longText=new StringBuilder();for(int i=0;i<1600;i++)longText.append('a');b.finish(longText.toString());eq(true,b.overflowed());eq(null,b.approvedText());eq(1500,b.finalText().length());b.clear();eq(false,b.overflowed());eq("",b.display());
        b.partial("belum final");b.replaceManual("  yo kalender  ");eq("  yo kalender  ",b.display());eq(null,b.approvedText());
        b.requestApproval();eq("  yo kalender  ",b.approvedText());b.replaceManual(longText.toString());eq(true,b.overflowed());b.requestApproval();eq(null,b.approvedText());
        System.out.println("Voice review staging, partial/final separation, overflow and cancellation OK");}
}

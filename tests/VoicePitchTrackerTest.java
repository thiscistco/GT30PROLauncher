package com.gt30pro.launcher;
import java.util.Random;

public final class VoicePitchTrackerTest {
    static void ok(boolean b,String what){if(!b)throw new AssertionError(what);}
    static byte[] sine(double period,int samples,int amplitude){
        byte[] out=new byte[samples*2];for(int i=0;i<samples;i++){short s=(short)Math.round(amplitude*Math.sin(2*Math.PI*i/period));out[2*i]=(byte)(s>>>8);out[2*i+1]=(byte)s;}return out;
    }
    static float feed(VoicePitchTracker p,byte[] pcm){return p.accept(pcm,true);}
    public static void main(String[] args){
        // The same relative octave change works at different unknown sample rates.
        for(int period:new int[]{40,80,160,240,400}){
            VoicePitchTracker p=new VoicePitchTracker();float base=feed(p,sine(period,2048,10000));
            ok(Math.abs(base-.5f)<.06,"reference pitch "+period+" got "+base);
            p.discardAudio(); // A dropped recognizer chunk does not reset the utterance pitch reference.
            float high=feed(p,sine(period/2.0,2048,3000));
            ok(high>base+.30f,"higher pitch at different loudness "+period+" "+high);
            float low=feed(p,sine(period*1.5,2048,15000));
            ok(low<base-.20f,"lower pitch "+period+" "+low);
            p.clear();ok(Math.abs(feed(p,sine(period/2.0,2048,10000))-.5f)<.06,"new utterance reference");
        }
        VoicePitchTracker p=new VoicePitchTracker();byte[] pcm=sine(80,2048,10000);
        ok(Float.isNaN(p.accept(java.util.Arrays.copyOfRange(pcm,0,601),true)),"partial PCM must not guess");
        float split=p.accept(java.util.Arrays.copyOfRange(pcm,601,pcm.length),true);ok(Math.abs(split-.5f)<.06,"odd byte split");
        p.clear();ok(feed(p,new byte[4096])<0,"silence is unvoiced");
        p.clear();byte[] noise=new byte[4096];new Random(6129).nextBytes(noise);ok(feed(p,noise)<0,"noise is unvoiced");
        float lower=VoiceInputWave.displacement(.27f,0,1,0),higher=VoiceInputWave.displacement(.27f,0,1,1);
        ok(Math.abs(lower-higher)>.1f,"different pitch changes waveform shape");
        System.out.println("Relative pitch detection: high/low independent of volume and sample rate, chunking, silence, noise, reset and wave shape OK");
    }
}

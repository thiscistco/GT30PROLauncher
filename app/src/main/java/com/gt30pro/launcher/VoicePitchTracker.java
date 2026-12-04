package com.gt30pro.launcher;

import java.util.Arrays;

/** Local, bounded pitch-period estimator for the recognizer's optional PCM callback.
 * The sample rate is unspecified by Android, so the output is relative to the
 * first voiced frame in the current utterance, not a frequency in hertz. */
final class VoicePitchTracker {
    private static final int FRAME=2048,MIN_SAMPLES=1536;
    private final short[] ring=new short[FRAME];
    private final float[] frame=new float[FRAME];
    private int count,next,odd=-1;
    private float referencePeriod;

    /** Consume mono big-endian signed 16-bit PCM. NaN means insufficient data;
     * -1 means silence/unvoiced; 0..1 is lower..higher relative pitch. */
    float accept(byte[] bytes,boolean analyze){
        if(bytes==null)return Float.NaN;
        for(byte value:bytes){
            int b=value&255;
            if(odd<0){odd=b;continue;}
            ring[next]=(short)((odd<<8)|b);odd=-1;next=(next+1)%FRAME;if(count<FRAME)count++;
        }
        if(!analyze || count<MIN_SAMPLES)return Float.NaN;
        int start=(next-count+FRAME)%FRAME;
        float mean=0f;for(int i=0;i<count;i++){frame[i]=ring[(start+i)%FRAME];mean+=frame[i];}mean/=count;
        double energy=0;for(int i=0;i<count;i++){frame[i]-=mean;energy+=frame[i]*frame[i];}
        if(energy/count<40000.0)return -1f;
        int maxLag=Math.min(768,count/2-1);double prev2=0,prev=0;
        for(int lag=16;lag<=maxLag;lag++){
            double cross=0,a=0,b=0;
            for(int i=0;i<count-lag;i++){float x=frame[i],y=frame[i+lag];cross+=x*y;a+=x*x;b+=y*y;}
            double corr=a>0 && b>0?cross/Math.sqrt(a*b):0;
            // First strong local maximum avoids selecting a later multiple of the fundamental.
            if(lag>17 && prev>=.80 && prev>=prev2 && prev>corr){
                float period=lag-1;
                if(referencePeriod<=0)referencePeriod=period;
                double octaves=Math.log(referencePeriod/period)/Math.log(2.0);
                return (float)Math.max(0.0,Math.min(1.0,.5+octaves*.5));
            }
            prev2=prev;prev=corr;
        }
        return -1f;
    }
    /** Missing chunks must not be joined, but the current utterance keeps its pitch reference. */
    void discardAudio(){Arrays.fill(ring,(short)0);Arrays.fill(frame,0f);count=next=0;odd=-1;}
    void clear(){discardAudio();referencePeriod=0;}
}

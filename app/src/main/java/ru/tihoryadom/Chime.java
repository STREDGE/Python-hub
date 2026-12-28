package ru.tihoryadom;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;

/** Two quiet water drops and a softer echo. Playback and WAV preview share the same samples. */
final class Chime {
    static final int RATE=24000;
    private static final short[] SOUND=phrase();
    private final AudioTrack[] drops=new AudioTrack[4];
    private int next;

    static short[] preview(){return SOUND.clone();}

    private static short[] phrase(){
        short[] pcm=new short[RATE*9/10];
        for(int i=0;i<pcm.length;i++){
            double t=i/(double)RATE;
            double signal=drop(t,329.63)+.78*drop(t-.155,493.88)+.32*drop(t-.31,440);
            double fade=Math.min(1,(pcm.length-1-i)/2400.0);
            pcm[i]=(short)Math.round(3500*signal*fade*fade);
        }
        return pcm;
    }

    private static double drop(double t,double hz){
        if(t<=0)return 0;
        // A little upward glide during the attack, gently damped overtones.
        double phase=2*Math.PI*hz*(t-.006*(1-Math.exp(-t*48)));
        double rise=Math.min(1,t/.038);
        double envelope=(.5-.5*Math.cos(Math.PI*rise))*Math.exp(-t*6.5);
        return envelope*(Math.sin(phase)+.065*Math.exp(-t*9)*Math.sin(phase*2.013));
    }

    boolean play(){
        AudioTrack track=drops[next];
        try{
            if(track==null){
                track=new AudioTrack.Builder()
                    .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                    .setAudioFormat(new AudioFormat.Builder().setSampleRate(RATE)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                    .setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(SOUND.length*2).build();
                drops[next]=track;
                if(track.write(SOUND,0,SOUND.length)!=SOUND.length){close();return false;}
            }else{
                track.stop();
                if(track.reloadStaticData()!=AudioTrack.SUCCESS){close();return false;}
            }
            track.play();
            next=(next+1)%drops.length;
            return true;
        }catch(RuntimeException unavailable){
            close();
            return false;
        }
    }

    void close(){
        for(int i=0;i<drops.length;i++)if(drops[i]!=null){
            drops[i].release();
            drops[i]=null;
        }
    }
}

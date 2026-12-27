package ru.tihoryadom;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;

/** A short three-note major chord with a soft attack, synthesised on the phone. */
final class Chime {
    static final int RATE=24000;
    private static final short[] SOUND=phrase();
    private AudioTrack track;

    static short[] preview(){return SOUND.clone();}

    private static short[] phrase(){
        short[] pcm=new short[RATE*7/10];
        double[] pitches={523.251,659.255,783.991};
        for(int i=0;i<pcm.length;i++){
            double sample=0;
            for(int j=0;j<pitches.length;j++){
                double t=i/(double)RATE-j*.100;
                if(t<0)continue;
                double phase=2*Math.PI*pitches[j]*t;
                double envelope=(1-Math.exp(-t*190))*Math.exp(-t*8);
                sample+=envelope*(Math.sin(phase)+.12*Math.sin(2*phase)+.035*Math.sin(3*phase));
            }
            double fade=Math.min(1,(pcm.length-1-i)/1200.0);
            pcm[i]=(short)Math.round(5900*sample*fade);
        }
        return pcm;
    }

    boolean play(){
        try{
            if(track==null){
                track=new AudioTrack.Builder()
                    .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                    .setAudioFormat(new AudioFormat.Builder().setSampleRate(RATE)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                    .setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(SOUND.length*2).build();
                if(track.write(SOUND,0,SOUND.length)!=SOUND.length){close();return false;}
            }else{
                track.stop();
                if(track.reloadStaticData()!=AudioTrack.SUCCESS){close();return false;}
            }
            track.play();
            return true;
        }catch(RuntimeException unavailable){
            close();
            return false;
        }
    }

    void close(){
        if(track!=null){
            track.release();
            track=null;
        }
    }
}

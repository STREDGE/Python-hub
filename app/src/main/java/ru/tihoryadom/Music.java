package ru.tihoryadom;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.os.Build;
import android.widget.ImageButton;
import android.widget.Toast;

/** One foreground player for the activity. Voice and practice cues are independent. */
final class Music {
    private static final String KEY = "music.enabled";
    private final QuietActivity host;
    private final AudioManager audio;
    private final AudioFocusRequest focus;
    private MediaPlayer player;
    private ImageButton control;
    private boolean wanted, foreground, requested, listening, headset;
    private final BroadcastReceiver unplugged = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            if (AudioManager.ACTION_AUDIO_BECOMING_NOISY.equals(i.getAction())) select(false);
        }
    };

    Music(QuietActivity host) {
        this.host = host;
        audio = host.getSystemService(AudioManager.class);
        String mode=host.read(KEY);
        headset = "headset".equals(mode);
        wanted = headset || "on".equals(mode);
        focus = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                .setOnAudioFocusChangeListener(this::changed).build();
    }

    ImageButton button() {
        ImageButton button = new ImageButton(host);
        button.setPadding(0,0,0,0);
        button.setTag("music");
        button.setOnClickListener(v -> {
            select(!wanted);
            Toast.makeText(host, wanted ? "Музыка включена" : "Музыка выключена", Toast.LENGTH_SHORT).show();
        });
        bind(button);
        return button;
    }

    void bind(ImageButton button) {
        control = button;
        refresh();
    }

    private void refresh() {
        if (control==null) return;
        control.setSelected(wanted);
        control.setImageResource(wanted ? R.drawable.music_on : R.drawable.music_off);
        control.setContentDescription(wanted ? "Выключить музыку" : "Включить музыку");
        control.setTooltipText(control.getContentDescription());
        control.setBackground(new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x44667344),
            host.shape(wanted ? QuietActivity.MOSS : 0xffece6cf, 24, 0),null));
    }

    private void select(boolean on) {
        wanted = on;
        if (on && foreground) start();
        else pause();
        if (!on || wanted) host.save(KEY, wanted ? (headset ? "headset" : "on") : "off");
        refresh();
    }

    void resume() {
        foreground = true;
        if (wanted && headset && !hasHeadset()) select(false);
        else if (wanted) start();
    }

    private boolean hasHeadset() {
        for (AudioDeviceInfo d:audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS)) {
            switch(d.getType()) {
                case AudioDeviceInfo.TYPE_WIRED_HEADSET:
                case AudioDeviceInfo.TYPE_WIRED_HEADPHONES:
                case AudioDeviceInfo.TYPE_USB_HEADSET:
                case AudioDeviceInfo.TYPE_BLE_HEADSET:
                case AudioDeviceInfo.TYPE_BLUETOOTH_A2DP:
                    return true;
            }
        }
        return false;
    }

    void suspend() {
        if (wanted && !headset && hasHeadset()) {
            headset=true;
            host.save(KEY,"headset");
        }
        foreground = false;
        pause();
    }

    boolean playing() {return player != null && player.isPlaying();}

    private void start() {
        try {
            if (player == null) {
                player = MediaPlayer.create(host,R.raw.ryadom);
                if (player==null) throw new IllegalStateException();
                player.setOnErrorListener((mp,what,extra) -> {unavailable();return true;});
                player.setLooping(true);
            }
            if (!requested) {
                requested = audio.requestAudioFocus(focus) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
                if (!requested) {unavailable();return;}
            }
            if (!listening) {
                IntentFilter filter = new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY);
                if (Build.VERSION.SDK_INT>=33) host.registerReceiver(unplugged,filter,Context.RECEIVER_NOT_EXPORTED);
                else host.registerReceiver(unplugged,filter);
                listening=true;
            }
            headset=hasHeadset();
            player.setVolume(.48f,.48f);
            player.start();
        } catch (RuntimeException error) {unavailable();}
    }

    private void changed(int change) {
        if (!foreground || !wanted || !requested || player==null) return;
        if (change == AudioManager.AUDIOFOCUS_GAIN) start();
        else if (change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK) player.setVolume(.13f,.13f);
        else if (change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) player.pause();
        else if (change == AudioManager.AUDIOFOCUS_LOSS) interrupt();
    }

    private void pause() {
        if (listening) {host.unregisterReceiver(unplugged);listening=false;}
        if (playing()) player.pause();
        if (requested) {requested=false;audio.abandonAudioFocusRequest(focus);}
    }

    // An interruption silences this session without overwriting the user's saved choice.
    private void interrupt() {
        wanted=false;
        pause();
        refresh();
    }

    private void unavailable() {
        if (player != null) {player.release();player=null;}
        interrupt();
        host.toast("Музыка сейчас недоступна. Можно попробовать ещё раз позже.");
    }

    void close() {
        suspend();
        if (player != null) {player.release();player=null;}
        control=null;
    }
}

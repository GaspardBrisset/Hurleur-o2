package fr.gaspard.hurleur;

import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.res.AssetFileDescriptor;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Handler;
import android.os.IBinder;
import android.os.PowerManager;
import android.os.SystemClock;
import android.os.Vibrator;
import android.provider.Settings;

/** Fait le bruit : son en boucle sur le canal alarme, volume au maximum, vibration. */
public class AlarmService extends Service {
    private static final long RING_MS = 3 * 60000L, RAMP_MS = 10000L;
    private final Handler handler = new Handler();
    private MediaPlayer player;
    private PowerManager.WakeLock lock;
    private boolean ringing;
    private long since;

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            long el = SystemClock.elapsedRealtime() - since;
            if (el >= RING_MS) {            // personne n'a répondu : silence, puis rappel
                Alarms.snooze(AlarmService.this, true);
                return;
            }
            maxVolume();
            float v = Math.min(1f, 0.3f + 0.7f * el / RAMP_MS);
            try { if (player != null) player.setVolume(v, v); } catch (Exception ignored) { }
            handler.postDelayed(this, 1000);
        }
    };

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        startForeground(Notifs.ID_RING, Notifs.ringing(this));
        if (Store.state(this) != Store.RINGING) {
            stopSelf();
            return START_NOT_STICKY;
        }
        AudioManager am = audio();
        if (am.getMode() == AudioManager.MODE_IN_CALL || am.getMode() == AudioManager.MODE_IN_COMMUNICATION) {
            Alarms.snooze(this, false);     // en appel : on réessaie plus tard
            return START_NOT_STICKY;
        }
        if (Settings.canDrawOverlays(this)) {
            try { startActivity(Notifs.alarmIntent(this)); } catch (Exception ignored) { }
        }
        Dnd.breakThrough(this);
        if (!ringing) begin();
        return START_STICKY;
    }

    private AudioManager audio() { return (AudioManager) getSystemService(Context.AUDIO_SERVICE); }

    private void begin() {
        ringing = true;
        since = SystemClock.elapsedRealtime();
        lock = ((PowerManager) getSystemService(Context.POWER_SERVICE)).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "hurleur:sonne");
        lock.acquire(RING_MS + 30000);
        if (Store.p(this).getInt("oldVolume", -1) < 0)
            Store.p(this).edit().putInt("oldVolume", audio().getStreamVolume(AudioManager.STREAM_ALARM)).commit();
        audio().requestAudioFocus(null, AudioManager.STREAM_ALARM, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT);
        play(Store.sound(this));
        try {
            ((Vibrator) getSystemService(Context.VIBRATOR_SERVICE)).vibrate(new long[] {0, 900, 300}, 0, attrs());
        } catch (Exception ignored) { }
        handler.post(tick);
    }

    private static AudioAttributes attrs() {
        return new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
    }

    private void play(final int sound) {
        release();
        try {
            player = new MediaPlayer();
            player.setAudioAttributes(attrs());
            if (sound == 1) {
                Uri u = RingtoneManager.getActualDefaultRingtoneUri(this, RingtoneManager.TYPE_ALARM);
                player.setDataSource(this, u);
            } else {
                AssetFileDescriptor f = getResources().openRawResourceFd(R.raw.sirene);
                player.setDataSource(f.getFileDescriptor(), f.getStartOffset(), f.getLength());
                f.close();
            }
            player.setLooping(true);
            player.setVolume(0.3f, 0.3f);
            player.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                @Override public boolean onError(MediaPlayer m, int a, int b) {
                    if (sound != 0) play(0);
                    return true;
                }
            });
            player.prepare();
            player.start();
        } catch (Exception e) {
            if (sound != 0) play(0);
            else Store.log(this, "Erreur son : " + e);
        }
    }

    private void maxVolume() {
        try {
            AudioManager am = audio();
            int max = am.getStreamMaxVolume(AudioManager.STREAM_ALARM);
            if (am.getStreamVolume(AudioManager.STREAM_ALARM) < max) am.setStreamVolume(AudioManager.STREAM_ALARM, max, 0);
        } catch (Exception ignored) { }
    }

    private void release() {
        if (player == null) return;
        try { player.release(); } catch (Exception ignored) { }
        player = null;
    }

    @Override public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        release();
        ((Vibrator) getSystemService(Context.VIBRATOR_SERVICE)).cancel();
        audio().abandonAudioFocus(null);
        int old = Store.p(this).getInt("oldVolume", -1);
        if (old >= 0) {
            try { audio().setStreamVolume(AudioManager.STREAM_ALARM, old, 0); } catch (Exception ignored) { }
            Store.p(this).edit().remove("oldVolume").commit();
        }
        if (lock != null && lock.isHeld()) lock.release();
        stopForeground(true);
        super.onDestroy();
    }
}

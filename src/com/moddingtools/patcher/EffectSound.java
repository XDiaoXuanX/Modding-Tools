package com.moddingtools.patcher;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.media.MediaPlayer;

/**
 * Suara efek v4.2 — satu loop per efek, diputar MediaPlayer.
 *
 * File WAV hasil sintesis di host (BUKAN audio berhak cipta) di
 * assets/effects/: snow.wav (angin lembut), sakura.wav (desir),
 * blood.wav (tetesan), water.wav (air mengalir), firework.wav
 * (ledakan + gemeretak, v4.6), thunder.wav (guntur, v4.6).
 * Volume rendah (0.3) supaya tidak mengejutkan; setLooping(true).
 *
 * Siklus hidup: start() dipanggil applyEffect/onResume, pause() di
 * onPause (player dipertahankan supaya bisa lanjut), stop() bila efek
 * mati / suara dimatikan, release() di onDestroy. Bila efek diganti
 * saat sedang bunyi, player lama dilepas dan yang baru dibuat.
 * Semua method null-safe dan menelan kegagalan MediaPlayer (suara
 * adalah pelengkap — jangan pernah crash-kan aplikasi).
 */
public final class EffectSound {

    /** Volume loop — pelan. */
    public static final float VOLUME = 0.3f;

    /** Nama file WAV per efek; null bila efek mati / tidak dikenal. */
    public static String assetFor(String effect) {
        if (ThemeManager.EFFECT_SNOW.equals(effect)) return "effects/snow.wav";
        if (ThemeManager.EFFECT_SAKURA.equals(effect)) return "effects/sakura.wav";
        if (ThemeManager.EFFECT_BLOOD.equals(effect)) return "effects/blood.wav";
        if (ThemeManager.EFFECT_WATER.equals(effect)) return "effects/water.wav";
        if (ThemeManager.EFFECT_FIREWORK.equals(effect)) return "effects/firework.wav";
        if (ThemeManager.EFFECT_THUNDER.equals(effect)) return "effects/thunder.wav";
        return null;
    }

    private MediaPlayer player;
    private String currentEffect;

    /** Mulai (atau lanjutkan bila efek sama dan player masih ada). */
    public synchronized void start(Context ctx, String effect) {
        String asset = assetFor(effect);
        if (asset == null || ctx == null) {
            stop();
            return;
        }
        if (player != null && effect.equals(currentEffect)) {
            try {
                if (!player.isPlaying()) player.start();
            } catch (Exception ignored) {
            }
            return;
        }
        stop();
        try {
            AssetFileDescriptor fd = ctx.getAssets().openFd(asset);
            MediaPlayer mp = new MediaPlayer();
            mp.setDataSource(fd.getFileDescriptor(), fd.getStartOffset(), fd.getLength());
            fd.close();
            mp.setLooping(true);
            mp.setVolume(VOLUME, VOLUME);
            mp.prepare();
            mp.start();
            player = mp;
            currentEffect = effect;
        } catch (Exception ignored) {
            player = null;
            currentEffect = null;
        }
    }

    /** Jeda (player dipertahankan — lanjut via start() dengan efek sama). */
    public synchronized void pause() {
        try {
            if (player != null && player.isPlaying()) player.pause();
        } catch (Exception ignored) {
        }
    }

    /** Berhenti + lepas player. */
    public synchronized void stop() {
        try {
            if (player != null) {
                try { player.stop(); } catch (Exception ignored) {}
                player.release();
            }
        } catch (Exception ignored) {
        } finally {
            player = null;
            currentEffect = null;
        }
    }

    /** Lepas player (onDestroy). */
    public synchronized void release() {
        stop();
    }

    public synchronized boolean isPlaying() {
        try {
            return player != null && player.isPlaying();
        } catch (Exception e) {
            return false;
        }
    }

    public synchronized String getCurrentEffect() { return currentEffect; }
}

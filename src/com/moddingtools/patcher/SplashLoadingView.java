package com.moddingtools.patcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

/**
 * v4.28: tampilan loading Splash — bar berisi animasi air (gelombang
 * bergerak) yang terisi dari kiri ke kanan mengikuti progres 0..100%,
 * dengan hewan (kucing) berjalan di atas bar: posisi hewan mengikuti
 * ujung isian air, kaki berayun + badan naik-turun + ekor bergoyang
 * selama animasi berjalan.
 *
 * Semua warna disetel dari ThemeManager lewat setColors() (dipanggil
 * MainActivity.refreshTheme) — tidak ada warna tema yang di-hardcode
 * di sini, jadi Terang/Gelap/aksen/custom selalu diikuti. View ini
 * murni gambar (tidak menangkap sentuhan).
 */
public class SplashLoadingView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();

    private float progress = 0f; // 0..1
    private boolean animating = false;

    // Warna tema (diisi setColors; nilai awal netral sebelum tema masuk).
    private int colorTrack = 0xFFE0E0E0;
    private int colorWater = 0xFF2196F3;
    private int colorWaterLight = 0xFF64B5F6;
    private int colorAnimal = 0xFF424242;
    private int colorAnimalBelly = 0xFFFFFFFF;
    private int colorEye = 0xFFFFFFFF;

    public SplashLoadingView(Context context) {
        super(context);
        init();
    }

    public SplashLoadingView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        setClickable(false);
        setFocusable(false);
    }

    /** Warna dari tema aktif: air = aksen, hewan = teks utama. */
    public void setColors(int accent, int surface, int textPrimary, int background) {
        colorWater = accent;
        colorWaterLight = ThemeManager.blend(accent, 0xFFFFFFFF, 0.35f);
        colorTrack = ThemeManager.blend(surface, textPrimary, 0.12f);
        colorAnimal = textPrimary;
        colorAnimalBelly = background;
        colorEye = background;
        invalidate();
    }

    /** Progres isian 0..1 (di-clamp). */
    public void setProgress(float p) {
        progress = p < 0f ? 0f : (p > 1f ? 1f : p);
        invalidate();
    }

    public float getProgress() {
        return progress;
    }

    /** Mulai/berhenti animasi gelombang + langkah hewan. */
    public void setAnimating(boolean on) {
        animating = on;
        invalidate();
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;
        long now = System.currentTimeMillis();
        float phase = animating ? (now % 4000L) / 4000f * (float) (Math.PI * 2) : 0f;

        float pad = dp(8);
        float barH = dp(26);
        float barTop = h - barH - dp(6);
        float barLeft = pad;
        float barRight = w - pad;
        float barW = barRight - barLeft;
        float radius = barH / 2f;

        // Rel bar (track) kosong.
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(colorTrack);
        rect.set(barLeft, barTop, barRight, barTop + barH);
        canvas.drawRoundRect(rect, radius, radius, paint);

        // Isian air: terpotong bentuk bar, permukaan gelombang bergerak.
        float fillW = barW * progress;
        if (fillW > 1f) {
            canvas.save();
            path.reset();
            path.addRoundRect(rect, radius, radius, Path.Direction.CW);
            canvas.clipPath(path);
            drawWater(canvas, barLeft, barTop, fillW, barH, phase, colorWaterLight, dp(3.5f), 0f);
            drawWater(canvas, barLeft, barTop, fillW, barH, phase, colorWater, dp(2.5f),
                    (float) Math.PI);
            // Gelembung kecil naik di dalam air.
            paint.setColor(colorWaterLight);
            for (int i = 0; i < 5; i++) {
                float bx = barLeft + fillW * (0.15f + 0.18f * i);
                float rise = animating
                        ? ((now / 14L + i * 37L) % (long) Math.max(1f, barH - dp(8)))
                        : dp(6);
                float by = barTop + barH - dp(5) - rise;
                if (by > barTop + dp(4)) canvas.drawCircle(bx, by, dp(1.8f), paint);
            }
            canvas.restore();
        }

        // Hewan berjalan di atas bar, mengikuti ujung isian air.
        float animalX = barLeft + fillW;
        // Jaga hewan tetap di dalam area gambar di awal/akhir.
        animalX = Math.max(barLeft + dp(26), Math.min(barRight - dp(10), animalX));
        drawAnimal(canvas, animalX, barTop, phase);
        if (animating) postInvalidateDelayed(16);
    }

    /** Satu lapis air: permukaan sinus bergerak + badan air di bawahnya. */
    private void drawWater(Canvas canvas, float left, float top, float fillW,
                           float barH, float phase, int color, float amp, float phaseOff) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
        path.reset();
        float surfaceY = top + dp(5);
        path.moveTo(left, top + barH);
        path.lineTo(left, surfaceY + (float) Math.sin(phase + phaseOff) * amp);
        float step = Math.max(dp(6), fillW / 24f);
        for (float x = left; x <= left + fillW; x += step) {
            float y = surfaceY + (float) Math.sin(
                    phase + phaseOff + (x - left) / dp(26) * (float) Math.PI) * amp;
            path.lineTo(x, y);
        }
        path.lineTo(left + fillW, top + barH);
        path.close();
        canvas.drawPath(path, paint);
    }

    /**
     * Kucing tampak samping berjalan ke kanan: badan, kepala + telinga,
     * ekor bergoyang, 4 kaki berayun bergantian, badan naik-turun.
     * (cx, groundY) = titik tengah badan di permukaan bar.
     */
    private void drawAnimal(Canvas canvas, float cx, float groundY, float phase) {
        float bob = animating ? (float) Math.abs(Math.sin(phase * 3f)) * dp(2.5f) : 0f;
        float bodyW = dp(44);
        float bodyH = dp(22);
        float legLen = dp(15);
        float bodyCy = groundY - legLen - bodyH / 2f - bob;

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(colorAnimal);

        // Kaki (digambar dulu, di belakang badan): ayunan sinus bergantian.
        float[] legX = {-0.36f, -0.22f, 0.24f, 0.38f};
        for (int i = 0; i < legX.length; i++) {
            float swing = animating
                    ? (float) Math.sin(phase * 3f + (i % 2 == 0 ? 0f : (float) Math.PI)) * dp(7)
                    : 0f;
            float hipX = cx + legX[i] * bodyW;
            float hipY = bodyCy + bodyH * 0.32f;
            paint.setStrokeWidth(dp(4.5f));
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStyle(Paint.Style.STROKE);
            canvas.drawLine(hipX, hipY, hipX + swing, groundY - bob * 0.4f, paint);
        }
        paint.setStyle(Paint.Style.FILL);

        // Ekor: kurva ke atas-belakang, ujung bergoyang.
        float wag = animating ? (float) Math.sin(phase * 3f) * dp(4) : 0f;
        paint.setStrokeWidth(dp(4.5f));
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStyle(Paint.Style.STROKE);
        path.reset();
        path.moveTo(cx - bodyW * 0.48f, bodyCy - dp(2));
        path.quadTo(cx - bodyW * 0.72f, bodyCy - dp(14),
                cx - bodyW * 0.62f + wag, bodyCy - dp(26));
        canvas.drawPath(path, paint);
        paint.setStyle(Paint.Style.FILL);

        // Badan.
        rect.set(cx - bodyW / 2f, bodyCy - bodyH / 2f,
                cx + bodyW / 2f, bodyCy + bodyH / 2f);
        canvas.drawOval(rect, paint);
        // Perut lebih terang.
        paint.setColor(colorAnimalBelly);
        rect.set(cx - bodyW * 0.30f, bodyCy + bodyH * 0.08f,
                cx + bodyW * 0.34f, bodyCy + bodyH * 0.48f);
        canvas.drawOval(rect, paint);

        // Kepala di depan (kanan) + telinga segitiga + moncong.
        paint.setColor(colorAnimal);
        float headR = dp(12);
        float headCx = cx + bodyW * 0.52f;
        float headCy = bodyCy - dp(9);
        path.reset();
        path.moveTo(headCx - headR * 0.75f, headCy - headR * 0.55f);
        path.lineTo(headCx - headR * 0.55f, headCy - headR * 1.35f);
        path.lineTo(headCx - headR * 0.05f, headCy - headR * 0.85f);
        path.close();
        canvas.drawPath(path, paint);
        path.reset();
        path.moveTo(headCx + headR * 0.15f, headCy - headR * 0.85f);
        path.lineTo(headCx + headR * 0.55f, headCy - headR * 1.35f);
        path.lineTo(headCx + headR * 0.80f, headCy - headR * 0.45f);
        path.close();
        canvas.drawPath(path, paint);
        canvas.drawCircle(headCx, headCy, headR, paint);
        // Mata.
        paint.setColor(colorEye);
        canvas.drawCircle(headCx + headR * 0.38f, headCy - headR * 0.12f, dp(2f), paint);
    }
}

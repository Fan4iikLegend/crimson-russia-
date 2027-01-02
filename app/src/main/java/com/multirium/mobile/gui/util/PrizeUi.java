package com.multirium.mobile.gui.util;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import com.multirium.mobile.R;
import com.multirium.mobile.gui.network.ModelPreview;

import java.util.Random;

/** Малиновый стиль: карточки призов, экран приза и рулетка. Типы как в стэше: 0 деньги, 1 CC, 2 предмет, 3 машина. */
public final class PrizeUi {
    public static final int CRIMSON = 0xFFD0103A, DARK = 0xFF0B0406, PANEL = 0xFF1C0A10, GRAY = 0xFFB59AA2;
    private static final int[][] SAMPLES = {{0, 25000}, {1, 100}, {2, 20000}, {2, 30000}, {2, 40000},
            {2, 80029}, {2, 80046}, {2, 80170}, {2, 108926}, {2, 108929}, {3, 405}, {3, 402}, {3, 400}};

    public final Activity a;
    public final FrameLayout screen;
    /** Пикселей в одной единице макета 1600x720. */
    public final float k;
    public final int w, h;

    /** Полноэкранный слой поверх root; размеры внутри задаются в единицах макета. */
    public PrizeUi(Activity a, ViewGroup root) {
        this.a = a;
        int pw = root.getWidth() > 0 ? root.getWidth() : a.getResources().getDisplayMetrics().widthPixels;
        int ph = root.getHeight() > 0 ? root.getHeight() : a.getResources().getDisplayMetrics().heightPixels;
        k = Math.min(pw / 1600f, ph / 720f);
        w = Math.round(pw / k);
        h = Math.round(ph / k);
        screen = new FrameLayout(a);
        screen.setClickable(true);
        screen.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF070203, 0xFF1A0509, 0xFF520A1B}));
        screen.setElevation(100f);
        root.addView(screen, new ViewGroup.LayoutParams(-1, -1));
        screen.bringToFront();
    }

    public void close() {
        ViewGroup parent = (ViewGroup) screen.getParent();
        if (parent != null) parent.removeView(screen);
    }

    public int px(float v) { return Math.round(v * k); }

    public <T extends View> T put(ViewGroup p, T v, float x, float y, float vw, float vh) {
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(px(vw), px(vh));
        lp.leftMargin = px(x);
        lp.topMargin = px(y);
        p.addView(v, lp);
        return v;
    }

    public GradientDrawable shape(float radius, int stroke, int... colors) {
        GradientDrawable g = colors.length == 1 ? new GradientDrawable()
                : new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, colors);
        if (colors.length == 1) g.setColor(colors[0]);
        g.setCornerRadius(px(radius));
        if (stroke != 0) g.setStroke(Math.max(1, px(2)), stroke);
        return g;
    }

    public TextView text(ViewGroup p, String s, float size, int color, float x, float y, float vw, float vh) {
        TextView t = new TextView(a);
        t.setText(s);
        t.setTextColor(color);
        t.setTypeface(a.getResources().getFont(R.font.din_pro_bold));
        t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, size * k);
        t.setGravity(Gravity.CENTER);
        t.setIncludeFontPadding(false);
        return put(p, t, x, y, vw, vh);
    }

    public TextView button(ViewGroup p, String s, float size, boolean primary, float x, float y, float vw, float vh, Runnable fn) {
        TextView t = text(p, s, size, Color.WHITE, x, y, vw, vh);
        t.setBackground(primary ? shape(18, 0x66FFFFFF, 0xFFF0285A, CRIMSON, 0xFF8A0A27) : shape(18, 0x55FF5A7A, 0xFF241015));
        if (fn != null) t.setOnClickListener(v -> {
            v.animate().scaleX(.93f).scaleY(.93f).setDuration(70)
                    .withEndAction(() -> { v.animate().scaleX(1).scaleY(1).setDuration(70).start(); fn.run(); }).start();
        });
        return t;
    }

    // ---------- описание приза ----------
    private static int item(int amount) { return amount >= 100000 ? 9 : amount / 10000; }
    private static int meta(int amount) { return amount >= 100000 ? amount - 90000 : amount % 10000; }

    public String name(int kind, int amount) {
        if (kind == 0) return String.format(java.util.Locale.US, "%,d ₽", amount).replace(',', ' ');
        if (kind == 1) return amount + " CC";
        if (kind == 3) return carName(amount);
        switch (item(amount)) {
            case 2: return "Бургер";
            case 3: return "Аптечка";
            case 4: return "Ремкомплект";
            case 8: return "Скин №" + meta(amount);
            case 9: return "Аксессуар №" + meta(amount);
            default: return "Предмет";
        }
    }

    public String type(int kind, int amount) {
        if (kind == 0) return "ДЕНЬГИ";
        if (kind == 1) return "CRIMSON COIN";
        if (kind == 3) return "АВТОМОБИЛЬ";
        int i = item(amount);
        return i == 8 ? "ОДЕЖДА" : i == 9 ? "АКСЕССУАР" : "РАСХОДНИК";
    }

    public static int rarity(int kind, int amount) {
        if (kind == 3) return 0xFFFFB300;
        if (kind == 0) return amount >= 100000 ? 0xFFFF2D55 : 0xFF2FBF6B;
        if (kind == 1) return amount >= 500 ? 0xFFFF2D55 : 0xFFE0486B;
        int i = item(amount);
        return i == 8 ? 0xFFB04DFF : i == 9 ? 0xFF3D8BFF : 0xFF8E8A94;
    }

    private String carName(int model) {
        try (java.io.BufferedReader in = new java.io.BufferedReader(new java.io.InputStreamReader(
                a.getAssets().open("axiom_car_names.tsv"), "UTF-8"))) {
            for (String line; (line = in.readLine()) != null; ) {
                String[] s = line.split("\\t");
                if (s.length > 1 && s[0].equals(String.valueOf(model))) return s[1];
            }
        } catch (java.io.IOException ignored) {}
        return "Автомобиль №" + model;
    }

    /** Картинка приза: 3D-превью модели, иконка предмета или монета. */
    public void picture(ViewGroup p, int kind, int amount, float x, float y, float vw, float vh) {
        int i = item(amount), model = kind == 3 ? amount : kind == 2 && (i == 8 || i == 9) ? meta(amount) : 0;
        if (model > 0) {
            ImageView v = ModelPreview.product(a, model, kind == 3 ? 1 : i == 9 ? 2 : 0, 0, false, false);
            v.setScaleType(ImageView.ScaleType.FIT_CENTER);
            put(p, v, x, y, vw, vh);
            return;
        }
        if (kind == 2) {
            String icon = i == 2 ? "burger" : i == 3 ? "heal" : "repair";
            int res = a.getResources().getIdentifier("lr_game_inventory_inv_" + icon, "drawable", a.getPackageName());
            if (res != 0) {
                ImageView v = new ImageView(a);
                v.setImageResource(res);
                put(p, v, x + vw * .12f, y + vh * .12f, vw * .76f, vh * .76f);
                return;
            }
        }
        // деньги и донат - картинками из самой игры
        ImageView v = new ImageView(a);
        v.setImageResource(kind == 0 ? R.drawable.lr_game_hud_old_icon_money : R.drawable.lr_game_donate_donate_lc);
        v.setScaleType(ImageView.ScaleType.FIT_CENTER);
        put(p, v, x, y, vw, vh);
    }

    public FrameLayout card(ViewGroup p, int kind, int amount, float x, float y, float cw, float ch) {
        FrameLayout c = put(p, new FrameLayout(a), x, y, cw, ch);
        int r = rarity(kind, amount);
        c.setBackground(shape(20, (r & 0x00FFFFFF) | 0x99000000, PANEL, PANEL, (r & 0x00FFFFFF) | 0x77000000));
        picture(c, kind, amount, 10, 8, cw - 20, ch - 66);
        TextView n = text(c, name(kind, amount), 24, Color.WHITE, 6, ch - 54, cw - 12, 30);
        n.setSingleLine(true);
        text(c, type(kind, amount), 16, r, 6, ch - 25, cw - 12, 20);
        return c;
    }

    // ---------- экран приза ----------
    /** Что это, как называется, и кнопка действия. */
    public static void detail(Activity a, ViewGroup root, int kind, int amount, String note, String action, Runnable run) {
        PrizeUi ui = new PrizeUi(a, root);
        ui.showPrize(kind, amount, note, action, run);
    }

    private void showPrize(int kind, int amount, String note, String action, Runnable run) {
        screen.removeAllViews();
        int r = rarity(kind, amount);
        float cx = w / 2f;
        put(screen, new Rays(a, r), cx - 520, h / 2f - 560, 1040, 1040);
        FrameLayout box = put(screen, new FrameLayout(a), cx - 300, 30, 600, h - 60);
        text(box, type(kind, amount), 28, r, 0, 0, 600, 40);
        text(box, name(kind, amount), 52, Color.WHITE, 0, 44, 600, 66).setSingleLine(true);
        picture(box, kind, amount, 90, 125, 420, h - 420);
        text(box, note, 24, GRAY, 0, h - 270, 600, 50);
        if (run == null) {
            button(box, action, 30, true, 130, h - 190, 340, 86, this::close);
        } else {
            button(box, action, 30, true, 20, h - 190, 340, 86, () -> { close(); run.run(); });
            button(box, "НАЗАД", 28, false, 380, h - 190, 200, 86, this::close);
        }
        box.setScaleX(.4f);
        box.setScaleY(.4f);
        box.setAlpha(0f);
        box.animate().scaleX(1).scaleY(1).alpha(1).setDuration(520).setInterpolator(new OvershootInterpolator(1.4f)).start();
    }

    /** Открытие сундука: лента крутится и останавливается на выигрыше, затем экран приза. */
    public static void roulette(Activity a, ViewGroup root, String title, int kind, int amount, String note) {
        PrizeUi ui = new PrizeUi(a, root);
        float cardW = 250, cardH = 290, step = cardW + 16;
        int winner = 34;
        ui.text(ui.screen, title, 48, Color.WHITE, 0, 70, ui.w, 70);
        float stripY = (ui.h - cardH) / 2f;
        FrameLayout strip = ui.put(ui.screen, new FrameLayout(a), 0, stripY, step * (winner + 5), cardH);
        Random random = new Random();
        for (int i = 0; i < winner + 5; i++) {
            int[] s = i == winner ? new int[]{kind, amount} : SAMPLES[random.nextInt(SAMPLES.length)];
            ui.card(strip, s[0], s[1], i * step, 0, cardW, cardH);
        }
        View marker = ui.put(ui.screen, new View(a), ui.w / 2f - 3, stripY - 24, 6, cardH + 48);
        marker.setBackground(ui.shape(3, 0, CRIMSON));
        float end = ui.px(ui.w / 2f - (winner * step + cardW / 2f));
        ValueAnimator spin = ValueAnimator.ofFloat(ui.px(ui.w / 2f), end);
        spin.setDuration(5200);
        spin.setInterpolator(new DecelerateInterpolator(2.4f));
        final int[] last = {0};
        spin.addUpdateListener(v -> {
            float x = (float) v.getAnimatedValue();
            strip.setTranslationX(x);
            int passed = (int) ((ui.px(ui.w / 2f) - x) / ui.px(step));
            if (passed != last[0]) {
                last[0] = passed;
                marker.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK);
            }
        });
        spin.start();
        ui.screen.postDelayed(() -> {
            if (ui.screen.getParent() != null) ui.showPrize(kind, amount, note, "ОТЛИЧНО", null);
        }, 5800);
    }

    /** Вращающиеся лучи и искры за призом. */
    private static final class Rays extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int color;
        private final long start = android.os.SystemClock.uptimeMillis();

        Rays(Activity a, int color) { super(a); this.color = color & 0x00FFFFFF; }

        @Override protected void onDraw(Canvas c) {
            float r = getWidth() / 2f, t = (android.os.SystemClock.uptimeMillis() - start) / 1000f;
            paint.setShader(new RadialGradient(r, r, r, 0x66000000 | color, color, Shader.TileMode.CLAMP));
            RectF box = new RectF(0, 0, r * 2, r * 2);
            for (int i = 0; i < 14; i++) c.drawArc(box, t * 14 + i * 360f / 14, 11, true, paint);
            paint.setShader(null);
            for (int i = 0; i < 36; i++) {
                float phase = (t * (.18f + (i % 5) * .04f) + i * .137f) % 1f;
                double angle = i * 2.399963;
                paint.setColor(((int) (220 * (1 - phase)) << 24) | (i % 3 == 0 ? 0xFFFFFF : color));
                c.drawCircle(r + (float) Math.cos(angle) * phase * r * .8f,
                        r + (float) Math.sin(angle) * phase * r * .8f, getWidth() / 260f * (1 + i % 3), paint);
            }
            postInvalidateOnAnimation();
        }
    }
}

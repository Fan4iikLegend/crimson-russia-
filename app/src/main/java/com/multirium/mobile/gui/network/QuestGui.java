package com.multirium.mobile.gui.network;

import android.view.View;
import android.view.ViewGroup;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.TextView;

import com.multirium.mobile.core.Samp;
import com.multirium.mobile.gui.util.PrizeUi;

import org.json.JSONObject;

import java.util.ArrayDeque;

/** Задания: стартовый экран первого задания, панель прогресса и баннер "выполнено". */
final class QuestGui implements ServerGuiManager.Screen {
    private final Samp a;
    private FrameLayout panel;
    private PrizeUi intro;
    private boolean introShown;
    private String shown = "";
    private final ArrayDeque<String[]> done = new ArrayDeque<>();
    private FrameLayout banner;

    QuestGui(Samp activity) { a = activity; }

    public void show(JSONObject data) { update(data); }
    public void close(JSONObject data) { a.runOnUiThread(this::hidePanel); }
    public void reset() {
        a.runOnUiThread(() -> {
            hidePanel();
            if (intro != null) { intro.close(); intro = null; }
            if (banner != null) remove(banner);
            banner = null;
            done.clear();
            introShown = false;
        });
    }

    public void update(JSONObject d) {
        a.runOnUiThread(() -> {
            if (a.isFinishing() || a.mHudManager == null) return;
            if (d.optInt("done") == 1) {
                done.add(new String[]{d.optString("title"), d.optString("reward")});
                nextBanner();
                return;
            }
            String title = d.optString("title").replace('\n', ' ');
            int id = d.optInt("id"), earned = d.optInt("earned"), target = d.optInt("target");
            if (title.isEmpty() || (id == 10 && earned >= target)) { hidePanel(); return; }
            showPanel(title, earned, target);
            if (id == 10 && !introShown) { introShown = true; showIntro(title); }
        });
    }

    private void showIntro(String title) {
        intro = new PrizeUi(a, a.getBackUILayout());
        PrizeUi ui = intro;
        ui.text(ui.screen, "НОВОЕ ЗАДАНИЕ", 30, 0xFFFF5A7A, 0, 150, ui.w, 44);
        ui.text(ui.screen, title, 60, 0xFFFFFFFF, 60, 210, ui.w - 120, 150).setMaxLines(2);
        ui.picture(ui.screen, 0, 1000, ui.w / 2f - 130, 370, 260, 180);
        ui.button(ui.screen, "НАЧАТЬ", 32, true, ui.w / 2f - 200, ui.h - 130, 400, 90, () -> { ui.close(); intro = null; });
    }

    private void showPanel(String title, int earned, int target) {
        String key = title + earned + "/" + target;
        if (key.equals(shown) && panel != null) return;
        hidePanel();
        shown = key;
        ViewGroup hud = a.mHudManager.viewGroup;
        int w = hud.getWidth() > 0 ? hud.getWidth() : a.getResources().getDisplayMetrics().widthPixels;
        int h = hud.getHeight() > 0 ? hud.getHeight() : a.getResources().getDisplayMetrics().heightPixels;
        float k = Math.min(w / 1600f, h / 720f);
        panel = new FrameLayout(a);
        androidx.constraintlayout.widget.ConstraintLayout.LayoutParams lp =
                new androidx.constraintlayout.widget.ConstraintLayout.LayoutParams(Math.round(360 * k), Math.round(124 * k));
        lp.rightToRight = lp.topToTop = 0;
        lp.setMargins(0, Math.round(200 * k), Math.round(14 * k), 0);
        hud.addView(panel, lp);
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT, new int[]{0xCC1C0A10, 0xE6520A1B});
        bg.setCornerRadius(16 * k);
        bg.setStroke(Math.max(1, Math.round(2 * k)), 0x99FF4D74);
        panel.setBackground(bg);
        line(panel, k, "ЗАДАНИЕ", 18, 0xFFFF5A7A, 16, 8, 328, 24);
        line(panel, k, title, 22, 0xFFFFFFFF, 16, 34, 328, 56).setMaxLines(2);
        if (target > 1) {
            bar(panel, k, 328, 0xFF3A141C);
            float part = Math.max(0f, Math.min(1f, earned / (float) target));
            if (part > 0) bar(panel, k, Math.max(10, 328 * part), 0xFFFF4D74);
            line(panel, k, earned + " / " + target, 17, 0xFFD9C3CA, 180, 8, 164, 24).setGravity(android.view.Gravity.RIGHT);
        }
    }

    private TextView line(FrameLayout p, float k, String s, float size, int color, float x, float y, float w, float h) {
        TextView t = new TextView(a);
        t.setText(s);
        t.setTextColor(color);
        t.setTypeface(a.getResources().getFont(com.multirium.mobile.R.font.din_pro_bold));
        t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, size * k);
        t.setIncludeFontPadding(false);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(Math.round(w * k), Math.round(h * k));
        lp.leftMargin = Math.round(x * k);
        lp.topMargin = Math.round(y * k);
        p.addView(t, lp);
        return t;
    }

    private void bar(FrameLayout p, float k, float width, int color) {
        View v = new View(a);
        v.setBackgroundColor(color);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(Math.round(width * k), Math.round(10 * k));
        lp.leftMargin = Math.round(16 * k);
        lp.topMargin = Math.round(100 * k);
        p.addView(v, lp);
    }

    private void hidePanel() {
        if (panel != null) remove(panel);
        panel = null;
        shown = "";
    }

    private void remove(View v) {
        ViewGroup parent = (ViewGroup) v.getParent();
        if (parent != null) parent.removeView(v);
    }

    /** Баннер не перехватывает касания, чтобы не мешать ехать. */
    private void nextBanner() {
        if (banner != null || done.isEmpty()) return;
        String[] next = done.poll();
        ViewGroup root = a.getBackUILayout();
        int w = root.getWidth() > 0 ? root.getWidth() : a.getResources().getDisplayMetrics().widthPixels;
        int h = root.getHeight() > 0 ? root.getHeight() : a.getResources().getDisplayMetrics().heightPixels;
        float k = Math.min(w / 1600f, h / 720f);
        banner = new FrameLayout(a);
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0xFFD0103A, 0xF2520A1B, 0xF21C0A10});
        bg.setCornerRadius(24 * k);
        bg.setStroke(Math.max(1, Math.round(3 * k)), 0xFFFF8AA0);
        banner.setBackground(bg);
        banner.setElevation(90f);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(Math.round(760 * k), Math.round(200 * k),
                android.view.Gravity.TOP | android.view.Gravity.CENTER_HORIZONTAL);
        lp.topMargin = Math.round(90 * k);
        root.addView(banner, lp);
        line(banner, k, "✓ ЗАДАНИЕ ВЫПОЛНЕНО", 30, 0xFFFFFFFF, 0, 22, 760, 40).setGravity(android.view.Gravity.CENTER);
        line(banner, k, next[0], 42, 0xFFFFFFFF, 20, 74, 720, 58).setGravity(android.view.Gravity.CENTER);
        line(banner, k, next[1], 26, 0xFFFFC94D, 20, 146, 720, 36).setGravity(android.view.Gravity.CENTER);
        banner.setScaleX(.3f);
        banner.setScaleY(.3f);
        banner.setAlpha(0f);
        banner.animate().scaleX(1).scaleY(1).alpha(1).setDuration(450).setInterpolator(new OvershootInterpolator()).start();
        final FrameLayout current = banner;
        current.postDelayed(() -> current.animate().alpha(0).translationY(-120 * k).setDuration(350).withEndAction(() -> {
            remove(current);
            if (banner == current) banner = null;
            nextBanner();
        }).start(), 4200);
    }
}

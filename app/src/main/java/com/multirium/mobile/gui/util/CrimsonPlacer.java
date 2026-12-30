package com.multirium.mobile.gui.util;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;

/** Ставит элементы худа/спидометра по координатам макета. tag разметки: "hud" или "speed". */
public final class CrimsonPlacer extends View implements ViewTreeObserver.OnPreDrawListener {
    private static final Object[][] HUD = {
        {"radar_container",18,11,200,200},{"menu_btn",1199,11,70,70},{"inventory_btn",1118,11,70,70},
        {"phone_button",1037,11,70,70},{"shop_btn",956,11,70,70},{"tablet_btn",1118,145,70,70},{"quest_btn",1199,145,70,70},
        {"collapse",234,10,60,60},{"recorder",234,81,60,60},{"lr_hunger_bg",234,152,60,60},{"calendar",11,222,70,70},
        {"money_count",1116,104,156,29},{"date_time",19,756,223,24}};
    private static final Object[][] SPEED = {
        {"info",215,324,30,30},{"lights",245,324,30,30},{"doorIcon",277,326,26,26},{"speedLayout",315,304,56,30},
        {"odometer_value",315,336,56,12},{"fuelLayout",380,308,92,20},{"healthLayout",380,330,92,20},
        {"leftTurnLight",495,326,28,26},{"emergency",526,326,28,26},{"rightTurnLight",555,326,28,26}};

    public CrimsonPlacer(Context c, AttributeSet a) { super(c, a); setWillNotDraw(true); }
    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); getViewTreeObserver().addOnPreDrawListener(this); }
    @Override protected void onDetachedFromWindow() { getViewTreeObserver().removeOnPreDrawListener(this); super.onDetachedFromWindow(); }

    @Override public boolean onPreDraw() {
        ViewGroup root = (ViewGroup) getParent();
        float w = root.getWidth(), h = root.getHeight();
        if (w <= 0 || h <= 0) return true;
        boolean hud = "hud".equals(getTag());
        float cw = hud ? 1280 : 800, ch = hud ? 800 : 364, k = Math.min(w / cw, h / ch);
        for (Object[] e : hud ? HUD : SPEED) {
            int id = getResources().getIdentifier((String) e[0], "id", getContext().getPackageName());
            View v = root.findViewById(id);
            if (v == null || v.getWidth() == 0 || v.getHeight() == 0) continue;
            float x = (int) e[1], y = (int) e[2], tw = (int) e[3] * k, th = (int) e[4] * k;
            float left = !hud ? (w - cw * k) / 2 + x * k : x < 400 ? x * k : w - (cw - x) * k;
            float top = !hud || y > ch / 2 ? h - (ch - y) * k : y * k;
            float s = Math.min(tw / v.getWidth(), th / v.getHeight());
            float dx = left + (tw - v.getWidth() * s) / 2, dy = top + (th - v.getHeight() * s) / 2;
            float vx = 0, vy = 0;
            for (View p = v; p != root; p = (View) p.getParent()) { vx += p.getLeft(); vy += p.getTop(); }
            ViewGroup parent = (ViewGroup) v.getParent();
            if (!(v instanceof ViewGroup)) { move(v, s, dx - vx, dy - vy, 0, 0); continue; }
            // значки-соседи, лежащие поверх кнопки, двигаются вместе с ней
            for (int i = 0; i < parent.getChildCount(); i++) {
                View n = parent.getChildAt(i);
                float cx = n.getLeft() + n.getWidth() / 2f - v.getLeft(), cy = n.getTop() + n.getHeight() / 2f - v.getTop();
                boolean onTop = n != v && n.getWidth() <= v.getWidth() && cx >= 0 && cx <= v.getWidth() && cy >= 0 && cy <= v.getHeight();
                if (n == v || onTop) move(n, s, dx - vx, dy - vy, n.getLeft() - v.getLeft(), n.getTop() - v.getTop());
            }
        }
        return true;
    }

    private static void move(View v, float s, float dx, float dy, float offX, float offY) {
        v.setPivotX(0);
        v.setPivotY(0);
        v.setScaleX(s);
        v.setScaleY(s);
        v.setTranslationX(dx + offX * (s - 1));
        v.setTranslationY(dy + offY * (s - 1));
    }
}

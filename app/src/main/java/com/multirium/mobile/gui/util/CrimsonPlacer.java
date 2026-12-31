package com.multirium.mobile.gui.util;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;

/** Ставит элементы худа/спидометра по координатам макета. tag разметки: "hud" или "speed". */
public final class CrimsonPlacer extends View implements ViewTreeObserver.OnPreDrawListener {
    private static final Object[][] HUD = {
        {"radar_container",43,45,144,144,""},{"inventory_btn",937,31,56,51,"cr_hud_inv"},{"shop_btn",1004,26,62,56,"cr_hud_shop"},
        {"tablet_btn",1071,31,56,51,"cr_hud_tablet"},{"quest_btn",1137,31,56,51,"cr_hud_vip"},{"menu_btn",1204,31,56,51,"cr_hud_menu"},
        {"recorder",221,29,41,39,"cr_hud_cam"},{"calendar",221,84,41,39,"cr_hud_bind"},{"collapse",221,140,41,39,"cr_hud_chat"},
        {"money_count",1121,92,138,43,""},{"date_time",94,521,100,34,""}};
    private static final Object[][] SPEED = {
        {"info",694,1052,92,68,"cr_spd_plate"},{"lights",788,1052,92,68,"cr_spd_plate"},{"doorIcon",881,1052,92,68,"cr_spd_plate"},
        {"speedLayout",1034,974,142,100,""},{"odometer_value",1010,1080,174,32,""},{"fuelLayout",1220,1036,291,52,""},
        {"healthLayout",1221,996,222,35,""},{"leftTurnLight",1587,1052,92,68,"cr_spd_left"},{"emergency",1680,1052,92,68,"cr_spd_alarm"},
        {"rightTurnLight",1773,1052,92,68,"cr_spd_right"}};
    private static final String[] HIDDEN = {"phone_button", "lr_hunger_bg", "lr_hunger_value", "lr_money_bg", "money_count_icon"};

    public CrimsonPlacer(Context c, AttributeSet a) { super(c, a); setWillNotDraw(true); }
    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); getViewTreeObserver().addOnPreDrawListener(this); }
    @Override protected void onDetachedFromWindow() { getViewTreeObserver().removeOnPreDrawListener(this); super.onDetachedFromWindow(); }

    private final java.util.HashMap<String, FrameLayout> boxes = new java.util.HashMap<>();
    private final java.util.HashMap<String, View[]> chains = new java.util.HashMap<>();

    private View find(View root, String name) {
        return root.findViewById(getResources().getIdentifier(name, "id", getContext().getPackageName()));
    }

    /** Кнопка переносится в контейнер прямо в корне: касания не обрезаются старым родителем. */
    private FrameLayout wrap(ViewGroup root, String name, String art) {
        View v = find(root, name);
        if (v == null) return null;
        ViewGroup old = (ViewGroup) v.getParent();
        java.util.ArrayList<View> chain = new java.util.ArrayList<>();
        for (View p = old; p != root; p = (View) p.getParent()) chain.add(p);
        chains.put(name, chain.toArray(new View[0]));
        for (int i = old.getChildCount() - 1; i >= 0; i--) {
            View n = old.getChildAt(i);
            float cx = n.getX() + n.getWidth() / 2f, cy = n.getY() + n.getHeight() / 2f;
            if (n != v && n instanceof android.widget.ImageView && n.getWidth() <= v.getWidth()
                    && cx >= v.getLeft() && cx <= v.getRight() && cy >= v.getTop() && cy <= v.getBottom()) n.setAlpha(0f);
        }
        // на старом месте остаётся невидимая копия, чтобы привязки разметки не съехали
        View stub = new View(getContext());
        stub.setId(v.getId());
        stub.setVisibility(INVISIBLE);
        int index = old.indexOfChild(v);
        ViewGroup.LayoutParams lp = v.getLayoutParams();
        old.removeViewAt(index);
        old.addView(stub, index, lp);
        FrameLayout box = new FrameLayout(getContext());
        box.addView(v, new FrameLayout.LayoutParams(-1, -1));
        root.addView(box, new ViewGroup.LayoutParams(1, 1));
        if (!art.isEmpty()) {
            v.setBackgroundResource(getResources().getIdentifier(art, "drawable", getContext().getPackageName()));
            if (v instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) v;
                if (!"info".equals(name)) for (int i = 0; i < g.getChildCount(); i++) g.getChildAt(i).setAlpha(0f);
            } else if (v instanceof android.widget.ImageView && !"doorIcon".equals(name)) {
                ((android.widget.ImageView) v).setImageAlpha(0);
            }
        }
        return box;
    }

    @Override public boolean onPreDraw() {
        ViewGroup root = (ViewGroup) getParent();
        float w = root.getWidth(), h = root.getHeight();
        if (w <= 0 || h <= 0) return true;
        boolean hud = "hud".equals(getTag());
        float cw = hud ? 1280 : 2560, ch = hud ? 571 : 1163, k = Math.min(w / cw, h / ch);
        if (hud) for (String n : HIDDEN) { View x = find(root, n); if (x != null) x.setAlpha(0f); }
        if (hud) { View x = find(root, "phone_button"); if (x != null) x.setVisibility(INVISIBLE); }
        for (Object[] e : hud ? HUD : SPEED) {
            String name = (String) e[0];
            FrameLayout box = boxes.get(name);
            if (box == null) {
                View v = find(root, name);
                if (v == null || v.getWidth() == 0) continue;
                box = wrap(root, name, (String) e[5]);
                boxes.put(name, box);
                continue;
            }
            boolean shown = true;
            for (View p : chains.get(name)) shown &= p.getVisibility() == VISIBLE;
            box.setVisibility(shown ? VISIBLE : INVISIBLE);
            int bw = Math.round((int) e[3] * k), bh = Math.round((int) e[4] * k);
            float x = (int) e[1], y = (int) e[2];
            float left = !hud ? (w - cw * k) / 2 + x * k : x < 400 ? x * k : w - (cw - x) * k;
            float top = !hud || y > ch / 2 ? h - (ch - y) * k : y * k;
            ViewGroup.LayoutParams lp = box.getLayoutParams();
            if (lp.width != bw || lp.height != bh) { lp.width = bw; lp.height = bh; box.setLayoutParams(lp); }
            box.setTranslationX(left - box.getLeft());
            box.setTranslationY(top - box.getTop());
        }
        return true;
    }
}

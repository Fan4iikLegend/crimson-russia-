package com.multirium.mobile.gui.network;

import android.graphics.drawable.GradientDrawable;
import android.os.SystemClock;
import android.view.Gravity;
import android.widget.*;
import com.multirium.mobile.core.Samp;
import org.json.JSONArray;
import org.json.JSONObject;

/** Battle pass screen in the donate style. All rewards and checks come from the server. */
final class BattlePassGui implements ServerGuiManager.Screen {
    private static final int BG = 0xFF1E1E1E, PANEL = 0xFF2A2A2A, LINE = 0xFF414141, ACCENT = 0xFFC8102E, WHITE = 0xFFFFFFFF, GRAY = 0xFF919191;
    private final Samp a;
    private final FrameLayout root;
    private final ServerGuiManager m;
    private FrameLayout overlay;
    private HorizontalScrollView scroll;
    private int session, scrollX;
    private float scale;
    private long lastAction;
    private boolean tasksTab;
    private JSONObject data;
    private JSONArray tasks = new JSONArray();

    BattlePassGui(Samp a, FrameLayout root, ServerGuiManager m) { this.a = a; this.root = root; this.m = m; }

    public void show(JSONObject d) {
        reset();
        session = d.optInt("session");
        if (session <= 0) return;
        overlay = new FrameLayout(a);
        overlay.setBackgroundColor(0xAA000000);
        overlay.setClickable(true);
        root.addView(overlay, new FrameLayout.LayoutParams(-1, -1));
        overlay.bringToFront();
        m.setModalHud(true);
        draw(d);
    }

    public void update(JSONObject d) {
        if (overlay == null || d.optInt("session") != session) return;
        JSONArray part = d.optJSONArray("tasks");
        if (part != null) {
            if (d.optInt("from") == 0) tasks = new JSONArray();
            for (int i = 0; i < part.length(); i++) tasks.put(part.opt(i));
            draw(data);
            return;
        }
        draw(d);
        if (d.optInt("result") == 1) m.notifyLocal("Награда в стэше призов (Донат)", 2);
        if (d.optInt("result") == 2) m.notifyLocal("Премиум-пропуск куплен", 2);
        if (d.optInt("result") == 3) m.notifyLocal("Действие недоступно", 1);
    }

    private int px(float v) { return Math.round(v * scale); }

    private String carName(int model) {
        try (java.io.BufferedReader in = new java.io.BufferedReader(new java.io.InputStreamReader(
                a.getAssets().open("axiom_car_names.tsv"), "UTF-8"))) {
            for (String line; (line = in.readLine()) != null; ) {
                String[] s = line.split("\t");
                if (s.length > 1 && s[0].equals(String.valueOf(model))) return s[1];
            }
        } catch (java.io.IOException ignored) {}
        return "Автомобиль";
    }

    /** Картинка и подпись приза. Типы как в стэше: 0 деньги, 1 донат, 2 предмет, 3 машина. */
    private void reward(FrameLayout p, int type, int value, int x, int y, int w, int h) {
        box(p, "", 1, WHITE, LINE, x, y, w, h);
        int item = value >= 100000 ? 9 : value / 10000, meta = value >= 100000 ? value - 90000 : value % 10000, model = 0, kind = 0;
        String title, icon = null;
        if (type == 0) title = String.format(java.util.Locale.US, "%,d ₽", value);
        else if (type == 1) title = value + " CC";
        else if (type == 3) { title = carName(value); model = value; kind = 1; }
        else if (item == 8) { title = "Скин №" + meta; model = meta; }
        else if (item == 9) { title = "Аксессуар"; model = meta; kind = 2; }
        else {
            title = item == 2 ? "Бургер" : item == 3 ? "Аптечка" : "Ремкомплект";
            icon = item == 2 ? "burger" : item == 3 ? "heal" : "repair";
        }
        int ph = h - 34;
        int res = icon == null ? 0 : a.getResources().getIdentifier("lr_game_inventory_inv_" + icon, "drawable", a.getPackageName());
        if (model > 0 || res != 0) {
            ImageView image = model > 0 ? ModelPreview.product(a, model, kind, 0, false, false) : new ImageView(a);
            if (res != 0) image.setImageResource(res);
            image.setScaleType(ImageView.ScaleType.FIT_CENTER);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(px(w - 16), px(ph - 8));
            lp.leftMargin = px(x + 8);
            lp.topMargin = px(y + 6);
            p.addView(image, lp);
        } else {
            int d = Math.max(20, Math.min(96, ph - 16));
            TextView coin = box(p, type == 0 ? "₽" : "CC", d * 2 / 5, WHITE, type == 0 ? 0xFF2F8F4E : ACCENT,
                    x + (w - d) / 2, y + (ph - d) / 2 + 4, d, d);
            ((GradientDrawable) coin.getBackground()).setCornerRadius(px(d));
        }
        text(p, title, 17, WHITE, x, y + h - 32, w, 28);
    }

    private TextView text(FrameLayout p, String s, int size, int color, int x, int y, int w, int h) {
        TextView t = new TextView(a);
        t.setText(s);
        t.setTextColor(color);
        t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, px(size));
        t.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(px(w), px(h));
        lp.leftMargin = px(x);
        lp.topMargin = px(y);
        p.addView(t, lp);
        return t;
    }

    private TextView box(FrameLayout p, String s, int size, int color, int fill, int x, int y, int w, int h) {
        TextView t = text(p, s, size, color, x, y, w, h);
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(px(14));
        if (fill != ACCENT && fill != WHITE) g.setStroke(Math.max(1, px(1)), 0x30FF5A6E);
        t.setBackground(g);
        return t;
    }

    private void draw(JSONObject d) {
        data = d;
        if (scroll != null) scrollX = scroll.getScrollX();
        overlay.removeAllViews();
        int sw = root.getWidth() > 0 ? root.getWidth() : a.getResources().getDisplayMetrics().widthPixels;
        int sh = root.getHeight() > 0 ? root.getHeight() : a.getResources().getDisplayMetrics().heightPixels;
        scale = Math.min(sw / 1163f, sh / 560f);
        final int W = Math.round(sw / scale), H = Math.round(sh / scale);
        final int listW = W - 256, listH = H - 102, cardH = (listH - 8) / 2;
        FrameLayout win = new FrameLayout(a);
        win.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF050203, BG, 0xFF3A0710}));
        overlay.addView(win, new FrameLayout.LayoutParams(-1, -1));

        int xp = d.optInt("xp"), step = Math.max(1, d.optInt("step", 1000));
        JSONArray rewards = d.optJSONArray("rewards");
        int count = rewards == null ? 0 : rewards.length();
        int level = Math.min(count, xp / step + 1);
        boolean premium = d.optInt("premium") == 1;

        box(win, "Боевой пропуск", 14, WHITE, PANEL, 16, 16, 210, 52);
        box(win, "Сезон " + d.optInt("season"), 14, WHITE, PANEL, 240, 16, 160, 52);
        box(win, "Уровень " + level + (level < count ? "  •  " + (xp % step) + " / " + step + " XP" : "  •  максимум"), 14, WHITE, PANEL, 414, 16, 340, 52);
        // полоса опыта текущего уровня
        box(win, "", 1, WHITE, LINE, 414, 72, 340, 6);
        int bar = level < count ? 340 * (xp % step) / step : 340;
        if (bar > 0) box(win, "", 1, WHITE, ACCENT, 414, 72, bar, 6);
        text(win, d.optInt("days") + " дней до конца", 13, GRAY, 768, 16, 200, 52);
        box(win, "✕", 20, WHITE, LINE, W - 64, 18, 48, 48).setOnClickListener(v -> closeRequested());

        box(win, "Баланс: " + d.optInt("balance"), 13, GRAY, PANEL, 16, 86, 210, 50);
        TextView buy = box(win, premium ? "ПРЕМИУМ АКТИВЕН" : "КУПИТЬ ПРЕМИУМ • " + d.optInt("price"), 13, BG, WHITE, 16, H - 82, 210, 66);
        if (!premium) buy.setOnClickListener(v -> confirmBuy(buy));

        TextView rt = box(win, "НАГРАДЫ", 13, tasksTab ? GRAY : BG, tasksTab ? PANEL : WHITE, 16, 148, 210, 50);
        TextView tt = box(win, "ЗАДАНИЯ", 13, tasksTab ? BG : GRAY, tasksTab ? WHITE : PANEL, 16, 210, 210, 50);
        rt.setOnClickListener(v -> { tasksTab = false; draw(data); });
        tt.setOnClickListener(v -> { tasksTab = true; scroll = null; draw(data); });

        if (tasksTab) { scroll = null; drawTasks(win, tasks, listW, listH); return; }
        scroll = new HorizontalScrollView(a);
        FrameLayout.LayoutParams slp = new FrameLayout.LayoutParams(px(listW), px(listH));
        slp.leftMargin = px(240);
        slp.topMargin = px(86);
        win.addView(scroll, slp);
        FrameLayout cards = new FrameLayout(a);
        scroll.addView(cards, new FrameLayout.LayoutParams(px(count * 230), px(listH)));

        for (int i = 0; i < count; i++) {
            JSONArray r = rewards.optJSONArray(i);
            if (r == null) continue;
            for (int row = 0; row < 2; row++) {
                int x = i * 230, y = row * (cardH + 8);
                boolean claimed = (d.optInt(row == 0 ? "free" : "prem") & (1 << i)) != 0;
                boolean ready = !claimed && i < level && (row == 0 || premium);
                TextView card = box(cards, "", 1, WHITE, PANEL, x, y, 217, cardH);
                // доступную награду видно сразу, полученную приглушаем
                if (ready) ((GradientDrawable) card.getBackground()).setStroke(px(3), ACCENT);
                reward(cards, r.optInt(row * 2), r.optInt(row * 2 + 1), x + 8, y + 30, 201, cardH - 68);
                text(cards, "Ур. " + (i + 1) + (row == 0 ? "  •  Бесплатно" : "  •  Премиум"), 14,
                        row == 0 ? GRAY : 0xFFFF5A6E, x, y + 4, 217, 24);
                TextView b = box(cards, claimed ? "Получено" : ready ? "Забрать" : "Закрыто", 13, ready ? BG : GRAY, ready ? WHITE : BG, x + 8, y + cardH - 34, 201, 28);
                if (claimed) card.setAlpha(0.55f);
                final int lv = i, action = row + 1;
                if (ready) b.setOnClickListener(v -> send(action, lv));
            }
        }
        scroll.post(() -> { if (scroll != null) scroll.scrollTo(scrollX, 0); });
    }

    private void drawTasks(FrameLayout win, JSONArray tasks, int listW, int listH) {
        ScrollView list = new ScrollView(a);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(px(listW), px(listH));
        lp.leftMargin = px(240);
        lp.topMargin = px(86);
        win.addView(list, lp);
        FrameLayout rows = new FrameLayout(a);
        int count = tasks.length();
        list.addView(rows, new FrameLayout.LayoutParams(px(listW), px(count * 74)));
        for (int i = 0; i < count; i++) {
            JSONArray t = tasks.optJSONArray(i);
            if (t == null) continue;
            int progress = t.optInt(0), goal = t.optInt(1), y = i * 74;
            boolean done = progress >= goal;
            box(rows, "", 1, WHITE, PANEL, 0, y, listW, 64);
            text(rows, t.optString(3), 16, WHITE, 20, y, listW - 437, 64).setGravity(Gravity.CENTER_VERTICAL);
            text(rows, goal > 1 ? progress + " / " + goal : "", 13, GRAY, listW - 407, y, 130, 64);
            text(rows, "+" + t.optInt(2) + " XP", 14, WHITE, listW - 277, y, 110, 64);
            box(rows, done ? "Выполнено" : "В процессе", 13, done ? BG : GRAY, done ? WHITE : BG, listW - 157, y + 14, 140, 36);
        }
    }

    private void confirmBuy(TextView b) {
        b.setText("НАЖМИТЕ ЕЩЁ РАЗ");
        b.setOnClickListener(v -> send(3, 0));
    }

    private void send(int action, int value) {
        long now = SystemClock.uptimeMillis();
        if (action >= 0 && now - lastAction < 400) return;
        lastAction = now;
        try {
            JSONObject j = new JSONObject();
            j.put("action", action);
            j.put("session", session);
            j.put("value", value);
            m.send(ServerGuiManager.BATTLEPASS, j);
        } catch (Exception ignored) {}
    }

    void closeRequested() { if (overlay != null) { send(-1, 0); reset(); } }
    boolean back() { if (overlay == null) return false; closeRequested(); return true; }
    public void close(JSONObject d) { if (!d.has("session") || d.optInt("session") == session) reset(); }

    public void reset() {
        if (overlay != null) { root.removeView(overlay); m.setModalHud(false); }
        overlay = null;
        scroll = null;
        session = scrollX = 0;
        lastAction = 0;
    }
}

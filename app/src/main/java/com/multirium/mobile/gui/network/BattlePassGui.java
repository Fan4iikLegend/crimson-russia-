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
        if (d.optInt("result") == 1 && claiming != null) {
            com.multirium.mobile.gui.util.PrizeUi.detail(a, overlay, claiming[0], claiming[1],
                    "Лежит в «Моих наградах» (донат)", "ОТЛИЧНО", null);
            claiming = null;
        }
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
        com.multirium.mobile.gui.util.PrizeUi ui = new com.multirium.mobile.gui.util.PrizeUi(a, overlay);
        scale = ui.k;
        FrameLayout win = ui.screen;
        int xp = d.optInt("xp"), step = Math.max(1, d.optInt("step", 1000));
        JSONArray rewards = d.optJSONArray("rewards");
        int count = rewards == null ? 0 : rewards.length();
        int level = Math.min(count, xp / step + 1);
        boolean premium = d.optInt("premium") == 1;

        ui.text(win, "БОЕВОЙ ПРОПУСК", 44, WHITE, 24, 14, 390, 52);
        ui.text(win, "МАЛИНОВАЯ РОССИЯ  •  СЕЗОН " + d.optInt("season"), 19, 0xFFFF5A7A, 24, 66, 390, 26);
        TextView badge = ui.text(win, String.valueOf(level), 40, WHITE, 434, 16, 78, 78);
        badge.setBackground(ui.shape(39, 0xFFFFC2CF, 0xFFF0285A, 0xFF7C0620));
        ui.text(win, level < count ? (xp % step) + " / " + step + " XP до уровня " + (level + 1) : "Максимальный уровень", 22, WHITE, 530, 24, 470, 30);
        ui.text(win, "", 1, WHITE, 530, 64, 470, 16).setBackground(ui.shape(8, 0, 0xFF3A141C));
        float part = level < count ? (xp % step) / (float) step : 1f;
        if (part > 0) ui.text(win, "", 1, WHITE, 530, 64, Math.max(16, 470 * part), 16).setBackground(ui.shape(8, 0, 0xFFFF4D74, 0xFFB00A30));
        ui.text(win, "Осталось дней: " + d.optInt("days") + "\nБаланс: " + d.optInt("balance") + " CC", 20, GRAY, 1020, 24, 300, 62);
        ui.button(win, "✕", 34, false, ui.w - 100, 20, 72, 72, this::closeRequested);

        ui.button(win, "НАГРАДЫ", 24, !tasksTab, 24, 120, 270, 76, () -> { tasksTab = false; draw(data); });
        ui.button(win, "ЗАДАНИЯ", 24, tasksTab, 24, 212, 270, 76, () -> { tasksTab = true; scroll = null; draw(data); });
        TextView buy = ui.button(win, premium ? "ПРЕМИУМ АКТИВЕН" : "КУПИТЬ ПРЕМИУМ\n" + d.optInt("price") + " CC", 23, !premium, 24, ui.h - 124, 270, 100, null);
        if (!premium) buy.setOnClickListener(v -> confirmBuy(buy));

        int listW = ui.w - 334, listH = ui.h - 134;
        if (tasksTab) {
            scroll = null;
            FrameLayout area = ui.put(win, new FrameLayout(a), 314, 110, listW, listH);
            // список заданий свёрстан в своих единицах, поэтому переводим в них размеры
            scale = ui.k * 1.35f;
            drawTasks(area, tasks, Math.round(listW / 1.35f), Math.round(listH / 1.35f));
            return;
        }
        scroll = new HorizontalScrollView(a);
        scroll.setHorizontalScrollBarEnabled(false);
        ui.put(win, scroll, 314, 110, listW, listH);
        FrameLayout cards = new FrameLayout(a);
        scroll.addView(cards, new FrameLayout.LayoutParams(ui.px(count * 262), ui.px(listH)));
        float cardH = (listH - 12) / 2f;

        for (int i = 0; i < count; i++) {
            JSONArray r = rewards.optJSONArray(i);
            if (r == null) continue;
            for (int row = 0; row < 2; row++) {
                float x = i * 262, y = row * (cardH + 12);
                final int type = r.optInt(row * 2), value = r.optInt(row * 2 + 1), lv = i, action = row + 1;
                boolean claimed = (d.optInt(row == 0 ? "free" : "prem") & (1 << i)) != 0;
                boolean ready = !claimed && i < level && (row == 0 || premium);
                FrameLayout card = ui.card(cards, type, value, x, y, 250, cardH - 54);
                ui.text(card, (i + 1) + (row == 0 ? "" : "  ★"), 22, row == 0 ? WHITE : 0xFFFFC94D, 8, 8, 60, 30);
                if (claimed) card.setAlpha(.45f);
                card.setOnClickListener(v -> com.multirium.mobile.gui.util.PrizeUi.detail(a, overlay, type, value,
                        "Уровень " + (lv + 1) + (action == 1 ? " • бесплатная награда" : " • премиум"), ready ? "ЗАБРАТЬ" : "ПОНЯТНО",
                        ready ? () -> claim(action, lv, type, value) : null));
                ui.button(cards, claimed ? "✓ ПОЛУЧЕНО" : ready ? "ЗАБРАТЬ" : "ЗАКРЫТО", 22, ready, x, y + cardH - 48, 250, 46,
                        ready ? () -> claim(action, lv, type, value) : null);
            }
        }
        scroll.post(() -> { if (scroll != null) scroll.scrollTo(scrollX, 0); });
    }

    private int[] claiming;

    private void claim(int action, int level, int type, int value) {
        claiming = new int[]{type, value};
        send(action, level);
    }

    private void drawTasks(FrameLayout win, JSONArray tasks, int listW, int listH) {
        ScrollView list = new ScrollView(a);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(px(listW), px(listH));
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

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
    private static final int BG = 0xFF1E1E1E, PANEL = 0xFF2A2A2A, LINE = 0xFF414141, WHITE = 0xFFFFFFFF, GRAY = 0xFF919191;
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
        g.setCornerRadius(px(8));
        t.setBackground(g);
        return t;
    }

    private void draw(JSONObject d) {
        data = d;
        if (scroll != null) scrollX = scroll.getScrollX();
        overlay.removeAllViews();
        int sw = root.getWidth() > 0 ? root.getWidth() : a.getResources().getDisplayMetrics().widthPixels;
        int sh = root.getHeight() > 0 ? root.getHeight() : a.getResources().getDisplayMetrics().heightPixels;
        scale = Math.min(sw / 1163f, sh / 678f) * 0.96f;
        FrameLayout win = new FrameLayout(a);
        win.setBackgroundColor(BG);
        overlay.addView(win, new FrameLayout.LayoutParams(px(1163), px(678), Gravity.CENTER));

        int xp = d.optInt("xp"), step = Math.max(1, d.optInt("step", 1000));
        JSONArray rewards = d.optJSONArray("rewards");
        int count = rewards == null ? 0 : rewards.length();
        int level = Math.min(count, xp / step + 1);
        boolean premium = d.optInt("premium") == 1;

        box(win, "Боевой пропуск", 14, WHITE, PANEL, 16, 16, 210, 52);
        box(win, "Сезон " + d.optInt("season"), 14, WHITE, PANEL, 240, 16, 160, 52);
        box(win, "Уровень " + level + (level < count ? "  •  " + (xp % step) + " / " + step + " XP" : "  •  максимум"), 14, WHITE, PANEL, 414, 16, 340, 52);
        text(win, d.optInt("days") + " дней до конца", 13, GRAY, 768, 16, 200, 52);
        box(win, "✕", 20, WHITE, LINE, 1099, 18, 48, 48).setOnClickListener(v -> closeRequested());

        box(win, "Баланс: " + d.optInt("balance"), 13, GRAY, PANEL, 16, 86, 210, 50);
        TextView buy = box(win, premium ? "ПРЕМИУМ АКТИВЕН" : "КУПИТЬ ПРЕМИУМ • " + d.optInt("price"), 13, BG, WHITE, 16, 596, 210, 66);
        if (!premium) buy.setOnClickListener(v -> confirmBuy(buy));

        TextView rt = box(win, "НАГРАДЫ", 13, tasksTab ? GRAY : BG, tasksTab ? PANEL : WHITE, 16, 148, 210, 50);
        TextView tt = box(win, "ЗАДАНИЯ", 13, tasksTab ? BG : GRAY, tasksTab ? WHITE : PANEL, 16, 210, 210, 50);
        rt.setOnClickListener(v -> { tasksTab = false; draw(data); });
        tt.setOnClickListener(v -> { tasksTab = true; scroll = null; draw(data); });

        if (tasksTab) { scroll = null; drawTasks(win, tasks); return; }
        scroll = new HorizontalScrollView(a);
        FrameLayout.LayoutParams slp = new FrameLayout.LayoutParams(px(907), px(576));
        slp.leftMargin = px(240);
        slp.topMargin = px(86);
        win.addView(scroll, slp);
        FrameLayout cards = new FrameLayout(a);
        scroll.addView(cards, new FrameLayout.LayoutParams(px(count * 230), px(576)));

        for (int i = 0; i < count; i++) {
            JSONArray r = rewards.optJSONArray(i);
            if (r == null) continue;
            for (int row = 0; row < 2; row++) {
                int x = i * 230, y = row * 292;
                boolean claimed = (d.optInt(row == 0 ? "free" : "prem") & (1 << i)) != 0;
                boolean ready = !claimed && i < level && (row == 0 || premium);
                box(cards, "", 1, WHITE, PANEL, x, y, 217, 284);
                int sum = r.optInt(row * 2 + 1);
                box(cards, r.optInt(row * 2) == 0 ? sum + " ₽" : sum + " доната", 22, WHITE, LINE, x + 10, y + 10, 197, 190);
                text(cards, "Уровень " + (i + 1), 14, WHITE, x, y + 204, 217, 22);
                text(cards, row == 0 ? "Бесплатно" : "Премиум", 12, GRAY, x, y + 226, 217, 20);
                TextView b = box(cards, claimed ? "Получено" : ready ? "Забрать" : "Закрыто", 13, ready ? BG : GRAY, ready ? WHITE : BG, x + 10, y + 248, 197, 28);
                final int lv = i, action = row + 1;
                if (ready) b.setOnClickListener(v -> send(action, lv));
            }
        }
        scroll.post(() -> { if (scroll != null) scroll.scrollTo(scrollX, 0); });
    }

    private void drawTasks(FrameLayout win, JSONArray tasks) {
        ScrollView list = new ScrollView(a);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(px(907), px(576));
        lp.leftMargin = px(240);
        lp.topMargin = px(86);
        win.addView(list, lp);
        FrameLayout rows = new FrameLayout(a);
        int count = tasks.length();
        list.addView(rows, new FrameLayout.LayoutParams(px(907), px(count * 74)));
        for (int i = 0; i < count; i++) {
            JSONArray t = tasks.optJSONArray(i);
            if (t == null) continue;
            int progress = t.optInt(0), goal = t.optInt(1), y = i * 74;
            boolean done = progress >= goal;
            box(rows, "", 1, WHITE, PANEL, 0, y, 907, 64);
            text(rows, t.optString(3), 16, WHITE, 20, y, 470, 64).setGravity(Gravity.CENTER_VERTICAL);
            text(rows, goal > 1 ? progress + " / " + goal : "", 13, GRAY, 500, y, 130, 64);
            text(rows, "+" + t.optInt(2) + " XP", 14, WHITE, 630, y, 110, 64);
            box(rows, done ? "Выполнено" : "В процессе", 13, done ? BG : GRAY, done ? WHITE : BG, 750, y + 14, 140, 36);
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

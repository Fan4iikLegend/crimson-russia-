package com.multirium.mobile.launcher;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import com.multirium.mobile.R;

/** Главный экран по макету weikton (кадр 1280x593). */
final class CrimsonHome extends FrameLayout {
    private final Activity a;
    private final FrameLayout stage;

    CrimsonHome(Activity activity) {
        super(activity);
        a = activity;
        setBackgroundColor(0xff111318);
        stage = stage(this);
        stage.setBackground(roundRect(0xff171a21, 24));
        FrameLayout accent = at(stage, 0, 72, 99, 7, 286);
        paint(accent, 0xffff3548);
        Button title = button(stage, 0, "МАЛИНОВАЯ РОССИЯ", 0, 111, 110, 680, 76, 62);
        title.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);
        Button subtitle = button(stage, 0, "РОЛЕВАЯ ИГРА • МОБИЛЬНАЯ ВЕРСИЯ", 0, 114, 188, 540, 40, 27);
        subtitle.setTextColor(0xffc8cbd2);
        subtitle.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);
        Button project = button(stage, 0, "МОБИЛЬНЫЙ ИГРОВОЙ ПРОЕКТ", 0, 114, 233, 520, 34, 18);
        project.setTextColor(0xff868d99);
        project.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);

        button(stage, R.id.lr40_play_bg, "ИГРАТЬ  ▶", 0xffff3548, 72, 390, 320, 82, 35);
        button(stage, R.id.lr40_social_vk, "САЙТ", 0xff242832, 744, 109, 142, 58, 22);
        button(stage, R.id.lr40_social_tg, "ФОРУМ", 0xff242832, 898, 109, 142, 58, 22);
        button(stage, R.id.lr40_social_ds, "МАГАЗИН", 0xff242832, 1052, 109, 142, 58, 22);
        button(stage, R.id.lr40_user_bg, "ПРОФИЛЬ", 0xff242832, 744, 181, 450, 58, 22);
        button(stage, R.id.lr40_server_panel, "ВЫБРАТЬ СЕРВЕР", 0xff20242c, 744, 253, 450, 66, 22);
        Button server = button(stage, R.id.lr40_server_name, "МАЛИНОВАЯ РОССИЯ", 0, 762, 270, 345, 34, 18);
        server.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);
        button(stage, R.id.lr40_server_change, "СМЕНИТЬ  ›", 0xff303641, 1052, 270, 142, 34, 14);
        button(stage, 0, "⚙", 0xff252a33, 1135, 28, 58, 58, 34).setOnClickListener(v -> settings());
        for (int id : new int[]{R.id.lr40_play_circle, R.id.lr40_play_icon, R.id.lr40_play_label, R.id.lr40_user_icon,
                R.id.lr40_user_name, R.id.lr40_server_caption, R.id.lr40_social_yt}) hidden(id);
        hidden(R.id.lr40_user_name);
    }

    private void hidden(int id) {
        TextView v = new TextView(a);
        v.setId(id);
        v.setVisibility(GONE);
        addView(v);
    }

    private void slide(int x, int res, String text) {
        image(at(stage, 0, x, 194, 335, 171), res);
        button(stage, 0, text, 0, x, 372, 335, 30, 18);
    }

    private void settings() {
        Dialog d = new Dialog(a, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        FrameLayout bg = new FrameLayout(a);
        bg.setBackground(roundRect(0xff151820, 0));
        FrameLayout s = stage(bg);
        button(s, 0, "НАСТРОЙКИ", 0, 420, 25, 200, 40, 36);
        button(s, 0, "LAUNCHER", 0xffff2525, 640, 25, 185, 36, 32);
        button(s, 0, "←", 0, 1170, 25, 60, 40, 36).setOnClickListener(v -> d.dismiss());
        card(s, "ИМЯ ПЕРСОНАЖА", 62, 95, 392, 205);
        card(s, "НАСТРОЙКА FPS", 468, 95, 751, 139);
        android.content.SharedPreferences p = a.getSharedPreferences("cr_launcher", 0);
        EditText nick = new EditText(a);
        nick.setText(p.getString("nick", ""));
        nick.setTextColor(Color.WHITE);
        nick.setHint("AVD_DESIGN");
        nick.setSingleLine();
        at(s, 0, 85, 221, 346, 66).addView(nick);
        d.setOnDismissListener(x -> p.edit().putString("nick", nick.getText().toString()).apply());
        int[] fps = {30, 60, 90};
        Button[] b = new Button[3];
        for (int i = 0; i < 3; i++) {
            int n = i;
            b[i] = button(s, 0, "" + fps[i], p.getInt("fps", 60) == fps[i] ? 0xffff2525 : 0xff161616, 893 + 108 * i, 120, 89, 88, 40);
            b[i].setOnClickListener(v -> {
                p.edit().putInt("fps", fps[n]).apply();
                for (int k = 0; k < 3; k++) paint(b[k], k == n ? 0xffff2525 : 0xff161616);
            });
        }
        d.setContentView(bg);
        d.show();
    }

    private void card(FrameLayout s, String title, int x, int y, int w, int h) {
        paint(at(s, 0, x, y, w, h), 0xc7161616);
        button(s, 0, title, 0, x + 10, y + 12, 300, 50, 36).setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);
    }

    private FrameLayout at(FrameLayout s, int id, int x, int y, int w, int h) {
        FrameLayout f = new FrameLayout(a);
        if (id != 0) f.setId(id);
        LayoutParams p = new LayoutParams(w, h);
        p.leftMargin = x;
        p.topMargin = y;
        s.addView(f, p);
        return f;
    }

    private Button button(FrameLayout s, int id, String text, int color, int x, int y, int w, int h, int size) {
        Button b = new Button(a);
        if (id != 0) b.setId(id);
        b.setText(text);
        b.setTextColor(Color.WHITE);
        b.setTextSize(0, size);
        b.setTypeface(a.getResources().getFont(R.font.akrobat_bold));
        b.setPadding(0, 0, 0, 0);
        b.setMinWidth(0);
        b.setMinHeight(0);
        b.setStateListAnimator(null);
        paint(b, color);
        LayoutParams p = new LayoutParams(w, h);
        p.leftMargin = x;
        p.topMargin = y;
        s.addView(b, p);
        return b;
    }

    private static void paint(View v, int color) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(8);
        v.setBackground(g);
    }

    private static GradientDrawable roundRect(int color, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(radius);
        return g;
    }

    private ImageView image(FrameLayout parent, int res) {
        ImageView i = new ImageView(a);
        i.setImageResource(res);
        i.setScaleType(ImageView.ScaleType.CENTER_CROP);
        parent.addView(i, new LayoutParams(-1, -1));
        return i;
    }

    private FrameLayout stage(FrameLayout parent) {
        FrameLayout s = new FrameLayout(a);
        s.setClipChildren(false);
        parent.addView(s, new LayoutParams(1280, 593));
        parent.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            float k = Math.min((r - l) / 1280f, (b - t) / 593f);
            s.setPivotX(0);
            s.setPivotY(0);
            s.setScaleX(k);
            s.setScaleY(k);
            s.setTranslationX((r - l - 1280 * k) / 2);
            s.setTranslationY((b - t - 593 * k) / 2);
        });
        return s;
    }

    private static void poly(Canvas c, int color, float... p) {
        Path path = new Path();
        path.moveTo(p[0], p[1]);
        for (int i = 2; i < p.length; i += 2) path.lineTo(p[i], p[i + 1]);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(color);
        c.drawPath(path, paint);
    }
}

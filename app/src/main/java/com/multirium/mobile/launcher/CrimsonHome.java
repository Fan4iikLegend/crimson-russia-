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
        setBackgroundColor(0xff0c0d18);
        image(this, R.drawable.cr_map).setAlpha(.25f);
        stage = stage(this);
        stage.addView(new View(a) {
            @Override protected void onDraw(Canvas c) {
                poly(c, 0xffffffff, 835, 603, 1185, 174, 1322, 174, 1000, 603);
                poly(c, 0xff3f20fd, 847, 608, 1250, 168, 1347, 168, 1010, 608);
                poly(c, 0xffff2525, 930, 614, 1280, 235, 1320, 614);
            }
        }, new LayoutParams(1280, 593));
        image(at(stage, 0, 715, 344, 896, 370), R.drawable.cr_car);
        slide(62, R.drawable.cr_slide1, "Уникальная система настроек");
        slide(439, R.drawable.cr_slide2, "Новое донат - меню.");
        button(stage, R.id.lr40_play_bg, "ИГРАТЬ  ▶", 0xffff2525, 62, 453, 249, 69, 34);
        button(stage, R.id.lr40_social_vk, "САЙТ", 0xffffffff, 441, 33, 216, 67, 32).setTextColor(0xff979797);
        button(stage, R.id.lr40_social_tg, "ФОРУМ", 0xff3f20fd, 657, 33, 216, 67, 32);
        button(stage, R.id.lr40_social_ds, "МАГАЗИН", 0xffd61919, 873, 33, 216, 67, 32);
        button(stage, 0, "⚙", 0, 1112, 36, 59, 59, 42).setOnClickListener(v -> settings());
        button(stage, R.id.lr40_server_name, "", 0, 62, 535, 249, 36, 20);
        for (int id : new int[]{R.id.lr40_play_circle, R.id.lr40_play_icon, R.id.lr40_play_label, R.id.lr40_user_bg, R.id.lr40_user_icon,
                R.id.lr40_server_panel, R.id.lr40_server_caption, R.id.lr40_server_change, R.id.lr40_social_yt}) hidden(id);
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
        bg.setBackgroundColor(0xff0c0d18);
        image(bg, R.drawable.cr_map).setAlpha(.25f);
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

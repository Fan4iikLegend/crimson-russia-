package com.multirium.mobile.launcher;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.*;

/** Подтверждение политики при первом запуске. */
final class ConsentDialog {
    private static final String PREFERENCES = "consent_policy_v1";

    static void showIfNeeded(Activity a, Runnable onAccepted) {
        if (a.getSharedPreferences(PREFERENCES, 0).getBoolean("ok", false)) {
            onAccepted.run();
            return;
        }
        float dp = a.getResources().getDisplayMetrics().density;
        Dialog d = new Dialog(a, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        d.setCancelable(false);
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.addView(label(a, "Подтверждение", 22));
        box.addView(label(a, "Запуская приложение, вы соглашаетесь с", 14));
        String[] items = {"Политикой конфиденциальности", "Пользовательским соглашением", "Обработкой персональных данных"};
        CheckBox[] checks = new CheckBox[items.length];
        Button ok = new Button(a);
        for (int i = 0; i < items.length; i++) {
            checks[i] = new CheckBox(a);
            checks[i].setText(items[i]);
            checks[i].setTextColor(Color.WHITE);
            checks[i].setOnCheckedChangeListener((v, on) -> {
                boolean all = true;
                for (CheckBox c : checks) all &= c.isChecked();
                ok.setEnabled(all);
                ok.setAlpha(all ? 1f : .4f);
            });
            box.addView(checks[i], new LinearLayout.LayoutParams((int) (320 * dp), -2));
        }
        GradientDrawable red = new GradientDrawable();
        red.setColor(0xffb3122b);
        red.setCornerRadius(8 * dp);
        ok.setBackground(red);
        ok.setText("Принять");
        ok.setTextColor(Color.WHITE);
        ok.setEnabled(false);
        ok.setAlpha(.4f);
        ok.setOnClickListener(v -> {
            a.getSharedPreferences(PREFERENCES, 0).edit().putBoolean("ok", true).apply();
            d.dismiss();
            onAccepted.run();
        });
        box.addView(ok, new LinearLayout.LayoutParams((int) (240 * dp), (int) (44 * dp)));
        Button no = new Button(a);
        no.setText("Не принимать");
        no.setTextColor(Color.LTGRAY);
        no.setBackground(null);
        no.setOnClickListener(v -> a.finishAffinity());
        box.addView(no);
        ScrollView scroll = new ScrollView(a);
        scroll.setFillViewport(true);
        scroll.addView(box);
        applyFont(box, a.getResources().getFont(com.multirium.mobile.R.font.akrobat_bold));
        d.setContentView(scroll);
        d.getWindow().setBackgroundDrawable(new ColorDrawable(0xf0140a0c));
        d.show();
    }

    private static void applyFont(android.view.View v, android.graphics.Typeface f) {
        if (v instanceof TextView) ((TextView) v).setTypeface(f);
        if (v instanceof android.view.ViewGroup) for (int i = 0; i < ((android.view.ViewGroup) v).getChildCount(); i++) applyFont(((android.view.ViewGroup) v).getChildAt(i), f);
    }

    private static TextView label(Activity a, String s, int sp) {
        TextView t = new TextView(a);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(Color.WHITE);
        t.setGravity(Gravity.CENTER);
        return t;
    }
}

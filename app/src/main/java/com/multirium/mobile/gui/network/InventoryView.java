package com.multirium.mobile.gui.network;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import com.multirium.mobile.R;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Full-screen inventory with a large item grid, equipment slots and a persistent detail panel. */
public final class InventoryView extends View {
    public interface Listener {
        void action(int action, int slot, int dest, int count);
        void closeRequested();
    }

    private static final int WHITE = 0xFFFFFFFF;
    private static final int TEXT = 0xFFD7DCE5;
    private static final int ACCENT = 0xFFE93B4D;
    private static final int PANEL = 0xF0191C23;
    private static final int CELL = 0xFF252932;
    private static final int CELL_EMPTY = 0xFF20242C;
    private static final float DESIGN_W = 1280f;
    private static final float DESIGN_H = 640f;
    private static final int PAGE_SIZE = 18;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Map<Integer, Bitmap> images = new HashMap<>();
    private final int[][] slots = new int[30][3];
    private final Item[] catalog = new Item[25];
    private final Typeface bold;
    private final Typeface body;
    private final Typeface header;
    private float scaleX = 1f;
    private float scaleY = 1f;
    private float downX;
    private float downY;
    private int downSlot = -1;
    private long downTime;
    private int selected = -1;
    private int inventoryPage;
    private int modal;
    private int amount = 1;
    private int health = 100;
    private int armor;
    private int hunger;
    private int skin;
    private int weight;
    private Listener listener;

    private static final class Item {
        String name;
        String description;
        String icon;
        int grams;
        int price;
    }

    public InventoryView(Context context) {
        this(context, null);
    }

    public InventoryView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setFocusable(true);
        setClickable(true);
        ModelPreview.prepare(context);
        bold = getResources().getFont(R.font.montserrat_bold);
        body = getResources().getFont(R.font.montserrat_medium);
        header = getResources().getFont(R.font.akrobat_extra_bold);
        loadCatalog(context);
    }

    private void loadCatalog(Context context) {
        try (InputStream input = context.getAssets().open("axiom_inventory.json");
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int count;
            while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
            JSONArray items = new JSONObject(output.toString("UTF-8")).getJSONArray("items");
            for (int i = 0; i < items.length(); i++) {
                JSONObject json = items.getJSONObject(i);
                int id = json.getInt("id");
                if (id < 1 || id >= catalog.length) continue;
                Item item = new Item();
                item.name = json.getString("name");
                item.description = json.getString("description");
                item.icon = json.getString("icon");
                item.grams = json.getInt("grams");
                item.price = json.getInt("price");
                catalog[id] = item;
                cacheIcon(item.icon);
            }
        } catch (Exception error) {
            android.util.Log.e("AXIOMInventory", "Could not load item catalog", error);
        }
    }

    private void cacheIcon(String name) {
        int id = getResources().getIdentifier(name, "drawable", getContext().getPackageName());
        if (id != 0 && !images.containsKey(id)) images.put(id, BitmapFactory.decodeResource(getResources(), id));
    }

    public void setListener(Listener value) {
        listener = value;
    }

    public boolean snapshot(JSONObject json) {
        JSONArray items = json.optJSONArray("items");
        if (items == null || items.length() != slots.length) return false;
        int[][] next = new int[slots.length][3];
        for (int i = 0; i < slots.length; i++) {
            JSONArray entry = items.optJSONArray(i);
            if (entry == null || entry.length() != 3) return false;
            int id = entry.optInt(0, -1);
            int count = entry.optInt(1, -1);
            if (id < 0 || id >= catalog.length || count < 0 || count > 20
                    || (id != 0 && (count == 0 || catalog[id] == null))) return false;
            next[i][0] = id;
            next[i][1] = count;
            next[i][2] = entry.optInt(2);
        }
        boolean selectedChanged = selected >= 0 && !Arrays.equals(slots[selected], next[selected]);
        for (int i = 0; i < slots.length; i++) System.arraycopy(next[i], 0, slots[i], 0, 3);
        if (selectedChanged) {
            modal = 0;
            if (slots[selected][0] == 0) selected = -1;
        }
        health = json.optInt("hp", 100);
        armor = json.optInt("armor");
        hunger = json.optInt("hunger");
        skin = json.optInt("skin");
        weight = json.optInt("weight");
        invalidate();
        return true;
    }

private float crOx, crOy;
    private void drawHeaderData(Canvas c) {
        com.multirium.mobile.gui.hud.HudManager hud = com.multirium.mobile.core.Samp.getInstance().mHudManager;
        String nick = hud == null ? "" : hud.getPlayerNick() + " [" + hud.getPlayerId() + "]";
        fitText(c, nick, 165, 47, 13, WHITE, bold, 98);
        fitText(c, hud == null ? "" : String.format(Locale.US, "%,d", hud.getMoney()).replace(',', ' '), 297, 47, 13, WHITE, bold, 66);
        fitText(c, String.format(Locale.US, "ВЕС: %.1f / 50 кг", weight / 1000f), 796, 48, 16, WHITE, bold, 100);
        border(c, 482, 72, 90, 90, 9, 0xFFB0485E, 1.5f);
        if (selected < 0 || selected >= slots.length || slots[selected][0] == 0 || catalog[slots[selected][0]] == null) {
            fitText(c, "Выберите предмет", 672, 441, 15, 0xFF919191, bold, 200);
            return;
        }
        Item item = catalog[slots[selected][0]];
        drawItemImage(c, selected, slots[selected][0], 488, 405, 66);
        fitText(c, item.name + " (" + Math.max(1, slots[selected][1]) + " шт)", 672, 424, 16, WHITE, bold, 205);
        fitText(c, String.format(Locale.US, "%.2f кг за штуку", item.grams / 1000f), 672, 447, 13, 0xFF919191, bold, 205);
    }
    private void cr(Canvas c, int id, float x, float y, float w, float h) {
        android.graphics.drawable.Drawable d = getContext().getDrawable(id);
        d.setBounds((int) x, (int) y, (int) (x + w), (int) (y + h));
        d.draw(c);
    }
    private void crSlot(Canvas c, int index, float x, float y) {
        if (index == selected) border(c, x, y, 90, 90, 9, ACCENT, 2.5f);
        int itemId = slots[index][0];
        if (itemId == 0 || catalog[itemId] == null) return;
        drawItemImage(c, index, itemId, x, y, 90);
        if (slots[index][1] > 1) txt(c, "×" + slots[index][1], x + 74, y + 18, 13, WHITE, bold, Paint.Align.CENTER);
    }
    /** Подложки ячеек и кнопок под векторной разметкой. */
    private void drawBackdrop(Canvas c) {
        int[] xs = {38, 312}, grid = {482, 602, 722, 842, 962}, ys = {72, 180, 288};
        for (int y : ys) {
            for (int x : xs) cell(c, x, y, 90, 90);
            for (int x : grid) cell(c, x, y, 90, 90);
        }
        cell(c, 39, 400, 356, 72);
        cell(c, 482, 400, 570, 72);
        cell(c, 786, 402, 264, 68);
    }

    private void cell(Canvas c, float x, float y, float w, float h) {
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new android.graphics.LinearGradient(0, y, 0, y + h,
                h < 70 ? 0xFFF0285A : 0xFF1C0A10, h < 70 ? 0xFF8A0A27 : 0xFF4A0D1F, android.graphics.Shader.TileMode.CLAMP));
        c.drawRoundRect(new RectF(x, y, x + w, y + h), 14, 14, paint);
        paint.setShader(null);
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        scaleX = scaleY = Math.min(getWidth() / 1066f, getHeight() / 505f);
        if (scaleX <= 0f) return;
        crOx = (getWidth() - 1066 * scaleX) / 2;
        crOy = (getHeight() - 505 * scaleY) / 2;
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new android.graphics.LinearGradient(0, 0, getWidth(), getHeight(), new int[]{0xF7070203, 0xF71A0509, 0xF7520A1B}, null, android.graphics.Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, getWidth(), getHeight(), paint);
        paint.setShader(null);
        canvas.save();
        canvas.translate(crOx, crOy);
        canvas.scale(scaleX, scaleY);
        drawBackdrop(canvas);
        cr(canvas, com.multirium.mobile.R.drawable.cr_inv_art, 0, 0, 1066, 505);
        android.graphics.Bitmap preview = ModelPreview.get(skin, 0, 35);
        if (preview != null) { paint.setColor(WHITE); canvas.drawBitmap(preview, null, fit(preview, 130, 75, 310, 385), paint); }
        else if (ModelPreview.request(skin, 0, 35)) postInvalidateDelayed(650);
        drawHeaderData(canvas);
        for (int i = 0; i < 6; i++) crSlot(canvas, 24 + i, i < 3 ? 38 : 312, 72 + (i % 3) * 108);
        for (int cell = 0; cell < 14; cell++) {
            int slot = inventoryPage * 14 + cell;
            if (slot < 24) crSlot(canvas, slot, 482 + (cell % 5) * 120, 72 + (cell / 5) * 108);
        }
        if (modal != 0 && selected >= 0 && slots[selected][0] != 0) {
            canvas.translate(533, 252);
            canvas.scale(.9f, .9f);
            canvas.translate(-640, -320);
            drawModal(canvas);
        }
        canvas.restore();
    }


    private void drawBackground(Canvas canvas) {
        rect(canvas, 0, 0, DESIGN_W, DESIGN_H, 0, 0xF0191A1C);
        rect(canvas, 0, 82, DESIGN_W, 2, 0, 0xFF101113);
        rect(canvas, 0, 500, DESIGN_W, 2, 0, 0xFF101113);
    }

    private void drawHeader(Canvas canvas) {
        chip(canvas, "♟  ПЕРСОНАЖ", 45, 34, 166, 38);
        chip(canvas, "▣  ПРЕДМЕТЫ", 222, 34, 157, 38);
        chip(canvas, "HP  " + health, 390, 34, 84, 38);
        chip(canvas, "БРОНЯ  " + armor, 484, 34, 92, 38);
        txt(canvas, "ВАШ ИНВЕНТАРЬ", 797, 50, 27, WHITE, header, Paint.Align.CENTER);
        txt(canvas, "▣   ВЕС: " + String.format(Locale.US, "%.0f / 25", weight / 1000f),
                1126, 45, 15, TEXT, bold, Paint.Align.RIGHT);
        button(canvas, "×", 1214, 15, 43, 43, 0xFF36373B);
        button(canvas, inventoryPage == 0 ? "1/2 ›" : "‹ 2/2", 962, 25, 82, 34, 0xFF26272A);
    }

    private void chip(Canvas canvas, String label, float x, float y, float width, float height) {
        rect(canvas, x, y, width, height, 16, 0xFF27282B);
        fitText(canvas, label, x + width / 2f, y + height / 2f + 5, 12, WHITE, bold, width - 12);
    }

    private void drawTrash(Canvas canvas, float x, float y, float width, float height) {
        rect(canvas, x, y, width, height, 15, 0xFF291D20);
        paint.setColor(0xFFE84450);
        paint.setStyle(Paint.Style.FILL);
        canvas.drawRoundRect(x + width * .39f, y + height * .33f,
                x + width * .61f, y + height * .70f, 4, 4, paint);
        canvas.drawRoundRect(x + width * .35f, y + height * .27f,
                x + width * .65f, y + height * .33f, 3, 3, paint);
        canvas.drawRect(x + width * .44f, y + height * .22f,
                x + width * .56f, y + height * .26f, paint);
    }

    private void drawCharacter(Canvas canvas) {
        Bitmap preview = ModelPreview.get(skin, 0, 35);
        if (preview != null) {
            paint.setColor(WHITE);
            canvas.drawBitmap(preview, null, fit(preview, 210, 98, 340, 485), paint);
        } else {
            txt(canvas, "ПЕРСОНАЖ", 275, 285, 16, TEXT, body, Paint.Align.CENTER);
            if (ModelPreview.request(skin, 0, 35)) postInvalidateDelayed(500);
        }

        String[] labels = {"СЛОТ 1", "СЛОТ 2", "СЛОТ 3", "СЛОТ 4", "СЛОТ 5", "СЛОТ 6"};
        for (int i = 0; i < 6; i++) {
            float x = i % 2 == 0 ? 45 : 405;
            float y = 96 + (i / 2) * 124;
            drawSlot(canvas, i + 24, x, y, 106, 110, labels[i]);
        }
    }

    private void drawGrid(Canvas canvas) {
        for (int i = 0; i < PAGE_SIZE; i++) {
            int col = i % 6;
            int row = i / 6;
            int slot = inventoryPage * PAGE_SIZE + i;
            float x = 570 + col * 120;
            float y = 95 + row * 136;
            if (slot < 24) drawSlot(canvas, slot, x, y, 110, 112, null);
            else rect(canvas, x, y, 110, 112, 15, CELL_EMPTY);
        }
        int lastSlot = inventoryPage * PAGE_SIZE + PAGE_SIZE - 1;
        if (lastSlot >= 24 || slots[lastSlot][0] == 0)
            drawTrash(canvas, 570 + 5 * 120, 95 + 2 * 136, 110, 112);
    }

    private void drawSlot(Canvas canvas, int index, float x, float y, float width, float height, String emptyLabel) {
        int itemId = slots[index][0];
        rect(canvas, x, y, width, height, 9, itemId == 0 ? CELL_EMPTY : CELL);
        if (index == selected) {
            border(canvas, x, y, width, height, 9, ACCENT, 2.5f);
        } else {
            border(canvas, x, y, width, height, 9, 0xFF353B46, 1f);
        }
        if (itemId == 0 || catalog[itemId] == null) {
            if (emptyLabel != null) {
                txt(canvas, emptyLabel, x + width / 2f, y + height - 9, 9, 0xFF7F8793, bold, Paint.Align.CENTER);
            } else {
                txt(canvas, "—", x + width / 2f, y + height / 2f + 5, 19, 0xFF59616D, body, Paint.Align.CENTER);
            }
            return;
        }

        Item item = catalog[itemId];
        drawItemImage(canvas, index, itemId, x, y, width);
        if (slots[index][1] > 1) {
            rect(canvas, x + width - 34, y + 5, 28, 19, 6, 0xD9000000);
            txt(canvas, "×" + slots[index][1], x + width - 20, y + 19, 11, WHITE, bold, Paint.Align.CENTER);
        }
        String label = itemId == 8 ? "Скин " + itemSkin(index)
                : itemId == 9 ? "Акс. " + itemAccessory(index) : item.name;
        fitText(canvas, label, x + width / 2f, y + height - 9, 10, WHITE, bold, width - 12);
    }

    private void drawItemImage(Canvas canvas, int index, int itemId, float x, float y, float width) {
        if (itemId == 8 || itemId == 9) {
            int model = itemId == 9 ? itemAccessory(index) : itemSkin(index);
            Bitmap preview = ModelPreview.get(model, itemId == 9 ? 2 : 0, 35);
            if (preview != null) {
                paint.setColor(WHITE);
                canvas.drawBitmap(preview, null, fit(preview, x + width * .22f, y + 7, x + width * .78f, y + 70), paint);
            } else {
                drawImage(canvas, itemId == 9 && model == 18926
                        ? drawableId(catalog[itemId].icon) : 0, x + 16, y + 7, width - 32, 64);
                if (ModelPreview.request(model, itemId == 9 ? 2 : 0, 35)) postInvalidateDelayed(500);
            }
        } else {
            drawImage(canvas, drawableId(catalog[itemId].icon), x + 14, y + 7, width - 28, 64);
        }
    }

    private void drawDetails(Canvas canvas) {
        rect(canvas, 30, 510, 390, 94, 14, 0xFF27282B);
        txt(canvas, "♟", 77, 570, 27, WHITE, bold, Paint.Align.CENTER);
        txt(canvas, "ПРЕДЛОЖИТЬ ОБМЕН", 244, 570, 18, WHITE, header, Paint.Align.CENTER);
        rect(canvas, 470, 510, 510, 94, 14, 0xFF27282B);
        if (selected < 0 || slots[selected][0] == 0) {
            txt(canvas, "Выберите предмет", 725, 568, 15, 0xFF89919E, body, Paint.Align.CENTER);
        } else {
            int id = slots[selected][0];
            Item item = catalog[id];
            drawItemImage(canvas, selected, id, 483, 520, 58);
            fitText(canvas, item.name + " (" + slots[selected][1] + " шт.)",
                    560, 545, 15, WHITE, bold, 395);
            drawDescription(canvas, item.description, 560, 574, 395, 11, 1);
        }
        detailButton(canvas, "ИСПОЛЬЗОВАТЬ", -10, 990, 510, 265, 94,
                selected >= 0 && selected < 24 && slots[selected][0] != 0);
    }

    private void drawDescription(Canvas canvas, String text, float x, float y, float maxWidth, float size, int maxLines) {
        if (text == null || text.isEmpty()) return;
        paint.setTypeface(body);
        paint.setTextSize(size);
        String[] words = text.split("\\s+");
        StringBuilder line = new StringBuilder();
        int row = 0;
        for (String word : words) {
            String candidate = line.length() == 0 ? word : line + " " + word;
            if (paint.measureText(candidate) > maxWidth && line.length() > 0) {
                txt(canvas, line.toString(), x, y + row * 17, size, TEXT, body, Paint.Align.LEFT);
                row++;
                line.setLength(0);
                if (row >= maxLines) return;
                line.append(word);
            } else {
                line.setLength(0);
                line.append(candidate);
            }
        }
        if (row < maxLines && line.length() > 0)
            txt(canvas, line.toString(), x, y + row * 17, size, TEXT, body, Paint.Align.LEFT);
    }

    private void detailButton(Canvas canvas, String title, int code, float x, float y,
                              float width, float height, boolean enabled) {
        int color = !enabled ? 0xFF4A3D17 : 0xFFE02248;
        rect(canvas, x, y, width, height, 12, color);
        fitText(canvas, title, x + width / 2f, y + height / 2f + 5, 17,
                enabled ? 0xFF181818 : 0xFFAAA08A, bold, width - 12);
    }

    private void drawModal(Canvas canvas) {
        rect(canvas, 0, 0, DESIGN_W, DESIGN_H, 0, 0xA8000000);
        rect(canvas, 376, 153, 528, 334, 18, 0xFF222630);
        border(canvas, 376, 153, 528, 334, 18, 0xFF414854, 1);
        Item item = catalog[slots[selected][0]];
        String title = modal == 2 ? "Информация" : modal == 3 ? "Продать предмет"
                : modal == 4 ? "Удалить предмет" : item.name;
        txt(canvas, title, 410, 201, 21, WHITE, bold, Paint.Align.LEFT);
        drawDescription(canvas, modal == 2 ? item.description :
                "Количество: " + slots[selected][1] + "    Вес: " +
                        String.format(Locale.US, "%.2f кг", item.grams / 1000f),
                410, 242, 450, 15, 4);
        if (modal == 3 || modal == 4) {
            button(canvas, "−", 425, 334, 48, 44, 0xFF343A45);
            button(canvas, Integer.toString(amount), 485, 334, 82, 44, 0xFF181B21);
            button(canvas, "+", 579, 334, 48, 44, 0xFF343A45);
            if (modal == 3) txt(canvas, (amount * item.price) + " ₽", 850, 362, 16, 0xFF91DC91, bold, Paint.Align.RIGHT);
        }
        String action = modal == 1
                ? (slots[selected][0] == 1 ? (selected >= 24 ? "Извлечь" : "Вставить")
                : slots[selected][0] == 9 ? (selected >= 24 ? "Снять" : "Надеть") : "Использовать")
                : modal == 2 ? "Понятно" : modal == 3 ? "Продать" : "Удалить";
        button(canvas, action, 410, 417, 220, 52, modal == 4 ? 0xFFB34343 : 0xFFB32234);
        button(canvas, "Назад", 646, 417, 220, 52, 0xFF343A45);
    }

    private void button(Canvas canvas, String title, float x, float y, float width, float height, int color) {
        rect(canvas, x, y, width, height, 8, color);
        fitText(canvas, title, x + width / 2f, y + height / 2f + 5, 13, WHITE, bold, width - 12);
    }

    private void rect(Canvas canvas, float x, float y, float width, float height, float radius, int color) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
        paint.setShader(null);
        canvas.drawRoundRect(x, y, x + width, y + height, radius, radius, paint);
    }

    private void border(Canvas canvas, float x, float y, float width, float height, float radius, int color, float stroke) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(stroke);
        paint.setColor(color);
        paint.setShader(null);
        canvas.drawRoundRect(x, y, x + width, y + height, radius, radius, paint);
        paint.setStyle(Paint.Style.FILL);
    }

    private void txt(Canvas canvas, String value, float x, float y, float size, int color,
                     Typeface typeface, Paint.Align align) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
        paint.setTextSize(size);
        paint.setTypeface(typeface);
        paint.setTextAlign(align);
        paint.setShader(null);
        canvas.drawText(value, x, y, paint);
    }

    private void fitText(Canvas canvas, String value, float x, float y, float size, int color,
                         Typeface typeface, float maxWidth) {
        paint.setTypeface(typeface);
        paint.setTextSize(size);
        String shown = value == null ? "" : value;
        while (shown.length() > 1 && paint.measureText(shown) > maxWidth)
            shown = shown.substring(0, shown.length() - 1);
        if (!shown.equals(value) && shown.length() > 1) shown = shown.substring(0, shown.length() - 1) + "…";
        txt(canvas, shown, x, y, size, color, typeface, Paint.Align.CENTER);
    }

    private int drawableId(String name) {
        return getResources().getIdentifier(name, "drawable", getContext().getPackageName());
    }

    private void drawImage(Canvas canvas, int id, float x, float y, float width, float height) {
        if (id == 0) return;
        if (!images.containsKey(id)) images.put(id, BitmapFactory.decodeResource(getResources(), id));
        Bitmap bitmap = images.get(id);
        if (bitmap == null || bitmap.isRecycled()) return;
        float factor = Math.min(width / bitmap.getWidth(), height / bitmap.getHeight());
        float drawWidth = bitmap.getWidth() * factor;
        float drawHeight = bitmap.getHeight() * factor;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(WHITE);
        canvas.drawBitmap(bitmap, null, new RectF(x + (width - drawWidth) / 2,
                y + (height - drawHeight) / 2, x + (width + drawWidth) / 2,
                y + (height + drawHeight) / 2), paint);
    }

    private int itemAccessory(int slot) {
        int model = slots[slot][2];
        return model > 0 && model <= 20000 ? model : 18926;
    }

    private int itemSkin(int slot) {
        int model = slots[slot][2];
        return model < 1 || model > 20000 || model == 74 ? 23 : model;
    }

private int hitSlot(float x, float y) {
        for (int i = 0; i < 6; i++) if (inside(x, y, i < 3 ? 38 : 312, 72 + (i % 3) * 108, 90, 90)) return 24 + i;
        if (inside(x, y, 962, 288, 90, 90)) return -2;
        for (int cell = 0; cell < 14; cell++) if (inside(x, y, 482 + (cell % 5) * 120, 72 + (cell / 5) * 108, 90, 90)) {
            int slot = inventoryPage * 14 + cell;
            return slot < 24 ? slot : -1;
        }
        return -1;
    }


    @Override public boolean onTouchEvent(MotionEvent event) {
        if (scaleX <= 0f || scaleY <= 0f) return true;
        float x = (event.getX() - crOx) / scaleX;
        float y = (event.getY() - crOy) / scaleY;
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            downX = x;
            downY = y;
            downSlot = hitSlot(x, y);
            downTime = event.getEventTime();
            return true;
        }
        if (event.getActionMasked() != MotionEvent.ACTION_UP) return true;
        boolean dragged = Math.hypot(x - downX, y - downY) > 28;

        if (modal != 0) {
            handleModalTouch((x - 533) / .9f + 640, (y - 252) / .9f + 320);
            invalidate();
            return true;
        }

        if (inside(x, y, 1000, 7, 52, 51)) {
            if (listener != null) listener.closeRequested();
            return true;
        }

        if (dragged && downSlot < 0 && inside(x, y, 482, 72, 570, 306)) {
            inventoryPage = 1 - inventoryPage;
            selected = -1;
            invalidate();
            return true;
        }

        int endSlot = hitSlot(x, y);
        if (dragged && downSlot >= 0 && downSlot < 24 && endSlot == -2) {
            selected = downSlot;
            modal = 4;
        } else if (dragged && downSlot >= 0 && downSlot < 24 && endSlot >= 0 && endSlot != downSlot) {
            selected = endSlot;
            if (listener != null) listener.action(4, downSlot, endSlot, 0);
        } else if (endSlot == -2 && downSlot == -2) {
            if (selected >= 0 && selected < 24 && slots[selected][0] != 0) modal = 4;
        } else if (endSlot >= 0 && endSlot == downSlot) {
            if (event.getEventTime() - downTime >= 500 && endSlot < 24 && slots[endSlot][0] != 0) {
                selected = endSlot;
                modal = catalog[slots[endSlot][0]].price > 0 ? 3 : 4;
            } else {
                selected = slots[endSlot][0] == 0 ? -1 : endSlot;
            }
        } else if (selected >= 0 && slots[selected][0] != 0) {
            if (inside(x, y, 784, 400, 268, 72)) modal = 1;
            else if (inside(x, y, 39, 400, 356, 72) && selected < 24 && catalog[slots[selected][0]].price > 0) modal = 3;
            else if (inside(x, y, 482, 400, 302, 72)) modal = 2;
            amount = 1;
        }
        invalidate();
        performClick();
        return true;
    }

    private void handleModalTouch(float x, float y) {
        if ((modal == 3 || modal == 4) && inside(x, y, 425, 334, 48, 44)) {
            amount = Math.max(1, amount - 1);
        } else if ((modal == 3 || modal == 4) && inside(x, y, 579, 334, 48, 44)) {
            amount = Math.min(slots[selected][1], amount + 1);
        } else if (inside(x, y, 410, 417, 220, 52)) {
            int action = modal == 1 ? 1 : modal == 3 ? 2 : modal == 4 ? 3 : 0;
            int slot = selected;
            modal = 0;
            if (action != 0 && listener != null) listener.action(action, slot, -1, amount);
        } else if (inside(x, y, 646, 417, 220, 52) || !inside(x, y, 376, 153, 528, 334)) {
            modal = 0;
        }
    }

    private boolean inside(float x, float y, float left, float top, float width, float height) {
        return x >= left && x <= left + width && y >= top && y <= top + height;
    }

    public boolean dismissModal() {
        if (modal == 0) return false;
        modal = 0;
        invalidate();
        return true;
    }

    @Override public boolean performClick() {
        super.performClick();
        return true;
    }

    private static android.graphics.RectF fit(android.graphics.Bitmap b, float l, float t, float r, float bottom) {
        float k = Math.min((r - l) / b.getWidth(), (bottom - t) / b.getHeight());
        float w = b.getWidth() * k, h = b.getHeight() * k, x = (l + r - w) / 2, y = (t + bottom - h) / 2;
        return new android.graphics.RectF(x, y, x + w, y + h);
    }
}

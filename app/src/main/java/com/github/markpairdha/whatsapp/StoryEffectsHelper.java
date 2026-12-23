package com.github.markpairdha.whatsapp;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.material.bottomsheet.BottomSheetDialog;

public class StoryEffectsHelper {

    public interface OnEffectPickedListener {
        void onEffectSelected(String effectName);
    }

    public interface OnTextAddedListener {
        void onTextCreated(String text, int color, int bgColor, Typeface tf);
    }

    // 1. Instagram Restyle & Effects Bottom Sheet (Flame Edge, Outline Glow, Super HD, Anime Sketch, Lofi Dusk, Noir)
    public static void showRestyleEffectsSheet(final Activity act, final OnEffectPickedListener listener) {
        final BottomSheetDialog sheet = new BottomSheetDialog(act);
        LinearLayout root = new LinearLayout(act);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF141416);
        root.setPadding(28, 24, 28, 36);

        TextView header = new TextView(act);
        header.setText("✨ Restyle & Studio Effects");
        header.setTextColor(Color.WHITE);
        header.setTextSize(19f);
        header.setTypeface(null, Typeface.BOLD);
        header.setPadding(8, 0, 8, 20);
        root.addView(header);

        GridLayout grid = new GridLayout(act);
        grid.setColumnCount(3);

        String[][] effects = {
            {"🚫", "Normal"},
            {"🔥", "Flame edge"},
            {"✨", "Outline glow"},
            {"💎", "Super HD"},
            {"🌟", "Sparkle aura"},
            {"🌅", "Rim light"},
            {"🌸", "Lofi dusk"},
            {"🖤", "Noir B&W"},
            {"✏️", "Marker sketch"}
        };

        for (final String[] ef : effects) {
            LinearLayout card = new LinearLayout(act);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setGravity(Gravity.CENTER);
            card.setBackgroundColor(0xFF1F1F24);
            card.setPadding(16, 26, 16, 26);

            GridLayout.LayoutParams gLp = new GridLayout.LayoutParams();
            gLp.width = 0;
            gLp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            gLp.setMargins(8, 8, 8, 8);
            card.setLayoutParams(gLp);

            TextView icon = new TextView(act);
            icon.setText(ef[0]);
            icon.setTextSize(26f);
            icon.setGravity(Gravity.CENTER);
            card.addView(icon);

            TextView name = new TextView(act);
            name.setText(ef[1]);
            name.setTextColor(Color.WHITE);
            name.setTextSize(12f);
            name.setTypeface(null, Typeface.BOLD);
            name.setGravity(Gravity.CENTER);
            name.setPadding(0, 10, 0, 0);
            card.addView(name);

            card.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    HapticHelper.tick(act);
                    sheet.dismiss();
                    if (listener != null) listener.onEffectSelected(ef[1]);
                }
            });
            grid.addView(card);
        }

        root.addView(grid);
        sheet.setContentView(root);
        sheet.show();
    }

    // 2. Instagram 5 Typography Fonts (Modern, Classic, Signature, Editor, Poster) + Color Palette Sheet
    public static void showTypographyTextSheet(final Activity act, final OnTextAddedListener listener) {
        final BottomSheetDialog sheet = new BottomSheetDialog(act);
        LinearLayout root = new LinearLayout(act);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF141416);
        root.setPadding(28, 24, 28, 36);

        final int[] chosenColor = {0xFFFFFFFF};
        final int[] chosenBg = {Color.TRANSPARENT};
        final Typeface[] chosenTf = {Typeface.DEFAULT_BOLD};

        final EditText input = new EditText(act);
        input.setHint("Type story text or shayari...");
        input.setTextColor(Color.WHITE);
        input.setHintTextColor(0xFF9E9E9E);
        input.setTextSize(20f);
        input.setGravity(Gravity.CENTER);
        input.setBackgroundColor(0xFF1F1F24);
        input.setPadding(24, 28, 24, 28);
        root.addView(input);

        // Font Style Pills: Modern | Classic | Signature | Editor | Poster
        HorizontalScrollView fontScroll = new HorizontalScrollView(act);
        fontScroll.setHorizontalScrollBarEnabled(false);
        fontScroll.setPadding(0, 18, 0, 14);
        LinearLayout fontRow = new LinearLayout(act);
        fontRow.setOrientation(LinearLayout.HORIZONTAL);

        final String[] fontNames = {"Modern", "Classic", "Signature", "Editor", "Poster"};
        final Typeface[] fontTypes = {
            Typeface.SANS_SERIF,
            Typeface.SERIF,
            Typeface.create("cursive", Typeface.ITALIC),
            Typeface.MONOSPACE,
            Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        };

        for (int i = 0; i < fontNames.length; i++) {
            final int idx = i;
            TextView fp = new TextView(act);
            fp.setText(fontNames[i]);
            fp.setTypeface(fontTypes[i]);
            fp.setTextColor(Color.WHITE);
            fp.setTextSize(14f);
            fp.setBackgroundColor(0xFF2A2A32);
            fp.setPadding(28, 12, 28, 12);
            LinearLayout.LayoutParams fLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            fLp.setMargins(8, 0, 8, 0);
            fp.setLayoutParams(fLp);
            fp.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    chosenTf[0] = fontTypes[idx];
                    input.setTypeface(fontTypes[idx]);
                }
            });
            fontRow.addView(fp);
        }
        fontScroll.addView(fontRow);
        root.addView(fontScroll);

        // Color Circles Row
        HorizontalScrollView colScroll = new HorizontalScrollView(act);
        colScroll.setHorizontalScrollBarEnabled(false);
        colScroll.setPadding(0, 6, 0, 20);
        LinearLayout colRow = new LinearLayout(act);
        colRow.setOrientation(LinearLayout.HORIZONTAL);

        int[] colors = {0xFFFFFFFF, 0xFFFFC107, 0xFFFF1744, 0xFF00E676, 0xFF00B0FF, 0xFFE040FB, 0xFFFF9100, 0xFF111111};
        for (final int c : colors) {
            View dot = new View(act);
            GradientDrawable gd = new GradientDrawable();
            gd.setShape(GradientDrawable.OVAL);
            gd.setColor(c);
            gd.setStroke(4, Color.WHITE);
            dot.setBackground(gd);
            LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(74, 74);
            dLp.setMargins(10, 0, 10, 0);
            dot.setLayoutParams(dLp);
            dot.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    chosenColor[0] = c;
                    input.setTextColor(c);
                }
            });
            colRow.addView(dot);
        }
        colScroll.addView(colRow);
        root.addView(colScroll);

        // Toggle Pill Background + Done Button
        LinearLayout btnRow = new LinearLayout(act);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);

        Button bgToggle = new Button(act);
        bgToggle.setText("🔳 Highlight Box");
        bgToggle.setAllCaps(false);
        bgToggle.setBackgroundColor(0xFF2A2A32);
        bgToggle.setTextColor(Color.WHITE);
        bgToggle.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                chosenBg[0] = (chosenBg[0] == Color.TRANSPARENT) ? 0xCC000000 : Color.TRANSPARENT;
                input.setBackgroundColor(chosenBg[0] == Color.TRANSPARENT ? 0xFF1F1F24 : 0xFF000000);
            }
        });
        btnRow.addView(bgToggle, new LinearLayout.LayoutParams(0, 115, 1f));

        Button doneBtn = new Button(act);
        doneBtn.setText("✅ Done");
        doneBtn.setAllCaps(false);
        doneBtn.setBackgroundResource(R.drawable.btn_emerald_pill);
        doneBtn.setTextColor(0xFF1A1200);
        doneBtn.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams dnLp = new LinearLayout.LayoutParams(0, 115, 1f);
        dnLp.setMargins(16, 0, 0, 0);
        doneBtn.setLayoutParams(dnLp);
        doneBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                String txt = input.getText().toString().trim();
                sheet.dismiss();
                if (!txt.isEmpty() && listener != null) {
                    listener.onTextCreated(txt, chosenColor[0], chosenBg[0], chosenTf[0]);
                }
            }
        });
        btnRow.addView(doneBtn);
        root.addView(btnRow);

        sheet.setContentView(root);
        sheet.show();
    }
}

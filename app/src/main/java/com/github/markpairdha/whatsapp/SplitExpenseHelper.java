package com.github.markpairdha.whatsapp;

import android.content.Context;
import android.content.DialogInterface;
import android.text.InputType;
import android.text.TextUtils;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import java.util.Locale;

public class SplitExpenseHelper {

    public interface OnExpenseReadyListener {
        void onExpenseFormatted(String formattedBillCard);
    }

    public static void showSplitDialog(final Context ctx, final String friendName, final OnExpenseReadyListener listener) {
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(48, 24, 48, 12);

        final EditText titleEt = new EditText(ctx);
        titleEt.setHint("Kharcha kis chiz ka? (Eg. Dinner, Trip, Cab)");
        box.addView(titleEt);

        final EditText amountEt = new EditText(ctx);
        amountEt.setHint("Total Amount in ₹ (Eg. 1200)");
        amountEt.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        box.addView(amountEt);

        final EditText peopleEt = new EditText(ctx);
        peopleEt.setHint("Kitne logon me batna hai? (Default: 2)");
        peopleEt.setInputType(InputType.TYPE_CLASS_NUMBER);
        peopleEt.setText("2");
        box.addView(peopleEt);

        new AlertDialog.Builder(ctx)
            .setTitle("₹ Split Expense • Hisab-Kitab")
            .setView(box)
            .setPositiveButton("Send Hisab in Chat", new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    String title = titleEt.getText().toString().trim();
                    String amtStr = amountEt.getText().toString().trim();
                    String pplStr = peopleEt.getText().toString().trim();

                    if (TextUtils.isEmpty(title) || TextUtils.isEmpty(amtStr)) {
                        Toast.makeText(ctx, "कृपया खर्च का नाम और राशि भरें!", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    try {
                        double total = Double.parseDouble(amtStr);
                        int people = TextUtils.isEmpty(pplStr) ? 2 : Integer.parseInt(pplStr);
                        if (people < 1) people = 2;
                        double perHead = total / people;

                        String card = String.format(
                            Locale.getDefault(),
                            "₹ SPLIT EXPENSE • HISAB-KITAB\n" +
                            "📌 Item: %s\n" +
                            "💰 Total Bill: ₹%.2f\n" +
                            "👥 Split Between: %d People\n" +
                            "✅ Per Person Share: ₹%.2f\n" +
                            "🛡️ Verified by Hello Messenger",
                            title, total, people, perHead
                        );
                        HapticHelper.success(ctx);
                        if (listener != null) listener.onExpenseFormatted(card);
                    } catch (Exception e) {
                        Toast.makeText(ctx, "सही नंबर डालें!", Toast.LENGTH_SHORT).show();
                    }
                }
            })
            .setNegativeButton("Cancel", null)
            .show();
    }
}

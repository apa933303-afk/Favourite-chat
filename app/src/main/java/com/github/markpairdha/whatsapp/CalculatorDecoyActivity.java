package com.github.markpairdha.whatsapp;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class CalculatorDecoyActivity extends AppCompatActivity {

    private TextView displayTv;
    private String currentInput = "";
    private double firstNum = 0;
    private String operator = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF0D0D0D);
        root.setPadding(32, 60, 32, 32);

        TextView topHint = new TextView(this);
        topHint.setText("Calculator");
        topHint.setTextColor(0xFF757575);
        topHint.setTextSize(16f);
        root.addView(topHint);

        displayTv = new TextView(this);
        displayTv.setText("0");
        displayTv.setTextColor(0xFFFFFFFF);
        displayTv.setTextSize(48f);
        displayTv.setGravity(Gravity.END | Gravity.BOTTOM);
        displayTv.setPadding(20, 60, 20, 40);
        displayTv.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        root.addView(displayTv);

        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(4);
        grid.setRowCount(5);

        String[] keys = {
            "C", "⌫", "%", "÷",
            "7", "8", "9", "×",
            "4", "5", "6", "-",
            "1", "2", "3", "+",
            "00", "0", ".", "="
        };

        for (final String k : keys) {
            Button btn = new Button(this);
            btn.setText(k);
            btn.setTextSize(22f);
            boolean isGold = k.equals("=") || k.equals("+") || k.equals("-") || k.equals("×") || k.equals("÷");
            btn.setBackgroundColor(isGold ? 0xFFFFC107 : 0xFF1F1F1F);
            btn.setTextColor(isGold ? 0xFF111111 : 0xFFFFFFFF);

            GridLayout.LayoutParams glp = new GridLayout.LayoutParams();
            glp.width = 0;
            glp.height = 175;
            glp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            glp.setMargins(10, 10, 10, 10);
            btn.setLayoutParams(glp);

            btn.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    HapticHelper.tick(CalculatorDecoyActivity.this);
                    handleKey(k);
                }
            });
            grid.addView(btn);
        }

        root.addView(grid);
        setContentView(root);
    }

    private void handleKey(String k) {
        SharedPreferences prefs = getSharedPreferences("FavChatPrefs", MODE_PRIVATE);
        String secretCode = prefs.getString("decoy_calc_pin", "1234");

        if (k.equals("C")) {
            currentInput = ""; firstNum = 0; operator = ""; displayTv.setText("0");
        } else if (k.equals("⌫")) {
            if (!currentInput.isEmpty()) {
                currentInput = currentInput.substring(0, currentInput.length() - 1);
                displayTv.setText(currentInput.isEmpty() ? "0" : currentInput);
            }
        } else if (k.equals("+") || k.equals("-") || k.equals("×") || k.equals("÷")) {
            if (!currentInput.isEmpty()) {
                firstNum = Double.parseDouble(currentInput);
                operator = k;
                currentInput = "";
            }
        } else if (k.equals("=")) {
            if (currentInput.equals(secretCode)) {
                HapticHelper.success(this);
                Intent i = new Intent(CalculatorDecoyActivity.this, MainActivity.class);
                i.putExtra("decoy_unlocked", true);
                startActivity(i);
                finish();
                return;
            }
            if (!operator.isEmpty() && !currentInput.isEmpty()) {
                double second = Double.parseDouble(currentInput);
                double res = 0;
                if (operator.equals("+")) res = firstNum + second;
                else if (operator.equals("-")) res = firstNum - second;
                else if (operator.equals("×")) res = firstNum * second;
                else if (operator.equals("÷") && second != 0) res = firstNum / second;
                currentInput = String.valueOf(res).replaceAll("\\.0$", "");
                displayTv.setText(currentInput);
                operator = "";
            }
        } else {
            currentInput += k;
            displayTv.setText(currentInput);
        }
    }
}

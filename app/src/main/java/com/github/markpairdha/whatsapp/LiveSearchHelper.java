package com.github.markpairdha.whatsapp;

import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import java.util.Locale;

public class LiveSearchHelper {
    public static void attach(EditText searchBar, final View rootContainer) {
        if (searchBar == null || rootContainer == null) return;
        searchBar.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void afterTextChanged(Editable s) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String query = s.toString().toLowerCase(Locale.ROOT).trim();
                filterAllRecyclerViews(rootContainer, query);
            }
        });
    }

    private static void filterAllRecyclerViews(View view, String query) {
        if (view instanceof RecyclerView) {
            RecyclerView rv = (RecyclerView) view;
            for (int i = 0; i < rv.getChildCount(); i++) {
                View card = rv.getChildAt(i);
                TextView nameTv = card.findViewById(R.id.user_profile_name);
                if (nameTv != null) {
                    String name = nameTv.getText().toString().toLowerCase(Locale.ROOT);
                    boolean match = query.isEmpty() || name.contains(query);
                    card.setVisibility(match ? View.VISIBLE : View.GONE);
                    RecyclerView.LayoutParams lp = (RecyclerView.LayoutParams) card.getLayoutParams();
                    if (lp != null) {
                        lp.height = match ? ViewGroup.LayoutParams.WRAP_CONTENT : 0;
                        card.setLayoutParams(lp);
                    }
                }
            }
        } else if (view instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) view;
            for (int i = 0; i < vg.getChildCount(); i++) {
                filterAllRecyclerViews(vg.getChildAt(i), query);
            }
        }
    }
}

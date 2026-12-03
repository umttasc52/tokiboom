package com.app.tokiboom.util;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.app.tokiboom.R;

public final class AuthDialogStyle {
    private AuthDialogStyle() {}

    public static LinearLayout panel(Context context) {
        LinearLayout panel = new LinearLayout(context);
        panel.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(context, 22);
        panel.setPadding(pad, pad, pad, pad);
        Drawable bg = ContextCompat.getDrawable(context, R.drawable.crystal_panel_bg);
        if (bg != null) panel.setBackground(bg);
        return panel;
    }

    public static TextView title(Context context, String value) {
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextColor(Color.WHITE);
        view.setTextSize(20);
        view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        view.setGravity(android.view.Gravity.CENTER);
        view.setPadding(0, 0, 0, dp(context, 10));
        return view;
    }

    public static TextView message(Context context, String value) {
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextColor(ContextCompat.getColor(context, R.color.crystal_muted));
        view.setTextSize(14);
        view.setGravity(android.view.Gravity.CENTER);
        view.setPadding(0, 0, 0, dp(context, 16));
        return view;
    }

    public static EditText input(Context context, String hint, int inputType) {
        EditText edit = new EditText(context);
        edit.setSingleLine(true);
        edit.setHint(hint);
        edit.setInputType(inputType);
        edit.setTextColor(Color.WHITE);
        edit.setHintTextColor(ContextCompat.getColor(context, R.color.crystal_muted));
        edit.setBackground(ContextCompat.getDrawable(context, R.drawable.edittext_bg));
        edit.setPadding(dp(context, 14), dp(context, 10), dp(context, 14), dp(context, 10));
        edit.setTextSize(15);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(context, 54));
        lp.bottomMargin = dp(context, 12);
        edit.setLayoutParams(lp);
        return edit;
    }

    public static void apply(AlertDialog dialog, Context context) {
        dialog.setOnShowListener(ignored -> {
            int accent = ContextCompat.getColor(context, R.color.colorAccent);
            int white = Color.WHITE;
            if (dialog.getWindow() != null) {
                dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
            }
            android.widget.Button positive = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            if (positive != null) {
                positive.setTextColor(white);
                positive.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
                positive.setAllCaps(false);
                positive.setPadding(dp(context, 20), dp(context, 10), dp(context, 20), dp(context, 10));
                positive.setBackground(buttonBackground(0xFF8257FF, 0xFFB69BFF, true, context));
            }

            android.widget.Button negative = dialog.getButton(AlertDialog.BUTTON_NEGATIVE);
            if (negative != null) {
                negative.setTextColor(0xFFD8CCFF);
                negative.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
                negative.setAllCaps(false);
                negative.setPadding(dp(context, 16), dp(context, 10), dp(context, 16), dp(context, 10));
                negative.setBackground(buttonBackground(0x332A2144, 0xFF8064C8, false, context));
            }
        });
    }

    private static GradientDrawable buttonBackground(int fill, int stroke, boolean filled, Context context) {
        GradientDrawable background = new GradientDrawable();
        background.setShape(GradientDrawable.RECTANGLE);
        background.setCornerRadius(dp(context, 18));
        background.setColor(fill);
        background.setStroke(dp(context, filled ? 1 : 2), stroke);
        return background;
    }

    private static int dp(Context context, int value) {
        return (int) (value * context.getResources().getDisplayMetrics().density + 0.5f);
    }
}

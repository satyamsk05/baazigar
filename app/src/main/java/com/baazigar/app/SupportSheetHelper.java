package com.baazigar.app;

import android.app.Activity;
import android.view.LayoutInflater;
import android.view.View;

import androidx.annotation.NonNull;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.snackbar.Snackbar;

public final class SupportSheetHelper {

    private SupportSheetHelper() {
    }

    public static void show(@NonNull Activity activity, @NonNull View anchor) {
        BottomSheetDialog dialog = new BottomSheetDialog(activity);
        View sheet = LayoutInflater.from(activity).inflate(R.layout.dialog_support_sheet, null, false);
        dialog.setContentView(sheet);

        View parent = (View) sheet.getParent();
        if (parent != null) {
            parent.setBackgroundResource(android.R.color.transparent);
        }

        sheet.findViewById(R.id.rowWhatsApp).setOnClickListener(v -> {
            dialog.dismiss();
            Snackbar.make(anchor, "WhatsApp support placeholder", Snackbar.LENGTH_SHORT).show();
        });

        sheet.findViewById(R.id.rowTelegram).setOnClickListener(v -> {
            dialog.dismiss();
            Snackbar.make(anchor, "Telegram support placeholder", Snackbar.LENGTH_SHORT).show();
        });

        dialog.show();
    }
}

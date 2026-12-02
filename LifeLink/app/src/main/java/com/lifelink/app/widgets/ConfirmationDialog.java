package com.lifelink.app.widgets;

import android.content.Context;
import android.view.LayoutInflater;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.lifelink.app.databinding.WidgetConfirmationDialogBinding;

public final class ConfirmationDialog {
    private ConfirmationDialog() { }

    @NonNull
    public static AlertDialog show(@NonNull Context context,
                                   @NonNull CharSequence title,
                                   @NonNull CharSequence message,
                                   @NonNull CharSequence confirmLabel,
                                   @NonNull CharSequence cancelLabel,
                                   @Nullable Runnable onConfirm) {
        WidgetConfirmationDialogBinding binding = WidgetConfirmationDialogBinding.inflate(
                LayoutInflater.from(context));
        binding.tvConfirmationTitle.setText(title);
        binding.tvConfirmationMessage.setText(message);
        AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setView(binding.getRoot())
                .setPositiveButton(confirmLabel, (clickedDialog, which) -> {
                    if (onConfirm != null) onConfirm.run();
                })
                .setNegativeButton(cancelLabel, null)
                .create();
        dialog.show();
        return dialog;
    }
}

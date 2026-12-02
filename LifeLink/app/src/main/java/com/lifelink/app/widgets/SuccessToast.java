package com.lifelink.app.widgets;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;

import com.google.android.material.snackbar.Snackbar;
import com.lifelink.app.R;
import com.lifelink.app.databinding.WidgetSuccessToastBinding;

public class SuccessToast extends LinearLayout {
    private final WidgetSuccessToastBinding binding;

    public SuccessToast(@NonNull Context context) {
        super(context);
        binding = WidgetSuccessToastBinding.inflate(LayoutInflater.from(context), this, true);
    }

    public void setMessage(@NonNull CharSequence message) {
        binding.tvSuccessMessage.setText(message);
        setContentDescription(message);
    }

    @NonNull
    public static Snackbar show(@NonNull View anchor, @NonNull CharSequence message) {
        Snackbar snackbar = Snackbar.make(anchor, "", Snackbar.LENGTH_SHORT);
        Snackbar.SnackbarLayout snackbarLayout = (Snackbar.SnackbarLayout) snackbar.getView();
        snackbarLayout.setBackgroundTintList(ColorStateList.valueOf(
                anchor.getResources().getColor(R.color.lifelink_success, anchor.getContext().getTheme())));
        snackbarLayout.setPadding(0, 0, 0, 0);
        snackbarLayout.removeAllViews();
        SuccessToast toast = new SuccessToast(anchor.getContext());
        toast.setMessage(message);
        snackbarLayout.addView(toast, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        snackbar.setDuration(Snackbar.LENGTH_SHORT);
        snackbar.show();
        return snackbar;
    }
}

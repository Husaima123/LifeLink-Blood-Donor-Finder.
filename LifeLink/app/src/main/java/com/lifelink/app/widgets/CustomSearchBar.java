package com.lifelink.app.widgets;

import android.content.Context;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.AttributeSet;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.inputmethod.EditorInfo;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.lifelink.app.databinding.WidgetSearchBarBinding;

public class CustomSearchBar extends LinearLayout {
    public interface OnQuerySubmitListener {
        void onQuerySubmit(@NonNull String query);
    }

    private final WidgetSearchBarBinding binding;
    private OnQuerySubmitListener submitListener;

    public CustomSearchBar(@NonNull Context context) {
        this(context, null);
    }

    public CustomSearchBar(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public CustomSearchBar(@NonNull Context context, @Nullable AttributeSet attrs,
                           int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        binding = WidgetSearchBarBinding.inflate(LayoutInflater.from(context), this, true);
        binding.btnSearch.setOnClickListener(view -> submitQuery());
        binding.etSearch.setOnEditorActionListener((view, actionId, event) -> {
            boolean searchAction = actionId == EditorInfo.IME_ACTION_SEARCH;
            boolean enter = event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER
                    && event.getAction() == KeyEvent.ACTION_DOWN;
            if (searchAction || enter) {
                submitQuery();
                return true;
            }
            return false;
        });
    }

    @NonNull
    public String getQuery() {
        Editable text = binding.etSearch.getText();
        return text == null ? "" : text.toString().trim();
    }

    public void setQuery(@NonNull CharSequence query) {
        binding.etSearch.setText(query);
        binding.etSearch.setSelection(binding.etSearch.length());
    }

    public void setHint(@NonNull CharSequence hint) {
        binding.etSearch.setHint(hint);
    }

    public void addQueryTextChangedListener(@NonNull TextWatcher watcher) {
        binding.etSearch.addTextChangedListener(watcher);
    }

    public void setOnQuerySubmitListener(@Nullable OnQuerySubmitListener listener) {
        submitListener = listener;
    }

    private void submitQuery() {
        if (submitListener != null) submitListener.onQuerySubmit(getQuery());
    }
}

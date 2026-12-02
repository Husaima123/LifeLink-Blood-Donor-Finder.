package com.lifelink.app.widgets;

import android.content.Context;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.widget.FrameLayout;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.lifelink.app.R;
import com.lifelink.app.databinding.WidgetDataTableBinding;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class CustomDataTable extends FrameLayout {
    private final WidgetDataTableBinding binding;
    private List<String> headers = Collections.emptyList();

    public CustomDataTable(@NonNull Context context) {
        this(context, null);
    }

    public CustomDataTable(@NonNull Context context, @Nullable android.util.AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public CustomDataTable(@NonNull Context context, @Nullable android.util.AttributeSet attrs,
                           int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        binding = WidgetDataTableBinding.inflate(LayoutInflater.from(context), this, true);
        binding.getRoot().setFillViewport(true);
        binding.getRoot().setHorizontalScrollBarEnabled(true);
    }

    public void setHeaders(@NonNull List<String> headers) {
        if (headers.isEmpty()) throw new IllegalArgumentException("Table requires at least one header");
        this.headers = Collections.unmodifiableList(new ArrayList<>(headers));
        render(Collections.emptyList());
    }

    public void setRows(@NonNull List<? extends List<String>> rows) {
        if (headers.isEmpty()) throw new IllegalStateException("Set table headers before rows");
        for (List<String> row : rows) {
            if (row.size() != headers.size()) {
                throw new IllegalArgumentException("Each row must match the header column count");
            }
        }
        render(rows);
    }

    private void render(List<? extends List<String>> rows) {
        TableLayout table = binding.tableData;
        table.removeAllViews();
        TableRow headerRow = new TableRow(getContext());
        for (String header : headers) {
            TextView cell = createCell(header, true);
            cell.setContentDescription(getResources().getString(R.string.table_header, header));
            headerRow.addView(cell);
        }
        table.addView(headerRow);
        for (List<String> row : rows) {
            TableRow dataRow = new TableRow(getContext());
            for (int i = 0; i < row.size(); i++) {
                TextView cell = createCell(row.get(i), false);
                cell.setContentDescription(getResources().getString(
                        R.string.table_cell, headers.get(i), row.get(i)));
                dataRow.addView(cell);
            }
            table.addView(dataRow);
        }
    }

    private TextView createCell(String value, boolean header) {
        TextView cell = new TextView(getContext());
        int padding = (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 12, getResources().getDisplayMetrics());
        cell.setPadding(padding, padding, padding, padding);
        cell.setText(value);
        cell.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        cell.setTextColor(getResources().getColor(
                header ? R.color.lifelink_white : R.color.lifelink_text,
                getContext().getTheme()));
        cell.setBackgroundColor(getResources().getColor(
                header ? R.color.lifelink_primary : R.color.lifelink_white,
                getContext().getTheme()));
        cell.setTypeface(null, header ? Typeface.BOLD : Typeface.NORMAL);
        return cell;
    }
}

package com.example.tmdt.ui.home;

import android.content.Context;
import android.text.InputFilter;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import com.example.tmdt.CatalogState;
import com.example.tmdt.R;
import com.example.tmdt.TutorRequest;
import com.example.tmdt.ui.common.Ui;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import java.util.function.Consumer;

final class TutorFilterSheet {
    private TutorFilterSheet() {}

    static void show(Context context, CatalogState.Filters current, Consumer<CatalogState.Filters> apply) {
        BottomSheetDialog sheet = new BottomSheetDialog(context);
        Ui ui = new Ui(sheet.getContext());
        LinearLayout panel = ui.column();
        ui.pad(panel, 20, 20);
        ui.section(panel, context.getString(R.string.tutor_filter_title), 22);
        ui.space(panel, 16);
        ui.label(panel, context.getString(R.string.tutor_filter_price));
        LinearLayout prices = ui.row();
        EditText min = amount(ui, context.getString(R.string.tutor_filter_min), current.minPrice, 0);
        EditText max = amount(ui, context.getString(R.string.tutor_filter_max), current.maxPrice, Long.MAX_VALUE);
        ui.weight(prices, min); ui.gap(prices, 10); ui.weight(prices, max); ui.add(panel, prices);
        ChipGroup modes = choices(ui, panel, context.getString(R.string.tutor_filter_mode));
        addChoice(modes, "", context.getString(R.string.tutor_filter_any), current.mode);
        for (String mode : new String[]{"TRUC_TUYEN","TAI_NHA","CA_HAI"})
            addChoice(modes, mode, "CA_HAI".equals(mode) ? "Cả hai hình thức" : CatalogState.mode(mode), current.mode);
        ChipGroup levels = choices(ui, panel, context.getString(R.string.tutor_filter_level));
        addChoice(levels, "", context.getString(R.string.tutor_filter_any), current.level);
        for (String level : TutorRequest.LEVELS) addChoice(levels, level, CatalogState.level(level), current.level);
        ui.space(panel, 16);
        ui.addAction(panel, ui.action(context.getString(R.string.tutor_filter_apply), 0, Ui.PRIMARY, () -> {
            long lower = value(min, 0), upper = value(max, Long.MAX_VALUE);
            if (lower > upper) { max.setError(context.getString(R.string.tutor_filter_error)); max.requestFocus(); return; }
            apply.accept(new CatalogState.Filters(lower, upper, selected(modes), selected(levels)));
            sheet.dismiss();
        }), 48);
        ui.addAction(panel, ui.action(context.getString(R.string.tutor_filter_reset), 0, Ui.OUTLINE, () -> {
            apply.accept(CatalogState.Filters.ALL);
            sheet.dismiss();
        }), 48);
        ScrollView scroll = new ScrollView(sheet.getContext());
        scroll.addView(panel);
        panel.setFocusableInTouchMode(true);
        panel.requestFocus();
        sheet.setContentView(scroll);
        sheet.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        sheet.show();
    }

    private static EditText amount(Ui ui, String hint, long amount, long unlimited) {
        EditText input = ui.input(hint);
        input.setSingleLine();
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(10)});
        if (amount != unlimited) input.setText(String.valueOf(amount));
        return input;
    }

    private static long value(EditText input, long fallback) {
        String text = input.getText().toString();
        return text.isEmpty() ? fallback : Long.parseLong(text);
    }

    private static ChipGroup choices(Ui ui, LinearLayout panel, String title) {
        ui.space(panel, 14); ui.label(panel, title);
        ChipGroup group = new ChipGroup(panel.getContext());
        group.setSingleSelection(true);
        group.setSelectionRequired(true);
        ui.add(panel, group);
        return group;
    }

    private static void addChoice(ChipGroup group, String code, String label, String current) {
        Chip chip = new Chip(group.getContext());
        chip.setId(View.generateViewId());
        chip.setText(label);
        chip.setTag(code);
        chip.setCheckable(true);
        group.addView(chip);
        if (current.equals(code)) group.check(chip.getId());
    }

    private static String selected(ChipGroup group) {
        return (String) group.findViewById(group.getCheckedChipId()).getTag();
    }
}

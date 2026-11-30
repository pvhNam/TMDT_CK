package com.example.tmdt.ui.requests;

import android.content.Context;
import android.widget.EditText;
import android.view.LayoutInflater;
import android.view.View;
import com.example.tmdt.databinding.SheetRequestScheduleBinding;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.chip.Chip;
import com.google.android.material.slider.RangeSlider;
import com.example.tmdt.R;
import com.example.tmdt.TutorRequestRecord;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class RequestSchedulePicker {
    private static final Pattern SCHEDULE = Pattern.compile("(.+) · ([0-9]{2}):([0-9]{2})–([0-9]{2}):([0-9]{2})");

    private RequestSchedulePicker() {}

    static android.os.Bundle bookingDraft(TutorRequestRecord request, String[] days) {
        android.os.Bundle draft = new android.os.Bundle();
        draft.putString("request_id", request.id);
        draft.putString("request_schedule", request.schedule);
        draft.putInt("request_fee", (int) request.budget);
        draft.putString("goal", request.description.substring(0, Math.min(300, request.description.length())));
        Matcher match = SCHEDULE.matcher(request.schedule);
        if (!match.matches()) return draft;
        int from = minutes(match, 2), to = minutes(match, 4);
        if (from < 0 || to <= from) return draft;
        List<String> selected = Arrays.asList(match.group(1).split(", "));
        java.time.LocalDate date = java.time.LocalDate.now();
        for (int i = 0; i <= 7; i++, date = date.plusDays(1)) {
            if (selected.contains(days[date.getDayOfWeek().getValue() - 1])
                    && date.atTime(from / 60, from % 60).isAfter(java.time.LocalDateTime.now())) {
                draft.putString("date", date.toString());
                draft.putInt("hour", from / 60);
                draft.putInt("minute", from % 60);
                draft.putInt("minutes", to - from);
                break;
            }
        }
        return draft;
    }

    static void show(EditText field) {
        Context context = field.getContext();
        String[] days = context.getResources().getStringArray(R.array.request_weekdays);
        int selectedDay = -1, start = 19 * 60, end = 20 * 60 + 30;
        Matcher match = SCHEDULE.matcher(field.getText());
        if (match.matches()) {
            selectedDay = Arrays.asList(days).indexOf(match.group(1));
            int from = minutes(match, 2), to = minutes(match, 4);
            if (from >= 0 && to > from) { start = from; end = to; }
        }
        BottomSheetDialog sheet = new BottomSheetDialog(context);
        SheetRequestScheduleBinding panel = SheetRequestScheduleBinding.inflate(LayoutInflater.from(sheet.getContext()));
        for (int i = 0; i < days.length; i++) {
            Chip chip = new Chip(sheet.getContext());
            chip.setId(View.generateViewId());
            chip.setText(days[i]);
            chip.setCheckable(true);
            chip.setCheckedIconVisible(true);
            panel.scheduleDays.addView(chip);
            if (i == selectedDay) panel.scheduleDays.check(chip.getId());
        }
        int first = 7 * 60;
        int from = Math.max(0, Math.min(31, Math.round((start - first) / 30f)));
        int to = Math.max(from + 1, Math.min(32, Math.round((end - first) / 30f)));
        RangeSlider slider = panel.scheduleSlider;
        slider.setValueFrom(0);
        slider.setValueTo(32);
        slider.setStepSize(1);
        slider.setValues((float) from, (float) to);
        slider.setLabelFormatter(slot -> clock(first + Math.round(slot) * 30));
        panel.scheduleEarliest.setText(clock(first));
        panel.scheduleLatest.setText(clock(23 * 60));
        Runnable update = () -> {
            List<Float> slots = slider.getValues();
            int begin = Math.round(slots.get(0)), finish = Math.round(slots.get(1));
            panel.scheduleRange.setText(range(first, begin, finish));
            panel.saveSchedule.setEnabled(panel.scheduleDays.getCheckedChipId() != View.NO_ID && finish > begin);
        };
        panel.scheduleDays.setOnCheckedStateChangeListener((group, ids) -> update.run());
        slider.addOnChangeListener((view, value, fromUser) -> update.run());
        update.run();
        panel.saveSchedule.setOnClickListener(v -> {
            Chip day = panel.scheduleDays.findViewById(panel.scheduleDays.getCheckedChipId());
            field.setText(day.getText() + " · " + panel.scheduleRange.getText());
            sheet.dismiss();
        });
        sheet.setContentView(panel.getRoot());
        sheet.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        sheet.show();
    }

    private static String range(int first, int from, int to) {
        return clock(first + from * 30) + "–" + clock(first + to * 30);
    }

    private static String clock(int minutes) {
        return String.format(Locale.ROOT, "%02d:%02d", minutes / 60, minutes % 60);
    }

    private static int minutes(Matcher match, int group) {
        int hour = Integer.parseInt(match.group(group)), minute = Integer.parseInt(match.group(group + 1));
        return hour < 24 && minute < 60 ? hour * 60 + minute : -1;
    }

}

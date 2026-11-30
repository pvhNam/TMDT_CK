package com.example.tmdt.ui.requests;

import android.content.Context;
import android.content.res.ColorStateList;
import android.widget.EditText;
import android.widget.TextView;
import android.view.LayoutInflater;
import android.view.View;
import com.example.tmdt.databinding.SheetRequestScheduleBinding;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.example.tmdt.GroupClass;
import com.example.tmdt.Lesson;
import com.example.tmdt.R;
import com.example.tmdt.TutorRequestRecord;
import com.example.tmdt.ui.common.ThemeColors;
import com.example.tmdt.ui.common.TimeRange;
import com.example.tmdt.ui.common.Ui;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class RequestSchedulePicker {
    private static final int FIRST_HOUR = 7, LAST_END = 23;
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
        TreeSet<Integer> chosen = new TreeSet<>();
        int start = 19 * 60, end = 20 * 60 + 30;
        Matcher match = SCHEDULE.matcher(field.getText());
        if (match.matches()) {
            for (String name : match.group(1).split(", ")) {
                int day = Arrays.asList(days).indexOf(name);
                if (day >= 0 && chosen.size() < GroupClass.MAX_DAYS) chosen.add(day);
            }
            int from = minutes(match, 2), to = minutes(match, 4);
            if (from >= 0 && to > from) { start = from; end = to; }
        }
        BottomSheetDialog sheet = new BottomSheetDialog(context);
        SheetRequestScheduleBinding panel = SheetRequestScheduleBinding.inflate(LayoutInflater.from(sheet.getContext()));
        Ui ui = new Ui(sheet.getContext());
        ui.surface(panel.scheduleHandle, Ui.BORDER, 2, 0);
        Runnable update = () -> {
            boolean ready = !chosen.isEmpty();
            count(ui, panel.scheduleCount, context.getString(R.string.request_schedule_count, chosen.size(), GroupClass.MAX_DAYS), Ui.BLUE, Ui.PALE);
            panel.saveSchedule.setEnabled(ready);
            panel.saveSchedule.setText(ready ? context.getString(R.string.request_schedule_save, chosen.size())
                    : context.getString(R.string.request_schedule_empty));
        };
        TextView[] chips = new TextView[days.length];
        for (int i = 0; i < days.length; i++) {
            int day = i;
            chips[i] = ui.choice(GroupClass.SHORT_DAYS[i], false, () -> {
                if (!chosen.remove(day)) {
                    if (chosen.size() >= GroupClass.MAX_DAYS) {
                        count(ui, panel.scheduleCount, context.getString(R.string.request_schedule_limit, GroupClass.MAX_DAYS), Ui.ORANGE, Ui.ORANGE_BG);
                        return;
                    }
                    chosen.add(day);
                }
                ui.selectChoice(chips[day], GroupClass.DAYS[day], chosen.contains(day));
                update.run();
            });
            chips[i].setTextSize(14);
            ui.selectChoice(chips[i], GroupClass.DAYS[i], chosen.contains(i));
            if (i > 0) ui.gap(panel.scheduleDays, 5);
            ui.weight(panel.scheduleDays, chips[i]);
        }
        // The slider only accepts half-hour steps within the day.
        int from = Math.max(FIRST_HOUR * 60, Math.min(LAST_END * 60 - 30, Math.round(start / 30f) * 30));
        int to = Math.max(from + 30, Math.min(LAST_END * 60, Math.round(end / 30f) * 30));
        TimeRange time = new TimeRange(ui, FIRST_HOUR, LAST_END, 30, Integer.MAX_VALUE, 30, 30, from / 60, from % 60, to - from, (hour, minute, minutes) -> {});
        ui.add(panel.scheduleTime, time.view(context.getString(R.string.request_schedule_hours)));
        update.run();
        panel.saveSchedule.setOnClickListener(v -> {
            List<String> names = new ArrayList<>();
            for (int day : chosen) names.add(days[day]);
            field.setText(String.join(", ", names) + " · " + Lesson.range(time.hour(), time.minute(), time.minutes()));
            sheet.dismiss();
        });
        sheet.setContentView(panel.getRoot());
        ((View) panel.getRoot().getParent()).setBackgroundTintList(ColorStateList.valueOf(ThemeColors.background(context)));
        sheet.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        sheet.show();
    }

    private static void count(Ui ui, TextView view, String text, int color, int fill) {
        view.setText(text);
        view.setTextColor(ThemeColors.text(ui.context, color));
        ui.surface(view, fill, 12, 0);
    }

    private static int minutes(Matcher match, int group) {
        int hour = Integer.parseInt(match.group(group)), minute = Integer.parseInt(match.group(group + 1));
        return hour < 24 && minute < 60 ? hour * 60 + minute : -1;
    }

}

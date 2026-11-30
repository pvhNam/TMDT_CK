package com.example.tmdt.ui.tutor;

import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.time.LocalDate;
import com.example.tmdt.R;
import com.example.tmdt.ui.common.TimeRange;
import com.example.tmdt.ui.common.ScreenFragment;
import com.example.tmdt.ui.common.Ui;
import com.example.tmdt.GroupClass;
import com.example.tmdt.GroupMatch;
import com.example.tmdt.Lesson;
import com.example.tmdt.Tutor;

/** Screen 34 · Mở lớp nhóm (UC16), also used to edit an open class (UC17). */
public final class OpenClassFragment extends ScreenFragment {
    private static final String[] MODES = {"Trực tuyến","Tại nhà"};
    private static final int FIRST_HOUR = 7, LAST_END = 23, MAX_SESSIONS = 12, WEEKS_AHEAD = 8;
    private GroupClass editing;
    /** Students who posted the same need, when the form was opened from "Gợi ý ghép nhóm". */
    private GroupMatch.Group draft;
    private boolean started;
    /** The class already has accepted students, so its fee and schedule stay as they signed up for. */
    private boolean locked;
    private String subject = "Toán", mode = "Trực tuyến";
    private int capacity = 5, sessions = 4, hour = 19, minute = 0, minutes = 60;
    private int[] days = {6};
    private LocalDate start;
    /** The tutor chose the opening date; otherwise it follows the first class day. */
    private boolean startPicked;
    private int suggestedFee;
    private EditText name, price, address, description;
    private TextView subjectValue, capacityValue, sessionsValue, planDays, planDates, feeHint, counter;
    private LinearLayout modes, addressField, weekdays, dates;
    private TimeRange time;

    /** A new class starts from the defaults or from a group of students; an edited one (UC17) from its saved values. */
    private void start() {
        started = true; editing = classroom.store.groupClass(classroom.classId); locked = editing != null && editing.termsLocked();
        draft = editing == null ? classroom.classDraft : null; classroom.classDraft = null;
        if (draft != null) {
            subject = draft.subject; capacity = Math.max(2,Math.min(10,draft.size()));
            if (draft.day() > 0) { days = draft.days(); sessions = Math.min(MAX_SESSIONS,4*days.length); }
            if (draft.hour() >= 0) hour = Math.max(FIRST_HOUR,Math.min(LAST_END-1,draft.hour()));
        }
        start = nextClassDay(LocalDate.now().plusDays(1));
        if (editing != null) {
            subject=editing.subject; mode=editing.mode; capacity=editing.capacity; sessions=editing.sessions; hour=editing.hour; minute=editing.minute;
            minutes=editing.minutes; days=editing.days; start=LocalDate.parse(editing.startDate); startPicked=true;
        }
    }

    @Override protected View build() {
        if (!started) start();
        LinearLayout root = ui.column(); ui.header(root,editing==null?"Mở lớp nhóm":"Chỉnh sửa lớp",classroom::back,null);
        LinearLayout body = ui.page(root);
        if (draft != null) {
            ui.add(body,ui.note(R.drawable.ic_users,"Điền sẵn cho nhóm "+draft.size()+" học viên cần "+draft.need()+".\nXem lại thông tin trước khi tạo lớp.",Ui.PALE,Ui.BLUE,Ui.INK));
            ui.space(body,12);
        }

        if (locked) {
            ui.add(body,ui.note(R.drawable.ic_info,"Lớp đã có "+editing.members.size()+" học viên nên giữ nguyên học phí và lịch học. Muốn dời một buổi, dùng Đổi lịch ở Lịch dạy.",Ui.PALE,Ui.BLUE,Ui.INK));
            ui.space(body,12);
        }
        LinearLayout info = group(body,"Thông tin lớp");
        ui.label(info,"Tên lớp *"); name = ui.entry("Ví dụ: Ôn Toán lớp 12",false);
        name.setFilters(new InputFilter[]{new InputFilter.LengthFilter(60)}); ui.add(info,name); ui.space(info,12);
        ui.label(info,"Môn học *"); subjectValue = ui.value(subject);
        ui.add(info,ui.picker(R.drawable.ic_field_note,subjectValue,this::pickSubject)); ui.space(info,12);
        ui.label(info,"Mô tả lớp *"); description = ui.entry("Nội dung, đối tượng và cách học của lớp",true);
        description.setFilters(new InputFilter[]{new InputFilter.LengthFilter(200)}); ui.add(info,description);
        counter = ui.text("",12,Ui.MUTED,false); counter.setGravity(Gravity.END); counter.setPadding(0,ui.dp(4),0,0); ui.add(info,counter);
        description.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s,int a,int b,int c) {}
            public void onTextChanged(CharSequence s,int a,int b,int c) { counter.setText(s.length()+"/200"); }
            public void afterTextChanged(Editable s) {}
        });

        LinearLayout where = group(body,"Hình thức học");
        modes = ui.row(); ui.add(where,modes);
        addressField = ui.column(); ui.space(addressField,12); ui.label(addressField,"Địa điểm học *");
        address = ui.entry("Ví dụ: Quận Cầu Giấy, Hà Nội",false); address.setFilters(new InputFilter[]{new InputFilter.LengthFilter(120)});
        ui.add(addressField,address); ui.add(where,addressField);

        LinearLayout plan = group(body,"Quy mô và lịch học");
        capacityValue = ui.text("",17,Ui.INK,true);
        ui.add(plan,ui.stepper("Số thành viên tối đa","Từ 2 đến 10 học viên",capacityValue,()->{if(capacity>2)capacity--;render();},()->{if(capacity<10)capacity++;render();}));
        ui.space(plan,10);
        LinearLayout schedule = ui.column(); ui.add(plan,schedule);
        sessionsValue = ui.text("",17,Ui.INK,true);
        ui.add(schedule,ui.stepper("Tổng số buổi","Tối đa "+MAX_SESSIONS+" buổi",sessionsValue,
                ()->{if(sessions>days.length)sessions--;render();},()->{if(sessions<MAX_SESSIONS)sessions++;render();}));
        ui.space(schedule,14);
        ui.label(schedule,"Ngày học trong tuần *"); weekdays = ui.row(); ui.add(schedule,weekdays); ui.space(schedule,6);
        ui.add(schedule,ui.text("Chọn từ 1 đến "+GroupClass.MAX_DAYS+" ngày, các buổi học cùng giờ.",13,Ui.MUTED,false)); ui.space(schedule,14);
        time = new TimeRange(ui,FIRST_HOUR,LAST_END,30,Integer.MAX_VALUE,30,30,hour,minute,minutes,(h,mi,m)->{hour=h;minute=mi;minutes=m;showHint();});
        hour = time.hour(); minute = time.minute(); minutes = time.minutes();
        ui.add(schedule,time.view("Thời gian dạy *")); ui.space(schedule,14);
        ui.label(schedule,"Ngày khai giảng *");
        HorizontalScrollView scroll = new HorizontalScrollView(classroom.context()); scroll.setHorizontalScrollBarEnabled(false);
        dates = ui.row(); scroll.addView(dates); ui.add(schedule,scroll); ui.space(schedule,12);
        LinearLayout summary = ui.column(); ui.pad(summary,14,11); ui.fieldSurface(summary,Ui.PALE,0);
        planDays = ui.text("",16,Ui.BLUE,true); ui.add(summary,planDays); ui.space(summary,3);
        planDates = ui.text("",14,Ui.INK,false); ui.add(summary,planDates); ui.add(schedule,summary);
        if (locked) {
            schedule.setVisibility(View.GONE);
            ui.add(plan,ui.fact(ui.art(R.drawable.ic_registration_calendar,18,18),editing.scheduleLabel(),15,Ui.INK,false));
            ui.add(plan,ui.fact(R.drawable.ic_file,"Khai giảng "+editing.startLabel()+" · "+editing.sessions+" buổi",18,15,Ui.INK,false));
        }

        LinearLayout fee = group(body,"Học phí");
        LinearLayout priceBox = ui.row(); priceBox.setPadding(ui.dp(12),0,ui.dp(12),0); priceBox.setMinimumHeight(ui.dp(46)); ui.fieldSurface(priceBox,0xFFF8FAFF,Ui.BORDER);
        priceBox.addView(ui.art(R.drawable.ic_registration_fee,22,22)); ui.gap(priceBox,10);
        price = ui.entry("300000",false); price.setBackgroundColor(android.graphics.Color.TRANSPARENT); price.setPadding(0,0,0,0);
        price.setInputType(InputType.TYPE_CLASS_NUMBER); price.setFilters(new InputFilter[]{new InputFilter.LengthFilter(8)});
        price.setTypeface(android.graphics.Typeface.create("sans-serif-medium",android.graphics.Typeface.NORMAL));
        price.setContentDescription("Học phí mỗi học viên, đồng một khóa");
        ui.weight(priceBox,price); priceBox.addView(ui.text("đ / khóa",15,Ui.MUTED,true)); ui.add(fee,priceBox); ui.space(fee,6);
        ui.add(fee,ui.text(locked?"Học phí giữ nguyên vì lớp đã có học viên được duyệt.":"Mỗi học viên, từ 50.000đ đến 10.000.000đ cho cả khóa.",13,Ui.MUTED,false));
        feeHint = ui.text("",14,Ui.BLUE,true); feeHint.setPadding(0,ui.dp(6),0,0); ui.add(fee,feeHint);
        price.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s,int a,int b,int c) {}
            public void onTextChanged(CharSequence s,int a,int b,int c) { showFee(); }
            public void afterTextChanged(Editable s) {}
        });
        if (draft != null && draft.budget() > 0) {
            ui.space(fee,4); ui.add(fee,ui.text("Gợi ý theo ngân sách khoảng "+Tutor.money((int) draft.budget())+" / buổi của nhóm.",13,Ui.BLUE,false));
        }

        LinearLayout footer = ui.footer(root);
        ui.weightAction(footer,ui.action(editing==null?"Tạo lớp":"Lưu thay đổi",0,Ui.PRIMARY,this::submit),48);

        if (editing != null) {
            name.setText(editing.title); price.setText(String.valueOf(editing.price));
            address.setText(editing.address); description.setText(editing.description);
        }
        if (draft != null) {
            name.setText(draft.title()); description.setText(draft.description());
        }
        if (locked) { price.setEnabled(false); price.setTextColor(Ui.MUTED); }
        counter.setText(description.length()+"/200");
        render();
        return root;
    }

    /** Every subject in the admin's list, after the four usual ones; the class's own subject is always offered. */
    private void pickSubject() {
        java.util.Set<String> names = new java.util.LinkedHashSet<>(java.util.Arrays.asList(GroupMatch.SUBJECTS));
        for (String value : classroom.subjects()) names.add(GroupMatch.subject(value));
        names.add(subject); names.remove("");
        String[] items = names.toArray(new String[0]);
        classroom.ui.dialog().setTitle("Chọn môn học")
                .setSingleChoiceItems(items,java.util.Arrays.asList(items).indexOf(subject),(dialog,which)->{subject=items[which];render();dialog.dismiss();})
                .setNegativeButton("Đóng",null).show();
    }

    private void render() {
        subjectValue.setText(subject);
        modes.removeAllViews();
        ui.weight(modes,ui.option(MODES[0],ui.art(R.drawable.ic_registration_mode,25,25),mode.equals(MODES[0]),()->{mode=MODES[0];render();})); ui.gap(modes,10);
        ui.weight(modes,ui.option(MODES[1],ui.art(R.drawable.ic_registration_location,25,25),mode.equals(MODES[1]),()->{mode=MODES[1];render();}));
        com.example.tmdt.ui.common.Motion.change((android.view.ViewGroup)addressField.getParent());
        addressField.setVisibility(mode.equals("Tại nhà")?View.VISIBLE:View.GONE);
        capacityValue.setText(String.valueOf(capacity)); sessionsValue.setText(String.valueOf(sessions));
        weekdays.removeAllViews();
        for (int i = 0; i < 7; i++) {
            int day = i+1; boolean on = false; for (int d : days) on |= d==day;
            if (i > 0) ui.gap(weekdays,5);
            TextView chip = ui.choice(GroupClass.SHORT_DAYS[i],on,()->toggleDay(day));
            chip.setTextSize(14); chip.setContentDescription(GroupClass.DAYS[i]+(on?", đã chọn":"")); ui.weight(weekdays,chip);
        }
        dates.removeAllViews();
        LocalDate date = nextClassDay(LocalDate.now().plusDays(1));
        if (!locked && start.isBefore(date)) start = date;
        LocalDate last = date.plusWeeks(WEEKS_AHEAD);
        for (; date.isBefore(last); date = nextClassDay(date.plusDays(1))) {
            LocalDate value = date; if (dates.getChildCount() > 0) ui.gap(dates,8);
            dates.addView(dateCell(value,value.equals(start),()->{start=value;startPicked=true;render();}),ui.lp(64,80));
        }
        showHint(); suggestFee(); showFee();
    }
    /** Keeps the suggested fee in step with the number of sessions until the tutor types another one. */
    private void suggestFee() {
        int value = draft == null ? 0 : draft.price(sessions);
        if (value == 0 || value == suggestedFee || fee() != suggestedFee) return;
        suggestedFee = value; price.setText(String.valueOf(value));
    }
    private void toggleDay(int day) {
        java.util.TreeSet<Integer> chosen = new java.util.TreeSet<>();
        for (int value : days) chosen.add(value);
        if (!chosen.remove(day)) {
            if (chosen.size() >= GroupClass.MAX_DAYS) { classroom.notice("Mỗi tuần tối đa "+GroupClass.MAX_DAYS+" ngày học. Hãy bỏ chọn một ngày trước."); return; }
            chosen.add(day);
        } else if (chosen.isEmpty()) { classroom.notice("Lớp cần ít nhất 1 ngày học mỗi tuần."); return; }
        days = chosen.stream().mapToInt(Integer::intValue).toArray();
        sessions = Math.max(sessions,days.length);
        if (!startPicked || !onClassDay(start)) { start = nextClassDay(LocalDate.now().plusDays(1)); startPicked = false; }
        render();
    }
    private void showHint() {
        java.util.List<LocalDate> list = GroupClass.dates(start,days,sessions);
        int weeks = (sessions+days.length-1)/days.length;
        planDays.setText(label());
        planDates.setText(sessions+" buổi trong khoảng "+weeks+" tuần\n"+start.format(Lesson.DATE)+" – "+list.get(list.size()-1).format(Lesson.DATE));
    }
    private void showFee() {
        GroupClass preview = new GroupClass("",classroom.me(),""); preview.sessions = sessions; preview.price = fee();
        String each = preview.price < 50000 ? "" : preview.sessionPriceLabel();
        feeHint.setText(each.isEmpty()?"":each+" × "+sessions+" buổi"); feeHint.setVisibility(each.isEmpty()?View.GONE:View.VISIBLE);
    }
    private int fee() {
        try { return Integer.parseInt(price.getText().toString().trim()); } catch (NumberFormatException invalid) { return 0; }
    }
    private View dateCell(LocalDate date, boolean selected, Runnable click) {
        LinearLayout cell = ui.column(); cell.setGravity(Gravity.CENTER); ui.fieldSurface(cell,selected?Ui.BLUE:Ui.WHITE,selected?Ui.BLUE:Ui.BORDER);
        cell.addView(ui.text(GroupClass.SHORT_DAYS[date.getDayOfWeek().getValue()-1],12,selected?Ui.WHITE:Ui.BLUE,true)); ui.space(cell,2);
        cell.addView(ui.text(String.valueOf(date.getDayOfMonth()),19,selected?Ui.WHITE:Ui.INK,true)); ui.space(cell,2);
        cell.addView(ui.text("Th"+date.getMonthValue(),12,selected?Ui.WHITE:Ui.MUTED,false));
        cell.setContentDescription(date.format(Lesson.DATE)+(selected?", đã chọn":"")); ui.clickable(cell,click); return cell;
    }
    private LinearLayout group(LinearLayout body, String title) {
        LinearLayout card = ui.card(); ui.add(card,ui.text(title,17,Ui.INK,true)); ui.space(card,12);
        ui.add(body,card); ui.space(body,12); return card;
    }
    private String label() {
        GroupClass preview = new GroupClass("",classroom.me(),""); preview.days=days; preview.hour=hour; preview.minute=minute; preview.minutes=minutes;
        return preview.scheduleLabel();
    }
    private boolean onClassDay(LocalDate date) {
        for (int day : days) if (date.getDayOfWeek().getValue() == day) return true;
        return false;
    }
    private LocalDate nextClassDay(LocalDate from) {
        while (!onClassDay(from)) from = from.plusDays(1);
        return from;
    }

    private void submit() {
        String title = name.getText().toString().trim(), place = address.getText().toString().trim(), about = description.getText().toString().trim();
        int fee = locked ? editing.price : fee();
        if (title.isEmpty()) { name.setError("Vui lòng nhập tên lớp"); name.requestFocus(); return; }
        if (mode.equals("Tại nhà") && place.isEmpty()) { address.setError("Vui lòng nhập địa điểm học"); address.requestFocus(); return; }
        if (!locked && (fee < 50000 || fee > 10000000)) { price.setError("Học phí từ 50.000đ đến 10.000.000đ"); price.requestFocus(); return; }
        if (about.isEmpty()) { description.setError("Vui lòng mô tả lớp học"); description.requestFocus(); return; }
        if (!locked && !start.isAfter(LocalDate.now())) { classroom.dialog("Ngày bắt đầu chưa hợp lệ","Ngày bắt đầu cần sau hôm nay."); return; }
        if (!locked && !onClassDay(start)) { classroom.dialog("Ngày bắt đầu chưa khớp lịch","Ngày bắt đầu cần rơi vào "+label().split(" · ")[0]+"."); return; }
        if (editing != null && capacity < editing.members.size()) {
            classroom.dialog("Số thành viên chưa hợp lệ","Lớp đã có "+editing.members.size()+" học viên, không thể giảm giới hạn xuống "+capacity+"."); return;
        }
        String clash = locked ? null : classroom.store.classClash(classroom.me(),days,hour*60+minute,minutes,start,sessions,editing==null?"":editing.id);
        if (clash != null) { classroom.dialog("Lịch học bị trùng",clash); return; }

        GroupClass item = editing != null ? editing : new GroupClass(classroom.store.newId("group_classes"),classroom.me(),classroom.tutorName());
        // A new schedule replaces the sessions moved one by one.
        if (editing != null && (!editing.startDate.equals(start.toString()) || !java.util.Arrays.equals(editing.days,days) || editing.hour != hour
                || editing.minute != minute || editing.minutes != minutes || editing.sessions != sessions)) { item.moves.clear(); item.proposal = null; }
        item.title=title; item.subject=subject; item.level=levelOf(title); item.mode=mode; item.address=mode.equals("Tại nhà")?place:"";
        item.description=about; item.startDate=start.toString(); item.sessions=sessions; item.price=fee; item.capacity=capacity;
        item.days=days; item.hour=hour; item.minute=minute; item.minutes=minutes;
        if (editing == null) {
            item.status=GroupClass.OPEN; item.art=subject.equals("Tiếng Anh")?2:subject.equals("Toán")?0:1;
        }
        classroom.store.saveClass(item); classroom.hideKeyboard(); classroom.classTab=0; classroom.show("classes");
        classroom.notice(editing==null?"Đã mở lớp \""+title+"\".":"Đã lưu thay đổi của lớp.");
    }
    /** The level is taken from the class name ("… lớp 12", "… THPT"), or left general. */
    private String levelOf(String title) {
        java.util.regex.Matcher match = java.util.regex.Pattern.compile("(?i)lớp\\s*(\\d{1,2})").matcher(title);
        if (match.find()) return "Lớp "+match.group(1);
        for (String level : new String[]{"THPT","THCS","Tiểu học","Luyện thi"})
            if (title.toLowerCase(java.util.Locale.ROOT).contains(level.toLowerCase(java.util.Locale.ROOT))) return level;
        return editing != null ? editing.level : "Nhiều cấp độ";
    }
}

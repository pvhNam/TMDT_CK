package com.example.tmdt.ui.booking;

import android.animation.ObjectAnimator;
import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.core.view.OneShotPreDrawListener;
import com.example.tmdt.ui.common.Motion;
import com.example.tmdt.ui.common.TimeRange;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import com.example.tmdt.GroupClass;
import com.example.tmdt.R;
import com.example.tmdt.ui.common.ScreenFragment;
import com.example.tmdt.ui.common.Ui;
import com.example.tmdt.Lesson;
import com.example.tmdt.Store;
import com.example.tmdt.Tutor;

public final class BookingFragment extends ScreenFragment {
    private Tutor tutor;
    private LocalDate selectedDate;
    private static final int FIRST_HOUR=7, LAST_END=23;
    private int hour=19, minute, minutes=60;
    private String mode="Trực tuyến", savedGoal, savedAddress="";
    private LinearLayout modes, days, addressBox;
    private HorizontalScrollView daysScroll;
    /** Date cells are kept while the strip changes, so it does not flicker or jump. */
    private final Map<LocalDate,LinearLayout> dayCells=new HashMap<>();
    private LinearLayout selectedCell;
    private LocalDate lastDay;
    private ObjectAnimator slide;
    private TextView month, subtotal, total, dateTitle, weeksValue, note;
    /** Weekly package: the same time on one to three weekdays for a number of weeks. */
    private boolean weekly, skipBusy;
    private int[] weekdays={};
    private int weeks=4;
    private LinearLayout kinds, weekBox, weekdayChips, courseBox;
    private EditText goal, address;
    /** Người học (id trong users/{uid}/learners, "" = bản thân) – một tài khoản đặt lịch cho nhiều học viên. */
    private String learnerId="";
    private String requestId="", requestedSchedule="";
    private int requestFee;
    private com.example.tmdt.TutorRequestManager requestManager(){return new androidx.lifecycle.ViewModelProvider(requireActivity()).get(com.example.tmdt.TutorRequestManager.class);}
    private int fee(){return requestId.isEmpty()?tutor.price(minutes):requestFee;}

    /** Defaults for a new booking, or the draft kept while the trial screen was open or the classroom was recreated. */
    private void start() {
        tutor=Tutor.get(classroom.tutorKey);Bundle state=classroom.bookingDraft;
        selectedDate=LocalDate.now().plusDays(4);
        // Start on a day without an existing lesson at the default hour.
        while(classroom.store.conflict(tutor.id,classroom.me(),selectedDate.toString(),hour,minute,minutes,"")!=null) selectedDate=selectedDate.plusDays(1);
        savedGoal="";
        if(state!=null) {
            requestId=state.getString("request_id",""); requestedSchedule=state.getString("request_schedule","");
            requestFee=state.getInt("request_fee",0);
            selectedDate=LocalDate.parse(state.getString("date",selectedDate.toString()));
            hour=state.getInt("hour",19);minute=state.getInt("minute",0);minutes=state.getInt("minutes",60);
            mode=state.getString("mode","Trực tuyến");savedGoal=state.getString("goal",savedGoal);savedAddress=state.getString("address","");
            learnerId=state.getString("learner","");
            weekly=state.getBoolean("weekly");skipBusy=state.getBoolean("skip_busy");weeks=state.getInt("weeks",4);
            if(state.getIntArray("weekdays")!=null)weekdays=state.getIntArray("weekdays");
        }
    }

    @Override protected View build() {
        if(tutor==null) start();
        if(goal!=null) savedGoal=goal.getText().toString();
        if(address!=null) savedAddress=address.getText().toString();
        LinearLayout root=ui.column();ui.header(root,"Đặt lịch học",classroom::back,null);
        LinearLayout body=ui.page(root);
        LinearLayout summary=ui.row();summary.setGravity(Gravity.CENTER_VERTICAL);summary.setPadding(ui.dp(12),ui.dp(12),ui.dp(14),ui.dp(12));ui.cardSurface(summary,Ui.WHITE,Ui.BORDER);
        summary.addView(ui.avatar(tutor.id,tutor.name,64));ui.gap(summary,14);
        LinearLayout info=ui.column();TextView name=ui.text(tutor.name,18,Ui.INK,true);name.setSingleLine(true);name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        ui.add(info,name);ui.space(info,3);ui.add(info,ui.text(tutor.subject+" · "+tutor.level,14,Ui.MUTED,false));ui.space(info,8);
        LinearLayout meta=ui.row();meta.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout verified=ui.row();verified.setGravity(Gravity.CENTER_VERTICAL);verified.setPadding(ui.dp(7),ui.dp(3),ui.dp(9),ui.dp(3));ui.fieldSurface(verified,Ui.PALE,0);
        verified.addView(ui.icon(R.drawable.ic_star,14,Ui.GOLD));ui.gap(verified,4);verified.addView(ui.text("Đã xác minh",12,Ui.BLUE,true));
        meta.addView(verified);ui.gap(meta,10);
        TextView price=ui.text(requestId.isEmpty()?tutor.rateLabel():Tutor.money(requestFee)+" / buổi",15,Ui.INK,true);price.setSingleLine(true);price.setEllipsize(android.text.TextUtils.TruncateAt.END);
        price.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);ui.weight(meta,price);
        ui.add(info,meta);ui.weight(summary,info);ui.add(body,summary);ui.space(body,10);
        LinearLayout trial=ui.row();trial.setGravity(Gravity.CENTER_VERTICAL);trial.setPadding(ui.dp(14),ui.dp(12),ui.dp(10),ui.dp(12));ui.fieldSurface(trial,Ui.PALE,0);
        LinearLayout trialText=ui.column();ui.add(trialText,ui.text("Muốn học thử trước?",17,Ui.BLUE,true));ui.space(trialText,2);
        ui.add(trialText,ui.text("Đặt buổi học thử 30 phút",15,Ui.INK,false));ui.weight(trial,trialText);
        trial.addView(ui.icon(R.drawable.ic_right,22,Ui.BLUE));trial.setContentDescription("Muốn học thử trước? Đặt buổi học thử 30 phút");
        ui.clickable(trial,()->classroom.show("trial"));if(requestId.isEmpty())ui.add(body,trial);
        else ui.add(body,ui.text("Lịch mong muốn: "+requestedSchedule+"\nChọn lịch buổi đầu để gia sư xác nhận và soạn hợp đồng.",14,Ui.INK,false));
        ui.space(body,16);
        ui.section(body,"Hình thức học",18);ui.space(body,8);modes=ui.row();ui.add(body,modes);
        addressBox=ui.column();ui.space(addressBox,10);address=ui.input("Địa chỉ học tại nhà");address.setText(savedAddress);
        address.setContentDescription("Địa chỉ học tại nhà");address.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_POSTAL_ADDRESS);
        ui.add(addressBox,address);ui.add(body,addressBox);renderModes();ui.space(body,24);
        kinds=ui.row();weekBox=ui.column();weekdayChips=ui.row();weeksValue=ui.text("",18,Ui.INK,true);
        if(requestId.isEmpty()){
            ui.section(body,"Lịch học",18);ui.space(body,8);ui.add(body,kinds);
            ui.space(weekBox,12);ui.add(weekBox,ui.text("Chọn từ 1 đến "+GroupClass.MAX_DAYS+" ngày mỗi tuần, các buổi học cùng giờ.",13,Ui.MUTED,false));ui.space(weekBox,8);
            ui.add(weekBox,weekdayChips);ui.space(weekBox,14);
            ui.add(weekBox,ui.stepper("Số tuần","Mỗi gói tối đa "+Lesson.MAX_COURSE+" buổi",weeksValue,()->setWeeks(weeks-1),()->setWeeks(weeks+1)));
            ui.add(body,weekBox);ui.space(body,20);
        }
        dateTitle=ui.section(body,"",18);
        month=ui.text("",15,Ui.INK,false);month.setMinimumHeight(ui.dp(26));month.setGravity(Gravity.CENTER_VERTICAL);
        ui.clickable(month,this::datePicker);ui.add(body,month);
        int offset=dayOffset();dayCells.clear();selectedCell=null;
        daysScroll=new HorizontalScrollView(classroom.context());daysScroll.setHorizontalScrollBarEnabled(false);
        days=ui.row();daysScroll.addView(days);ui.add(body,daysScroll);renderKind();renderDays(offset);ui.space(body,15);
        TimeRange time=new TimeRange(ui,FIRST_HOUR,LAST_END,30,Integer.MAX_VALUE,30,30,hour,minute,minutes,(h,mi,m)->{
            if(h!=hour||mi!=minute||m!=minutes)skipBusy=false;
            hour=h;minute=mi;minutes=m;updatePrice();
        });
        hour=time.hour();minute=time.minute();minutes=time.minutes();
        ui.add(body,time.view("Chọn giờ học"));ui.space(body,15);
        courseBox=ui.column();ui.add(body,courseBox);
        com.example.tmdt.ui.exchange.LearnerPicker.add(ui,body,learners(),learnerId,id->{learnerId=id;refresh();},
                ()->((com.example.tmdt.MainActivity)requireActivity()).exchange.openLearners());ui.space(body,15);
        ui.label(body,"Mục tiêu buổi học");goal=ui.entry("Bạn muốn học nội dung gì?",false);goal.setText(savedGoal);
        goal.setSingleLine(false);goal.setMaxLines(3);goal.setContentDescription("Mục tiêu buổi học");
        goal.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(300)});
        ui.add(body,goal);ui.space(body,12);
        LinearLayout cost=ui.column();ui.pad(cost,15,14);ui.cardSurface(cost,Ui.PALE,0);
        LinearLayout priceRow=ui.row();ui.weight(priceRow,ui.text("Học phí",16,Ui.MUTED,false));subtotal=ui.text("",16,Ui.INK,false);priceRow.addView(subtotal);
        ui.add(cost,priceRow);ui.space(cost,12);ui.line(cost);ui.space(cost,12);
        LinearLayout totalRow=ui.row();ui.weight(totalRow,ui.text("Tổng cộng",18,Ui.INK,true));total=ui.text("",20,Ui.INK,true);totalRow.addView(total);
        ui.add(cost,totalRow);ui.add(body,cost);ui.space(body,12);
        LinearLayout noteRow=ui.row();noteRow.addView(ui.icon(R.drawable.ic_info,17,Ui.INK));ui.gap(noteRow,8);
        note=ui.text("",13,Ui.MUTED,false);ui.weight(noteRow,note);ui.add(body,noteRow);updatePrice();ui.space(body,5);
        LinearLayout footer=ui.footer(root);ui.weightAction(footer,ui.action("Gửi yêu cầu đặt lịch",R.drawable.ic_send,Ui.PRIMARY,this::submit),48);
        return root;
    }

    private com.example.tmdt.LearnerState learners(){return ((com.example.tmdt.MainActivity)requireActivity()).exchange.learners;}
    @Override public void onViewCreated(@androidx.annotation.NonNull View view,@androidx.annotation.Nullable Bundle state){
        super.onViewCreated(view,state);
        if(!requestId.isEmpty()){
            requestManager().changes().observe(getViewLifecycleOwner(),ignored->{
                if(requestManager().consumeBookedRequest(requestId)){
                    submitted=false;
                    classroom.scheduleTab=1;classroom.show("schedule");
                    classroom.notice("Đã gửi lịch học. Gia sư sẽ xác nhận và gửi hợp đồng.");
                    return;
                }
                String error=requestManager().error();
                if(!error.isEmpty() && submitted){submitted=false;classroom.dialog("Chưa gửi được lịch học",error);}
            });
        }
        learners().changes().observe(getViewLifecycleOwner(),ignored->refresh());learners().start();
    }
    private void setWeekly(boolean value){
        if(weekly==value)return;
        weekly=value;skipBusy=false;
        if(weekly&&weekdays.length==0)weekdays=new int[]{selectedDate.getDayOfWeek().getValue()};
        planChanged();
    }
    private void toggleDay(int day){
        TreeSet<Integer> chosen=new TreeSet<>();for(int value:weekdays)chosen.add(value);
        if(!chosen.remove(day)){
            if(chosen.size()>=GroupClass.MAX_DAYS){classroom.notice("Mỗi tuần tối đa "+GroupClass.MAX_DAYS+" ngày học. Hãy bỏ chọn một ngày trước.");return;}
            chosen.add(day);
        }else if(chosen.isEmpty()){classroom.notice("Gói học cần ít nhất 1 ngày mỗi tuần.");return;}
        weekdays=chosen.stream().mapToInt(Integer::intValue).toArray();planChanged();
    }
    private void setWeeks(int value){
        int kept=Math.max(minWeeks(),Math.min(maxWeeks(),value));
        if(kept!=weeks){weeks=kept;skipBusy=false;weeksValue.setText(String.valueOf(weeks));updatePrice();}
        else if(value>weeks)classroom.notice("Mỗi gói tối đa "+Lesson.MAX_COURSE+" buổi.");
    }
    private int maxWeeks(){return Lesson.MAX_COURSE/Math.max(1,weekdays.length);}
    private int minWeeks(){return weekdays.length<2?2:1;}
    private void planChanged(){
        skipBusy=false;weeks=Math.max(minWeeks(),Math.min(maxWeeks(),weeks));
        if(weekly)selectedDate=nextClassDay(selectedDate);
        renderKind();renderDays(dayOffset());updatePrice();
    }
    private boolean onClassDay(LocalDate date){for(int day:weekdays)if(day==date.getDayOfWeek().getValue())return true;return false;}
    private LocalDate nextClassDay(LocalDate from){while(!onClassDay(from))from=from.plusDays(1);return from;}
    private void renderKind(){
        kinds.removeAllViews();
        ui.weight(kinds,ui.option("1 buổi",ui.art(R.drawable.ic_registration_calendar,25,25),!weekly,()->setWeekly(false)));ui.gap(kinds,10);
        ui.weight(kinds,ui.option("Theo tuần",ui.art(R.drawable.ic_registration_sessions,25,25),weekly,()->setWeekly(true)));
        weekBox.setVisibility(weekly?View.VISIBLE:View.GONE);
        dateTitle.setText(weekly?"Chọn ngày bắt đầu":"Chọn ngày học");
        weeksValue.setText(String.valueOf(weeks));
        weekdayChips.removeAllViews();
        for(int i=0;i<7;i++){
            int day=i+1;boolean on=false;for(int value:weekdays)on|=value==day;
            if(i>0)ui.gap(weekdayChips,5);
            TextView chip=ui.choice(GroupClass.SHORT_DAYS[i],on,()->toggleDay(day));
            chip.setTextSize(14);chip.setContentDescription(GroupClass.DAYS[i]+(on?", đã chọn":""));ui.weight(weekdayChips,chip);
        }
    }
    /** The package as it would be sent; nothing is saved until the student confirms. */
    private List<Lesson> course(String objective,String location){
        List<LocalDate> dates=classroom.store.courseDates(tutor.id,classroom.me(),selectedDate,weekdays,weeks*weekdays.length,hour,minute,minutes,skipBusy);
        return classroom.requestCourse(tutor,tutor.course.substring(0,Math.min(100,tutor.course.length())),dates,hour,minute,minutes,mode,objective,location,fee());
    }
    private void renderCourse(){
        courseBox.removeAllViews();courseBox.setVisibility(weekly?View.VISIBLE:View.GONE);
        if(!weekly)return;
        List<Lesson> sessions=course("","");int count=weeks*weekdays.length;
        if(sessions.size()<count){
            ui.add(courseBox,ui.note(R.drawable.ic_info,"Không còn đủ ngày trống để dời buổi. Hãy đổi giờ hoặc ngày học.",0xFFFFE9EC,Ui.RED,Ui.INK));
            ui.space(courseBox,15);return;
        }
        List<Lesson> busy=classroom.store.courseClashes(sessions);
        LinearLayout plan=ui.column();ui.pad(plan,14,12);ui.cardSurface(plan,Ui.PALE,0);
        ui.add(plan,ui.text(Store.courseSchedule(sessions),17,Ui.INK,true));ui.space(plan,4);
        ui.add(plan,ui.text(count+" buổi"+(skipBusy?"":" · "+weekdays.length+" buổi/tuần"),14,Ui.MUTED,false));ui.space(plan,2);
        ui.add(plan,ui.text(Store.coursePeriod(sessions),14,Ui.MUTED,false));
        plan.addView(ui.link("Xem "+count+" buổi ›",14,()->classroom.showSessions(sessions,busy)),ui.lp(-2,-2));
        ui.add(courseBox,plan);
        if(!busy.isEmpty()){
            ui.space(courseBox,8);
            ui.add(courseBox,ui.note(R.drawable.ic_info,"Trùng lịch ở "+Store.sessionNames(busy)+".\nHãy đổi giờ, hoặc dời buổi trùng xuống cuối.",Ui.ORANGE_BG,Ui.ORANGE,Ui.INK));
            courseBox.addView(ui.link("Dời buổi trùng xuống cuối ›",14,()->{skipBusy=true;updatePrice();}),ui.lp(-2,-2));
        }else if(skipBusy){
            ui.space(courseBox,8);
            ui.add(courseBox,ui.note(R.drawable.ic_calendar,"Đã dời buổi trùng xuống cuối. Số buổi và học phí giữ nguyên.",Ui.GREEN_BG,Ui.GREEN,Ui.INK));
        }
        ui.space(courseBox,15);
    }
    private void setMode(String value){mode=value;renderModes();}
    private void renderModes() {
        modes.removeAllViews();ui.weight(modes,ui.option("Trực tuyến",ui.art(R.drawable.ic_registration_mode,25,25),mode.equals("Trực tuyến"),()->setMode("Trực tuyến")));
        ui.gap(modes,10);ui.weight(modes,ui.option("Tại nhà",ui.art(R.drawable.ic_registration_location,25,25),mode.equals("Tại nhà"),()->setMode("Tại nhà")));
        addressBox.setVisibility(mode.equals("Tại nhà")?View.VISIBLE:View.GONE);
    }
    /** Where the selected date sits in the visible strip, or -1 when it is not visible. */
    private int dayOffset(){
        if(slide!=null)slide.cancel();
        if(selectedCell==null||!selectedCell.isLaidOut())return -1;
        int left=selectedCell.getLeft()-daysScroll.getScrollX();
        return left+selectedCell.getWidth()<=0||left>=daysScroll.getWidth()?-1:Math.max(0,left);
    }
    private void pickDay(LocalDate date){
        if(selectedCell!=null)ui.selectDay(selectedCell,selectedDate,false);
        selectedDate=date;skipBusy=false;selectedCell=dayCells.get(date);ui.selectDay(selectedCell,date,true);
        if(date.plusDays(4).isAfter(lastDay))renderDays(dayOffset());else renderMonth();
        updatePrice();
    }
    private void renderMonth(){
        month.setText("Tháng "+selectedDate.getMonthValue()+", "+selectedDate.getYear());
        month.setContentDescription("Chọn ngày trong lịch. "+month.getText());
    }
    /** Keeps the selected date at the same place on screen; offset is its old position, or -1 to show it second. */
    private void renderDays(int offset) {
        renderMonth();
        LocalDate first=LocalDate.now();lastDay=first.plusDays(59);
        if(selectedDate.plusDays(4).isAfter(lastDay)) lastDay=selectedDate.plusDays(4);
        int gap=ui.dp(5), cell=(getResources().getDisplayMetrics().widthPixels-ui.dp(32)-4*gap)/5;
        int before=0, step=cell+gap;
        List<View> added=new ArrayList<>();boolean update=days.getChildCount()>0;
        for(LinearLayout old:dayCells.values())if(old.getParent()==null)added.add(old);
        days.removeAllViews();selectedCell=null;
        for(LocalDate date=first;!date.isAfter(lastDay);date=date.plusDays(1)) {
            if(weekly&&!onClassDay(date))continue;
            LocalDate value=date;if(days.getChildCount()>0)ui.gap(days,5);
            if(date.isBefore(selectedDate))before++;
            boolean selected=date.equals(selectedDate);LinearLayout view=dayCells.get(date);
            if(view==null){view=ui.day(date,selected,()->pickDay(value));dayCells.put(date,view);added.add(view);}
            else if(view.isSelected()!=selected)ui.selectDay(view,date,selected);
            if(selected)selectedCell=view;
            days.addView(view,new LinearLayout.LayoutParams(cell,ui.dp(61)));
        }
        int left=before*step, x=Math.max(0,left-(offset<0?step:Math.min(offset,4*step))), end=Math.max(0,Math.min(x,left-step));
        HorizontalScrollView strip=daysScroll;
        // Place the new dates before they are drawn; a delayed scroll shows one wrong frame.
        OneShotPreDrawListener.add(strip,()->{
            boolean animate=update&&Motion.enabled();
            strip.scrollTo(animate?x:end,0);strip.fling(0);
            if(!animate)return;
            for(View view:added)if(view.getParent()!=null&&view.getRight()>strip.getScrollX()&&view.getLeft()<strip.getScrollX()+strip.getWidth()){
                view.setAlpha(0.4f);view.animate().alpha(1).setDuration(180).setInterpolator(new DecelerateInterpolator()).start();
            }
            if(end<strip.getScrollX()){slide=ObjectAnimator.ofInt(strip,"scrollX",end).setDuration(220);slide.start();}
        });
    }
    private void datePicker() {
        DatePickerDialog dialog=new DatePickerDialog(classroom.context(),R.style.ThemeOverlay_TMDT_Classroom_DatePicker,(view,year,month,day)->{
            selectedDate=LocalDate.of(year,month+1,day);skipBusy=false;
            if(weekly)selectedDate=nextClassDay(selectedDate);
            renderDays(dayOffset());updatePrice();
        },selectedDate.getYear(),selectedDate.getMonthValue()-1,selectedDate.getDayOfMonth());
        dialog.getDatePicker().setMinDate(System.currentTimeMillis()-1000);dialog.show();
    }
    private void updatePrice(){
        int count=weekly?weeks*weekdays.length:1;
        subtotal.setText(Tutor.money(fee())+(weekly?" × "+count+" buổi":""));total.setText(courseTotal(count));
        note.setText(weekly?"Gia sư nhận gói và gửi hợp đồng. Bạn xác nhận rồi thanh toán một lần cho cả gói trước buổi đầu.":"Gia sư sẽ xác nhận yêu cầu của bạn.");
        renderCourse();
    }
    private String courseTotal(int count){return Tutor.money((long)fee()*count);}
    private boolean submitted;
    private void submit() {
        if(!selectedDate.atTime(hour,minute).isAfter(LocalDateTime.now())) {
            classroom.dialog("Chọn thời gian khác","Thời gian học cần ở trong tương lai.");return;
        }
        String objective=goal.getText().toString().trim(), location=address.getText().toString().trim();
        if(objective.isEmpty()){goal.setError("Vui lòng nhập mục tiêu buổi học");goal.requestFocus();return;}
        if(mode.equals("Tại nhà") && location.isEmpty()){address.setError("Vui lòng nhập địa chỉ học");address.requestFocus();return;}
        if(weekly){confirmCourse(objective,mode.equals("Tại nhà")?location:"");return;}
        confirmRequest(objective,mode.equals("Tại nhà")?location:"");
    }
    private void confirmCourse(String objective,String location){
        List<Lesson> sessions=course(objective,location);
        if(sessions.size()<weeks*weekdays.length){classroom.dialog("Chưa đủ ngày học","Hãy đổi giờ hoặc ngày học rồi thử lại.");return;}
        List<Lesson> busy=classroom.store.courseClashes(sessions);
        if(!busy.isEmpty()){classroom.dialog("Trùng lịch học","Trùng lịch ở "+Store.sessionNames(busy)+". Hãy đổi giờ hoặc dời buổi trùng xuống cuối.");return;}
        com.example.tmdt.LearnerState.Learner learner=learners().learner(learnerId);
        if(learner!=null)for(Lesson one:sessions){one.learnerId=learner.id;one.learnerName=learner.name;}
        String summary="Gia sư: "+tutor.name+(learner==null?"":"\nNgười học: "+learner.name)+"\nMôn học: "+tutor.course
                +"\nLịch học: "+Store.courseSchedule(sessions)+"\nSố buổi: "+sessions.size()+" buổi ("+Store.coursePeriod(sessions)+")\nHình thức: "+mode
                +(location.isEmpty()?"":"\nĐịa chỉ: "+location)+"\nHọc phí: "+Tutor.money(fee())+" × "+sessions.size()+" = "+courseTotal(sessions.size())
                +"\n\nGia sư nhận cả gói rồi gửi một hợp đồng. Bạn xác nhận hợp đồng và thanh toán một lần trước buổi đầu ("+sessions.get(0).dayLabel()+").";
        classroom.ui.dialog().setTitle("Xác nhận gói học").setMessage(summary).setNegativeButton("Xem lại",null)
                .setPositiveButton("Gửi yêu cầu",(d,w)->classroom.saveRequest(sessions)).show();
    }
    /** UC23: bảng xác nhận đăng ký trước khi gửi yêu cầu; sau khi gia sư chấp nhận, gia sư gửi hợp đồng dạy để học viên xác nhận. */
    private void confirmRequest(String objective, String location) {
        com.example.tmdt.LearnerState.Learner learner=learners().learner(learnerId);
        String summary="Gia sư: "+tutor.name+(learner==null?"":"\nNgười học: "+learner.name)+"\nMôn học: "+tutor.course+"\nNgày học: "+selectedDate.format(com.example.tmdt.Lesson.DATE)
                +"\nThời gian: "+com.example.tmdt.Lesson.range(hour,minute,minutes)+" ("+minutes+" phút)\nHình thức: "+mode
                +(location.isEmpty()?"":"\nĐịa chỉ: "+location)+"\nHọc phí buổi này: "+Tutor.money(fee())
                +"\n\nSau khi gia sư chấp nhận, gia sư sẽ gửi hợp đồng dạy (số buổi, học phí, điều khoản). Bạn xem và xác nhận ở Lịch học → Chi tiết buổi học hoặc Cá nhân → Hợp đồng của tôi.";
        if (!requestId.isEmpty()) summary += "\n\nXác nhận sẽ chọn gia sư này, đóng tin và gửi lịch buổi đầu.";
        classroom.ui.dialog().setTitle("Xác nhận đăng ký học").setMessage(summary)
                .setNegativeButton("Xem lại",null)
                .setPositiveButton("Xác nhận đăng ký",(d,w)->{
                    com.example.tmdt.Lesson lesson=classroom.request(tutor,tutor.course.substring(0,Math.min(100,tutor.course.length())),selectedDate,hour,minute,minutes,mode,objective,location,false,fee());
                    if(learner!=null){lesson.learnerId=learner.id;lesson.learnerName=learner.name;}
                    if(requestId.isEmpty()){classroom.saveRequest(lesson);return;}
                    String conflict=classroom.store.conflict(tutor.id,classroom.me(),lesson.date,hour,minute,minutes,"");
                    if(conflict!=null){classroom.dialog("Trùng lịch học",conflict);return;}
                    com.example.tmdt.TutorRequestManager manager=requestManager();
                    submitted=true;
                    manager.selectApplicant(requestId,lesson);
                }).show();
    }
    /** Keeps the draft when the trial screen replaces this one or the classroom is recreated. */
    @Override public void onPause() {
        super.onPause();
        if(tutor!=null){Bundle state=new Bundle();saveState(state);classroom.bookingDraft=state;}
    }
    private void saveState(Bundle state) {
        state.putString("request_id",requestId);state.putInt("request_fee",requestFee);
        state.putString("request_schedule",requestedSchedule);
        state.putString("date",selectedDate.toString());
        state.putInt("hour",hour);state.putInt("minute",minute);state.putInt("minutes",minutes);state.putString("mode",mode);
        state.putString("goal",goal==null?savedGoal:goal.getText().toString());
        state.putString("address",address==null?savedAddress:address.getText().toString());
        state.putString("learner",learnerId);
        state.putBoolean("weekly",weekly);state.putBoolean("skip_busy",skipBusy);state.putInt("weeks",weeks);state.putIntArray("weekdays",weekdays);
    }
}

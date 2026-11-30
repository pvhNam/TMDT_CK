package com.example.tmdt.ui.groupclass;

import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import java.time.LocalDate;
import com.example.tmdt.R;
import com.example.tmdt.ui.common.ScreenFragment;
import com.example.tmdt.ui.common.Ui;
import com.example.tmdt.GroupClass;
import com.example.tmdt.Lesson;

/** Screen 38 · Đăng ký tham gia lớp (UC20). Seats are checked before any registration or deposit is created. */
public final class JoinClassFragment extends ScreenFragment {
    private GroupClass item;
    private EditText goal;
    /** Người học ("" = bản thân) và mục tiêu đang gõ, giữ lại khi màn vẽ lại. */
    private String learnerId = "", savedGoal = "";

    private com.example.tmdt.LearnerState learners() { return ((com.example.tmdt.MainActivity) requireActivity()).exchange.learners; }
    @Override public void onViewCreated(@androidx.annotation.NonNull View view, @androidx.annotation.Nullable android.os.Bundle state) {
        super.onViewCreated(view, state);
        if (state != null) { learnerId = state.getString("learner", ""); savedGoal = state.getString("goal", ""); }
        learners().changes().observe(getViewLifecycleOwner(), ignored -> { keepGoal(); refresh(); });
        learners().start();
    }
    @Override public void onSaveInstanceState(@androidx.annotation.NonNull android.os.Bundle out) {
        super.onSaveInstanceState(out); keepGoal(); out.putString("learner", learnerId); out.putString("goal", savedGoal);
    }
    private void keepGoal() { if (goal != null) savedGoal = goal.getText().toString(); }

    @Override protected View build() {
        keepGoal(); goal = null;
        item = classroom.store.groupClass(classroom.classId);
        LinearLayout root = ui.column(); ui.header(root,"Đăng ký tham gia lớp",classroom::back,null);
        LinearLayout body = ui.page(root);

        LinearLayout card = ui.row(); card.setGravity(Gravity.TOP); card.setPadding(ui.dp(6),ui.dp(11),ui.dp(8),ui.dp(11));
        ui.cardSurface(card,Ui.WHITE,Ui.BORDER);
        card.addView(ui.photo(item.art(),null,108,112,14)); ui.gap(card,14);
        LinearLayout info = ui.column(); ui.add(info,ui.text(item.title,23,Ui.INK,true)); ui.space(info,4);
        ui.add(info,ui.text(item.subject+" · "+item.level,16,Ui.MUTED,false)); ui.space(info,8);
        LinearLayout teacher = ui.row(); teacher.addView(ui.avatar(item.tutorId,item.tutorName,48)); ui.gap(teacher,11);
        LinearLayout name = ui.column(); ui.add(name,ui.text(item.tutorName,16,Ui.INK,false)); ui.space(name,6);
        ui.add(name,ui.text("Gia sư đã xác minh",15,Ui.MUTED,false)); ui.weight(teacher,name);
        ui.add(info,teacher); ui.weight(card,info); ui.add(body,card); ui.space(body,11);

        LinearLayout table = ui.table();
        ui.tableRow(table,ui.art(R.drawable.ic_registration_calendar,21,21),"Khai giảng",item.startLabel());
        ui.tableRow(table,ui.art(R.drawable.ic_registration_calendar,21,21),"Lịch học",item.scheduleLabel());
        ui.tableRow(table,ui.art(R.drawable.ic_registration_sessions,21,21),"Số buổi học",item.paceLabel());
        ui.tableRow(table,ui.art(R.drawable.ic_registration_mode,21,21),"Hình thức",item.mode);
        if (!item.address.isEmpty()) ui.tableRow(table,ui.art(R.drawable.ic_registration_location,21,21),"Địa điểm",item.address);
        ui.add(body,table); ui.space(body,6);
        LinearLayout seats = ui.row(); seats.setPadding(ui.dp(15),0,0,0);
        seats.addView(ui.art(R.drawable.ic_registration_capacity,18,18)); ui.gap(seats,8);
        ui.weight(seats,ui.text("Đã có "+item.members.size()+"/"+item.capacity+" học viên · "+(item.full()?"Đã đủ chỗ":"Còn "+item.seatsLeft()+" chỗ"),17,Ui.INK,false));
        ui.add(body,seats); ui.space(body,14);
        if (!item.description.isEmpty()) { ui.add(body,ui.text(item.description,15,Ui.MUTED,false)); ui.space(body,12); }

        ClassQuestionEntry.add(this,ui,body,item.id);
        com.example.tmdt.ui.groupclass.GroupAssignmentEntry.add(this,ui,body,item,classroom.me());

        GroupClass.Registration sent = item.registrationOf(classroom.me());
        boolean member = item.members.contains(classroom.me());
        boolean closed = !GroupClass.OPEN.equals(item.status) || item.started();
        boolean mine = item.tutorId.equals(classroom.me());
        if (!mine && !member && sent == null && !item.cancelled() && !closed) {
            com.example.tmdt.ui.exchange.LearnerPicker.add(ui,body,learners(),learnerId,id->{keepGoal();learnerId=id;refresh();},
                    ()->{keepGoal();((com.example.tmdt.MainActivity)requireActivity()).exchange.openLearners();});
            ui.space(body,14);
            ui.label(body,"Mục tiêu học tập"); goal = ui.entry("Ví dụ: Ôn kiến thức và luyện bài tập",true); goal.setText(savedGoal);
            goal.setMinimumHeight(ui.dp(54)); goal.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(200)});
            ui.add(body,goal); ui.space(body,16);
        }
        ui.section(body,"Học phí",18); ui.space(body,8);
        LinearLayout price = ui.row(); price.setPadding(ui.dp(15),ui.dp(10),ui.dp(15),ui.dp(10)); ui.cardSurface(price,Ui.PALE,0);
        price.addView(ui.art(R.drawable.ic_registration_fee,22,22)); ui.gap(price,17); LinearLayout amount = ui.column(); ui.add(amount,ui.text(item.priceLabel(),22,Ui.INK,true));
        if (!item.sessionPriceLabel().isEmpty()) ui.add(amount,ui.text(item.sessionPriceLabel(),14,Ui.MUTED,false));
        ui.weight(price,amount);
        ui.add(body,price); ui.space(body,20);

        if (mine) {
            ui.add(body,ui.note(R.drawable.ic_info,"Đây là lớp do bạn dạy. Quản lý lớp ở mục Lớp đã mở trong chế độ gia sư.",Ui.PALE,Ui.BLUE,Ui.INK)); ui.space(body,16);
            ui.addAction(body,ui.action("Lớp của bạn",0,Ui.DISABLED,null),52);
        } else if (item.cancelled()) {
            ui.add(body,ui.note(R.drawable.ic_info,"Gia sư đã hủy lớp · Lý do: "+item.cancelReason,0xFFFFE9EC,Ui.RED,Ui.INK)); ui.space(body,16);
            ui.addAction(body,ui.action("Lớp đã hủy",0,Ui.DISABLED,null),52);
        } else if (member && !classroom.classPaid(item)) {
            ui.add(body,ui.note(R.drawable.ic_info,"Gia sư đã nhận bạn vào lớp. Thanh toán học phí qua VNPay để vào phòng học.",Ui.PALE,Ui.BLUE,Ui.INK)); ui.space(body,16);
            ui.addAction(body,ui.action("Thanh toán học phí",R.drawable.ic_wallet,Ui.PRIMARY,()->classroom.payClass(item)),52);
        } else if (member) {
            ui.add(body,ui.note(R.drawable.ic_info,"Bạn đã là thành viên của lớp này.",Ui.GREEN_BG,Ui.GREEN,Ui.INK)); ui.space(body,16);
            ui.addAction(body,item.roomOpen()?ui.action("Vào phòng học",R.drawable.ic_video,Ui.PRIMARY,()->classroom.openClassRoom(item))
                    :ui.action("Đã tham gia lớp",0,Ui.DISABLED,null),52);
        } else if (sent != null) {
            ui.add(body,ui.note(R.drawable.ic_info,"Bạn đã gửi đăng ký ngày "+LocalDate.parse(sent.date).format(Lesson.DATE)+". Đăng ký đang chờ gia sư duyệt.",Ui.PALE,Ui.BLUE,Ui.INK));
            ui.space(body,16); ui.addAction(body,ui.action("Đã gửi đăng ký",0,Ui.DISABLED,null),52);
        } else if (closed) {
            ui.add(body,ui.note(R.drawable.ic_info,item.started()?"Lớp đã khai giảng nên không nhận thêm học viên.":"Lớp đã đóng tuyển sinh.",0xFFEEF2F7,Ui.MUTED,Ui.INK));
            ui.space(body,16); ui.addAction(body,ui.action("Đã đóng đăng ký",0,Ui.DISABLED,null),52);
        } else {
            ui.add(body,ui.note(R.drawable.ic_info,"Gửi đăng ký để gia sư duyệt trước. Khi được chấp nhận, bạn thanh toán toàn bộ khóa cho hệ thống qua VNPay.",Ui.PALE,Ui.BLUE,Ui.INK));
            ui.space(body,24); ui.addAction(body,ui.action("Tiếp tục đăng ký →",0,Ui.PRIMARY,this::submit),52);
        }
        return root;
    }

    private void submit() {
        String objective = goal.getText().toString().trim();
        if (objective.isEmpty()) { goal.setError("Vui lòng nhập mục tiêu học tập"); goal.requestFocus(); return; }
        classroom.hideKeyboard();
        if (item.full()) { classroom.show("full"); return; }
        // A clash is reported before the deposit step, so no money is held for a class the student cannot attend.
        String blocked = classroom.store.registrationError(item,classroom.me());
        if (blocked != null) { classroom.dialog("Chưa gửi được đăng ký",blocked); return; }
        classroom.ui.dialog().setTitle("Gửi đăng ký khóa học")
                .setMessage("Gia sư sẽ xét duyệt trước. Sau khi được chấp nhận, bạn thanh toán toàn bộ khóa qua VNPay: "+com.example.tmdt.PaymentState.money((long)item.price*(item.perSession?item.sessions:1))+". Tiền được chuyển về tài khoản hệ thống.")
                .setNegativeButton("Hủy",null)
                .setPositiveButton("Gửi đăng ký",(dialog,which)->{
                    // Seats may have run out while the dialog was open.
                    if (item.full()) { classroom.show("full"); return; }
                    com.example.tmdt.LearnerState.Learner learner = learners().learner(learnerId);
                    String error = classroom.store.register(item,classroom.me(),classroom.myName(),objective,
                            learner == null ? "" : learner.id, learner == null ? "" : learner.name);
                    if (error != null) { classroom.dialog("Chưa gửi được đăng ký",error); return; }
                    classroom.back(); classroom.notice("Đã gửi đăng ký lớp \""+item.title+"\". Chờ gia sư duyệt.");
                }).show();
    }
}

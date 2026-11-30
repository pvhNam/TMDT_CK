package com.example.tmdt.ui.schedule;

import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.example.tmdt.R;
import com.example.tmdt.ui.common.ScreenFragment;
import com.example.tmdt.ui.common.Ui;
import com.example.tmdt.Lesson;
import com.example.tmdt.Tutor;

/** Screen 12 · Chi tiết buổi học (UC24): lesson facts, the room button and links to confirm, cancel or reschedule. */
public final class LessonDetailFragment extends ScreenFragment {
    private Lesson lesson;

    @Override public void onViewCreated(@androidx.annotation.NonNull View view, android.os.Bundle state) {
        super.onViewCreated(view, state);
        // UC23: thẻ hợp đồng cập nhật ngay khi gia sư gửi hoặc khi học viên xác nhận.
        ((com.example.tmdt.MainActivity) requireActivity()).exchange.contracts.changes().observe(getViewLifecycleOwner(), ignored -> refresh());
        ((com.example.tmdt.MainActivity) requireActivity()).payments.changes.observe(getViewLifecycleOwner(), ignored -> { if (lesson != null && lesson.inCourse()) refresh(); });
    }

    @Override protected View build() {
        lesson = classroom.store.lesson(classroom.lessonId);
        LinearLayout root = ui.column(); ui.header(root,"Chi tiết buổi học",classroom::back,null);
        LinearLayout body = ui.page(root);

        LinearLayout summary = ui.row(); summary.setPadding(ui.dp(14),ui.dp(18),ui.dp(12),ui.dp(18)); ui.cardSurface(summary,Ui.PALE,0);
        LinearLayout heading = ui.column(), titleRow = ui.row();
        TextView title = ui.text(lesson.title,24,Ui.INK,true); title.setMaxLines(2); titleRow.addView(title); ui.gap(titleRow,10);
        titleRow.addView(ui.lessonStatus(lesson)); ui.add(heading,titleRow); ui.space(heading,10);
        ui.add(heading,ui.text(lesson.goal,16,Ui.MUTED,false));
        ui.weight(summary,heading); ui.gap(summary,8); summary.addView(ui.art(R.drawable.ic_tutor_experience,48,48));
        ui.add(body,summary); ui.space(body,11);

        LinearLayout profile = ui.row(); profile.setPadding(ui.dp(9),ui.dp(9),ui.dp(9),ui.dp(9)); ui.cardSurface(profile,Ui.WHITE,Ui.BORDER);
        profile.addView(ui.avatar(lesson.tutorId,lesson.tutorName,73)); ui.gap(profile,13);
        LinearLayout info = ui.column(); ui.add(info,ui.text(lesson.tutorName,18,Ui.INK,true)); ui.space(info,6);
        String teaches = classroom.teaches(lesson.tutorId); ui.add(info,ui.text(teaches.isEmpty()?"Gia sư":teaches,15,Ui.MUTED,false));
        info.addView(ui.link("Xem hồ sơ",16,()->classroom.openTutor(lesson.tutorId,lesson.tutorName)),ui.lp(-2,-2));
        ui.weight(profile,info); ui.add(body,profile);

        java.util.List<Lesson> sessions = classroom.store.course(lesson); int count = sessions.size();
        if (lesson.inCourse()) {
            ui.space(body,12);
            LinearLayout course = ui.column(); ui.pad(course,14,12); ui.cardSurface(course,Ui.PALE,0);
            ui.add(course,ui.text("Gói "+count+" buổi",17,Ui.INK,true)); ui.space(course,4);
            ui.add(course,ui.text(com.example.tmdt.Store.courseSchedule(sessions),15,Ui.INK,false)); ui.space(course,2);
            ui.add(course,ui.text(com.example.tmdt.Store.coursePeriod(sessions),14,Ui.MUTED,false));
            int held = classroom.courseHeld(lesson);
            if (held > 0 && classroom.courseSettled(lesson)) { ui.space(course,2); ui.add(course,ui.text("Đã diễn ra "+held+"/"+count+" · Đã xác nhận "+classroom.courseConfirmed(lesson),14,Ui.MUTED,false)); }
            course.addView(ui.link("Xem cả "+count+" buổi ›",14,()->classroom.showSessions(lesson)),ui.lp(-2,-2));
            ui.add(body,course); ui.space(body,12);
        }
        LinearLayout table = ui.table();
        if (lesson.inCourse()) ui.tableRow(table,ui.art(R.drawable.ic_registration_sessions,21,21),"Buổi học","Buổi "+lesson.number()+"/"+count);
        ui.tableRow(table,ui.art(R.drawable.ic_registration_calendar,21,21),"Ngày học",lesson.dateLabel());
        ui.tableRow(table,ui.art(R.drawable.ic_registration_clock,21,21),"Thời gian",lesson.timeLabel());
        ui.tableRow(table,ui.art(R.drawable.ic_registration_mode,21,21),"Hình thức",lesson.mode+(lesson.trial?" · Học thử":""));
        if (!lesson.address.isEmpty()) ui.tableRow(table,ui.art(R.drawable.ic_registration_location,21,21),"Địa chỉ",lesson.address);
        ui.tableRow(table,ui.art(R.drawable.ic_registration_updated,21,21),"Thời lượng",lesson.minutes+" phút");
        ui.add(body,table); ui.space(body,12);

        if (!lesson.learnerName.isEmpty()) { ui.label(body,"Người học"); ui.add(body,ui.text(lesson.learnerName,16,Ui.INK,false)); ui.space(body,12); }
        ui.label(body,"Mục tiêu buổi học");
        TextView goal = ui.text(lesson.goal,16,Ui.INK,false); goal.setPadding(ui.dp(12),ui.dp(12),ui.dp(12),ui.dp(12));
        goal.setMinHeight(ui.dp(46)); ui.cardSurface(goal,Ui.PALE,Ui.BORDER); ui.add(body,goal); ui.space(body,12);

        LinearLayout price = ui.row(); price.setPadding(ui.dp(13),ui.dp(11),ui.dp(16),ui.dp(11)); ui.cardSurface(price,Ui.PALE,0);
        price.addView(ui.art(R.drawable.ic_registration_fee,22,22)); ui.gap(price,12);
        LinearLayout priceText = ui.column(); ui.add(priceText,ui.text(lesson.inCourse()?"Học phí cả gói":"Học phí",17,Ui.INK,false));
        if (lesson.inCourse()) { ui.space(priceText,2); ui.add(priceText,ui.text(Tutor.money(lesson.price)+" × "+count+" buổi",13,Ui.MUTED,false)); }
        ui.weight(price,priceText); price.addView(ui.text(Tutor.money(lesson.total()*count),20,Ui.INK,true));
        ui.add(body,price); ui.space(body,10);
        com.example.tmdt.MainActivity host=(com.example.tmdt.MainActivity)requireActivity();
        com.example.tmdt.PaymentState.Row coursePayment=lesson.inCourse()?classroom.coursePayment(lesson):null;
        if(coursePayment!=null){
            ui.addAction(body,ui.action("Thanh toán gói · "+com.example.tmdt.PaymentState.status(coursePayment.text("status")),R.drawable.ic_wallet,Ui.OUTLINE,()->host.openPayment("LESSON",lesson.id)),48);ui.space(body,12);
        }
        if(lesson.confirmed() && !Lesson.paidByContract(lesson.id)){
            com.example.tmdt.PaymentState.Row payment=host.payments.paymentFor("LESSON",lesson.id);
            ui.addAction(body,ui.action(payment==null?"Thanh toán học phí":"Thanh toán · "+com.example.tmdt.PaymentState.status(payment.text("status")),R.drawable.ic_wallet,Ui.PRIMARY,()->host.openPayment("LESSON",lesson.id)),48);ui.space(body,12);
        }

        if (lesson.proposal() && lesson.confirmed()) {
            LinearLayout proposal = ui.note(R.drawable.ic_clock,"Gia sư đề nghị đổi lịch sang "+lesson.proposalLabel()+". Chạm để phản hồi.",Ui.ORANGE_BG,Ui.ORANGE,Ui.ORANGE);
            ui.clickable(proposal,()->classroom.show("reschedule")); ui.add(body,proposal); ui.space(body,8);
        }
        String step = classroom.courseStep(lesson);
        if (step != null) { ui.add(body,ui.note(R.drawable.ic_wallet,step,Ui.ORANGE_BG,Ui.ORANGE,Ui.INK)); ui.space(body,8); }
        contractNote(body);
        ui.add(body,ui.note(R.drawable.ic_info,hint(),Ui.WHITE,Ui.BLUE,Ui.MUTED)); ui.space(body,8);
        ui.addAction(body,mainAction(),49); ui.space(body,12);
        ui.addAction(body,ui.action("Nhắn tin gia sư",R.drawable.ic_chat,Ui.OUTLINE,()->classroom.message(lesson.tutorName)),48);
        if (!classroom.store.remaining(lesson).isEmpty()) {
            TextView cancel = ui.link(!lesson.inCourse()?"Hủy buổi học":sessions.get(0).pending()?"Hủy yêu cầu gói học":"Dừng gói học",16,()->classroom.show("cancel")); cancel.setTextColor(Ui.RED);
            cancel.setGravity(Gravity.CENTER); ui.space(body,6); ui.add(body,cancel);
        }
        return root;
    }

    /** UC23: hợp đồng dạy gia sư gửi sau khi chấp nhận lịch học; chờ học viên xác nhận thì nổi bật màu cam. */
    private void contractNote(LinearLayout body) {
        if (!com.example.tmdt.Exchange.needsContract(lesson)) return;
        com.example.tmdt.Exchange exchange = ((com.example.tmdt.MainActivity) requireActivity()).exchange;
        com.example.tmdt.Contract contract = exchange.contractFor(lesson);
        if (contract == null && lesson.inCourse()) return;
        boolean mine = contract != null && contract.awaits(classroom.me());
        String text = contract == null ? "Gia sư sẽ gửi hợp đồng dạy (số buổi, học phí, điều khoản) để bạn xác nhận."
                : mine ? "Gia sư đã gửi hợp đồng "+contract.code+". Chạm để xem và xác nhận."
                : "Hợp đồng "+contract.code+": "+exchange.contractStatus(contract)+". Chạm để xem.";
        LinearLayout note = ui.note(R.drawable.ic_file,text,mine?Ui.ORANGE_BG:Ui.PALE,mine?Ui.ORANGE:Ui.BLUE,Ui.INK);
        if (contract != null) ui.clickable(note,()->exchange.openContract(contract));
        ui.add(body,note); ui.space(body,8);
    }

    private String hint() {
        if (Lesson.CANCELLED.equals(lesson.status)) return "Buổi học đã hủy"+(lesson.cancelReason.isEmpty()?".":" · Lý do: "+lesson.cancelReason+".");
        if (Lesson.REJECTED.equals(lesson.status)) return "Gia sư đã từ chối yêu cầu này. Bạn có thể chọn thời gian khác.";
        if (lesson.pending()) return lesson.inCourse() ? "Gia sư sẽ nhận hoặc từ chối cả gói học." : "Gia sư sẽ xác nhận yêu cầu của bạn.";
        if (lesson.inCourse() && lesson.ended()) return "Các buổi đã học được xác nhận trong phần thanh toán của gói.";
        if (lesson.needsConfirmation()) return "Chờ xác nhận hoàn thành.";
        if (lesson.finished) return "Bạn đã xác nhận buổi học này hoàn thành.";
        return lesson.mode.equals("Tại nhà") ? "Gia sư sẽ đến địa chỉ học đúng giờ đã hẹn." : (lesson.roomLink.isEmpty()?"Phòng học":"Phòng học "+lesson.roomHost())+" mở trước giờ bắt đầu 10 phút.";
    }

    /** The button of the design changes with the lesson's state instead of always reading "Chưa đến giờ vào học". */
    private View mainAction() {
        com.example.tmdt.MainActivity host = (com.example.tmdt.MainActivity) requireActivity();
        if (lesson.inCourse() && Lesson.CANCELLED.equals(lesson.status)) return classroom.courseSettled(lesson)
                ? ui.action("Xem học phí và yêu cầu hoàn",0,Ui.PRIMARY,()->host.openPayment("LESSON",lesson.id)) : ui.action("Gói học đã dừng",0,Ui.DISABLED,null);
        if (lesson.inCourse() && lesson.confirmed() && classroom.courseSettled(lesson) && (lesson.ended() || !classroom.lessonPaid(lesson)))
            return ui.action("Xem các buổi và thanh toán",0,Ui.PRIMARY,()->host.openPayment("LESSON",lesson.id));
        if (Lesson.CANCELLED.equals(lesson.status)) return ui.action("Buổi học đã hủy",0,Ui.DISABLED,null);
        if (Lesson.REJECTED.equals(lesson.status)) return ui.action("Yêu cầu bị từ chối",0,Ui.DISABLED,null);
        if (lesson.pending()) return ui.action("Đang chờ gia sư xác nhận",0,Ui.DISABLED,null);
        if(!lesson.finished&&!classroom.lessonPaid(lesson))return ui.action(Lesson.paidByContract(lesson.id)?"Xem hợp đồng và học phí":"Thanh toán để xác nhận lịch học",0,Ui.PRIMARY,()->((com.example.tmdt.MainActivity)requireActivity()).openPayment("LESSON",lesson.id));
        if (lesson.finished) return ui.action("Đã xác nhận hoàn thành",0,Ui.DISABLED,null);
        if (lesson.needsConfirmation()) return ui.action("Xác nhận hoàn thành",0,Ui.PRIMARY,()->classroom.show("confirm"));
        if (lesson.roomOpen()) return lesson.online() ? ui.action("Vào phòng học",R.drawable.ic_video,Ui.PRIMARY,()->classroom.openRoom(lesson))
                : ui.action("Buổi học đang diễn ra",0,Ui.DISABLED,null);
        return ui.action("Chưa đến giờ vào học",0,Ui.DISABLED,null);
    }
}

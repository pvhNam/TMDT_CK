package com.example.tmdt.ui.schedule;

import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import com.example.tmdt.R;
import com.example.tmdt.ui.common.ScreenFragment;
import com.example.tmdt.ui.common.Ui;
import com.example.tmdt.Lesson;
import com.example.tmdt.Tutor;

/** Screen 54 · Hủy buổi học (branch of UC24). Refunds are only reviewed, never promised in full. */
public final class CancelLessonFragment extends ScreenFragment {
    private static final String[] REASONS = {"Có việc đột xuất", "Muốn đổi lịch", "Lý do khác"};
    private Lesson lesson;
    private int reason = 0;
    private LinearLayout reasons;
    private EditText other;
    private CheckBox agree;

    @Override protected View build() {
        lesson = classroom.store.lesson(classroom.lessonId);
        boolean course = lesson.inCourse(); java.util.List<Lesson> left = classroom.store.remaining(lesson);
        LinearLayout root = ui.column(); ui.header(root,course?"Dừng gói học":"Hủy buổi học",classroom::back,null);
        LinearLayout body = ui.page(root);

        LinearLayout card = ui.row(); card.setGravity(android.view.Gravity.TOP); card.setPadding(ui.dp(9),ui.dp(9),ui.dp(9),ui.dp(9));
        ui.cardSurface(card,Ui.WHITE,Ui.BORDER);
        card.addView(ui.avatar(lesson.tutorId,lesson.tutorName,98)); ui.gap(card,13);
        LinearLayout info = ui.column(); ui.space(info,3); ui.add(info,ui.text(lesson.tutorName,18,Ui.INK,true)); ui.space(info,6);
        ui.add(info,ui.text(lesson.title,15,Ui.MUTED,false)); ui.space(info,34);
        ui.add(info,ui.text(course?"Còn "+left.size()+"/"+classroom.store.course(lesson).size()+" buổi chưa học":"▦ "+lesson.dateLabel()+" · "+lesson.timeLabel(),15,Ui.INK,false));
        ui.weight(card,info); ui.add(body,card); ui.space(body,16);
        if (course) {
            ui.add(body,ui.note(R.drawable.ic_info,"Tất cả "+left.size()+" buổi chưa học sẽ được hủy, buổi đã diễn ra giữ nguyên. Nếu chỉ bận một buổi, hãy nhắn gia sư để đổi lịch buổi đó.",Ui.ORANGE_BG,Ui.ORANGE,Ui.INK));
            ui.space(body,16);
        }

        ui.section(body,course?"Lý do dừng":"Lý do hủy",22); ui.space(body,4);
        reasons = ui.column(); ui.add(body,reasons);
        other = ui.entry("Nhập lý do hủy",false); other.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(150)});
        ui.add(body,other); renderReasons(); ui.space(body,12);

        LinearLayout deposit = ui.column(); deposit.setPadding(ui.dp(20),ui.dp(12),ui.dp(16),ui.dp(14)); ui.cardSurface(deposit,Ui.PALE,Ui.BORDER);
        LinearLayout amount = ui.row(); amount.addView(ui.art(R.drawable.ic_registration_fee,26,26)); ui.gap(amount,16);
        boolean settled = course && classroom.courseSettled(lesson);
        com.example.tmdt.PaymentState.Row payment = settled ? classroom.coursePayment(lesson) : null;
        LinearLayout amountText = ui.column(); ui.add(amountText,ui.text(!course?"Học phí ký quỹ:":settled?"Học phí chưa xác nhận:":"Học phí đã thanh toán:",18,Ui.MUTED,false)); ui.space(amountText,4);
        ui.add(amountText,ui.text(!course?Tutor.money(lesson.total()):Tutor.money(!settled?0
                :payment.number("received_amount")-payment.number("refund_total")-payment.number("earned_amount")),26,Ui.INK,true)); ui.weight(amount,amountText); ui.add(deposit,amount); ui.space(deposit,8);
        LinearLayout refund = ui.row(); refund.addView(ui.icon(R.drawable.ic_info,24,Ui.INK)); ui.gap(refund,18);
        ui.weight(refund,ui.text(!course?"Quyền hoàn tiền được xem xét theo điều kiện buổi học."
                :settled?"Dừng gói xong, bạn gửi yêu cầu hoàn học phí ở màn thanh toán. Hãy xác nhận hoặc báo vấn đề cho các buổi gia sư đã báo trước."
                :"Gói chưa thanh toán nên không cần hoàn học phí.",course?15:17,Ui.MUTED,false)); ui.add(deposit,refund);
        ui.add(body,deposit); ui.space(body,6);

        agree = ui.check("Tôi đã đọc điều kiện hủy.",false,null); ui.add(body,agree); ui.space(body,4);
        ui.addAction(body,ui.action(course?"Dừng gói học":"Xác nhận hủy",R.drawable.ic_trash,Ui.DANGER,this::cancel),49); ui.space(body,12);
        ui.addAction(body,ui.action(course?"Giữ gói học":"Giữ buổi học",0,Ui.PRIMARY,classroom::back),50);
        return root;
    }

    private void renderReasons() {
        reasons.removeAllViews();
        for (int i = 0; i < REASONS.length; i++) { int index = i; ui.add(reasons,ui.radio(REASONS[i],i==reason,()->{reason=index;renderReasons();})); }
        other.setVisibility(reason == 2 ? View.VISIBLE : View.GONE);
    }

    private void cancel() {
        String text = reason == 2 ? other.getText().toString().trim() : REASONS[reason];
        if (text.isEmpty()) { other.setError("Vui lòng nhập lý do hủy"); other.requestFocus(); return; }
        if (!agree.isChecked()) { classroom.dialog("Chưa đọc điều kiện hủy","Hãy đánh dấu \"Tôi đã đọc điều kiện hủy\" trước khi xác nhận."); return; }
        String error = classroom.store.cancel(lesson, text);
        if (error != null) { classroom.dialog(lesson.inCourse()?"Không thể dừng gói học":"Không thể hủy buổi học",error); return; }
        if (lesson.inCourse()) { courseStopped(text); return; }
        classroom.hideKeyboard(); classroom.show("lesson");
        classroom.notice("Đã hủy buổi học. Yêu cầu hoàn tiền sẽ được xem xét theo điều kiện.");
    }
    /** A contract still waiting for the student closes with the package; a paid one leads to its refund request. */
    private void courseStopped(String reason) {
        com.example.tmdt.MainActivity host = (com.example.tmdt.MainActivity) requireActivity();
        boolean settled = classroom.courseSettled(lesson);
        com.example.tmdt.Contract contract = host.exchange.contractFor(lesson);
        if (contract != null && contract.awaits(classroom.me())) host.exchange.contracts.reject(contract,"Học viên đã dừng gói học: "+reason);
        classroom.hideKeyboard(); classroom.show("lesson");
        if (settled) host.openPayment("LESSON",lesson.id);
        classroom.notice(settled?"Đã dừng gói học. Bạn có thể yêu cầu hoàn học phí chưa sử dụng ở cuối trang.":"Đã dừng gói học.");
    }
}

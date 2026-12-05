package com.example.tmdt.ui.tutor;

import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import com.example.tmdt.R;
import com.example.tmdt.ui.common.ScreenFragment;
import com.example.tmdt.ui.common.Ui;
import com.example.tmdt.GroupClass;
import com.example.tmdt.GroupMatch;
import com.example.tmdt.Lesson;
import com.example.tmdt.Tutor;

/** Screen 19 · Trang chủ gia sư: teaching overview, new requests and today's lessons. */
public final class TutorHomeFragment extends ScreenFragment {
    @Override protected Object dataSnapshot(){
        com.example.tmdt.AgreementState agreement=((com.example.tmdt.MainActivity)requireActivity()).exchange.agreements;
        return com.example.tmdt.ui.common.RenderSnapshot.of(classroom,agreement.agreementLoaded(),agreement.phase());
    }
    private boolean allRequests;
    private LinearLayout requests;
    private TextView requestsToggle;
    @Override public void onCreate(android.os.Bundle state){
        super.onCreate(state);allRequests=state!=null&&state.getBoolean("all_requests",false);
    }
    @Override public void onSaveInstanceState(android.os.Bundle out){super.onSaveInstanceState(out);out.putBoolean("all_requests",allRequests);}
    @Override public void onViewCreated(@androidx.annotation.NonNull View view, android.os.Bundle state){
        super.onViewCreated(view,state);
        // UC23: thẻ nhắc ký hợp đồng cộng tác cập nhật khi dữ liệu hợp đồng tải xong.
        ((com.example.tmdt.MainActivity)requireActivity()).exchange.agreements.changes().observe(getViewLifecycleOwner(),ignored->refreshData());
    }

    @Override protected View build() {
        LinearLayout root = ui.column(); LinearLayout body = ui.page(root);
        LinearLayout top=ui.row();ui.cardSurface(top,Ui.PALE,Ui.BORDER);ui.pad(top,12,10);
        View avatar=ui.accountAvatar(52); avatar.setOnClickListener(v->classroom.show("account"));
        com.example.tmdt.ui.common.Motion.press(avatar);
        top.addView(avatar); ui.gap(top,10);
        LinearLayout hello = ui.column(); ui.add(hello,ui.text("Chào "+givenName(classroom.tutorName())+"!",21,Ui.INK,true)); ui.space(hello,6);
        TextView mode = ui.pill("Chế độ gia sư",14,Ui.BLUE,Ui.PALE);
        ui.clickable(mode,()->classroom.ui.dialog().setTitle("Chuyển về chế độ học viên?")
                .setNegativeButton("Hủy",null).setPositiveButton("Chuyển",(d,w)->classroom.setTutorMode(false)).show());
        mode.setContentDescription("Chế độ gia sư. Chạm để chuyển về chế độ học viên"); hello.addView(mode,ui.lp(-2,27));
        ui.weight(top,hello);
        top.addView(ui.iconButton(R.drawable.ic_wallet,Ui.BLUE,"Ví gia sư",()->classroom.show("tutor_wallet")));
        top.addView(ui.iconButton(R.drawable.ic_bell,Ui.INK,"Thông báo",classroom::showNotifications));
        ui.add(body,top); ui.space(body,10);
        agreementCard(body);

        List<Lesson> pending = new ArrayList<>(), today = new ArrayList<>();
        for (Lesson lesson : classroom.lessons) {
            if (!lesson.tutorId.equals(classroom.me())) continue;
            if (lesson.pending() && !lesson.started() && classroom.store.course(lesson).get(0) == lesson) pending.add(lesson);
            if (lesson.confirmed() && lesson.date.equals(LocalDate.now().toString())) today.add(lesson);
        }
        int registrations=0,openedClasses=0;
        List<GroupClass.Session> classesToday = new ArrayList<>();
        for (GroupClass item : classroom.store.classes) if (item.tutorId.equals(classroom.me())) {
            registrations += item.pendingCount();
            openedClasses++;
            if (!item.active()) continue;
            for (GroupClass.Session session : item.sessionList()) if (session.date.equals(LocalDate.now())) classesToday.add(session);
        }
        today.sort((a,b)->a.hour-b.hour);

        ui.section(body,"Tổng quan giảng dạy",19); ui.space(body,8);
        LinearLayout tiles = ui.row();
        ui.weight(tiles,tile(ui.art(R.drawable.ic_registration_sent,27,27),String.valueOf(pending.size()+registrations),"Yêu cầu mới",()->{
            if(!allRequests){allRequests=true;animateRequests(pending);}
            LinearLayout section=requests;
            section.post(()->section.requestRectangleOnScreen(new android.graphics.Rect(0,0,section.getWidth(),ui.dp(56)),!com.example.tmdt.ui.common.Motion.enabled()));
        })); ui.gap(tiles,7);
        ui.weight(tiles,tile(ui.art(R.drawable.ic_registration_calendar,27,27),String.valueOf(today.size()+classesToday.size()),"Buổi hôm nay",()->{classroom.teachingDay=LocalDate.now();classroom.show("teaching");})); ui.gap(tiles,7);
        ui.weight(tiles,tile(ui.art(R.drawable.ic_registration_sessions,27,27),String.valueOf(openedClasses),"Lớp đã mở",()->classroom.show("classes")));
        ui.add(body,tiles); ui.space(body,20);
        replies(body);

        requestsToggle=sectionTitle(body,"Yêu cầu mới",()->{allRequests=!allRequests;animateRequests(pending);});
        requests = ui.column(); ui.add(body,requests); renderRequests(pending); ui.space(body,10);

        sectionTitle(body,"Lịch dạy hôm nay",()->{classroom.teachingDay=LocalDate.now();classroom.show("teaching");});
        for (Lesson lesson : today) { ui.add(body,todayCard(lesson)); ui.space(body,10); }
        for (GroupClass.Session session : classesToday) { ui.add(body,classTodayCard(session)); ui.space(body,10); }
        if (today.isEmpty() && classesToday.isEmpty())
            ui.add(body,classroom.emptyState(R.drawable.ic_calendar,"Hôm nay không có buổi dạy","Các buổi dạy và buổi học nhóm trong ngày sẽ hiện ở đây.",null,null));
        ui.space(body,18);
        ui.section(body,"Tìm cơ hội dạy",17);ui.space(body,8);
        View searchRequests=ui.action(getString(R.string.request_search_title),R.drawable.ic_field_note,Ui.OUTLINE,
                ()->((com.example.tmdt.MainActivity)requireActivity()).openRequestSearch("tutorHome"));
        searchRequests.setId(R.id.search_tutor_requests);
        ui.addAction(body,searchRequests,50);ui.space(body,10);
        classroom.watchRequests();ui.add(body,matchLink());
        return root;
    }

    /** Shortcut to Gợi ý ghép nhóm with the number of groups of students who posted the same need. */
    private View matchLink() {
        int groups = GroupMatch.groups(classroom.store.openRequests,classroom.me()).size();
        LinearLayout row = ui.row(); row.setGravity(Gravity.CENTER_VERTICAL); row.setPadding(ui.dp(14),ui.dp(11),ui.dp(10),ui.dp(11));
        ui.fieldSurface(row,Ui.WHITE,Ui.BORDER);
        row.addView(ui.icon(R.drawable.ic_users,22,Ui.BLUE)); ui.gap(row,12);
        LinearLayout text = ui.column(); ui.add(text,ui.text("Gợi ý ghép nhóm",16,Ui.INK,true)); ui.space(text,2);
        ui.add(text,ui.text(groups>0?groups+" nhóm học viên cùng nhu cầu":"Học viên cùng môn và cấp học",13,Ui.MUTED,false));
        ui.weight(row,text);
        if (groups > 0) { row.addView(ui.pill(String.valueOf(groups),13,Ui.WHITE,Ui.BLUE),ui.lp(-2,-2)); ui.gap(row,6); }
        row.addView(ui.icon(R.drawable.ic_right,20,Ui.BLUE));
        row.setContentDescription("Gợi ý ghép nhóm"); ui.clickable(row,()->classroom.show("matches")); return row;
    }

    /** Answers to reschedule proposals not dismissed yet; tapping one opens that day of the teaching schedule. */
    private void replies(LinearLayout body) {
        List<Lesson> answers = new ArrayList<>();
        for (Lesson lesson : classroom.lessons)
            if (lesson.tutorId.equals(classroom.me()) && lesson.replied() && !classroom.replySeen(lesson)) answers.add(lesson);
        if (answers.isEmpty()) return;
        ui.section(body,"Phản hồi đổi lịch",19); ui.space(body,6);
        for (Lesson lesson : answers) {
            LinearLayout note = ui.note(lesson.kept()?R.drawable.ic_clock:R.drawable.ic_calendar,lesson.replyText(),
                    lesson.kept()?0xFFFFE9EC:Ui.GREEN_BG,lesson.kept()?Ui.RED:Ui.GREEN,Ui.INK);
            ui.gap(note,8); note.addView(ui.link("Đã xem",14,()->{classroom.markReplySeen(lesson);classroom.show("tutorHome");}));
            ui.clickable(note,()->{classroom.teachingDay=LocalDate.parse(lesson.date);classroom.teachingMonth=false;classroom.show("teaching");});
            ui.add(body,note); ui.space(body,8);
        }
        ui.space(body,12);
    }

    private static String givenName(String name) {
        int space = name.trim().indexOf(' ');
        return space < 0 ? name.trim() : name.trim().substring(space+1);
    }

    private TextView sectionTitle(LinearLayout body, String title, Runnable all) {
        LinearLayout row = ui.row(); ui.weight(row,ui.text(title,19,Ui.INK,true));
        TextView link=ui.link("Xem tất cả",14,all);row.addView(link); ui.add(body,row); ui.space(body,4);return link;
    }

    private View tile(View icon, String value, String label, Runnable click) {
        LinearLayout tile = ui.column(); tile.setGravity(Gravity.CENTER_HORIZONTAL); tile.setPadding(0,ui.dp(14),0,ui.dp(10));
        tile.setMinimumHeight(ui.dp(109)); ui.cardSurface(tile,Ui.PALE,Ui.BORDER);
        tile.addView(icon); ui.space(tile,6); tile.addView(ui.text(value,24,Ui.INK,true)); ui.space(tile,6);
        TextView text = ui.text(label,15,Ui.INK,false); text.setGravity(Gravity.CENTER); tile.addView(text);
        tile.setContentDescription(value+" "+label); ui.clickable(tile,click); return tile;
    }

    /** Lesson requests first, then class registrations; shows one card until "Xem tất cả" is chosen. */
    private void animateRequests(List<Lesson> pending) {
        com.example.tmdt.ui.common.Motion.change((android.view.ViewGroup)requests.getParent());
        renderRequests(pending);
    }
    private void renderRequests(List<Lesson> pending) {
        requestsToggle.setText(allRequests?"Thu gọn":"Xem tất cả");
        requestsToggle.setContentDescription(allRequests?"Thu gọn yêu cầu mới":"Xem tất cả yêu cầu mới");
        requests.removeAllViews(); int shown = 0;
        if (pending.isEmpty() && waitingRegistrations() == 0) {
            requestsToggle.setVisibility(View.GONE);
            ui.add(requests,classroom.emptyState(R.drawable.ic_mail,"Chưa có yêu cầu mới","Yêu cầu đặt lịch và đăng ký lớp của học viên sẽ hiện ở đây.",null,null));
            ui.space(requests,10); return;
        }
        requestsToggle.setVisibility(View.VISIBLE);
        for (Lesson lesson : pending) {
            if (!allRequests && shown == 1) break;
            ui.add(requests,requestCard(lesson.studentId,lesson.studentName,lesson.title,
                    lesson.inCourse()?com.example.tmdt.Store.courseSchedule(classroom.store.course(lesson)):lesson.dateLabel()+" · "+lesson.timeLabel(),
                    lesson.inCourse()?"Gói "+classroom.store.course(lesson).size()+" buổi":"Chờ xác nhận","Xem yêu cầu",()->respond(lesson)));
            ui.space(requests,10); shown++;
        }
        for (GroupClass item : classroom.store.classes) {
            if (!item.tutorId.equals(classroom.me())) continue;
            for (GroupClass.Registration registration : item.registrations) {
                if (!registration.pending() || (!allRequests && shown == 1)) continue;
                ui.add(requests,requestCard(registration.studentId,registration.studentName,"Đăng ký lớp "+item.title,
                        "Gửi ngày "+LocalDate.parse(registration.date).format(Lesson.DATE),"Chờ duyệt","Duyệt đăng ký",()->classroom.openClass(item,"review")));
                ui.space(requests,10); shown++;
            }
        }
    }

    private int waitingRegistrations() {
        int count = 0;
        for (GroupClass item : classroom.store.classes) if (item.tutorId.equals(classroom.me())) count += item.pendingCount();
        return count;
    }

    private View requestCard(String userId, String name, String title, String when, String status, String action, Runnable click) {
        LinearLayout card = ui.bordered(); card.setPadding(ui.dp(9),ui.dp(9),ui.dp(9),ui.dp(11));
        LinearLayout top = ui.row(); top.setGravity(Gravity.TOP);
        top.addView(ui.avatar(userId,name,70)); ui.gap(top,13);
        LinearLayout info = ui.column(); ui.add(info,ui.text(name,18,Ui.INK,true)); ui.space(info,5);
        ui.add(info,ui.text(title,15,Ui.MUTED,false)); ui.space(info,2); ui.add(info,ui.text(when,14,Ui.MUTED,false)); ui.space(info,5);
        info.addView(ui.pill(status,14,Ui.ORANGE,Ui.ORANGE_BG),ui.lp(-2,26)); ui.weight(top,info);
        ui.add(card,top); ui.space(card,12); ui.addAction(card,ui.action(action,0,Ui.OUTLINE,click),39);
        return card;
    }

    private View todayCard(Lesson lesson) {
        LinearLayout card = ui.row(); card.setGravity(Gravity.TOP); card.setPadding(ui.dp(9),ui.dp(9),ui.dp(9),ui.dp(12));
        ui.cardSurface(card,Ui.WHITE,Ui.BORDER);
        card.addView(ui.avatar(lesson.studentId,lesson.studentName,69)); ui.gap(card,13);
        LinearLayout info = ui.column(); ui.add(info,ui.text(lesson.studentName,18,Ui.INK,true)); ui.space(info,5);
        ui.add(info,ui.text(lesson.title,15,Ui.MUTED,false)); ui.space(info,2);
        ui.add(info,ui.text(lesson.dateLabel()+" · "+lesson.timeLabel(),14,Ui.MUTED,false)); ui.space(info,8);
        LinearLayout row = ui.row(); row.addView(ui.pill(lesson.mode,14,Ui.GREEN,Ui.GREEN_BG),ui.lp(-2,28)); ui.gap(row,10);
        row.addView(ui.action("Chi tiết",0,Ui.PRIMARY,()->TeachingScheduleFragment.details(classroom,lesson)),ui.lp(105,34));
        ui.add(info,row); ui.weight(card,info); return card;
    }

    private View classTodayCard(GroupClass.Session session) {
        GroupClass item = session.groupClass();
        LinearLayout card = ui.row(); card.setGravity(Gravity.TOP); card.setPadding(ui.dp(9),ui.dp(9),ui.dp(9),ui.dp(12));
        ui.cardSurface(card,Ui.WHITE,Ui.BORDER);
        card.addView(ui.photo(item.art(),null,69,73,12)); ui.gap(card,13);
        LinearLayout info = ui.column(); ui.add(info,ui.text(item.title,18,Ui.INK,true)); ui.space(info,5);
        ui.add(info,ui.text("Lớp nhóm · "+item.members.size()+"/"+item.capacity+" học viên",15,Ui.MUTED,false)); ui.space(info,2);
        ui.add(info,ui.text(session.label(),14,Ui.MUTED,false)); ui.space(info,8);
        LinearLayout row = ui.row(); row.addView(ui.pill(item.mode,14,Ui.GREEN,Ui.GREEN_BG),ui.lp(-2,28)); ui.gap(row,10);
        row.addView(item.roomOpen()?ui.action("Vào phòng",0,Ui.PRIMARY,()->classroom.openClassRoom(item))
                :ui.action("Xem lớp",0,Ui.PRIMARY,()->classroom.openClass(item,"review")),ui.lp(105,34));
        ui.add(info,row); ui.weight(card,info); return card;
    }

    /** UC23: hợp đồng cộng tác chưa ký, sắp hết hạn, hết hạn hoặc bị chấm dứt thì thấy thẻ nhắc ở đầu trang. */
    private void agreementCard(LinearLayout body) {
        com.example.tmdt.AgreementState agreements=((com.example.tmdt.MainActivity)requireActivity()).exchange.agreements;
        if(!agreements.agreementLoaded())return;
        com.example.tmdt.AgreementTerm.Phase phase=agreements.phase();
        String text;
        switch(phase){
            case ACTIVE:case RENEWED:return;
            case EXPIRING:text="Hợp đồng cộng tác sắp hết hạn. Chạm để gia hạn.";break;
            case EXPIRED:text="Hợp đồng cộng tác đã hết hạn. Chạm để ký lại và tiếp tục gửi hợp đồng dạy.";break;
            case TERMINATED_WAIT:case TERMINATED_CAN_SIGN:text="Hợp đồng cộng tác đã bị chấm dứt do vi phạm. Chạm để xem chi tiết.";break;
            case LEGACY:text="Hợp đồng cộng tác cần ký lại theo thời hạn 1–2 năm. Chạm để ký.";break;
            default:text="Ký hợp đồng cộng tác với hệ thống để gửi hợp đồng dạy cho học viên. Chạm để ký.";
        }
        LinearLayout note=ui.note(R.drawable.ic_file,text,Ui.ORANGE_BG,Ui.ORANGE,Ui.INK);
        ui.clickable(note,()->((com.example.tmdt.MainActivity)requireActivity()).exchange.openAgreement());
        ui.add(body,note);ui.space(body,12);
    }

    /** Review an actual booking request received from Firestore. */
    private void respond(Lesson lesson) {
        LinearLayout view = ui.column(); view.setPadding(ui.dp(20),ui.dp(20),ui.dp(20),ui.dp(18));
        LinearLayout top = ui.row();
        top.addView(ui.avatar(lesson.studentId,lesson.studentName,56)); ui.gap(top,14);
        LinearLayout who = ui.column(); ui.add(who,ui.text(lesson.studentName,20,Ui.INK,true)); ui.space(who,6);
        who.addView(ui.pill(lesson.trial?"Yêu cầu học thử":lesson.inCourse()?"Yêu cầu gói học":"Yêu cầu đặt lịch",13,Ui.ORANGE,Ui.ORANGE_BG),ui.lp(-2,-2));
        ui.weight(top,who); ui.add(view,top); ui.space(view,16);

        LinearLayout table = ui.table();
        ui.tableRow(table,R.drawable.ic_file,"Môn học",lesson.title);
        List<Lesson> sessions = classroom.store.course(lesson); int count = sessions.size();
        if (lesson.inCourse()) {
            String[] schedule = com.example.tmdt.Store.courseSchedule(sessions).split(" · ");
            ui.tableRow(table,ui.art(R.drawable.ic_registration_sessions,21,21),"Số buổi",count+" buổi");
            ui.tableRow(table,ui.art(R.drawable.ic_registration_calendar,21,21),"Ngày học",schedule[0]);
            ui.tableRow(table,ui.art(R.drawable.ic_registration_clock,21,21),"Thời gian",schedule[1]);
        } else {
            ui.tableRow(table,ui.art(R.drawable.ic_registration_calendar,21,21),"Ngày học",lesson.dateLabel());
            ui.tableRow(table,ui.art(R.drawable.ic_registration_clock,21,21),"Thời gian",lesson.timeLabel());
        }
        ui.tableRow(table,ui.art(R.drawable.ic_registration_mode,21,21),"Hình thức",lesson.mode);
        if (!lesson.address.isEmpty()) ui.tableRow(table,ui.art(R.drawable.ic_registration_location,21,21),"Địa chỉ",lesson.address);
        ui.add(view,table);
        if (lesson.inCourse()) view.addView(ui.link("Xem cả "+count+" buổi · "+com.example.tmdt.Store.coursePeriod(sessions)+" ›",14,()->classroom.showSessions(lesson)),ui.lp(-2,-2));
        ui.space(view,14);

        if (!lesson.learnerName.isEmpty()) { ui.label(view,"Người học"); ui.add(view,ui.text(lesson.learnerName+" (tài khoản "+lesson.studentName+" đặt lịch)",15,Ui.INK,false)); ui.space(view,12); }
        ui.label(view,"Mục tiêu buổi học");
        TextView goal = ui.text(lesson.goal,15,Ui.INK,false); goal.setPadding(ui.dp(12),ui.dp(10),ui.dp(12),ui.dp(10));
        ui.fieldSurface(goal,Ui.PALE,Ui.BORDER); ui.add(view,goal); ui.space(view,12);

        LinearLayout price = ui.row(); price.setPadding(ui.dp(14),ui.dp(10),ui.dp(16),ui.dp(10)); ui.fieldSurface(price,Ui.PALE,0);
        price.addView(ui.art(R.drawable.ic_registration_fee,22,22)); ui.gap(price,12);
        LinearLayout priceText = ui.column(); ui.add(priceText,ui.text(lesson.inCourse()?"Học phí cả gói":"Học phí",16,Ui.INK,false));
        if (lesson.inCourse()) { ui.space(priceText,2); ui.add(priceText,ui.text(Tutor.money(lesson.price)+" × "+count+" buổi",13,Ui.MUTED,false)); }
        ui.weight(price,priceText); price.addView(ui.text(Tutor.money(lesson.total()*count),19,Ui.INK,true));
        ui.add(view,price); ui.space(view,18);

        ScrollView scroll = new ScrollView(classroom.context()); scroll.addView(view);
        AlertDialog dialog = ui.dialog().setView(scroll).create();
        LinearLayout actions = ui.row();
        ui.weightAction(actions,ui.action(lesson.inCourse()?"Từ chối gói":"Từ chối",0,Ui.DANGER,()->{dialog.dismiss();finish(classroom.store.rejectRequest(lesson),"Đã từ chối yêu cầu.");}),46);
        ui.gap(actions,10);
        ui.weightAction(actions,ui.action(lesson.inCourse()?"Nhận cả gói":"Chấp nhận",0,Ui.PRIMARY,()->{dialog.dismiss();accepted(lesson);}),46);
        ui.add(view,actions); ui.space(view,6);
        TextView later = ui.link("Để sau",15,dialog::dismiss); later.setTextColor(Ui.MUTED); later.setGravity(Gravity.CENTER); ui.add(view,later);
        dialog.show();
    }
    private void finish(String error, String done) {
        if (error != null) { classroom.dialog("Không thể xử lý yêu cầu",error); return; }
        classroom.show("tutorHome"); classroom.notice(done);
    }
    /** UC23: chấp nhận xong thì gợi ý gửi hợp đồng dạy cho học viên. */
    private void accepted(Lesson lesson) {
        String error = classroom.store.acceptRequest(lesson);
        finish(error,lesson.inCourse()?"Đã nhận cả gói. Các buổi được thêm vào lịch dạy.":"Đã chấp nhận. Buổi học được thêm vào lịch dạy.");
        if (error == null) ((com.example.tmdt.MainActivity) requireActivity()).exchange.afterAccepted(lesson);
    }
}

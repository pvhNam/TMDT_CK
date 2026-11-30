package com.example.tmdt.ui.groupclass;

import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import com.example.tmdt.R;
import com.example.tmdt.ui.common.ScreenFragment;
import com.example.tmdt.ui.common.Ui;
import com.example.tmdt.GroupClass;

/** Screen 60 · Lớp đã đủ chỗ (branch of UC20): registration is disabled before any deposit is taken. */
public final class ClassFullFragment extends ScreenFragment {
    private GroupClass item;

    @Override protected View build() {
        item = classroom.store.groupClass(classroom.classId);
        LinearLayout root = ui.column(); ui.header(root,"Chi tiết lớp nhóm",classroom::back,null);
        LinearLayout body = ui.page(root);

        LinearLayout card = ui.bordered(); card.setPadding(ui.dp(13),ui.dp(14),ui.dp(12),ui.dp(12));
        LinearLayout top = ui.row();
        FrameLayout badge = new FrameLayout(classroom.context()); ui.cardSurface(badge,Ui.PALE,0);
        badge.addView(ui.icon(R.drawable.ic_users_filled,35,Ui.BLUE),new FrameLayout.LayoutParams(ui.dp(35),ui.dp(35),Gravity.CENTER));
        top.addView(badge,ui.lp(62,59)); ui.gap(top,13);
        LinearLayout title = ui.column(); ui.add(title,ui.text(item.title,21,Ui.INK,true)); ui.space(title,8);
        ui.add(title,ui.text(item.tutorName,18,Ui.INK,false)); ui.weight(top,title); ui.add(card,top); ui.space(card,14);
        ui.add(card,ui.fact(ui.art(R.drawable.ic_registration_calendar,23,23),item.scheduleLabel(),16,Ui.INK,false)); ui.space(card,11);
        ui.add(card,ui.fact(ui.art(R.drawable.ic_registration_fee,23,23),item.priceLabel(),16,Ui.INK,false)); ui.space(card,11);
        ui.add(card,ui.fact(ui.art(item.address.isEmpty()?R.drawable.ic_registration_mode:R.drawable.ic_registration_location,23,23),item.address.isEmpty()?"Học trực tuyến":"Học trực tiếp tại "+item.address,14,Ui.INK,false));
        ui.add(body,card);
        ClassQuestionEntry.add(this,ui,body,item.id);

        LinearLayout seats = ui.bordered(); seats.setGravity(Gravity.CENTER_HORIZONTAL); seats.setPadding(ui.dp(12),ui.dp(14),ui.dp(12),ui.dp(12));
        seats.addView(ui.pill("♟ Đã đủ "+item.members.size()+"/"+item.capacity+" học viên",14,Ui.ORANGE,Ui.ORANGE_BG),ui.lp(196,36)); ui.space(seats,20);
        LinearLayout people = ui.row();
        for (int i = 0; i < Math.min(item.capacity,10); i++) { people.addView(ui.icon(R.drawable.ic_user_filled,18,Ui.BLUE)); ui.gap(people,7); }
        people.addView(new View(classroom.context()),new LinearLayout.LayoutParams(0,1,1));
        people.addView(ui.text(item.members.size()+"/"+item.capacity,15,Ui.INK,false)); ui.add(seats,people);
        ui.add(body,seats); ui.space(body,16);

        ui.add(body,ui.note(R.drawable.ic_info,"Lớp vừa hết chỗ.\nChưa tạo đăng ký hoặc giữ tiền ký quỹ.",Ui.PALE,Ui.BLUE,Ui.INK)); ui.space(body,15);
        ui.addAction(body,ui.action("Lớp đã đủ chỗ",0,Ui.DISABLED,null),51); ui.space(body,12);
        ui.addAction(body,ui.action("Tìm lớp tương tự",0,Ui.PRIMARY,()->{classroom.similarSubject=item.subject;classroom.show("groups");}),49); ui.space(body,11);
        ui.addAction(body,ui.action("Nhắn tin cho gia sư",R.drawable.ic_chat,Ui.OUTLINE,()->classroom.message(item.tutorName)),45);
        return root;
    }
}

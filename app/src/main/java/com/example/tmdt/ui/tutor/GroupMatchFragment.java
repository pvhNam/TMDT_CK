package com.example.tmdt.ui.tutor;

import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import com.example.tmdt.R;
import com.example.tmdt.ui.common.ScreenFragment;
import com.example.tmdt.ui.common.Ui;
import com.example.tmdt.GroupClass;
import com.example.tmdt.GroupMatch;
import com.example.tmdt.Store;
import com.example.tmdt.Tutor;

/** Gợi ý ghép nhóm: students who posted tutor requests for the same subject and level, so the tutor opens one class for them. */
public final class GroupMatchFragment extends ScreenFragment {
    /** Students shown before "Xem thêm"; groups opened by the tutor stay open when new data arrives. */
    private static final int SHOWN = 3;
    private final Set<String> expanded = new HashSet<>();

    @Override protected View build() {
        LinearLayout root = ui.column(); ui.header(root,"Gợi ý ghép nhóm",classroom::back,null);
        LinearLayout body = ui.page(root);
        Store store = classroom.store;
        List<GroupMatch.Group> groups = GroupMatch.groups(store.openRequests,classroom.me());
        if (!store.requestsError.isEmpty()) {
            ui.add(body,ui.note(R.drawable.ic_info,"Chưa tải được tin tìm gia sư.\n"+store.requestsError,0xFFFFE9EC,Ui.RED,Ui.INK)); ui.space(body,12);
            ui.addAction(body,ui.action("Thử lại",0,Ui.OUTLINE,classroom::retryRequests),44);
        } else if (!store.openRequestsLoaded) {
            ui.add(body,ui.note(R.drawable.ic_clock,"Đang tải tin tìm gia sư…",Ui.PALE,Ui.BLUE,Ui.MUTED));
        } else {
            for (GroupMatch.Group group : groups) { ui.add(body,card(group)); ui.space(body,13); }
        }
        return root;
    }

    private View card(GroupMatch.Group group) {
        LinearLayout card = ui.bordered(); card.setPadding(ui.dp(12),ui.dp(13),ui.dp(12),ui.dp(12));
        LinearLayout top = ui.row(); top.setGravity(Gravity.CENTER_VERTICAL);
        GroupClass preview = new GroupClass("","",""); preview.subject = group.subject;
        top.addView(ui.photo(preview.art(),null,64,64,12)); ui.gap(top,12);
        LinearLayout info = ui.column();
        ui.add(info,ui.text(group.size()+" học viên cần "+group.subject,19,Ui.INK,true)); ui.space(info,6);
        LinearLayout tags = ui.row();
        tags.addView(ui.pill(group.levelLabel(),13,Ui.BLUE,Ui.PALE),ui.lp(-2,-2));
        info.addView(tags); ui.weight(top,info); ui.add(card,top); ui.space(card,12);

        String budget = group.budgetLabel(), schedule = group.scheduleLabel();
        if (!budget.isEmpty()) ui.add(card,ui.fact(ui.art(R.drawable.ic_registration_fee,18,18),budget,15,Ui.INK,false));
        ui.add(card,ui.fact(ui.art(R.drawable.ic_registration_calendar,18,18),schedule.isEmpty()?"Lịch mỗi bạn một khác, xem bên dưới":"Hay rảnh: "+schedule,15,Ui.INK,false));
        ui.space(card,10); ui.line(card); ui.space(card,10);

        LinearLayout people = ui.column(); ui.add(card,people); students(people,group);
        ui.space(card,14);
        ui.addAction(card,ui.action("Mở lớp nhóm",0,Ui.PRIMARY,()->classroom.openDraft(group)),44);
        return card;
    }

    private void students(LinearLayout people, GroupMatch.Group group) {
        people.removeAllViews();
        String key = group.subject+"|"+group.level+"|"+group.requests.get(0).id;
        boolean open = expanded.contains(key); int hidden = group.size()-SHOWN;
        int shown = open || hidden <= 0 ? group.size() : SHOWN;
        for (int i = 0; i < shown; i++) { if (i > 0) ui.space(people,12); ui.add(people,student(group.requests.get(i))); }
        if (hidden <= 0) return;
        TextView more = ui.link(open?"Thu gọn ⌃":"Xem thêm "+hidden+" học viên ⌄",14,()->{
            if (!expanded.remove(key)) expanded.add(key);
            com.example.tmdt.ui.common.Motion.change((android.view.ViewGroup) people.getParent()); students(people,group);
        });
        more.setGravity(Gravity.CENTER); ui.add(people,more);
    }

    private View student(GroupMatch.Request request) {
        LinearLayout row = ui.row(); row.setGravity(Gravity.TOP);
        String name = request.studentName.isEmpty() ? "Học viên" : request.studentName;
        row.addView(ui.avatar(request.studentId,name,38)); ui.gap(row,10);
        LinearLayout text = ui.column();
        TextView title = ui.text(name,15,Ui.INK,true); title.setSingleLine(true); title.setEllipsize(TextUtils.TruncateAt.END); ui.add(text,title);
        ui.space(text,2);
        TextView when = ui.text("Lịch: "+(request.schedule.isEmpty()?"chưa ghi":request.schedule),13,Ui.MUTED,false);
        when.setMaxLines(2); when.setEllipsize(TextUtils.TruncateAt.END); ui.add(text,when);
        if (request.budget > 0) { ui.space(text,1); ui.add(text,ui.text("Ngân sách: "+Tutor.money((int) request.budget)+" / buổi",13,Ui.MUTED,false)); }
        ui.weight(row,text);
        return row;
    }
}

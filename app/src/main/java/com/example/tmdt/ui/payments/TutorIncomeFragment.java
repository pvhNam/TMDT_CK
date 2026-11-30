package com.example.tmdt.ui.payments;

import android.view.View;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.example.tmdt.PaymentState;
import com.example.tmdt.R;
import com.example.tmdt.TutorIncomeReport;
import com.example.tmdt.TutorRevenue;
import com.example.tmdt.TutorWallet;
import com.example.tmdt.ui.admin.AdminPeriodFilter;
import com.example.tmdt.ClassroomCloud;
import com.example.tmdt.ReportPeriod;
import androidx.lifecycle.ViewModelProvider;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.example.tmdt.ui.common.Ui;
import com.example.tmdt.ui.common.StableViews;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.TreeSet;

public final class TutorIncomeFragment extends PaymentScreen {
    private static final String TUITION = "tuition";
    private LinearLayout body;
    private ClassroomCloud classes;

    static TutorIncomeFragment page(boolean tuition) {
        TutorIncomeFragment fragment = new TutorIncomeFragment();
        Bundle arguments = new Bundle();
        arguments.putBoolean(TUITION, tuition);
        fragment.setArguments(arguments);
        return fragment;
    }

    private boolean tuition() { return getArguments() != null && getArguments().getBoolean(TUITION); }

    @Override public void onViewCreated(@NonNull View view, @Nullable Bundle saved) {
        classes = new ViewModelProvider(requireActivity()).get(ClassroomCloud.class);
        super.onViewCreated(view, saved);
        if (tuition()) classes.changes().observe(getViewLifecycleOwner(), ignored -> refresh());
    }
    @Override protected View build(){
        LinearLayout root=root(tuition()?"Học phí":"Lương tháng");body=ui.page(root);render();return root;
    }
    @Override protected boolean updateContent(){if(body==null)return false;render();return true;}
    @Override public void onDestroyView(){super.onDestroyView();body=null;}
    private void render() {
        StableViews rows = StableViews.at(body);
        rows.begin();
        PaymentState state = state();

        if (!state.tutor || state.owner.isEmpty()) {
            rows.add("income-access", true,
                    () -> ui.text("Tài khoản hiện chưa có quyền xem thu nhập gia sư.", 15, Ui.MUTED, false),
                    0);
            rows.commit();
            return;
        }

        if (!state.error.isEmpty() || !state.notice.isEmpty() || state.busy) {
            rows.add("feedback", Arrays.asList(state.error, state.notice, state.busy), () -> {
                LinearLayout box = ui.column();
                feedback(box);
                return box;
            }, 0);
        }
        if (tuition()) renderRevenue(rows, state);
        else renderPayouts(rows);
        rows.commit();
    }

    private void renderRevenue(StableViews rows, PaymentState state) {
        ReportPeriod period = state.tutorRevenuePeriod;
        rows.add("payment-history", true, () -> {
            LinearLayout box = ui.column();
            ui.addAction(box, ui.action("Lịch sử thanh toán", R.drawable.ic_file, Ui.OUTLINE,
                    () -> host().show("tutor_payment_history")), 48);
            return box;
        }, ui.dp(12));
        rows.add("revenue-period", period, () -> AdminPeriodFilter.create(ui, period, selected -> {
            state.tutorRevenuePeriod = selected;
            scrollToTop();
            refresh();
        }), ui.dp(12));

        Integer registrations = classes.registrationCount(state.owner, period);
        String note = classes.registrationNote(state.owner);
        rows.add("registrations", Arrays.asList(registrations, note), () -> {
            LinearLayout card = ui.card();
            ui.add(card, ui.text("Lượt đăng ký lớp nhóm", 17, Ui.INK, true));
            if (registrations != null) {
                ui.space(card, 8);
                ui.add(card, ui.text(String.valueOf(registrations), 25, Ui.BLUE, true));
            }
            if (!note.isEmpty()) {
                ui.space(card, 6);
                ui.add(card, ui.text(note, 14, Ui.MUTED, false));
            }
            return card;
        }, ui.dp(12));

        if (state.tutorPaymentsStatus == PaymentState.TutorPaymentsStatus.LOADING) {
            revenueNotice(rows, "Đang tải giao dịch đã thanh toán…");
            return;
        }
        if (state.tutorPaymentsStatus == PaymentState.TutorPaymentsStatus.UNAVAILABLE) {
            revenueNotice(rows, "Chưa tải được doanh thu từ giao dịch.");
            return;
        }

        boolean cached = state.tutorPaymentsStatus == PaymentState.TutorPaymentsStatus.CACHED;
        if (cached) {
            rows.add("revenue-cache", true, () -> ui.text("Đang hiển thị dữ liệu đã lưu.", 13, Ui.MUTED, false),
                    ui.dp(10));
        }
        TutorRevenue revenue = TutorRevenue.forPeriod(state.payments.values(), state.owner, period);
        if (cached && revenue.transactions.isEmpty()) {
            revenueNotice(rows, "Chưa có giao dịch trong dữ liệu đã lưu của kỳ này.");
            return;
        }

        rows.add("revenue-total", Arrays.asList(revenue.collected, revenue.refunded, revenue.transactions.size()),
                () -> revenueTotal(revenue), ui.dp(16));
        rows.add("revenue-heading", true, () -> ui.text("Giao dịch đã thanh toán", 18, Ui.INK, true), ui.dp(10));
        if (revenue.transactions.isEmpty()) {
            revenueNotice(rows, "Chưa có giao dịch đã thanh toán trong kỳ này.");
            return;
        }
        for (TutorRevenue.Transaction transaction : revenue.transactions) {
            rows.add("revenue-payment/" + transaction.payment.id, transaction.payment,
                    () -> transactionCard(transaction), ui.dp(12));
        }
    }

    private void revenueNotice(StableViews rows, String message) {
        rows.add("revenue-notice", message, () -> ui.text(message, 15, Ui.MUTED, false), 0);
    }

    private LinearLayout revenueTotal(TutorRevenue revenue) {
        LinearLayout card = ui.card();
        String label = revenue.refunded > 0 ? "Học phí sau hoàn tiền" : "Học phí đã thu";
        ui.add(card, ui.text(label, 17, Ui.INK, true));
        ui.space(card, 8);
        ui.add(card, ui.text(PaymentState.money(revenue.net()), 25, Ui.BLUE, true));
        ui.space(card, 6);
        ui.add(card, ui.text(revenue.transactions.size() + " giao dịch đã thanh toán", 14, Ui.MUTED, false));
        if (revenue.refunded > 0) {
            ui.space(card, 10);
            fact(card, "Học phí đã thu", PaymentState.money(revenue.collected));
            fact(card, "Đã hoàn tiền", PaymentState.money(revenue.refunded));
        }
        return card;
    }

    private LinearLayout transactionCard(TutorRevenue.Transaction transaction) {
        PaymentState.Row payment = transaction.payment;
        String title = payment.text("title");
        if (title.isEmpty()) title = "Thanh toán học phí";
        LinearLayout card = ui.card();
        LinearLayout top = ui.row();
        ui.weight(top, ui.text(title, 17, Ui.INK, true));
        ui.gap(top, 8);
        top.addView(ui.text("›", 25, Ui.BLUE, false));
        ui.add(card, top);
        ui.space(card, 6);
        String paidDate = transaction.paidAt > 0 ? date(transaction.paidAt) : "Chưa có ngày thanh toán";
        ui.add(card, ui.text(paymentType(payment.text("type")) + " · " + paidDate, 13, Ui.MUTED, false));
        ui.space(card, 8);
        ui.add(card, ui.text(PaymentState.money(transaction.net()), 20, Ui.BLUE, true));
        if (transaction.refunded > 0) {
            ui.space(card, 6);
            fact(card, "Đã hoàn tiền", PaymentState.money(transaction.refunded));
        }
        ui.clickable(card, () -> state().openExisting(payment.id, "tutor_tuition"));
        card.setContentDescription("Xem giao dịch " + title);
        return card;
    }

    private static String paymentType(String type) {
        switch (type) {
            case "LESSON": return "Buổi học riêng";
            case "CONTRACT": return "Hợp đồng";
            case "GROUP": return "Lớp nhóm";
            default: return "Học phí";
        }
    }

    private void renderPayouts(StableViews rows) {
        PaymentState state=state();
        YearMonth month=selectedMonth();
        rows.add("period",month,this::monthSelector,ui.dp(14));
        if(!state.incomeLoaded){
            String message=state.error.isEmpty()?"Đang tải lương tháng…":"Chưa tải được lương tháng.";
            rows.add("salary-loading",message,()->ui.text(message,14,Ui.MUTED,false),0);
            return;
        }
        TutorIncomeReport report=new TutorIncomeReport(state.owner,month.toString(),state.earnings,state.payouts);
        rows.add("totals",Arrays.asList(month,report.total,report.paid,report.waiting,report.sessions),()->{
            LinearLayout card=ui.card(),heading=ui.row();ui.cardSurface(card,Ui.PALE,Ui.BORDER);
            ui.weight(heading,ui.text("Thu nhập đã ghi nhận",14,Ui.MUTED,false));
            heading.addView(ui.pill(report.sessions+" buổi",12,Ui.BLUE,Ui.WHITE));ui.add(card,heading);ui.space(card,12);
            ui.add(card,ui.text(PaymentState.money(report.total),26,Ui.INK,true));ui.space(card,18);ui.line(card);ui.space(card,16);
            LinearLayout stats=ui.row();
            ui.weight(stats,metric("Đã chi trả",report.paid,Ui.GREEN));ui.gap(stats,16);
            ui.weight(stats,metric("Chờ chi trả",report.waiting,Ui.INK));ui.add(card,stats);
            if(report.waiting>0){
                ui.space(card,10);
                fact(card,"Chi trả từ ngày",month.plusMonths(1).atDay(5).format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
            }
            return card;
        },ui.dp(12));
        rows.add("bank",true,()->{
            LinearLayout card=ui.row();ui.pad(card,14,8);ui.surface(card,Ui.WHITE,16,Ui.BORDER);
            card.addView(ui.art(R.drawable.ic_registration_fee,22,22));ui.gap(card,12);
            TextView label=ui.text("Ví nhận lương",14,Ui.INK,true);label.setMinHeight(ui.dp(40));label.setGravity(Gravity.CENTER_VERTICAL);
            ui.weight(card,label);card.addView(ui.icon(R.drawable.ic_right,18,Ui.MUTED));
            ui.clickable(card,()->TutorFinanceFragment.openTab(this,0,"tutor_wallet"));return card;
        },ui.dp(20));
        List<PaymentState.Row> payouts=report.payouts;
        if(!payouts.isEmpty())rows.add("payout-heading",payouts.size(),()->{
            LinearLayout heading=ui.row();ui.weight(heading,ui.text("Chi trả kỳ này",16,Ui.INK,true));
            heading.addView(ui.pill(String.valueOf(payouts.size()),12,Ui.BLUE,Ui.PALE));return heading;
        },ui.dp(12));
        if (payouts.isEmpty()) {
            rows.add("payout-empty", true,
                    () -> ui.text("Chưa có khoản chi trả trong kỳ này.", 15, Ui.MUTED, false), 0);
        }
        for(PaymentState.Row payout:payouts){
            rows.add("payout/"+payout.id,payout,()->{
            LinearLayout card=ui.card(),top=ui.row();boolean completed=TutorWallet.salaryPaid(payout.text("status"));
            ui.weight(top,ui.text(payout.number("session_count")+" buổi học",13,Ui.MUTED,false));
            top.addView(ui.pill(PaymentState.payoutStatus(payout.text("status")),11,completed?Ui.GREEN:Ui.ORANGE,completed?Ui.GREEN_BG:Ui.ORANGE_BG));
            ui.add(card,top);ui.space(card,12);
            LinearLayout amount=ui.row();ui.weight(amount,ui.text(PaymentState.money(payout.number("amount")),20,Ui.INK,true));
            amount.addView(ui.icon(R.drawable.ic_right,18,Ui.BLUE));ui.add(card,amount);
            card.setContentDescription("Xem khoản chi trả "+payout.text("period")+", "+PaymentState.money(payout.number("amount")));
            ui.clickable(card,()->{state().selectedPayout=payout.id;state().origin="tutor_income";host().show("payout_detail");});return card;
            },ui.dp(12));
        }
        rows.add("earnings-heading",true,()->ui.text("Chi tiết từng buổi",16,Ui.INK,true),ui.dp(10));
        if(report.earnings.isEmpty()){
            rows.add("earnings-empty",true,()->ui.text("Chưa có buổi được ghi nhận trong kỳ này.",14,Ui.MUTED,false),0);
        }
        for(PaymentState.Row earning:report.earnings){
            String paymentId=earning.text("payment_id");
            boolean hasPayment=state.payments.containsKey(paymentId);
            rows.add("earning/"+earning.id,Arrays.asList(earning,hasPayment),()->{
                LinearLayout card=ui.card();
                String title=earning.text("title");
                ui.add(card,ui.text(title.isEmpty()?"Buổi học":title,15,Ui.INK,true));
                ui.space(card,6);
                fact(card,"Buổi "+earning.number("session_number"),PaymentState.money(earning.number("amount")));
                if(earning.time("created_at")>0)ui.add(card,ui.text(date(earning.time("created_at")),12,Ui.MUTED,false));
                if(hasPayment)ui.clickable(card,()->state.openExisting(paymentId,"tutor_income"));
                return card;
            },ui.dp(10));
        }
    }

    private LinearLayout metric(String label,long amount,int color){
        LinearLayout box=ui.column();ui.add(box,ui.text(label,12,Ui.MUTED,false));ui.space(box,6);
        ui.add(box,ui.text(PaymentState.money(amount),16,color,true));return box;
    }
    private YearMonth selectedMonth(){
        try{return YearMonth.parse(state().incomePeriod);}catch(java.time.format.DateTimeParseException e){return YearMonth.now(ZoneId.of("Asia/Ho_Chi_Minh"));}
    }
    private View monthSelector(){
        LinearLayout bar=ui.row();ui.surface(bar,Ui.WHITE,16,Ui.BORDER);
        bar.addView(ui.iconButton(R.drawable.ic_back,Ui.BLUE,"Tháng trước",()->selectMonth(selectedMonth().minusMonths(1))));
        TextView month=ui.link("Tháng "+selectedMonth().format(DateTimeFormatter.ofPattern("MM/yyyy")),15,this::chooseMonth);
        month.setGravity(Gravity.CENTER);month.setMinHeight(ui.dp(48));ui.weight(bar,month);
        bar.addView(ui.iconButton(R.drawable.ic_right,Ui.BLUE,"Tháng sau",()->selectMonth(selectedMonth().plusMonths(1))));return bar;
    }
    private void selectMonth(YearMonth month){state().incomePeriod=month.toString();state().changed();}
    private void chooseMonth(){
        TreeSet<YearMonth> months=new TreeSet<>(Collections.reverseOrder());months.add(selectedMonth());
        YearMonth current=YearMonth.now(ZoneId.of("Asia/Ho_Chi_Minh"));
        for(int i=0;i<12;i++)months.add(current.minusMonths(i));
        for(PaymentState.Row earning:state().earnings.values())addMonth(months,earning);
        for(PaymentState.Row payout:state().payouts.values())addMonth(months,payout);
        List<YearMonth> choices=new ArrayList<>(months);String[] labels=new String[choices.size()];
        for(int i=0;i<choices.size();i++)labels[i]="Tháng "+choices.get(i).format(DateTimeFormatter.ofPattern("MM/yyyy"));
        ui.dialog().setTitle("Chọn tháng").setSingleChoiceItems(labels,choices.indexOf(selectedMonth()),(dialog,which)->{
            selectMonth(choices.get(which));dialog.dismiss();
        }).setNegativeButton("Đóng",null).show();
    }
    private void addMonth(TreeSet<YearMonth> months,PaymentState.Row row){
        if(!row.text("tutor_id").equals(state().owner))return;
        try{months.add(YearMonth.parse(row.text("period")));}catch(java.time.format.DateTimeParseException ignored){}
    }
}

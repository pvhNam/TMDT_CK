package com.example.tmdt.ui.payments;

import android.view.View;
import android.util.TypedValue;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.example.tmdt.PaymentState;
import com.example.tmdt.R;
import com.example.tmdt.TutorWallet;
import com.example.tmdt.ui.common.StableViews;
import com.example.tmdt.ui.common.Ui;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

public final class TutorWalletFragment extends PaymentScreen {
    private LinearLayout body;
    @Override protected View build(){LinearLayout root=root("Ví gia sư");body=ui.page(root);render();return root;}
    @Override protected boolean updateContent(){if(body==null)return false;render();return true;}
    private void render(){
        StableViews rows=StableViews.at(body);rows.begin();
        if(!state().tutor||state().admin){rows.add("access",true,()->ui.text("Ví dành cho tài khoản gia sư.",14,Ui.MUTED,false),0);rows.commit();return;}
        if(!state().error.isEmpty()||!state().notice.isEmpty()||state().busy)rows.add("feedback",Arrays.asList(state().error,state().notice,state().busy),()->{LinearLayout box=ui.column();feedback(box);return box;},0);
        PaymentState.Row wallet=state().wallet();
        String balanceStatus=state().walletLoaded?"":state().error.isEmpty()?"Đang tải số dư…":"Chưa tải được số dư";
        rows.add("balance",Arrays.asList(wallet,balanceStatus,state().busy),()->balanceCard(wallet,balanceStatus),ui.dp(12));
        rows.add("bank",state().bank,()->{
            LinearLayout card=ui.row();ui.pad(card,14,10);ui.surface(card,Ui.WHITE,16,Ui.BORDER);card.addView(ui.icon(R.drawable.ic_wallet,22,Ui.BLUE));ui.gap(card,12);
            LinearLayout copy=ui.column();ui.add(copy,ui.text("Ngân hàng nhận tiền",14,Ui.INK,true));
            String number=String.valueOf(state().bank.getOrDefault("account_number",""));String label=number.isEmpty()?"Thêm tài khoản ngân hàng":state().bank.getOrDefault("bank_name","")+" · •••• "+number.substring(Math.max(0,number.length()-4));
            ui.space(copy,5);ui.add(copy,ui.text(label,12,Ui.MUTED,false));ui.weight(card,copy);card.addView(ui.icon(R.drawable.ic_right,18,Ui.MUTED));
            ui.clickable(card,()->{state().bankOrigin="tutor_wallet";host().show("payout_bank");});return card;
        },ui.dp(12));
        rows.add("salary",true,()->{
            LinearLayout card=ui.row();ui.pad(card,14,12);ui.surface(card,Ui.WHITE,16,Ui.BORDER);
            card.addView(ui.art(R.drawable.ic_registration_calendar,22,22));ui.gap(card,12);
            ui.weight(card,ui.text("Xem bảng lương tháng",14,Ui.INK,true));
            card.addView(ui.icon(R.drawable.ic_right,18,Ui.MUTED));
            ui.clickable(card,()->TutorFinanceFragment.openTab(this,1,"tutor_income"));return card;
        },ui.dp(20));
        rows.add("history-title",true,()->ui.text("Lịch sử ví",17,Ui.INK,true),ui.dp(10));
        rows.add("filters",state().walletFilter,()->{
            LinearLayout box=ui.column();ui.tabs(box,new String[]{"Tất cả","Nhận lương","Rút tiền"},state().walletFilter,index->{state().walletFilter=index;state().changed();});return box;
        },ui.dp(14));
        List<Entry> entries=new ArrayList<>();
        if(state().walletFilter!=2)for(PaymentState.Row payout:state().payouts.values())if(state().owner.equals(payout.text("tutor_id"))&&"CREDITED".equals(payout.text("status")))entries.add(new Entry(payout,true));
        if(state().walletFilter!=1)for(PaymentState.Row withdrawal:state().withdrawals.values())if(state().owner.equals(withdrawal.text("tutor_id")))entries.add(new Entry(withdrawal,false));
        entries.sort(Comparator.comparingLong(Entry::time).reversed());
        for(Entry entry:entries)rows.add((entry.salary?"salary/":"withdrawal/")+entry.row.id,entry.row,()->entry(entry),ui.dp(10));
        if(entries.isEmpty())rows.add("empty",Arrays.asList(state().walletFilter,state().walletLoaded),()->
                ui.text(state().walletLoaded?"Chưa có giao dịch trong mục này.":"Chưa có dữ liệu để hiển thị.",14,Ui.MUTED,false),0);
        rows.commit();
    }

    private View balanceCard(PaymentState.Row wallet,String balanceStatus){
        LinearLayout card=ui.card(),top=ui.row();
        ui.cardSurface(card,Ui.PALE,Ui.BORDER);
        top.addView(ui.art(R.drawable.ic_registration_fee,24,24));ui.gap(top,10);
        ui.weight(top,ui.text("Số dư khả dụng",15,Ui.INK,true));ui.add(card,top);ui.space(card,12);
        long available=TutorWallet.available(wallet);
        if(!balanceStatus.isEmpty()){
            ui.add(card,ui.text(balanceStatus,15,Ui.MUTED,false));
            return card;
        }
        ui.add(card,amount(available,30,Ui.INK));ui.space(card,14);
        boolean enabled=available>=TutorWallet.MIN_WITHDRAWAL&&!state().busy;
        ui.addAction(card,ui.action("Rút tiền",0,enabled?Ui.PRIMARY:Ui.DISABLED,enabled?state()::beginWithdrawal:null),48);
        if(available<TutorWallet.MIN_WITHDRAWAL){
            ui.space(card,8);
            ui.add(card,ui.text("Tối thiểu "+PaymentState.money(TutorWallet.MIN_WITHDRAWAL)+" mỗi lần rút",12,Ui.MUTED,false));
        }
        ui.space(card,14);ui.line(card);ui.space(card,10);
        fact(card,"Lương đã vào ví",PaymentState.money(wallet==null?0:wallet.number("total_credited")));
        fact(card,"Đã rút từ ví",PaymentState.money(wallet==null?0:wallet.number("total_withdrawn")));
        long reserved=TutorWallet.reserved(wallet);
        if(reserved>0)fact(card,"Đang giữ để rút",PaymentState.money(reserved));
        return card;
    }

    private TextView amount(long value,int size,int color){
        TextView text=ui.text(PaymentState.money(value),size,color,true);
        text.setMaxLines(1);
        text.setAutoSizeTextTypeUniformWithConfiguration(15,size,1,TypedValue.COMPLEX_UNIT_SP);
        return text;
    }

    private View entry(Entry entry){
        PaymentState.Row row=entry.row;LinearLayout card=ui.card(),top=ui.row();
        String code=row.text("status");
        boolean complete=entry.salary||"PAID".equals(code),holding=!entry.salary&&TutorWallet.withdrawing(code);
        ui.weight(top,ui.text(entry.salary?"Lương kỳ "+row.text("period"):"Rút tiền",15,Ui.INK,true));
        top.addView(ui.icon(R.drawable.ic_right,17,Ui.MUTED));ui.add(card,top);ui.space(card,8);
        String prefix=entry.salary?"+ ":complete?"− ":"";
        ui.add(card,ui.text(prefix+PaymentState.money(row.number("amount")),20,entry.salary?Ui.GREEN:Ui.INK,true));
        ui.space(card,8);
        String status=entry.salary?"Đã vào ví":TutorWallet.withdrawalStatus(code);
        if(!entry.salary&&row.flag("is_sandbox")&&complete)status="Rút ví · TEST";
        card.addView(ui.pill(status,12,complete?Ui.GREEN:holding?Ui.ORANGE:Ui.MUTED,
                complete?Ui.GREEN_BG:holding?Ui.ORANGE_BG:Ui.PALE));
        if(entry.time()>0){ui.space(card,6);ui.add(card,ui.text(date(entry.time()),12,Ui.MUTED,false));}
        ui.clickable(card,()->{
            if(entry.salary){state().selectedPayout=row.id;state().origin="tutor_wallet";host().show("payout_detail");}
            else state().openWithdrawal(row.id,"tutor_wallet");
        });return card;
    }
    private static final class Entry {
        final PaymentState.Row row;final boolean salary;
        Entry(PaymentState.Row row,boolean salary){this.row=row;this.salary=salary;}
        long time(){
            long credited=salary?row.time("credited_at"):0;
            return credited>0?credited:row.time("created_at");
        }
    }
    @Override public void onDestroyView(){super.onDestroyView();body=null;}
}

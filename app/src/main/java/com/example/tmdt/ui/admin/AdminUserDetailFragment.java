package com.example.tmdt.ui.admin;

import android.view.View;
import android.widget.LinearLayout;
import com.example.tmdt.*;
import com.example.tmdt.ui.common.Ui;
import com.example.tmdt.ui.common.StableViews;
import java.util.Arrays;
import java.util.List;

public final class AdminUserDetailFragment extends AdminScreen {
    private LinearLayout body;
    @Override protected View build(){LinearLayout root=root("Chi tiết tài khoản");body=ui.page(root);render();return root;}
    @Override protected boolean updateContent(){if(body==null)return false;render();return true;}
    private void render(){
        StableViews rows=StableViews.at(body);rows.begin();if(!feedback(rows)){rows.commit();return;}
        final PaymentState.Row r=person(state().selectedUser);
        if(r==null){rows.add("empty",state().loadingUsers,()->ui.text(state().loadingUsers?"Đang tải tài khoản…":"Hãy chọn tài khoản từ danh sách.",15,Ui.MUTED,false),0);rows.commit();return;}
        boolean tutor=r.flag("la_gia_su")||state().tutorProfiles.containsKey(r.id)||state().agreements.containsKey(r.id);
        boolean banned="BANNED".equals(r.text("trang_thai"));
        rows.add("identity",Arrays.asList(r,tutor),()->identity(r,tutor,banned),ui.dp(20));
        rows.add("profile",r,()->contact(r),ui.dp(20));
        if(tutor)rows.add("contracts",r.id,()->{
            LinearLayout box=ui.column(),card=menuGroup(box,"Hợp đồng");
            menuItem(card,R.drawable.ic_file,"Hợp đồng giảng dạy","",()->{
                state().contractTab=0;
                state().selectTutor(r.id);
                open("admin_contracts");
            });
            menuItem(card,R.drawable.ic_ex_shield,"Hợp đồng với hệ thống","",()->agreement(r.id));
            return box;
        },ui.dp(20));
        else {
            List<PaymentState.Row> contracts=state().contractsFor(r.id);int signed=0;for(PaymentState.Row c:contracts)if(state().signedContract(c))signed++;
            final int signedCount=signed;rows.add("contracts-heading",Arrays.asList(signed,contracts.size()),()->ui.text("Hợp đồng · "+signedCount+" / "+contracts.size()+" đã ký",16,Ui.INK,true),ui.dp(12));
            for(PaymentState.Row c:contracts)rows.add("contract/"+c.id,c,()->{LinearLayout box=ui.column();contractCard(box,c);return box;},0);
            if(state().moreContracts)rows.add("more-contracts",state().loadingContracts,()->{LinearLayout box=ui.column();action(box,"Tải thêm hợp đồng",Ui.OUTLINE,()->state().moreContracts());return box;},0);
        }
        if(tutor){
            long earned=0,paid=0;for(PaymentState.Row e:money().earnings.values())if(r.id.equals(e.text("tutor_id")))earned+=e.number("amount");
            for(PaymentState.Row p:money().payouts.values())if(r.id.equals(p.text("tutor_id"))&&TutorWallet.salaryPaid(p.text("status")))paid+=p.number("amount");
            final long totalEarned=earned,totalPaid=paid;
            rows.add("income",Arrays.asList(r.id,r.text("ho_ten"),earned,paid,money().incomeLoaded,money().incomeError()),()->{
                LinearLayout card=ui.card();
                ui.add(card,ui.text("Tổng thu nhập",15,Ui.INK,true));
                ui.space(card,10);
                if(money().incomeLoaded){
                    ui.add(card,ui.text(PaymentState.money(totalEarned),24,Ui.INK,true));
                    ui.space(card,14);
                    LinearLayout stats=ui.row();
                    ui.weight(stats,metric("Đã trả",totalPaid,Ui.GREEN));
                    ui.gap(stats,12);
                    ui.weight(stats,metric("Chưa trả",Math.max(0,totalEarned-totalPaid),Ui.ORANGE));
                    ui.add(card,stats);
                }else{
                    String message=money().incomeError().isEmpty()?"Đang tải thu nhập…":money().incomeError();
                    ui.add(card,ui.text(message,14,Ui.MUTED,false));
                }
                ui.space(card,8);
                ui.add(card,ui.link("Xem thu nhập theo tháng",14,()->income(r.id,r.text("ho_ten"))));
                return card;
            },ui.dp(20));
        }
        if(!"ADMIN".equals(r.text("vai_tro")))rows.add("status-action",Arrays.asList(r,state().busy),()->{
            LinearLayout box=ui.column();
            ui.section(box,"Quản lý tài khoản",16);
            ui.space(box,10);
            action(box,banned?"Mở khóa tài khoản":"Khóa tài khoản",banned?Ui.OUTLINE:Ui.DANGER,()->ban(r));
            return box;
        },0);
        rows.commit();
    }
    private View identity(PaymentState.Row user,boolean tutor,boolean banned){
        LinearLayout card=ui.card();
        ui.cardSurface(card,Ui.PALE,Ui.BORDER);
        LinearLayout row=ui.row(),info=ui.column();
        String name=user.text("ho_ten");
        row.addView(ui.avatar(user.id,name,64));
        ui.gap(row,14);
        ui.add(info,ui.text(name.isEmpty()?getString(R.string.not_updated):name,21,Ui.INK,true));
        ui.space(info,5);
        String role=tutor&&!"ADMIN".equals(user.text("vai_tro"))?"Gia sư":AdminState.role(user);
        ui.add(info,ui.text(role,14,Ui.MUTED,false));
        ui.space(info,8);
        info.addView(ui.pill(banned?"Đã khóa":"Đang hoạt động",12,banned?Ui.RED:Ui.GREEN,banned?0xFFFFE9EC:Ui.GREEN_BG));
        ui.weight(row,info);
        ui.add(card,row);
        return card;
    }
    private View contact(PaymentState.Row user){
        LinearLayout box=ui.column(),card=ui.card();
        ui.section(box,"Thông tin liên hệ",16);
        ui.space(box,10);
        detailField(card,"Email",user.text("email"));
        detailField(card,"Số điện thoại",user.text("so_dien_thoai"));
        detailField(card,"Địa chỉ",user.text("dia_chi"));
        ui.add(box,card);
        String level=user.text("cap_hoc"),grade=user.text("lop");
        if(!level.isEmpty()||!grade.isEmpty()){
            ui.space(box,16);
            LinearLayout study=ui.card();
            detailField(study,"Cấp học / lớp",level.isEmpty()?grade:grade.isEmpty()?level:level+" · "+grade);
            ui.add(box,study);
        }
        return box;
    }
    @Override public void onDestroyView(){super.onDestroyView();body=null;}
}

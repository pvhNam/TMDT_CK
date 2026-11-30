package com.example.tmdt.ui.payments;

import android.content.Intent;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.example.tmdt.Contract;
import com.example.tmdt.GroupClass;
import com.example.tmdt.Lesson;
import com.example.tmdt.PaymentState;
import com.example.tmdt.R;
import com.example.tmdt.ui.common.Ui;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

public final class PaymentDetailFragment extends PaymentScreen {
    /** Colors of the app logo. */
    private static final int LOGO_NAVY=0xFF0E3165,LOGO_ORANGE=0xFFF96C41;
    private boolean allSessions;
    @Override public void onCreate(android.os.Bundle saved){super.onCreate(saved);if(saved!=null)allSessions=saved.getBoolean("all_sessions");}
    @Override public void onSaveInstanceState(android.os.Bundle out){super.onSaveInstanceState(out);out.putBoolean("all_sessions",allSessions);}
    private final androidx.activity.result.ActivityResultLauncher<Intent> vnpay=registerForActivityResult(new androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult(),result->{
        Intent data=result.getData();
        if(result.getResultCode()==android.app.Activity.RESULT_OK&&data!=null){
            String id=data.getStringExtra(VnpayPaymentActivity.PAYMENT),url=data.getStringExtra(VnpayPaymentActivity.CALLBACK);
            if(id!=null&&url!=null)state().returned(id,url);
        }else if(data!=null&&data.hasExtra(VnpayPaymentActivity.ERROR)){state().error=data.getStringExtra(VnpayPaymentActivity.ERROR);state().changed();}
        else{state().notice="Đã đóng VNPay. Chưa có kết quả xác nhận thanh toán.";state().changed();}
    });
    @Override public void onViewCreated(@androidx.annotation.NonNull View view,@androidx.annotation.Nullable android.os.Bundle saved){
        super.onViewCreated(view,saved);
        host().exchange.contracts.changes().observe(getViewLifecycleOwner(),ignored->refreshData());
    }
    @Override protected Object dataSnapshot(){
        return Arrays.asList(super.dataSnapshot(),com.example.tmdt.ui.common.RenderSnapshot.of(host().exchange.contracts.contracts()),state().paymentsLoaded());
    }
    @Override protected View build(){
        LinearLayout root=root("Chi tiết thanh toán"),body=ui.page(root);feedback(body);
        PaymentState.Row order=state().current(),payment=order==null?preview():order;
        if(payment==null){
            if(!state().requestedStudent.equals(state().owner))ui.add(body,ui.text("Chưa có giao dịch.",14,Ui.MUTED,false));
            else ui.add(body,ui.text("Đang tải giao dịch…",15,Ui.MUTED,false));
            return root;
        }
        String status=payment.text("status");boolean student=payment.text("student_id").equals(state().owner),teacher=payment.text("tutor_id").equals(state().owner);
        ui.add(body,hero(payment,order!=null?statusPill(status):state().paymentsLoaded()?ui.pill("Chưa thanh toán",12,Ui.ORANGE,Ui.ORANGE_BG):null));ui.space(body,12);
        LinearLayout info=ui.table();
        if(!payment.text("tutor_name").isEmpty()){
            LinearLayout tutor=ui.row(),name=ui.column();tutor.setPadding(0,ui.dp(10),0,ui.dp(10));
            tutor.addView(ui.avatar(payment.text("tutor_id"),payment.text("tutor_name"),46));ui.gap(tutor,12);
            ui.add(name,ui.text("Gia sư",13,Ui.MUTED,false));ui.space(name,3);ui.add(name,ui.text(payment.text("tutor_name"),16,Ui.INK,true));
            ui.weight(tutor,name);ui.add(info,tutor);
        }
        if(order!=null)detail(info,R.drawable.ic_file,"Mã đơn",String.valueOf(payment.number("order_code")));
        detail(info,R.drawable.ic_wallet,"Phương thức","VNPay");
        detail(info,R.drawable.ic_calendar,"Số buổi",payment.number("session_count")+" buổi");
        if(payment.number("received_amount")>0&&payment.number("received_amount")!=payment.number("amount"))detail(info,R.drawable.ic_coin,"Đã nhận",PaymentState.money(payment.number("received_amount")));
        if(payment.time("paid_at")>0)detail(info,R.drawable.ic_clock,"Thanh toán lúc",date(payment.time("paid_at")));
        if(payment.number("refund_total")>0)detail(info,R.drawable.ic_coin,"Đã hoàn",PaymentState.money(payment.number("refund_total")));
        ui.add(body,info);ui.space(body,16);
        if(payment.flag("needs_review")){ui.add(body,ui.note(R.drawable.ic_info,payment.text("review_reason"),Ui.ORANGE_BG,Ui.ORANGE,Ui.INK));ui.space(body,12);}
        if(student&&(order==null||Arrays.asList("CREATING","WAITING","ERROR","EXPIRED","CANCELLED","FAILED").contains(status)))action(body,"Thanh toán qua VNPay",Ui.PRIMARY,()->state().checkout(this::openCheckout));
        if(order!=null)action(body,"Kiểm tra thanh toán",Ui.OUTLINE,()->state().refresh());
        ui.space(body,10);LinearLayout heading=ui.row();ui.weight(heading,ui.text("Các buổi trong khóa",18,Ui.INK,true));
        int completed=0;for(PaymentState.Row row:state().sessions.values())if("COMPLETED".equals(row.text("status")))completed++;
        heading.addView(ui.pill(completed+" / "+payment.number("session_count"),13,Ui.WHITE,Ui.BLUE));ui.add(body,heading);ui.space(body,10);
        LinearLayout progress=ui.row();ui.surface(progress,Ui.BORDER,3,0);progress.setWeightSum(Math.max(1,payment.number("session_count")));
        if(completed>0){View done=new View(requireContext());ui.surface(done,Ui.GREEN,3,0);progress.addView(done,new LinearLayout.LayoutParams(0,-1,completed));}
        body.addView(progress,ui.lp(-1,6));ui.space(body,12);
        long shown=allSessions?payment.number("session_count"):Math.min(4,payment.number("session_count"));
        for(int n=1;n<=shown;n++){
            final int number=n;PaymentState.Row session=state().sessions.get(String.valueOf(n));String sessionStatus=session==null?"":session.text("status");
            boolean done="COMPLETED".equals(sessionStatus);
            LinearLayout card=ui.card(),row=ui.row(),label=ui.column();ui.pad(card,12,10);
            TextView badge=ui.text(String.valueOf(n),15,done?Ui.GREEN:Ui.BLUE,true);badge.setGravity(Gravity.CENTER);ui.surface(badge,done?Ui.GREEN_BG:Ui.PALE,19,0);
            row.addView(badge,ui.lp(38,38));ui.gap(row,12);ui.add(label,ui.text("Buổi "+n,16,Ui.INK,true));
            String when=host().classroom.sessionTime(payment,n);
            if(!when.isEmpty()){ui.space(label,3);ui.add(label,ui.text(when,13,Ui.MUTED,false));}
            ui.weight(row,label);ui.gap(row,8);
            row.addView(session==null?ui.pill("Chưa hoàn thành",12,Ui.MUTED,Ui.PALE):statusPill(sessionStatus));ui.add(card,row);
            if("PAID".equals(status)){
                if(teacher&&session==null){ui.space(card,12);action(card,"Báo đã hoàn thành buổi "+n,Ui.OUTLINE,()->ui.dialog().setTitle("Xác nhận đã dạy")
                        .setMessage("Xác nhận đã hoàn thành buổi "+number+"?")
                        .setNegativeButton("Đóng",null).setPositiveButton("Đã dạy",(d,w)->state().session(number,"propose","")).show());
                }
                if(student&&"PROPOSED".equals(sessionStatus)){
                    ui.space(card,12);
                    action(card,"Xác nhận đã học buổi "+n,Ui.PRIMARY,()->ui.dialog().setTitle("Xác nhận hoàn thành")
                            .setMessage("Xác nhận đã học buổi "+number+"?")
                            .setNegativeButton("Đóng",null).setPositiveButton("Xác nhận",(d,w)->state().session(number,"confirm","")).show());
                    action(card,"Báo vấn đề",Ui.OUTLINE,()->prompt("Phản ánh buổi "+number,"Mô tả vấn đề",reason->state().session(number,"dispute",reason)));
                }
            }
            if(session!=null&&"DISPUTED".equals(sessionStatus)){
                ui.space(card,10);ui.add(card,ui.text(session.text("reason"),14,Ui.RED,false));
                if(state().admin)action(card,"Mở lại xác nhận sau đối soát",Ui.OUTLINE,()->prompt("Ghi chú xử lý phản ánh","Kết quả đã trao đổi với hai bên",reason->state().session(number,"reopen",reason)));
            }
            ui.add(body,card);ui.space(body,8);
        }
        if(payment.number("session_count")>4)action(body,allSessions?"Thu gọn danh sách buổi":"Xem tất cả "+payment.number("session_count")+" buổi",Ui.OUTLINE,()->{allSessions=!allSessions;refresh();});
        if((student||state().admin)&&Arrays.asList("PAID","PAID_REVIEW","CLOSED_REFUNDED").contains(status)){
            ui.space(body,8);action(body,"Yêu cầu hoàn học phí chưa sử dụng",Ui.OUTLINE,()->prompt("Yêu cầu hoàn tiền","Lý do dừng khóa hoặc cần hoàn tiền",state()::refund));
        }
        return root;
    }
    /** What the order will contain, for display only: the payment itself is created when the student pays. */
    private PaymentState.Row preview(){
        String type=state().requestedType,source=state().requestedSource,student=state().requestedStudent;
        if("LESSON".equals(type)){
            Lesson lesson=classroom.store.lesson(source);
            return lesson==null?null:preview(lesson.title,lesson.tutorId,lesson.tutorName,lesson.price,1);
        }
        if("CONTRACT".equals(type)){
            Contract contract=host().exchange.contracts.contract(source);
            return contract==null?null:preview(contract.subject,contract.tutorId,contract.tutorName,contract.total(),contract.sessions);
        }
        GroupClass item="GROUP".equals(type)&&source.endsWith("_"+student)?classroom.store.groupClass(source.substring(0,source.length()-student.length()-1)):null;
        return item==null?null:preview(item.title,item.tutorId,item.tutorName,(long)item.price*(item.perSession?item.sessions:1),item.sessions);
    }
    private PaymentState.Row preview(String title,String tutorId,String tutorName,long amount,int sessions){
        Map<String,Object> data=new HashMap<>();
        data.put("type",state().requestedType);data.put("source_id",state().requestedSource);data.put("student_id",state().requestedStudent);
        data.put("title",title);data.put("tutor_id",tutorId);data.put("tutor_name",tutorName);data.put("amount",amount);data.put("session_count",sessions);
        return new PaymentState.Row(state().selected,data);
    }
    private View hero(PaymentState.Row payment,TextView status){
        GradientDrawable fill=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{LOGO_NAVY,Ui.BLUE});
        fill.setCornerRadius(getResources().getDimension(R.dimen.soft_card_radius));
        Drawable mark=requireContext().getDrawable(R.mipmap.ic_launcher_foreground).mutate();mark.setTint(Ui.WHITE);mark.setAlpha(30);
        LayerDrawable background=new LayerDrawable(new Drawable[]{fill,mark});
        background.setLayerSize(1,ui.dp(290),ui.dp(290));background.setLayerGravity(1,Gravity.END|Gravity.BOTTOM);
        background.setLayerInsetRight(1,-ui.dp(80));background.setLayerInsetBottom(1,-ui.dp(80));
        LinearLayout card=ui.column(),brand=ui.row(),name=ui.column();
        card.setBackground(background);card.setClipToOutline(true);ui.pad(card,18,18);
        brand.addView(logo(),ui.lp(52,52));ui.gap(brand,12);
        ui.add(name,ui.text(getString(R.string.app_name),18,Ui.WHITE,true));ui.space(name,3);
        ui.add(name,ui.text("Thanh toán học phí",13,0xD9FFFFFF,false));ui.weight(brand,name);ui.add(card,brand);ui.space(card,18);
        ui.add(card,ui.text(payment.text("title").isEmpty()?"Học phí":payment.text("title"),20,Ui.WHITE,true));ui.space(card,10);
        View accent=new View(requireContext());ui.surface(accent,LOGO_ORANGE,2,0);card.addView(accent,ui.lp(40,4));ui.space(card,16);
        ui.add(card,ui.text("Tổng học phí",13,0xD9FFFFFF,false));ui.space(card,4);
        ui.add(card,ui.text(PaymentState.money(payment.number("amount")),32,Ui.WHITE,true));
        if(status!=null){ui.space(card,12);card.addView(status,ui.lp(-2,-2));}
        return card;
    }
    /** The launcher logo on its own white tile, so it stays readable in dark mode too. */
    private ImageView logo(){
        ImageView view=ui.art(0,52,52);int bleed=-ui.dp(11);
        LayerDrawable image=new LayerDrawable(new Drawable[]{new ColorDrawable(Ui.WHITE),requireContext().getDrawable(R.mipmap.ic_launcher_foreground)});
        image.setLayerInset(1,bleed,bleed,bleed,bleed);
        view.setScaleType(ImageView.ScaleType.FIT_XY);view.setImageDrawable(image);
        ui.surface(view,Ui.WHITE,16,0);view.setClipToOutline(true);return view;
    }
    private void detail(LinearLayout info,int icon,String label,String value){ui.tableRow(info,ui.icon(icon,20,Ui.BLUE),label,value);}
    private void openCheckout(String value){
        if(state().sandbox()){
            vnpay.launch(new Intent(requireContext(),VnpayPaymentActivity.class).putExtra(VnpayPaymentActivity.PAYMENT,state().selected).putExtra(VnpayPaymentActivity.URL,value));return;
        }
        try{Uri uri=Uri.parse(value);boolean valid=("sandbox.vnpayment.vn".equals(uri.getHost())&&"/paymentv2/vpcpay.html".equals(uri.getPath()))||("pay.vnpay.vn".equals(uri.getHost())&&"/vpcpay.html".equals(uri.getPath()));
            if(!"https".equals(uri.getScheme())||!valid||uri.getUserInfo()!=null||(uri.getPort()!=-1&&uri.getPort()!=443)||uri.getFragment()!=null)throw new IllegalArgumentException();startActivity(new Intent(Intent.ACTION_VIEW,uri));}
        catch(Exception e){state().error="Chưa mở được trang VNPay. Vui lòng thử lại.";state().changed();}
    }
}

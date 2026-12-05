package com.example.tmdt;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.Menu;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.example.tmdt.ui.booking.BookingFragment;
import com.example.tmdt.ui.booking.TrialFragment;
import com.example.tmdt.ui.common.Ui;
import com.example.tmdt.ui.groupclass.ClassFullFragment;
import com.example.tmdt.ui.groupclass.GroupSearchFragment;
import com.example.tmdt.ui.groupclass.JoinClassFragment;
import com.example.tmdt.ui.home.TutorDetailsDialog;
import com.example.tmdt.ui.schedule.CancelLessonFragment;
import com.example.tmdt.ui.schedule.ConfirmLessonFragment;
import com.example.tmdt.ui.schedule.LessonDetailFragment;
import com.example.tmdt.ui.schedule.RescheduleFragment;
import com.example.tmdt.ui.tutor.OpenClassFragment;
import com.example.tmdt.ui.tutor.OpenedClassesFragment;
import com.example.tmdt.ui.tutor.ReviewRegistrationsFragment;
import com.example.tmdt.ui.tutor.TeachingScheduleFragment;
import com.example.tmdt.ui.tutor.TutorHomeFragment;
import com.google.android.material.snackbar.Snackbar;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Lessons and group classes (member 3): the state shared by their screens, their destinations and
 * their back navigation. MainActivity only forwards to this class, so the two features stay apart.
 */
public final class Classroom {
    private static final Set<String> PRIVATE = new HashSet<>(Arrays.asList("schedule","booking","trial","lesson","confirm","cancel",
            "reschedule","join","registrations","registration","tutorHome","teaching","classes","openClass","review","cancelClass","matches"));
    private static final Set<String> TUTOR = new HashSet<>(Arrays.asList("tutorHome","teaching","classes","openClass","review","cancelClass","matches"));
    /** Screens without text fields, rebuilt as soon as Firestore sends new data. */
    private static final Set<String> LIVE = new HashSet<>(Arrays.asList("schedule","lesson","reschedule","groups","full","registrations","registration",
            "tutorHome","teaching","classes","review","matches"));
    private final MainActivity host;
    private final SharedPreferences preferences;
    private final ClassroomCloud cloud;
    public final Ui ui;
    public final Store store;
    public final List<Lesson> lessons;
    private boolean tutorView;
    private String modeOwner="";
    public String tutorKey, lessonId="", classId="";
    public String tutorProfileId;
    public String tutorProfileOrigin="home";
    public int scheduleTab, classTab, registrationFilter;
    /** Where the registration history was opened from (class search or schedule), so back returns there. */
    private String registrationsOrigin="groups";
    /** Where "Đặt lịch học" was opened from, so back returns there. */
    private String bookingOrigin="home";
    /** Booking form kept while the trial screen is open or the activity is recreated. */
    public Bundle bookingDraft;
    /** Set by "Tìm lớp tương tự" so the class search opens with matching filters. */
    public String similarSubject;
    /** Day and view (week or month) shown on the tutor's teaching schedule. */
    public LocalDate teachingDay=LocalDate.now();
    public boolean teachingMonth;
    /** Group of students the next new class is filled in for, set by "Gợi ý ghép nhóm". */
    public GroupMatch.Group classDraft;
    /** Where the open class form was opened from, so back returns there. */
    private String openClassOrigin="classes";
    /** Where a class was opened from to view or join it: the home screen or the class search. */
    private String classOrigin="groups";

    Classroom(MainActivity host,Bundle state){
        this.host=host;ui=new Ui(host);
        preferences=host.getSharedPreferences("tutor_demo",Context.MODE_PRIVATE);
        cloud=new ViewModelProvider(host).get(ClassroomCloud.class);
        store=cloud.store;lessons=store.lessons;
        modeOwner=host.account.signedIn()?host.account.uid():"";
        tutorView=!modeOwner.isEmpty()&&preferences.getBoolean("tutor_mode_"+modeOwner,false);
        if(state!=null){
            tutorKey=state.getString("tutor");scheduleTab=state.getInt("tab",0);classTab=state.getInt("classTab",0);
            lessonId=state.getString("lesson","");classId=state.getString("class","");
            bookingOrigin=state.getString("bookingOrigin","home");bookingDraft=state.getBundle("booking");
            tutorProfileId=state.getString("tutorProfileId",null);
            tutorProfileOrigin=state.getString("tutorProfileOrigin","home");
            registrationsOrigin=state.getString("registrationsOrigin","groups");registrationFilter=state.getInt("registrationFilter",0);
            openClassOrigin=state.getString("openClassOrigin","classes");
            classOrigin=state.getString("classOrigin","groups");
        }
        cloud.user(host.account.signedIn()?host.account.uid():"");
        cloud.changes().observe(host,ignored->changed());
    }
    void save(Bundle out){
        out.putString("tutor",tutorKey);out.putInt("tab",scheduleTab);out.putInt("classTab",classTab);
        out.putString("lesson",lessonId);out.putString("class",classId);out.putString("bookingOrigin",bookingOrigin);
        out.putString("tutorProfileId",tutorProfileId);
        out.putString("tutorProfileOrigin",tutorProfileOrigin);
        out.putString("registrationsOrigin",registrationsOrigin);out.putInt("registrationFilter",registrationFilter);
        out.putString("openClassOrigin",openClassOrigin);
        out.putString("classOrigin",classOrigin);
        if(bookingDraft!=null)out.putBundle("booking",bookingDraft);
    }

    // Account ------------------------------------------------------------------------------------

    /** Follows sign-in, sign-out and the loaded profile (MainActivity calls this on every account change). */
    void onAccount(){
        String owner=host.account.signedIn()?host.account.uid():"";
        if(!owner.equals(modeOwner)){modeOwner=owner;tutorView=!owner.isEmpty()&&preferences.getBoolean("tutor_mode_"+owner,false);}
        cloud.user(host.account.signedIn()?host.account.uid():"");
        if(tutorMode()&&"home".equals(host.screen))show("tutorHome");
    }
    public String me(){return store.user;}
    public String myName(){
        UserProfile profile=host.account.profile();
        return profile!=null&&!profile.name.isEmpty()?profile.name:"Học viên";
    }
    /** The name students see on the tutor's classes: the public tutor profile, or the account name. */
    public String tutorName(){
        CatalogState.Teacher teacher=host.catalog.teacher(me());
        return teacher!=null?teacher.name:myName();
    }
    /** A submitted application does not grant teaching access; approval is required. */
    public boolean isTutor(){UserProfile profile=host.account.profile();return host.account.signedIn()&&profile!=null&&profile.tutor
            &&"VERIFIED".equals(host.tutorReviews.status());}
    public boolean tutorMode(){return tutorView&&isTutor();}

    /** Last known answer to a proposal per lesson the user teaches, to announce new answers while the app is open. */
    private final Map<String,String> replies=new HashMap<>();
    private void announceReplies(){
        for(Lesson lesson:lessons){
            if(!lesson.tutorId.equals(me()))continue;
            String before=replies.put(lesson.id,lesson.reply);
            if(before!=null&&!before.equals(lesson.reply)&&lesson.replied())notice(lesson.replyText());
        }
    }
    /** Last known status of the classes the user joined or applied to, to announce a cancellation while the app is open. */
    private final Map<String,String> classStates=new HashMap<>();
    private void announceClasses(){
        for(GroupClass item:store.classes){
            boolean mine=item.members.contains(me());
            for(GroupClass.Registration registration:item.registrations)mine|=registration.studentId.equals(me());
            if(!mine)continue;
            String before=classStates.put(item.id,item.status);
            if(before!=null&&!before.equals(item.status)&&item.cancelled())notice("Lớp \""+item.title+"\" đã bị gia sư hủy.");
            String asked=item.members.contains(me())&&item.proposalOpen()?item.proposal.key():"";
            String previous=classMoves.put(item.id,asked);
            if(previous!=null&&!asked.isEmpty()&&!asked.equals(previous))
                notice("Gia sư đề nghị đổi giờ buổi "+item.proposal.number+" của lớp \""+item.title+"\". Mở Lịch học để trả lời.");
        }
    }
    /** The proposal each joined class last asked about, to announce a new one while the app is open. */
    private final Map<String,String> classMoves=new HashMap<>();
    /** Open classes with seats that suit one of the user's own tutor requests, each with the request it suits. */
    public Map<GroupClass,GroupMatch.Request> suggestions(){
        Map<GroupClass,GroupMatch.Request> map=new LinkedHashMap<>();
        for(GroupClass item:store.classes){
            if(!item.recruiting()||item.tutorId.equals(me())||item.attends(me()))continue;
            GroupMatch.Request request=GroupMatch.suits(item,store.myRequests);
            if(request!=null)map.put(item,request);
        }
        return map;
    }
    /** Classes last suggested to the user, to announce a new one while the app is open. */
    private Set<String> suggested;
    private String suggestedOwner="";
    private void announceMatches(){
        if(!store.matchesReady)return;
        Map<GroupClass,GroupMatch.Request> now=suggestions();
        if(suggested!=null&&me().equals(suggestedOwner)&&!tutorMode())
            for(Map.Entry<GroupClass,GroupMatch.Request> entry:now.entrySet())
                if(!suggested.contains(entry.getKey().id)){
                    notice("Lớp \""+entry.getKey().title+"\" hợp với tin đăng \""+entry.getValue().title+"\" của bạn. Mở Lớp học nhóm để xem.");break;
                }
        suggested=new HashSet<>();for(GroupClass item:now.keySet())suggested.add(item.id);
        suggestedOwner=me();
    }
    public boolean replySeen(Lesson lesson){
        return preferences.getStringSet("reply_seen_"+me(),new HashSet<>()).contains(lesson.id+":"+lesson.reply);
    }
    public void markReplySeen(Lesson lesson){
        Set<String> seen=new HashSet<>(preferences.getStringSet("reply_seen_"+me(),new HashSet<>()));
        seen.add(lesson.id+":"+lesson.reply);preferences.edit().putStringSet("reply_seen_"+me(),seen).apply();
    }

    private void changed(){
        announceReplies();announceClasses();announceMatches();
        String error=cloud.takeError();
        if(!error.isEmpty())dialog("Lịch học và lớp nhóm",error);
        if(LIVE.contains(host.screen))host.refreshClassroomData();
    }

    // Navigation hooks used by MainActivity ------------------------------------------------------

    /** The start screen: the tutor overview in tutor mode, the home screen otherwise. */
    String root(){return tutorMode()?"tutorHome":"home";}
    String redirect(String destination){
        store.updateClasses();
        if(!host.account.signedIn()&&PRIVATE.contains(destination))return "login";
        if(TUTOR.contains(destination)&&!tutorMode())return root();
        if(tutorMode()&&"home".equals(destination))return "tutorHome";
        if(tutorMode()&&"schedule".equals(destination))return "teaching";
        if("tutorHome".equals(destination)||"classes".equals(destination)||"matches".equals(destination))watchRequests();
        return missingSelection(destination)?root():destination;
    }
    /** Screens of a lesson, class or tutor that no longer exists fall back to the start screen. */
    private boolean missingSelection(String destination){
        switch(destination){
            case "lesson":case "confirm":case "cancel":case "reschedule":return store.lesson(lessonId)==null;
            case "join":case "full":case "review":case "registration":case "cancelClass":return store.groupClass(classId)==null;
            case "booking":case "trial":return Tutor.get(tutorKey)==null;
            default:return false;
        }
    }
    /** The fragment of one of these screens, or null for a destination owned by another feature. */
    Fragment fragment(String destination){
        switch(destination){
            case "tutor_profile":return com.example.tmdt.ui.home.TutorProfileFragment.newInstance(tutorProfileId);
            case "booking":return new BookingFragment();
            case "trial":return new TrialFragment();
            case "lesson":return new LessonDetailFragment();
            case "confirm":return new ConfirmLessonFragment();
            case "cancel":return new CancelLessonFragment();
            case "reschedule":return new RescheduleFragment();
            case "groups":return new GroupSearchFragment();
            case "join":return new JoinClassFragment();
            case "full":return new ClassFullFragment();
            case "registrations":return new com.example.tmdt.ui.groupclass.RegistrationHistoryFragment();
            case "registration":return new com.example.tmdt.ui.groupclass.RegistrationDetailFragment();
            case "tutorHome":return new TutorHomeFragment();
            case "teaching":return new TeachingScheduleFragment();
            case "classes":return new OpenedClassesFragment();
            case "openClass":return new OpenClassFragment();
            case "matches":return new com.example.tmdt.ui.tutor.GroupMatchFragment();
            case "review":return new ReviewRegistrationsFragment();
            case "cancelClass":return new com.example.tmdt.ui.tutor.CancelClassFragment();
            default:return null;
        }
    }
    boolean mainScreen(String screen){
        switch(screen){
            case "tutorHome":case "teaching":case "classes":case "groups":case "matches":
            case "lesson":case "confirm":case "cancel":case "reschedule":case "full":case "review":case "registrations":case "registration":case "cancelClass":return true;
            default:return false;
        }
    }
    /** Labels the bar for the current mode and returns the item to check, or the given default for other screens. */
    int navigationItem(Menu menu,String screen,int fallback){
        menu.findItem(R.id.nav_home).setTitle(tutorMode()?R.string.page_tutor_home:R.string.page_home);
        menu.findItem(R.id.nav_schedule).setTitle(tutorMode()?R.string.page_teaching:R.string.page_schedule);
        switch(screen){
            case "tutorHome":case "groups":case "join":case "full":case "classes":case "openClass":case "review":case "cancelClass":case "matches":return R.id.nav_home;
            case "teaching":case "lesson":case "confirm":case "cancel":case "reschedule":return R.id.nav_schedule;
            case "registrations":case "registration":
                if("account".equals(registrationsOrigin))return R.id.nav_account;
                return "schedule".equals(registrationsOrigin)?R.id.nav_schedule:R.id.nav_home;
            default:return fallback;
        }
    }
    /** Where back leads from one of these screens, or null for other screens. */
    String backTarget(String screen){
        switch(screen){
            case "tutor_profile":return tutorProfileOrigin!=null?tutorProfileOrigin:"home";
            case "booking":return bookingOrigin;
            case "trial":return "booking";
            case "lesson":return "schedule";
            case "confirm":case "cancel":case "reschedule":return "lesson";
            case "join":case "full":return classOrigin;
            case "openClass":return openClassOrigin;
            case "review":return "classes";
            case "matches":return "tutorHome";
            case "cancelClass":return "review";
            case "registrations":return registrationsOrigin;
            case "registration":return "registrations";
            default:return null;
        }
    }

    // Actions used by the screens ------------------------------------------------------------------

    public Context context(){return host;}
    public androidx.lifecycle.LiveData<Integer> changes(){return cloud.changes();}
    public void show(String destination){host.show(destination);}
    public void back(){host.back();}
    public void hideKeyboard(){host.hideKeyboard();}
    /** Subjects to filter classes by: those published on Firestore, then any other subject an active class uses. */
    public List<String> subjects(){
        Set<String> names=new LinkedHashSet<>(host.catalog.subjects().values());
        for(GroupClass item:store.classes)if(item.active())names.add(item.subject);
        names.remove("");
        return new ArrayList<>(names);
    }
    public String teaches(String tutorId){
        CatalogState.Teacher teacher=host.catalog.teacher(tutorId);
        if(teacher==null||teacher.offerings.isEmpty())return "";
        CatalogState.Offering offering=teacher.offerings.get(0);
        return host.catalog.subjects().get(offering.subjectId)+" · "+CatalogState.level(offering.level);
    }
    /** Public profile of a lesson's or class's tutor, from the home screen catalog when it is still listed. */
    public void openTutor(String tutorId,String name){
        openTutor(tutorId,name,"home");
    }
    public void openTutor(String tutorId,String name,String origin){
        this.tutorProfileId=tutorId;
        this.tutorProfileOrigin=origin!=null?origin:"home";
        this.bookingOrigin=origin!=null?origin:"home";
        show("tutor_profile");
    }
    public void openBooking(Tutor tutor){
        openBooking(tutor,null);
    }
    public void openBooking(Tutor tutor,Bundle draft){
        tutorKey=tutor.key;bookingDraft=draft;
        if(!"booking".equals(host.screen)&&!"trial".equals(host.screen))bookingOrigin=host.screen;
        show("booking");
    }
    public void openLesson(Lesson lesson){lessonId=lesson.id;show("lesson");}
    public void openClass(GroupClass item,String destination){
        classId=item==null?"":item.id;
        if("openClass".equals(destination)){openClassOrigin="classes";classDraft=null;}
        if(("join".equals(destination)||"full".equals(destination))&&!"join".equals(host.screen)&&!"full".equals(host.screen))classOrigin="home".equals(host.screen)?"home":"groups";
        show(destination);
    }
    /** Opens the new class form filled in for a group of students who posted the same need. */
    public void openDraft(GroupMatch.Group group){classId="";classDraft=group;openClassOrigin="matches";show("openClass");}
    /** Open tutor requests for the group suggestions, read once the account is known to be a verified tutor. */
    public void watchRequests(){if(tutorMode())cloud.watchRequests(false);}
    public void retryRequests(){cloud.watchRequests(true);show(host.screen);}
    /** Lịch sử đăng ký lớp học, giữ màn mở ban đầu để quay lại đúng chỗ. */
    public void openRegistrations(){
        if(!"registrations".equals(host.screen)&&!"registration".equals(host.screen))registrationsOrigin=host.screen;
        show("registrations");
    }
    public void openRegistration(GroupClass item){classId=item.id;show("registration");}
    /** Tutors switch between their teaching view and their own student view. */
    public void setTutorMode(boolean value){
        setTutorMode(value, null);
    }
    private void setTutorMode(boolean value, String destination){
        if(value&&!isTutor())return;
        tutorView=value;
        preferences.edit().putBoolean("tutor_mode_"+host.account.uid(),value).apply();
        show(destination==null?root():destination);
    }
    public void openStudyHistory(){
        scheduleTab=2;
        if(tutorMode())setTutorMode(false,"schedule");
        else show("schedule");
    }
    public int completedStudySessions(){
        String uid=me();
        if(uid.isEmpty())return 0;
        int count=0;
        for(Lesson lesson:lessons){
            if(uid.equals(lesson.studentId)&&lesson.confirmed()&&lesson.ended())count++;
        }
        for(GroupClass item:store.classes){
            if(item.cancelled()||!item.members.contains(uid))continue;
            for(GroupClass.Session session:item.sessionList())if(session.ended())count++;
        }
        return count;
    }
    public boolean lessonPaid(Lesson lesson){
        if (!Lesson.paidByContract(lesson.id)) return host.payments.paid("LESSON",lesson.id);
        Contract contract=host.exchange.contractFor(lesson);
        return contract!=null && host.payments.paid("CONTRACT",contract.id);
    }
    /** The one payment of a weekly package, made through its contract. */
    public PaymentState.Row coursePayment(Lesson lesson){
        Contract contract=host.exchange.contractFor(lesson);
        return contract==null?null:host.payments.paymentFor("CONTRACT",contract.id);
    }
    /** The tuition was received, even when some of it is being refunded or already has been. */
    public boolean courseSettled(Lesson lesson){return settled(coursePayment(lesson));}
    static boolean settled(PaymentState.Row payment){
        return payment!=null&&Arrays.asList("PAID","PAID_REVIEW","REFUND_REQUESTED","CLOSED_REFUNDED").contains(payment.text("status"));
    }
    /** Sessions the student has confirmed: each one adds its whole fee to the payment's earned amount. */
    public int courseConfirmed(Lesson lesson){
        PaymentState.Row payment=coursePayment(lesson);
        return payment==null||lesson.price==0?0:(int)(payment.number("earned_amount")/lesson.price);
    }
    public int courseHeld(Lesson lesson){
        int held=0;for(Lesson one:store.course(lesson))if(one.confirmed()&&one.ended())held++;
        return held;
    }
    /** What an accepted package still needs before its first session, or null once it is paid or stopped. */
    public String courseStep(Lesson lesson){
        List<Lesson> sessions=store.course(lesson);
        for(Lesson one:sessions)if(!one.confirmed())return null;
        if(!lesson.inCourse()||host.exchange.contracts.loading()||courseSettled(lesson))return null;
        boolean teaching=lesson.tutorId.equals(me());
        if(store.courseError(lesson)!=null)return teaching?"Học viên chưa thanh toán gói trước buổi đầu.":"Đã quá hạn thanh toán gói. Hãy dừng gói và đặt lại.";
        Lesson first=Store.byTime(sessions).get(0);Contract contract=host.exchange.contractFor(lesson);
        String due=first.dateLabel()+" "+first.start().format(Lesson.TIME);
        if(contract==null||contract.closed())return teaching?"Chưa gửi hợp đồng của gói cho học viên.":"Chờ gia sư gửi hợp đồng của gói.";
        if(contract.pending())return teaching?"Chờ học viên xác nhận hợp đồng của gói.":"Xác nhận hợp đồng và thanh toán cả gói trước "+due+".";
        return teaching?"Chờ học viên thanh toán cả gói trước "+due+".":"Thanh toán cả gói "+Tutor.money(lesson.price*sessions.size())+" trước "+due+".";
    }
    /** When a session of a package's payment takes place, empty for any other payment. */
    public String sessionTime(PaymentState.Row payment,int number){
        Contract contract="CONTRACT".equals(payment.text("type"))?host.exchange.contracts.contract(payment.text("source_id")):null;
        Lesson lesson=contract==null||!Lesson.inCourse(contract.lessonId)?null:store.lesson(Lesson.courseLessonId(Lesson.courseOf(contract.lessonId),number));
        return lesson==null?"":lesson.dayLabel()+(Lesson.CANCELLED.equals(lesson.status)?" · Đã hủy":"");
    }
    /** Every session of a package in date order; busy ones are marked while the student is still choosing a schedule. */
    public void showSessions(List<Lesson> sessions,List<Lesson> busy){
        Lesson first=sessions.get(0);boolean teaching=first.tutorId.equals(me());
        LinearLayout view=ui.column();view.setPadding(ui.dp(18),ui.dp(18),ui.dp(18),ui.dp(14));
        LinearLayout head=ui.row();head.setGravity(Gravity.CENTER_VERTICAL);head.setPadding(ui.dp(12),ui.dp(12),ui.dp(12),ui.dp(12));
        ui.cardSurface(head,Ui.PALE,0);
        head.addView(teaching?ui.avatar(first.studentId,first.studentName,58):ui.avatar(first.tutorId,first.tutorName,58));ui.gap(head,12);
        LinearLayout heading=ui.column();
        TextView title=ui.text(first.title,18,Ui.INK,true);title.setMaxLines(2);title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        ui.add(heading,title);ui.space(heading,3);ui.add(heading,ui.text(Store.courseSchedule(sessions),13,Ui.MUTED,false));ui.space(heading,7);
        heading.addView(ui.pill("Gói "+sessions.size()+" buổi",13,Ui.WHITE,Ui.BLUE),ui.lp(-2,-2));
        ui.weight(head,heading);ui.add(view,head);ui.space(view,14);
        for(Lesson one:Store.byTime(sessions)){
            TextView tag=busy.contains(one)?ui.pill("Trùng lịch",12,Ui.RED,0xFFFFE9EC)
                    :Lesson.CANCELLED.equals(one.status)?ui.pill("Đã hủy",12,Ui.MUTED,0xFFEEF2F7)
                    :one.confirmed()&&one.ended()?courseSettled(one)?ui.pill("Đã diễn ra",12,Ui.GREEN,Ui.GREEN_BG):ui.pill("Đã qua",12,Ui.MUTED,0xFFEEF2F7)
                    :one.confirmed()&&one.proposal()?ui.pill("Chờ đổi lịch",12,Ui.ORANGE,Ui.ORANGE_BG):null;
            String day=GroupClass.DAYS[LocalDate.parse(one.date).getDayOfWeek().getValue()-1]+", "+one.dateLabel();
            ui.add(view,ui.sessionRow(one.number(),day,one.timeLabel()+" · Buổi "+one.number()+"/"+sessions.size(),tag));ui.space(view,8);
        }
        ui.space(view,6);
        AlertDialog dialog=ui.dialog().create();
        ui.addAction(view,ui.action("Đóng",0,Ui.PRIMARY,dialog::dismiss),46);
        ScrollView scroll=new ScrollView(host);scroll.addView(view);
        dialog.setView(scroll);dialog.show();
    }
    public void showSessions(Lesson lesson){showSessions(store.course(lesson),new ArrayList<>());}
    public void openRoom(Lesson lesson){
        if(!lessonPaid(lesson)){host.openPayment("LESSON",lesson.id);return;}
        if(!lesson.roomOpen()){dialog("Phòng học trực tuyến","Phòng học mở trước giờ bắt đầu 10 phút và đóng khi buổi học kết thúc.");return;}
        openUrl(lesson.roomUrl());
    }
    /** A group class has one room for its tutor and members, open around each session. */
    public void openClassRoom(GroupClass item){
        if(!item.tutorId.equals(me())&&!item.members.contains(me())){dialog("Phòng học trực tuyến","Chỉ gia sư và học viên của lớp mới vào được phòng học.");return;}
        if(!classPaid(item)){
            ui.dialog().setTitle("Phòng học trực tuyến").setMessage("Bạn cần thanh toán học phí lớp \""+item.title+"\" trước khi vào học.")
                    .setNegativeButton("Để sau",null).setPositiveButton("Thanh toán",(dialog,which)->payClass(item)).show();
            return;
        }
        if(!item.roomOpen()){dialog("Phòng học trực tuyến","Phòng học mở trước giờ bắt đầu 10 phút và đóng khi buổi học kết thúc.");return;}
        openUrl(item.roomUrl());
    }
    /** A member studies once the course is paid through VNPay; the class's tutor always may. */
    public boolean classPaid(GroupClass item){
        if(item.tutorId.equals(me()))return true;
        PaymentState.Row payment=host.payments.paymentFor("GROUP",item.id+"_"+me());
        String status=payment==null?"":payment.text("status");
        return "PAID".equals(status)||"PAID_REVIEW".equals(status);
    }
    public void payClass(GroupClass item){host.openPayment("GROUP",item.id+"_"+me());}

    /** A card for a list with nothing in it: what is missing and, when there is one, what to do next. */
    public View emptyState(int icon,String title,String message,String action,Runnable click){
        LinearLayout card=ui.column();card.setGravity(Gravity.CENTER_HORIZONTAL);card.setPadding(ui.dp(20),ui.dp(22),ui.dp(20),ui.dp(20));
        ui.cardSurface(card,Ui.WHITE,Ui.BORDER);
        FrameLayout badge=new FrameLayout(host);ui.surface(badge,Ui.PALE,28,0);
        badge.addView(ui.icon(icon,26,Ui.BLUE),new FrameLayout.LayoutParams(ui.dp(26),ui.dp(26),Gravity.CENTER));
        card.addView(badge,ui.lp(56,56));ui.space(card,12);
        TextView head=ui.text(title,16,Ui.INK,true);head.setGravity(Gravity.CENTER);ui.add(card,head);ui.space(card,4);
        TextView text=ui.text(message,14,Ui.MUTED,false);text.setGravity(Gravity.CENTER);ui.add(card,text);
        if(action!=null){ui.space(card,12);card.addView(ui.link(action,15,click),ui.lp(-2,-2));}
        return card;
    }

    /** One line of Thông báo and the screen it opens. */
    private static final class Alert{
        final int icon;final String title,detail;final Runnable open;
        Alert(int icon,String title,String detail,Runnable open){this.icon=icon;this.title=title;this.detail=detail;this.open=open;}
    }
    /** Thông báo: what needs the user now, read from their own lessons and group classes. */
    public void showNotifications(){
        List<Alert> alerts=tutorMode()?tutorAlerts():studentAlerts();
        LinearLayout list=ui.column();list.setPadding(ui.dp(23),ui.dp(4),ui.dp(23),ui.dp(4));
        ScrollView scroll=new ScrollView(host);scroll.addView(list);
        AlertDialog dialog=ui.dialog().setTitle("Thông báo").setView(scroll).setPositiveButton("Đóng",null).create();
        if(alerts.isEmpty())ui.add(list,ui.text("Chưa có thông báo mới.",15,Ui.MUTED,false));
        for(Alert alert:alerts){
            LinearLayout row=ui.row();row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(ui.dp(12),ui.dp(11),ui.dp(10),ui.dp(11));
            ui.fieldSurface(row,Ui.PALE,0);
            row.addView(ui.icon(alert.icon,22,Ui.BLUE));ui.gap(row,12);
            LinearLayout text=ui.column();ui.add(text,ui.text(alert.title,15,Ui.INK,true));ui.space(text,2);
            TextView detail=ui.text(alert.detail,13,Ui.MUTED,false);detail.setMaxLines(2);detail.setEllipsize(android.text.TextUtils.TruncateAt.END);ui.add(text,detail);
            ui.weight(row,text);ui.gap(row,6);row.addView(ui.icon(R.drawable.ic_right,18,Ui.MUTED));
            row.setContentDescription(alert.title+". "+alert.detail);
            ui.clickable(row,()->{dialog.dismiss();alert.open.run();});
            ui.add(list,row);ui.space(list,8);
        }
        dialog.show();
    }
    private List<Alert> tutorAlerts(){
        List<Alert> list=new ArrayList<>();LocalDate today=LocalDate.now();
        for(GroupClass item:store.classes)if(item.tutorId.equals(me()))
            for(GroupClass.Registration registration:item.registrations)if(registration.pending())
                list.add(new Alert(R.drawable.ic_users,"Đăng ký lớp mới",registration.studentName+" muốn vào lớp \""+item.title+"\".",()->openClass(item,"review")));
        for(Lesson lesson:lessons){
            if(!lesson.tutorId.equals(me()))continue;
            boolean first=store.course(lesson).get(0)==lesson;
            if(lesson.pending()&&!lesson.started()&&first)
                list.add(lesson.inCourse()?new Alert(R.drawable.ic_mail,"Yêu cầu gói học mới",lesson.studentName+" · Gói "+store.course(lesson).size()+" buổi · "+Store.courseSchedule(store.course(lesson)),()->show("tutorHome"))
                        :new Alert(R.drawable.ic_mail,"Yêu cầu đặt lịch mới",lesson.studentName+" · "+lesson.title+" · "+lesson.dateLabel()+" "+lesson.timeLabel(),()->show("tutorHome")));
            if(lesson.inCourse()&&first)courseAlert(list,lesson);
            if(lesson.replied()&&!replySeen(lesson))
                list.add(new Alert(R.drawable.ic_calendar,"Phản hồi đổi lịch",lesson.replyText(),()->teachOn(LocalDate.parse(lesson.date))));
            if(lesson.confirmed()&&lesson.date.equals(today.toString())&&!lesson.ended())
                list.add(new Alert(R.drawable.ic_clock,"Buổi dạy hôm nay",lesson.title+" · "+lesson.timeLabel()+" · "+lesson.studentName,()->teachOn(today)));
        }
        for(GroupClass item:store.classes)if(item.tutorId.equals(me())&&item.active())
            for(GroupClass.Session session:item.sessionList())if(session.date.equals(today)&&LocalDateTime.now().isBefore(session.end()))
                list.add(new Alert(R.drawable.ic_clock,"Buổi dạy hôm nay","Lớp \""+item.title+"\" · "+session.label(),()->teachOn(today)));
        return list;
    }
    private List<Alert> studentAlerts(){
        List<Alert> list=new ArrayList<>();LocalDate today=LocalDate.now();
        for(GroupClass item:store.classes){
            if(item.tutorId.equals(me())||!item.active())continue;
            boolean member=item.members.contains(me());
            if(member&&!classPaid(item))
                list.add(new Alert(R.drawable.ic_wallet,"Thanh toán học phí","Gia sư đã nhận bạn vào lớp \""+item.title+"\". Thanh toán để vào phòng học.",()->openClass(item,"join")));
            for(GroupClass.Registration registration:item.registrations)
                if(!member&&registration.studentId.equals(me())&&Lesson.REJECTED.equals(registration.status))
                    list.add(new Alert(R.drawable.ic_info,"Đăng ký chưa được nhận","Gia sư chưa nhận bạn vào lớp \""+item.title+"\".",()->openClass(item,"join")));
            if(member)for(GroupClass.Session session:item.sessionList())if(session.date.equals(today)&&LocalDateTime.now().isBefore(session.end()))
                list.add(new Alert(R.drawable.ic_clock,"Buổi học hôm nay","Lớp \""+item.title+"\" · "+session.label(),()->openClass(item,"join")));
        }
        for(Lesson lesson:lessons){
            if(!lesson.studentId.equals(me()))continue;
            if(lesson.proposal()&&lesson.confirmed()&&!lesson.started())
                list.add(new Alert(R.drawable.ic_calendar,"Gia sư đề xuất đổi lịch",lesson.title+": "+lesson.proposalLabel(),()->openLesson(lesson)));
            if(lesson.inCourse()&&store.course(lesson).get(0)==lesson)courseAlert(list,lesson);
            if(lesson.needsConfirmation())
                list.add(new Alert(R.drawable.ic_calendar,"Xác nhận buổi học",lesson.title+" · "+lesson.dateLabel()+" đã kết thúc. Xác nhận hoàn thành.",()->openLesson(lesson)));
            if(lesson.confirmed()&&lesson.date.equals(today.toString())&&!lesson.ended())
                list.add(new Alert(R.drawable.ic_clock,"Buổi học hôm nay",lesson.title+" · "+lesson.timeLabel(),()->openLesson(lesson)));
        }
        for(Map.Entry<GroupClass,GroupMatch.Request> entry:suggestions().entrySet())
            list.add(new Alert(R.drawable.ic_users,"Lớp hợp với tin đăng của bạn","\""+entry.getKey().title+"\" khớp tin đăng \""+entry.getValue().title+"\".",()->openClass(entry.getKey(),"join")));
        return list;
    }
    /** One line per package: the step before it is paid, then the held sessions that are not confirmed yet. */
    private void courseAlert(List<Alert> list,Lesson lesson){
        String step=courseStep(lesson);int open=lessonPaid(lesson)?courseHeld(lesson)-courseConfirmed(lesson):0;
        if(step!=null)list.add(new Alert(R.drawable.ic_wallet,"Gói học "+lesson.title,step,()->host.openPayment("LESSON",lesson.id)));
        else if(open>0)list.add(new Alert(R.drawable.ic_calendar,lesson.tutorId.equals(me())?"Báo hoàn thành buổi học":"Xác nhận buổi đã học",
                "Gói "+lesson.title+" còn "+open+" buổi đã diễn ra chưa được xác nhận.",()->host.openPayment("LESSON",lesson.id)));
    }
    private void teachOn(LocalDate day){teachingDay=day;teachingMonth=false;show("teaching");}
    private void openUrl(String url){
        try{host.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}
        catch(ActivityNotFoundException missing){dialog("Phòng học trực tuyến","Không tìm thấy trình duyệt để mở phòng học.\n"+url);}
    }
    /**
     * "Nhắn tin" (UC21, member 4): mở màn 06 với người có tên này, kèm buổi học còn hiệu lực gần nhất giữa hai người.
     * Không xác định được tài khoản của người đó thì mở danh sách tin nhắn lọc sẵn theo tên.
     */
    public void message(String person){
        String name=person==null?"":person.trim();
        Lesson lesson=chatLesson(name);
        if(lesson!=null){
            boolean iTeach=me().equals(lesson.tutorId);
            String peerId=iTeach?lesson.studentId:tutorUid(lesson.tutorId);
            if(peerId!=null&&!peerId.isEmpty()){
                host.openChat(peerId,iTeach?lesson.studentName:lesson.tutorName,iTeach?"STUDENT":"TUTOR",
                        Conversation.lesson(lesson.title,lesson.dateLabel()+" · "+lesson.timeLabel(),lesson.statusLabel()));
                return;
            }
        }
        CatalogState.Teacher teacher=host.catalog.teacherNamed(name);
        if(teacher!=null&&!teacher.userId.isEmpty()&&!teacher.userId.equals(me())){host.openChat(teacher.userId,teacher.name,"TUTOR",null);return;}
        host.openMessages(name);
    }
    /** UID tài khoản của gia sư: user_id trong hồ sơ gia sư, mặc định chính mã hồ sơ (Rules bắt buộc user_id == mã hồ sơ). */
    private String tutorUid(String tutorId){
        CatalogState.Teacher teacher=host.catalog.teacher(tutorId);
        return teacher!=null&&!teacher.userId.isEmpty()?teacher.userId:tutorId;
    }
    /** Buổi học còn hiệu lực sắp tới nhất giữa mình và người có tên này; nếu không có thì buổi gần đây nhất. */
    private Lesson chatLesson(String person){
        String key=CatalogState.normalize(person).trim(),mine=me();
        if(key.isEmpty()||mine.isEmpty())return null;
        Lesson upcoming=null,recent=null;
        for(Lesson lesson:lessons){
            boolean withTutor=mine.equals(lesson.studentId)&&CatalogState.normalize(lesson.tutorName).trim().equals(key);
            boolean withStudent=mine.equals(lesson.tutorId)&&CatalogState.normalize(lesson.studentName).trim().equals(key);
            if((!withTutor&&!withStudent)||!lesson.active())continue;
            if(!lesson.ended()){if(upcoming==null||lesson.start().isBefore(upcoming.start()))upcoming=lesson;}
            else if(recent==null||lesson.start().isAfter(recent.start()))recent=lesson;
        }
        return upcoming!=null?upcoming:recent;
    }
    public void dialog(String title,String message){ui.dialog().setTitle(title).setMessage(message).setPositiveButton(R.string.understood,null).show();}
    public void notice(String message){
        Snackbar bar=Snackbar.make(host.findViewById(R.id.screen_container),message,Snackbar.LENGTH_LONG);
        View navigation=host.findViewById(R.id.bottom_navigation);
        if(navigation.getVisibility()==View.VISIBLE)bar.setAnchorView(navigation);
        bar.show();
    }
    /** A booking or trial request from the signed-in student to the tutor chosen on the home screen. */
    public Lesson request(Tutor tutor,String title,LocalDate date,int hour,int minute,int minutes,String mode,String goal,String address,boolean trial,int price){
        return request(store.newId("lessons"),tutor,title,date,hour,minute,minutes,mode,goal,address,trial,price);
    }
    private Lesson request(String id,Tutor tutor,String title,LocalDate date,int hour,int minute,int minutes,String mode,String goal,String address,boolean trial,int price){
        Lesson lesson=new Lesson(id,tutor.id,tutor.name,me(),myName(),title,date.toString(),hour,minutes,mode,goal,address,trial,price,Lesson.PENDING);
        lesson.minute=minute;return lesson;
    }
    /** A weekly package: one lesson per date, numbered in order. */
    public List<Lesson> requestCourse(Tutor tutor,String title,List<LocalDate> dates,int hour,int minute,int minutes,String mode,String goal,String address,int price){
        String id=store.newId("lessons");List<Lesson> sessions=new ArrayList<>();
        for(LocalDate date:dates)sessions.add(request(Lesson.courseLessonId(id,sessions.size()+1),tutor,title,date,hour,minute,minutes,mode,goal,address,false,price));
        return sessions;
    }
    /** Saves a new booking or trial request unless a rule refuses it, then shows it under "Chờ xác nhận". */
    public boolean saveRequest(Lesson lesson){return requestSaved(store.request(lesson));}
    public boolean saveRequest(List<Lesson> sessions){return requestSaved(store.request(sessions));}
    private boolean requestSaved(String error){
        if(error!=null){dialog("Chưa gửi được yêu cầu",error);return false;}
        hideKeyboard();scheduleTab=1;bookingDraft=null;show("schedule");
        notice("Đã gửi yêu cầu. Gia sư sẽ xác nhận yêu cầu của bạn.");
        return true;
    }
}

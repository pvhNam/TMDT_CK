package com.example.tmdt;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.MetadataChanges;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Public catalog only: never fetches users or their private contact information. */
public final class CatalogState extends ViewModel {
    public static final class Teacher {
        public String id, name, introduction, region, education, school, mode;
        /** UID Firebase Auth của gia sư (trường user_id), dùng để mở hội thoại UC21. */
        public String userId = "";
        public long experience;
        public final List<Offering> offerings = new ArrayList<>();
    }
    public static final class Offering {
        public String tutorId, subjectId, level;
        public long price;
    }
    final MutableLiveData<Integer> changes = new MutableLiveData<>(0);
    final Map<String,String> subjects = new LinkedHashMap<>();
    final Map<String,Teacher> teachers = new LinkedHashMap<>();
    private final List<Offering> offerings = new ArrayList<>();
    private final List<ListenerRegistration> listeners = new ArrayList<>();
    private final Map<String,String> errors = new LinkedHashMap<>();
    private final java.util.Set<String> loaded = new java.util.HashSet<>();
    String query = "", subject = "";
    boolean offline;
    public CatalogState() { reload(); }
    public androidx.lifecycle.LiveData<Integer> changes() { return changes; }
    public Map<String,String> subjects() { return java.util.Collections.unmodifiableMap(subjects); }
    public Teacher teacher(String id) { return teachers.get(id); }
    /** Gia sư trong danh mục có cùng tên (không dấu), dùng khi chỉ biết tên gia sư (UC21); null nếu không có. */
    public Teacher teacherNamed(String name) {
        String key = normalize(name == null ? "" : name).trim();
        if (key.isEmpty()) return null;
        for (Teacher teacher : teachers.values()) if (normalize(teacher.name).trim().equals(key)) return teacher;
        return null;
    }
    public String query() { return query; }
    public void query(String value) { query=value; }
    public String subject() { return subject; }
    public void subject(String value) { subject=value; }
    public boolean offline() { return offline; }
    public boolean loading() { return loaded.size() < 3 && errors.isEmpty(); }
    public String error() { return errors.isEmpty() ? "" : "Không tải được danh sách gia sư. Kiểm tra kết nối rồi thử lại."; }
    private void changed() { changes.setValue(changes.getValue()+1); }
    /** Keep live listeners and existing rows while explicitly checking the server. */
    public com.google.android.gms.tasks.Task<Void> refreshFromServer(){
        FirebaseFirestore db=FirebaseFirestore.getInstance();
        return com.google.android.gms.tasks.Tasks.whenAll(
                db.collection("subjects").whereEqualTo("dang_su_dung",true).get(com.google.firebase.firestore.Source.SERVER),
                db.collection("tutor_profiles").whereEqualTo("trang_thai_xac_minh","VERIFIED").get(com.google.firebase.firestore.Source.SERVER),
                db.collection("tutor_subjects").get(com.google.firebase.firestore.Source.SERVER));
    }
    public void reload() {
        for(ListenerRegistration listener:listeners) listener.remove();
        listeners.clear(); errors.clear(); loaded.clear(); offline=false; changed();
        FirebaseFirestore db=FirebaseFirestore.getInstance();
        listeners.add(db.collection("subjects").whereEqualTo("dang_su_dung",true)
                .addSnapshotListener(MetadataChanges.INCLUDE,(snapshot,error)->{
                    if(error!=null){errors.put("subjects",error.getMessage());changed();return;}
                    subjects.clear();
                    for(DocumentSnapshot doc:snapshot) subjects.put(doc.getId(),text(doc,"ten_mon"));
                    loaded.add("subjects");errors.remove("subjects");join();
                }));
        listeners.add(db.collection("tutor_profiles").whereEqualTo("trang_thai_xac_minh","VERIFIED")
                .addSnapshotListener(MetadataChanges.INCLUDE,(snapshot,error)->{
                    if(error!=null){errors.put("teachers",error.getMessage());changed();return;}
                    teachers.clear();offline=snapshot.getMetadata().isFromCache();
                    for(DocumentSnapshot doc:snapshot) {
                        if(!Boolean.TRUE.equals(doc.getBoolean("nhan_lop")))continue;
                        Teacher teacher=new Teacher();teacher.id=doc.getId();teacher.name=text(doc,"ho_ten");
                        if(teacher.name.isEmpty())continue;
                        teacher.introduction=text(doc,"gioi_thieu");teacher.region=text(doc,"khu_vuc");
                        teacher.education=text(doc,"hoc_van");teacher.school=text(doc,"truong");
                        teacher.mode=text(doc,"hinh_thuc_day");teacher.experience=number(doc,"so_nam_kinh_nghiem");
                        teacher.userId=text(doc,"user_id");if(teacher.userId.isEmpty())teacher.userId=teacher.id;
                        teachers.put(teacher.id,teacher);
                    }
                    loaded.add("teachers");errors.remove("teachers");join();
                }));
        listeners.add(db.collection("tutor_subjects").addSnapshotListener((snapshot,error)->{
            if(error!=null){errors.put("offerings",error.getMessage());changed();return;}
            offerings.clear();
            for(DocumentSnapshot doc:snapshot){
                Offering offering=new Offering();offering.tutorId=text(doc,"tutor_id");
                offering.subjectId=text(doc,"subject_id");offering.level=text(doc,"cap_lop");
                offering.price=number(doc,"hoc_phi_moi_buoi");
                if(offering.price>=50000 && offering.price<=2000000)offerings.add(offering);
            }
            loaded.add("offerings");errors.remove("offerings");join();
        }));
    }
    private void join() {
        for(Teacher teacher:teachers.values())teacher.offerings.clear();
        for(Offering offering:offerings){
            Teacher teacher=teachers.get(offering.tutorId);
            if(teacher!=null && subjects.containsKey(offering.subjectId))teacher.offerings.add(offering);
        }
        changed();
    }
    public static final class Filters {
        public static final Filters ALL = new Filters(0, Long.MAX_VALUE, "", "");
        public final long minPrice, maxPrice;
        public final String mode, level;

        public Filters(long minPrice, long maxPrice, String mode, String level) {
            this.minPrice = minPrice; this.maxPrice = maxPrice;
            this.mode = mode; this.level = level;
        }

        public boolean active() {
            return minPrice > 0 || maxPrice < Long.MAX_VALUE || !mode.isEmpty() || !level.isEmpty();
        }

        boolean matchesMode(String value) {
            return mode.isEmpty() || mode.equals(value) || "CA_HAI".equals(value);
        }
    }

    private Filters filters = Filters.ALL;
    public Filters filters() { return filters; }
    public void filters(Filters value) { filters = value; }

    public Offering matchingOffering(Teacher teacher) {
        Offering selected = null;
        for (Offering offering : teacher.offerings) {
            if ((!subject.isEmpty() && !subject.equals(offering.subjectId))
                    || (!filters.level.isEmpty() && !filters.level.equals(offering.level))
                    || offering.price < filters.minPrice || offering.price > filters.maxPrice) continue;
            if (selected == null || offering.price < selected.price) selected = offering;
        }
        return selected;
    }

    public List<Teacher> results() {
        List<Teacher> result = new ArrayList<>();
        String keyword = normalize(query);

        for (Teacher teacher : teachers.values()) {
            if (normalize(teacher.name).contains(keyword) && filters.matchesMode(teacher.mode)
                    && matchingOffering(teacher) != null) result.add(teacher);
        }
        return result;
    }
    public static String normalize(String value) {
        String text = Normalizer.normalize(value, Normalizer.Form.NFD);
        text = text.replaceAll("\\p{M}", "");
        text = text.toLowerCase(Locale.ROOT);
        text = text.replace('đ', 'd');
        return text.trim();
    }
    public static String level(String value) {
        switch(value){case "TIEU_HOC":return "Tiểu học";case "THCS":return "THCS";
            case "THPT":return "THPT";case "LUYEN_THI":return "Luyện thi";default:return "Khác";}
    }
    public static String mode(String value) {
        return "TAI_NHA".equals(value)?"Tại nhà":"TRUC_TUYEN".equals(value)?"Trực tuyến":"Trực tuyến · Tại nhà";
    }
    public static String money(long value) { return String.format(Locale.forLanguageTag("vi-VN"),"%,d ₫",value); }
    private static String text(DocumentSnapshot doc,String field){Object v=doc.get(field);return v instanceof String?(String)v:"";}
    private static long number(DocumentSnapshot doc,String field){Object v=doc.get(field);return v instanceof Number?((Number)v).longValue():0;}
    @Override protected void onCleared(){for(ListenerRegistration listener:listeners)listener.remove();}
}


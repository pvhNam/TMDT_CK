package com.example.tmdt.ui.payments;

import android.os.Bundle;
import androidx.fragment.app.Fragment;
import com.example.tmdt.MainActivity;
import com.example.tmdt.R;
import com.example.tmdt.ui.common.SectionHubFragment;
import com.google.android.material.tabs.TabLayout;

public final class TutorFinanceFragment extends SectionHubFragment {
    public static TutorFinanceFragment income(){
        return section(1);
    }
    public static TutorFinanceFragment wallet(){return section(0);}
    public static TutorFinanceFragment tuition(){return section(2);}
    private static TutorFinanceFragment section(int index){TutorFinanceFragment page=new TutorFinanceFragment();Bundle args=new Bundle();args.putInt("section",index);page.setArguments(args);return page;}
    @Override protected String title(){return "Ví & thanh toán";}
    @Override protected String selectionKey(){return "finance_wallet";}
    @Override protected String[] sections(){return new String[]{"Ví","Lương tháng","Học phí"};}
    @Override protected Fragment page(int index){return index==0?new TutorWalletFragment():TutorIncomeFragment.page(index==2);}

    static void openTab(Fragment source,int index,String destination){
        Fragment parent=source.getParentFragment();
        if(parent instanceof TutorFinanceFragment && parent.getView()!=null){
            TabLayout tabs=parent.getView().findViewById(R.id.section_tabs);
            TabLayout.Tab tab=tabs==null?null:tabs.getTabAt(index);
            if(tab!=null){tab.select();return;}
        }
        ((MainActivity)source.requireActivity()).show(destination);
    }
}

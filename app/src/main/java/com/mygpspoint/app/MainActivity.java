package com.mygpspoint.app;

import android.app.Activity;
import android.os.Bundle;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.View;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    static class Site {
        final String name, area; final double lat, lon;
        Site(String n, String a, double x, double y) { name=n; area=a; lat=x; lon=y; }
        public String toString() { return name + "\n" + area; }
    }
    // Anggaran kawasan sahaja; bukan titik pintu kelas yang disahkan.
    final Site[] sites = {
        new Site("Tabika Perpaduan Kompleks F", "Presint 1", 2.9350, 101.6910),
        new Site("Tabika Perpaduan Apartment 5R1", "Presint 5", 2.8950, 101.6760),
        new Site("Tabika Perpaduan Presint 8 Sentral", "Presint 8", 2.9430, 101.6780),
        new Site("Tabika Perpaduan Apartment Fasa 8", "Presint 9", 2.9440, 101.6900),
        new Site("Tabika Perpaduan Jalan K", "Presint 11", 2.9440, 101.7000),
        new Site("Tabika Perpaduan Apartment 15-12B", "Presint 15", 2.9280, 101.7040),
        new Site("Tabika Perpaduan Apartment Presint 16", "Presint 16", 2.9269, 101.6705),
        new Site("Tabika Perpaduan Apartment 18R12", "Presint 18", 2.9250, 101.7040),
        new Site("Tabika Perpaduan Apartment 18R13", "Presint 18", 2.9255, 101.7060),
        new Site("Tabika Perpaduan Apartment 14-7", "Presint 14", 2.9250, 101.6950)
    };
    final int bg=Color.rgb(15,18,30), panel=Color.rgb(28,33,49);
    final int fg=Color.rgb(240,243,250), muted=Color.rgb(166,176,197);
    SharedPreferences prefs; Site selected; TextView details,status;
    int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}
    TextView txt(String s,int size,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextColor(fg);t.setTextSize(size);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;
    }
    @Override public void onCreate(Bundle b){
        super.onCreate(b);prefs=getSharedPreferences("mygpspoint",MODE_PRIVATE);
        getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(bg);
        LinearLayout root=new LinearLayout(this);root.setOrientation(1);
        root.setPadding(dp(18),dp(20),dp(18),dp(18));root.setBackgroundColor(bg);
        ScrollView scroll=new ScrollView(this);LinearLayout body=new LinearLayout(this);body.setOrientation(1);
        body.addView(txt("MY GPS POINT",27,true));
        TextView sub=txt("GPS LOCATION SELECTOR • PUTRAJAYA",11,true);sub.setTextColor(muted);body.addView(sub);
        TextView intro=txt("Pilih Tabika untuk melihat titik koordinat.",14,false);
        intro.setTextColor(muted);intro.setPadding(0,dp(12),0,dp(12));body.addView(intro);
        EditText search=new EditText(this);search.setSingleLine(true);search.setHint("Cari nama Tabika atau Presint");
        search.setTextColor(fg);search.setHintTextColor(muted);search.setPadding(dp(12),0,dp(12),0);
        search.setBackgroundColor(panel);body.addView(search,new LinearLayout.LayoutParams(-1,dp(48)));
        details=txt("BELUM PILIH LOKASI\nPilih satu Tabika daripada senarai.",15,true);
        details.setBackgroundColor(panel);details.setPadding(dp(14),dp(14),dp(14),dp(14));
        LinearLayout.LayoutParams d=new LinearLayout.LayoutParams(-1,-2);d.setMargins(0,dp(14),0,dp(8));body.addView(details,d);
        status=txt("STATUS: PAPARAN SIMULASI DALAMAN TIDAK AKTIF",12,true);
        status.setTextColor(muted);body.addView(status);
        ListView list=new ListView(this);
        ArrayAdapter<Site> adapter=new ArrayAdapter<Site>(this,android.R.layout.simple_list_item_1,new ArrayList<>(Arrays.asList(sites))){
            @Override public View getView(int p,View cv,android.view.ViewGroup parent){
                TextView v=(TextView)super.getView(p,cv,parent);v.setTextColor(fg);v.setTextSize(14);
                v.setPadding(dp(12),dp(12),dp(8),dp(12));v.setBackgroundColor(panel);return v;
            }
        };
        list.setAdapter(adapter);list.setDivider(new android.graphics.drawable.ColorDrawable(bg));list.setDividerHeight(dp(5));
        list.setOnItemClickListener((p,v,pos,id)->{selected=adapter.getItem(pos);prefs.edit().putString("selected",selected.name).apply();showSelected();});
        search.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int st,int c,int a){}
            public void onTextChanged(CharSequence s,int st,int before,int count){
                adapter.clear();for(Site site:sites)if(site.name.toLowerCase().contains(s.toString().toLowerCase())||site.area.toLowerCase().contains(s.toString().toLowerCase()))adapter.add(site);
            }
            public void afterTextChanged(android.text.Editable e){}
        });
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(330));lp.setMargins(0,dp(12),0,dp(10));body.addView(list,lp);
        Button start=new Button(this);start.setText("MULA PAPARAN SIMULASI");
        start.setOnClickListener(v->{if(selected==null){toast("Pilih Tabika dahulu.");return;}
            status.setText("STATUS: SIMULASI DALAMAN AKTIF — BUKAN GPS SISTEM");
            status.setTextColor(Color.rgb(112,220,165));toast("Titik simulasi dipaparkan dalam MY GPS POINT sahaja.");});
        body.addView(start);
        Button stop=new Button(this);stop.setText("HENTIKAN SIMULASI");
        stop.setOnClickListener(v->{status.setText("STATUS: PAPARAN SIMULASI TIDAK AKTIF");status.setTextColor(muted);toast("Paparan simulasi dihentikan.");});
        body.addView(stop);
        TextView warning=txt("PENTING: Koordinat ialah anggaran kawasan dan belum disahkan. Aplikasi ini hanya memaparkan titik simulasi dalam MY GPS POINT; ia tidak mengubah GPS sistem atau lokasi aplikasi lain.",11,false);
        warning.setTextColor(muted);warning.setPadding(0,dp(12),0,0);body.addView(warning);
        scroll.addView(body);root.addView(scroll);setContentView(root);
        String saved=prefs.getString("selected","");for(Site s:sites)if(s.name.equals(saved)){selected=s;showSelected();break;}
    }
    void showSelected(){details.setText("LOKASI DIPILIH\n"+selected.name+"\n"+selected.area+
        "\n\nLATITUDE: "+selected.lat+"\nLONGITUDE: "+selected.lon+
        "\n\nKOORDINAT ANGGARAN — PERLU PENGESAHAN");}
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
}

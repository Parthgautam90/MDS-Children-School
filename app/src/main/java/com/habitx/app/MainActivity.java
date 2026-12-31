package com.habitx.app;

import android.app.*;
import android.os.Bundle;
import android.os.Handler;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.widget.*;
import android.content.SharedPreferences;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {
    SharedPreferences prefs;
    LinearLayout root, content, nav;
    ArrayList<String> habits = new ArrayList<>();
    Calendar shownMonth = Calendar.getInstance();
    int page = 0;
    Handler timerHandler = new Handler();
    boolean timerRunning = false;
    long timerStartedAt = 0L;
    long timerBaseMs = 0L;
    TextView timerLabel;
    Runnable timerTick = new Runnable(){ public void run(){ if(timerRunning){ updateTimerLabel(); timerHandler.postDelayed(this,1000); } } };
    final int INK=Color.rgb(30,35,45), MUTED=Color.rgb(120,125,135), BG=Color.rgb(249,250,251), ACCENT=Color.rgb(45,95,80);

    String dayKey(Calendar c){ return new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(c.getTime()); }
    String today(){ return dayKey(Calendar.getInstance()); }
    String monthTitle(Calendar c){ return new SimpleDateFormat("MMMM yyyy",Locale.getDefault()).format(c.getTime()); }
    String yearTitle(){ return String.valueOf(Calendar.getInstance().get(Calendar.YEAR)); }

    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        prefs=getSharedPreferences("habitx",0);
        String saved=prefs.getString("habits","Drink water|Study|Exercise|Read");
        habits.addAll(Arrays.asList(saved.split("\\|")));
        show();
    }
    long currentStudyMs(){return timerBaseMs+(timerRunning?System.currentTimeMillis()-timerStartedAt:0L);}
    void updateTimerLabel(){if(timerLabel!=null){long sec=currentStudyMs()/1000;timerLabel.setText(String.format(Locale.US,"%02d:%02d:%02d",sec/3600,(sec/60)%60,sec%60));}}
    void saveStudyTime(){prefs.edit().putLong(today()+"_study_ms",timerBaseMs).apply();}
    @Override protected void onPause(){super.onPause();if(timerRunning){timerBaseMs+=System.currentTimeMillis()-timerStartedAt;timerRunning=false;timerHandler.removeCallbacks(timerTick);saveStudyTime();updateTimerLabel();}}
    void saveHabits(){ prefs.edit().putString("habits",android.text.TextUtils.join("|",habits)).apply(); }
    TextView text(String s,int size,boolean bold){
        TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(INK);
        if(bold)t.setTypeface(null,Typeface.BOLD); return t;
    }
    LinearLayout column(){ LinearLayout l=new LinearLayout(this); l.setOrientation(1); return l; }
    LinearLayout card(){ LinearLayout l=column(); l.setPadding(16,14,16,14); l.setBackgroundColor(Color.WHITE); LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=12; content.addView(l,p); return l; }
    void show(){
        root=column();root.setPadding(20,22,20,12);root.setBackgroundColor(BG);setContentView(root);
        TextView title=text("HABITX",27,true);root.addView(title);
        TextView tagline=text("Small steps. Better you.",13,false);tagline.setTextColor(MUTED);root.addView(tagline);
        content=column(); ScrollView sc=new ScrollView(this);sc.setFillViewport(true);sc.addView(content);
        root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
        nav=new LinearLayout(this);nav.setGravity(Gravity.CENTER);root.addView(nav);
        renderPage();
    }
    void renderPage(){
        content.removeAllViews();nav.removeAllViews();
        String[] labels={"Daily","Monthly","Annual","Profile"};
        for(int i=0;i<labels.length;i++){ final int ix=i; Button b=new Button(this);b.setText(labels[i]);b.setTextSize(11);b.setAllCaps(false);b.setTextColor(page==i?ACCENT: MUTED);nav.addView(b,new LinearLayout.LayoutParams(0,-2,1));b.setOnClickListener(v->{page=ix;renderPage();});}
        if(page==0) daily(); else if(page==1) monthly(); else if(page==2) annual(); else profile();
    }
    void daily(){
        Calendar now=Calendar.getInstance();
        TextView date=text(new SimpleDateFormat("EEEE, d MMMM",Locale.getDefault()).format(now.getTime()),14,false);date.setTextColor(MUTED);content.addView(date);
        LinearLayout study=card();
        study.addView(text("Study stopwatch",18,true));
        timerBaseMs=prefs.getLong(today()+"_study_ms",0L);
        timerRunning=false;
        timerLabel=text("",30,true);timerLabel.setGravity(Gravity.CENTER);study.addView(timerLabel);
        updateTimerLabel();
        LinearLayout controls=new LinearLayout(this);controls.setGravity(Gravity.CENTER);study.addView(controls);
        Button start=new Button(this);start.setAllCaps(false);start.setText("Start");controls.addView(start,new LinearLayout.LayoutParams(0,-2,1));
        Button pause=new Button(this);pause.setAllCaps(false);pause.setText("Pause");controls.addView(pause,new LinearLayout.LayoutParams(0,-2,1));
        Button reset=new Button(this);reset.setAllCaps(false);reset.setText("Reset");controls.addView(reset,new LinearLayout.LayoutParams(0,-2,1));
        start.setOnClickListener(v->{if(!timerRunning){timerStartedAt=System.currentTimeMillis();timerRunning=true;timerHandler.removeCallbacks(timerTick);timerHandler.post(timerTick);}});
        pause.setOnClickListener(v->{if(timerRunning){timerBaseMs+=System.currentTimeMillis()-timerStartedAt;timerRunning=false;timerHandler.removeCallbacks(timerTick);saveStudyTime();updateTimerLabel();}});
        reset.setOnClickListener(v->{timerRunning=false;timerHandler.removeCallbacks(timerTick);timerBaseMs=0;saveStudyTime();updateTimerLabel();});
        study.addView(text("Today's focused study time is saved when paused.",12,false));
        LinearLayout c=card();c.addView(text("Today's progress",17,true));
        int done=countDone(today());int total=habits.size();
        c.addView(text(done+" / "+total+" habits completed",14,false));
        ProgressBar bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);bar.setMax(100);bar.setProgress(total==0?0:done*100/total);c.addView(bar);
        LinearLayout list=card();list.addView(text("My habits",18,true));
        for(String h:new ArrayList<>(habits)){
            CheckBox cb=new CheckBox(this);cb.setText(h);cb.setTextSize(16);cb.setTextColor(INK);cb.setChecked(prefs.getBoolean(today()+"_"+h,false));list.addView(cb);
            cb.setOnCheckedChangeListener((v,checked)->prefs.edit().putBoolean(today()+"_"+h,checked).apply());
            cb.setOnLongClickListener(v->{new AlertDialog.Builder(this).setMessage("Delete "+h+"?").setNegativeButton("Cancel",null).setPositiveButton("Delete",(d,w)->{habits.remove(h);saveHabits();renderPage();}).show();return true;});
        }
        Button add=new Button(this);add.setText("+ Add habit");add.setAllCaps(false);list.addView(add);
        add.setOnClickListener(v->{EditText input=new EditText(this);input.setHint("e.g. Walk 20 minutes");new AlertDialog.Builder(this).setTitle("New habit").setView(input).setNegativeButton("Cancel",null).setPositiveButton("Add",(d,w)->{String s=input.getText().toString().trim();if(!s.isEmpty()){habits.add(s);saveHabits();renderPage();}}).show();});
        TextView hint=text("Long-press a habit to delete it.",12,false);hint.setTextColor(MUTED);content.addView(hint);
    }
    int countDone(String key){int n=0;for(String h:habits)if(prefs.getBoolean(key+"_"+h,false))n++;return n;}
    int daysInMonth(Calendar c){return c.getActualMaximum(Calendar.DAY_OF_MONTH);}
    int monthDone(Calendar c){int n=0;Calendar x=(Calendar)c.clone();x.set(Calendar.DAY_OF_MONTH,1);for(int d=1;d<=daysInMonth(c);d++){x.set(Calendar.DAY_OF_MONTH,d);n+=countDone(dayKey(x));}return n;}
    int monthPossible(Calendar c){return daysInMonth(c)*habits.size();}
    int monthPercent(Calendar c){int p=monthPossible(c);return p==0?0:monthDone(c)*100/p;}
    void monthHeader(LinearLayout box,Calendar c,boolean allowChange){
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);box.addView(row);
        if(allowChange){Button prev=new Button(this);prev.setText("‹");row.addView(prev);prev.setOnClickListener(v->{shownMonth.add(Calendar.MONTH,-1);renderPage();});}
        TextView name=text(monthTitle(c),18,true);name.setGravity(Gravity.CENTER);row.addView(name,new LinearLayout.LayoutParams(0,-2,1));
        if(allowChange){Button next=new Button(this);next.setText("›");row.addView(next);next.setOnClickListener(v->{shownMonth.add(Calendar.MONTH,1);renderPage();});}
    }
    void monthly(){
        LinearLayout c=card();monthHeader(c,shownMonth,true);
        int done=monthDone(shownMonth),possible=monthPossible(shownMonth),pct=monthPercent(shownMonth);
        c.addView(text(pct+"% monthly completion",22,true));c.addView(text(done+" of "+possible+" habit check-ins completed",13,false));
        ProgressBar pb=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);pb.setMax(100);pb.setProgress(pct);c.addView(pb);
        LinearLayout cal=card();cal.addView(text("Monthly calendar",17,true));
        LinearLayout weekdays=new LinearLayout(this);String[] ws={"Sun","Mon","Tue","Wed","Thu","Fri","Sat"};for(String w:ws){TextView t=text(w,11,true);t.setGravity(Gravity.CENTER);weekdays.addView(t,new LinearLayout.LayoutParams(0,-2,1));}cal.addView(weekdays);
        Calendar first=(Calendar)shownMonth.clone();first.set(Calendar.DAY_OF_MONTH,1);int offset=first.get(Calendar.DAY_OF_WEEK)-1;int totalDays=daysInMonth(shownMonth);
        int cells=((offset+totalDays+6)/7)*7;int d=1;
        for(int r=0;r<cells/7;r++){LinearLayout line=new LinearLayout(this);for(int col=0;col<7;col++){int cell=r*7+col;TextView t=text("",12,false);t.setGravity(Gravity.CENTER);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,42,1);if(cell>=offset&&d<=totalDays){final int day=d++;Calendar x=(Calendar)shownMonth.clone();x.set(Calendar.DAY_OF_MONTH,day);int n=countDone(dayKey(x));t.setText(day+"\n"+(habits.isEmpty()?"-":n+"/"+habits.size()));if(n>0)t.setTextColor(ACCENT);t.setOnClickListener(v->new AlertDialog.Builder(this).setMessage(monthTitle(x)+" "+day+"\nCompleted: "+n+" / "+habits.size()).setPositiveButton("OK",null).show());}line.addView(t,p);}cal.addView(line);}
        LinearLayout stats=card();stats.addView(text("Habit-wise monthly progress",17,true));
        for(String h:habits){int n=0;Calendar x=(Calendar)shownMonth.clone();for(int d0=1;d0<=daysInMonth(x);d0++){x.set(Calendar.DAY_OF_MONTH,d0);if(prefs.getBoolean(dayKey(x)+"_"+h,false))n++;}stats.addView(text(h+"  •  "+n+" days",14,false));}
    }
    void annual(){
        Calendar now=Calendar.getInstance();int year=now.get(Calendar.YEAR);
        LinearLayout c=card();c.addView(text("Your year at a glance",19,true));c.addView(text(year+" • Monthly habit completion",13,false));
        int sum=0;for(int m=0;m<12;m++){Calendar x=Calendar.getInstance();x.set(year,m,1);sum+=monthPercent(x);}
        c.addView(text("Average monthly progress: "+(sum/12)+"%",20,true));
        for(int m=0;m<12;m++){Calendar x=Calendar.getInstance();x.set(year,m,1);LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);TextView name=text(new SimpleDateFormat("MMMM",Locale.getDefault()).format(x.getTime()),14,true);row.addView(name,new LinearLayout.LayoutParams(0,-2,1));TextView pct=text(monthPercent(x)+"%",12,true);row.addView(pct);c.addView(row);TextView mini=text(miniCalendar(x),11,false);mini.setTextColor(MUTED);mini.setPadding(0,4,0,14);c.addView(mini);}
        LinearLayout note=card();note.addView(text("Yearly calendar",17,true));note.addView(text("Each month shows your overall completion. Your daily check-ins are saved on this device.",13,false));
    }
    String miniCalendar(Calendar month){
        Calendar x=(Calendar)month.clone();x.set(Calendar.DAY_OF_MONTH,1);
        StringBuilder b=new StringBuilder("S  M  T  W  T  F  S\n");
        int offset=x.get(Calendar.DAY_OF_WEEK)-1;
        for(int i=0;i<offset;i++)b.append("    ");
        for(int d=1;d<=month.getActualMaximum(Calendar.DAY_OF_MONTH);d++){
            x.set(Calendar.DAY_OF_MONTH,d);
            String mark=countDone(dayKey(x))>0?"•":" ";
            b.append(String.format(Locale.US,"%2d%s ",d,mark));
            if((offset+d)%7==0)b.append("\n");
        }
        return b.toString();
    }
    void profile(){
        LinearLayout c=card();c.addView(text("Your profile",20,true));c.addView(text("Add your details to make HABITX your personal tracker.",13,false));
        String[] keys={"name","age","goal","daily_target"};String[] labels={"Name","Age","Main goal","Daily habit target"};
        for(int i=0;i<keys.length;i++){String value=prefs.getString(keys[i],"");c.addView(text(labels[i]+": "+(value.isEmpty()?"Not added":value),15,false));}
        Button edit=new Button(this);edit.setText("Edit my details");edit.setAllCaps(false);c.addView(edit);
        edit.setOnClickListener(v->{LinearLayout form=column();EditText[] fields=new EditText[4];for(int i=0;i<4;i++){fields[i]=new EditText(this);fields[i].setSingleLine(true);fields[i].setHint(labels[i]);fields[i].setText(prefs.getString(keys[i],""));form.addView(fields[i]);}new AlertDialog.Builder(this).setTitle("Personal details").setView(form).setNegativeButton("Cancel",null).setPositiveButton("Save",(d,w)->{SharedPreferences.Editor e=prefs.edit();for(int i=0;i<4;i++)e.putString(keys[i],fields[i].getText().toString().trim());e.apply();renderPage();}).show();});
        LinearLayout s=card();s.addView(text("Your HABITX summary",17,true));s.addView(text("Active habits: "+habits.size(),14,false));s.addView(text("Tracking since: "+prefs.getString("profile_since",today()),14,false));
    }
}
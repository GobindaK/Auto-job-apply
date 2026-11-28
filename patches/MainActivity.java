package com.careerpilot.app;

import android.app.*;
import android.os.*;
import android.content.*;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.view.*;
import android.widget.*;
import androidx.core.content.FileProvider;
import org.json.*;
import java.io.*;
import java.util.*;

public class MainActivity extends Activity {
    private static final int PICK_RESUME=41;
    private LinearLayout root, jobsBox;
    private TextView resumeLabel, countLabel;
    private String resumePath="";
    private final ArrayList<JSONObject> jobs=new ArrayList<>();
    private android.content.SharedPreferences prefs;

    private int dp(int v){return (int)(v*getResources().getDisplayMetrics().density);}
    private TextView label(String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(0xff20242b);t.setPadding(0,dp(5),0,dp(5));return t;}
    private EditText field(String hint){EditText e=new EditText(this);e.setSingleLine(true);e.setHint(hint);return e;}
    private Button btn(String s,Runnable r){Button b=new Button(this);b.setText(s);b.setOnClickListener(v->r.run());return b;}
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}

    @Override public void onCreate(Bundle b){
        super.onCreate(b); prefs=getSharedPreferences("careerpilot",MODE_PRIVATE);
        resumePath=prefs.getString("resumePath",""); loadJobs(); render();
    }
    private void render(){
        ScrollView sc=new ScrollView(this); root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(18),dp(22),dp(18),dp(28));sc.addView(root);setContentView(sc);
        TextView title=label("CareerPilot",28);title.setTypeface(null,1);root.addView(title);
        root.addView(label("Job discovery • matching • application tracking",14));
        root.addView(label("YOUR RESUME",18));
        resumeLabel=label(resumePath.isEmpty()?"No resume selected":new File(resumePath).getName(),13);root.addView(resumeLabel);
        root.addView(btn("Import original PDF resume",()->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("application/pdf").addCategory(Intent.CATEGORY_OPENABLE),PICK_RESUME)));
        root.addView(btn("Share original resume PDF",this::shareResume));
        root.addView(label("JOB PORTALS",18));
        root.addView(label("Open Naukri in its official app if installed, otherwise in your browser. CareerPilot does not collect or store your Naukri password or OTP.",12));
        root.addView(btn("Open Naukri",this::openNaukri));
        root.addView(label("SEARCH PROFILE",18));
        EditText role=field("Target role");role.setText(prefs.getString("role","Senior C/C++ Network Engineer"));root.addView(role);
        EditText loc=field("Preferred location");loc.setText(prefs.getString("location","Bengaluru"));root.addView(loc);
        EditText ctc=field("Minimum CTC (LPA)");ctc.setInputType(2);ctc.setText(prefs.getString("ctc","18"));root.addView(ctc);
        EditText skills=new EditText(this);skills.setHint("Skills separated by commas");skills.setMinLines(3);
        skills.setText(prefs.getString("skills","C, C++, Linux, TCP/IP, UDP, DHCP, ARP, ICMP, packet processing, multithreading, IPC, socket programming, poll, epoll, QoS, Ethernet"));root.addView(skills);
        root.addView(btn("Save search profile",()->{prefs.edit().putString("role",role.getText().toString()).putString("location",loc.getText().toString()).putString("ctc",ctc.getText().toString()).putString("skills",skills.getText().toString()).apply();toast("Profile saved");}));
        root.addView(label("ADD A JOB",18));
        EditText company=field("Company");root.addView(company);
        EditText job=field("Job title");root.addView(job);
        EditText url=field("Job URL (https://...)");root.addView(url);
        EditText req=new EditText(this);req.setHint("Required skills, comma separated");req.setMinLines(2);root.addView(req);
        EditText salary=field("Salary range (optional)");root.addView(salary);
        root.addView(btn("Save job",()->{
            if(company.length()==0||job.length()==0){toast("Company and job title are required");return;}
            JSONObject o=new JSONObject();try{
                o.put("company",company.getText().toString().trim());o.put("title",job.getText().toString().trim());
                o.put("url",url.getText().toString().trim());o.put("skills",req.getText().toString().trim());
                o.put("salary",salary.getText().toString().trim());o.put("status","Saved");
                o.put("date",new java.text.SimpleDateFormat("yyyy-MM-dd",Locale.US).format(new Date()));
                o.put("score",score(o.optString("skills"),prefs.getString("skills","")));
                jobs.add(0,o);saveJobs();company.setText("");job.setText("");url.setText("");req.setText("");salary.setText("");renderJobs();toast("Job saved");
            }catch(Exception ex){toast("Unable to save job");}
        }));
        countLabel=label("",14);root.addView(countLabel);jobsBox=new LinearLayout(this);jobsBox.setOrientation(1);root.addView(jobsBox);renderJobs();
        root.addView(label("INTEGRATION STATUS",18));
        root.addView(label("AI matching: not connected. Job feeds: not connected. Naukri: opens the official app/site; no account credentials are stored and no private dashboard data is read. LinkedIn: connect only through an approved official OAuth integration. Applications must be reviewed and submitted by you.",12));
    }
    private int score(String req,String prof){
        if(req.trim().isEmpty())return 0;String p=prof.toLowerCase(Locale.ROOT);String[] a=req.toLowerCase(Locale.ROOT).split("[,;/|]+");int n=0,h=0;
        for(String x:a){x=x.trim();if(x.length()>1){n++;if(p.contains(x))h++;}}return n==0?0:(int)Math.round(h*100.0/n);
    }
    private void renderJobs(){
        if(jobsBox==null)return;jobsBox.removeAllViews();countLabel.setText("Tracked jobs: "+jobs.size());
        for(int i=0;i<jobs.size();i++){final int ix=i;JSONObject j=jobs.get(i);LinearLayout card=new LinearLayout(this);card.setOrientation(1);card.setPadding(dp(10),dp(8),dp(10),dp(8));card.setBackgroundColor(0xffeef2f7);
            TextView h=label(j.optString("company")+" — "+j.optString("title"),16);h.setTypeface(null,1);card.addView(h);
            card.addView(label("Match "+j.optInt("score")+"% • "+j.optString("status")+" • "+j.optString("date"),12));
            if(!j.optString("salary").isEmpty())card.addView(label("Salary: "+j.optString("salary"),12));
            LinearLayout row=new LinearLayout(this);Button open=new Button(this);open.setText("Open");open.setOnClickListener(v->openUrl(j.optString("url")));row.addView(open);
            Button status=new Button(this);status.setText("Status");status.setOnClickListener(v->setStatus(ix));row.addView(status);
            Button del=new Button(this);del.setText("Delete");del.setOnClickListener(v->{jobs.remove(ix);saveJobs();renderJobs();});row.addView(del);card.addView(row);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(9);jobsBox.addView(card,lp);
        }
    }
    private void setStatus(int i){String[] a={"Saved","Reviewing","Applied","Interview","Rejected","Offer"};new AlertDialog.Builder(this).setTitle("Application status").setItems(a,(d,w)->{try{jobs.get(i).put("status",a[w]);saveJobs();renderJobs();}catch(Exception e){}}).show();}
    private void openNaukri(){openUrl("https://www.naukri.com/mnj/dashboard");}
    private void openUrl(String s){try{if(!s.startsWith("https://")&&!s.startsWith("http://")){toast("Enter a valid URL first");return;}startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(s)));}catch(Exception e){toast("Cannot open link");}}
    private void shareResume(){if(resumePath.isEmpty()||!new File(resumePath).exists()){toast("Import your PDF first");return;}try{Uri u=FileProvider.getUriForFile(this,getPackageName()+".fileprovider",new File(resumePath));Intent i=new Intent(Intent.ACTION_SEND);i.setType("application/pdf");i.putExtra(Intent.EXTRA_STREAM,u);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(Intent.createChooser(i,"Share original resume"));}catch(Exception e){toast("Unable to share PDF");}}
    @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(r==PICK_RESUME&&c==RESULT_OK&&d!=null&&d.getData()!=null)try{
        Uri u=d.getData();String name="resume.pdf";try(android.database.Cursor cur=getContentResolver().query(u,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){if(cur!=null&&cur.moveToFirst())name=cur.getString(0);}
        File dir=new File(getFilesDir(),"resumes");dir.mkdirs();File out=new File(dir,"original_resume.pdf");
        try(InputStream in=getContentResolver().openInputStream(u);OutputStream os=new FileOutputStream(out)){byte[] b=new byte[8192];int n;while((n=in.read(b))>0)os.write(b,0,n);}
        resumePath=out.getAbsolutePath();prefs.edit().putString("resumePath",resumePath).apply();resumeLabel.setText("Imported: "+name);toast("Original resume imported");
    }catch(Exception e){toast("PDF import failed");}}
    private void loadJobs(){try{JSONArray a=new JSONArray(prefs.getString("jobs","[]"));for(int i=0;i<a.length();i++)jobs.add(a.getJSONObject(i));}catch(Exception e){}}
    private void saveJobs(){JSONArray a=new JSONArray();for(JSONObject j:jobs)a.put(j);prefs.edit().putString("jobs",a.toString()).apply();}
}
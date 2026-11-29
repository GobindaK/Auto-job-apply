package com.careerpilot.app;

import android.app.*;
import android.os.*;
import android.content.*;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.graphics.Typeface;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.widget.*;
import androidx.core.content.FileProvider;
import org.json.*;
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader;
import com.tom_roush.pdfbox.pdmodel.PDDocument;
import com.tom_roush.pdfbox.text.PDFTextStripper;
import java.io.*;
import java.net.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.*;

public class MainActivity extends Activity {
    static final int PICK_PDF=41, LIMIT=20;
    SharedPreferences prefs;
    LinearLayout content, navigation;
    String currentTab="Discover";
    ArrayList<JSONObject> saved=new ArrayList<>(), results=new ArrayList<>();
    ExecutorService worker=Executors.newSingleThreadExecutor();
    String resumePath="", resumeText="", aiToken="";
    TextView status;
    boolean busy=false;

    static final int INK=0xff17243b, MUTED=0xff64748b, BRAND=0xff3157d5, BG=0xfff4f6fb, SURFACE=0xffffffff, BORDER=0xffe2e8f0;
    int dp(int x){return (int)(x*getResources().getDisplayMetrics().density);}
    GradientDrawable shape(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));d.setStroke(dp(1),BORDER);return d;}
    TextView txt(String s,int z,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(z);t.setTextColor(bold?INK:MUTED);t.setPadding(0,dp(4),0,dp(4));t.setIncludeFontPadding(false);t.setLineSpacing(dp(3),1f);if(bold)t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));return t;}
    Button btn(String s,Runnable r){Button b=new Button(this);b.setText(s);b.setTextSize(13);b.setAllCaps(false);b.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));b.setGravity(android.view.Gravity.CENTER);b.setTextColor(BRAND);b.setMinHeight(dp(48));b.setPadding(dp(14),dp(9),dp(14),dp(9));b.setBackground(shape(0xffeef2ff,14));b.setContentDescription(s);b.setOnClickListener(v->r.run());return b;}
    Button primaryBtn(String s,Runnable r){Button b=btn(s,r);b.setTextColor(Color.WHITE);b.setBackground(shape(BRAND,14));return b;}
    EditText field(String h){EditText e=new EditText(this);e.setHint(h);e.setSingleLine(true);e.setTextSize(15);e.setTextColor(INK);e.setHintTextColor(MUTED);e.setPadding(dp(14),dp(11),dp(14),dp(11));e.setMinHeight(dp(50));e.setBackground(shape(SURFACE,12));e.setIncludeFontPadding(false);return e;}
    void addField(EditText e){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(10);content.addView(e,p);}
    String today(){return new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(new Date());}
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}

    public void onCreate(Bundle b){super.onCreate(b);PDFBoxResourceLoader.init(getApplicationContext());prefs=getSharedPreferences("careerpilot",0);resumePath=prefs.getString("resumePath","");resumeText=prefs.getString("resumeText","");load();loadImportedJobs();render();handleIncomingShare(getIntent());}
    void render(){
        LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(BG);
        ScrollView sc=new ScrollView(this);sc.setFillViewport(true);sc.setBackgroundColor(BG);
        LinearLayout page=new LinearLayout(this);page.setOrientation(1);page.setPadding(dp(18),dp(18),dp(18),dp(28));sc.addView(page);
        LinearLayout brand=new LinearLayout(this);brand.setOrientation(1);brand.setPadding(dp(18),dp(16),dp(18),dp(16));brand.setBackground(shape(SURFACE,18));
        TextView title=txt("CareerPilot",25,true);title.setTextColor(BRAND);brand.addView(title);
        brand.addView(txt("A clearer path to your next opportunity.",13,false));page.addView(brand);
        status=txt("Ready to discover roles",12,false);status.setPadding(dp(12),dp(10),dp(12),dp(10));status.setBackground(shape(0xffeaf0ff,12));
        LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,-2);sp.topMargin=dp(10);page.addView(status,sp);
        content=new LinearLayout(this);content.setOrientation(1);LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.topMargin=dp(4);page.addView(content,cp);
        root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
        navigation=new LinearLayout(this);navigation.setOrientation(0);navigation.setGravity(android.view.Gravity.CENTER);navigation.setPadding(dp(8),dp(6),dp(8),dp(6));navigation.setBackgroundColor(SURFACE);navigation.setElevation(dp(10));
        String[] labels={"Discover","Applied","Resume","Profile"};
        String[] targets={"Discover","Applications","Resume","Profile"};
        for(int i=0;i<labels.length;i++){
            final String target=targets[i];TextView item=txt(labels[i],12,true);item.setGravity(android.view.Gravity.CENTER);item.setMinHeight(dp(52));item.setFocusable(true);item.setClickable(true);item.setTag(target);item.setContentDescription(target.equals("Applications")?"Application tracker":target);
            item.setOnClickListener(v->show(target));
            navigation.addView(item,new LinearLayout.LayoutParams(0,dp(52),1));
        }
        root.addView(navigation,new LinearLayout.LayoutParams(-1,dp(64)));setContentView(root);show("Discover");
    }
    void updateNavigation(){
        if(navigation==null)return;
        for(int i=0;i<navigation.getChildCount();i++){
            TextView item=(TextView)navigation.getChildAt(i);String target=(String)item.getTag();boolean selected=target.equals(currentTab);
            item.setTextColor(selected?BRAND:MUTED);item.setTypeface(Typeface.create("sans-serif-medium",selected?Typeface.BOLD:Typeface.NORMAL));
            item.setBackground(selected?shape(0xffeaf0ff,13):shape(SURFACE,13));
        }
    }
    void show(String tab){currentTab=tab;content.removeAllViews();if(tab.equals("Discover"))discover();else if(tab.equals("Applications"))applications();else if(tab.equals("Resume"))resume();else profile();updateNavigation();}
    void head(String s){TextView h=txt(s,19,true);h.setPadding(0,dp(18),0,dp(9));content.addView(h);}
    void note(String s){TextView t=txt(s,13,false);t.setPadding(dp(14),dp(13),dp(14),dp(13));t.setBackground(shape(SURFACE,14));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(8);content.addView(t,p);}
    void gap(){Space v=new Space(this);content.addView(v,new LinearLayout.LayoutParams(1,dp(8)));}
    void discover(){
        head("Discover jobs");
        note("Search on LinkedIn or Naukri, then share a job to CareerPilot. Run AI Match to keep recommended roles scoring 70% or higher.");
        content.addView(primaryBtn("Enable Gmail job-alert access",()->{try{startActivity(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"));}catch(Exception e){toast("Open Android Settings → Notification access");}}));
        content.addView(btn("Refresh imported alerts",()->{results.clear();loadImportedJobs();show("Discover");toast("Loaded "+results.size()+" jobs");}));
        long lastAlert=prefs.getLong("lastJobAlertAt",0L);
        String alertLabel=lastAlert==0?"No Gmail job alert captured yet":"Last Gmail alert · "+new SimpleDateFormat("dd MMM, hh:mm a",Locale.getDefault()).format(new Date(lastAlert));
        content.addView(txt(alertLabel,12,false));
        head("Search job boards");
        LinearLayout searchRow=new LinearLayout(this);searchRow.setOrientation(0);
        searchRow.addView(btn("LinkedIn",()->open(linkedinJobsUrl(personalizedQuery(),prefs.getString("location","Bengaluru")))),new LinearLayout.LayoutParams(0,-2,1));
        searchRow.addView(btn("Naukri",()->open(naukriJobsUrl(personalizedQuery(),prefs.getString("location","Bengaluru")))),new LinearLayout.LayoutParams(0,-2,1));
        content.addView(searchRow);
        note("Tip: choose Share → CareerPilot on a job listing. Gmail alert import reads notification previews only; it does not open your inbox or sign in to job sites.");
        head("AI-reviewed shortlist · "+results.size());
        if(results.isEmpty())note("Your shortlist is empty. Share a LinkedIn or Naukri job, or enable Gmail notification access for job-alert previews.");
        for(JSONObject j:results)jobCard(j,true);
    }
    int score(JSONObject j){String p=candidateSkillText().toLowerCase(Locale.ROOT);String h=(j.optString("title")+" "+j.optString("description")+" "+j.optString("skills")).toLowerCase(Locale.ROOT);String[] a=p.split("[,;]+");int n=0,m=0;for(String x:a){x=x.trim();if(x.length()>1){n++;if(h.contains(x))m++;}}int skill=n==0?0:(m*65/n);String role=prefs.getString("role","").trim().toLowerCase(Locale.ROOT);int roleBonus=0;if(!role.isEmpty()){String[] rt=role.split("\\s+");for(String t:rt)if(t.length()>2&&h.contains(t))roleBonus+=7;roleBonus=Math.min(25,roleBonus);}String loc=prefs.getString("location","").trim().toLowerCase(Locale.ROOT);String jl=j.optString("location","").toLowerCase(Locale.ROOT);int locBonus=0;if(!loc.isEmpty()&&(jl.contains(loc)||loc.contains(jl)&&!jl.isEmpty()||jl.contains("remote")||jl.contains("india")))locBonus=10;return Math.min(100,skill+roleBonus+locBonus);}
    String candidateSkillText(){StringBuilder b=new StringBuilder(prefs.getString("skills","C, C++, Linux, TCP/IP, DPDK, 5G Core, DHCP, QoS, PFCP, UPF"));String[] known={"C++","Linux","TCP/IP","UDP","DPDK","eBPF","5G Core","UPF","SMF","PFCP","GTP","DHCP","QoS","Ethernet","socket programming","multithreading","IPC","ARP","ICMP"};String r=resumeText.toLowerCase(Locale.ROOT);for(String k:known)if(r.contains(k.toLowerCase(Locale.ROOT))&&!b.toString().toLowerCase(Locale.ROOT).contains(k.toLowerCase(Locale.ROOT)))b.append(", ").append(k);return b.toString();}
    String personalizedQuery(){String role=prefs.getString("role","Senior C/C++ Network Engineer");String skills=candidateSkillText();StringBuilder q=new StringBuilder(role);String[] a=skills.split("[,;]+");int count=0;for(String s:a){s=s.trim();if(s.length()>1&&count<6){q.append(" ").append(s);count++;}}String loc=prefs.getString("location","Bengaluru");if(!loc.isEmpty())q.append(" ").append(loc);return q.toString();}
    void jobCard(JSONObject j,boolean canSave){
        LinearLayout c=new LinearLayout(this);c.setOrientation(1);c.setPadding(dp(15),dp(14),dp(15),dp(14));c.setBackground(shape(SURFACE,17));c.setElevation(dp(1));
        LinearLayout.LayoutParams cardParams=new LinearLayout.LayoutParams(-1,-2);cardParams.bottomMargin=dp(12);content.addView(c,cardParams);
        c.addView(txt(j.optString("title","Job opening"),17,true));
        c.addView(txt(j.optString("company","Company not identified")+" · "+j.optString("location",prefs.getString("location","Bengaluru")),12,false));
        String source=j.optString("source","Job board");
        String scoreLabel=j.has("aiScore")?"AI match · "+j.optInt("aiScore")+"% · "+(j.optBoolean("aiRecommended")?"Recommended":"Not recommended"):"AI review pending · "+source;
        TextView scoreText=txt(scoreLabel,12,true);scoreText.setTextColor(j.has("aiScore")?BRAND:MUTED);c.addView(scoreText);
        if(j.has("aiSummary"))c.addView(txt(j.optString("aiSummary"),13,false));
        Button match=primaryBtn(busy?"AI matching…":"Run AI match",()->requestAiMatch(j));match.setEnabled(!busy);c.addView(match);
        String d=j.optString("description");if(d.length()>220)d=d.substring(0,220)+"…";if(!d.isEmpty())c.addView(txt(d,12,false));
        LinearLayout row=new LinearLayout(this);row.setOrientation(0);
        row.addView(btn("Open listing",()->open(j.optString("url"))),new LinearLayout.LayoutParams(0,-2,1));
        if(canSave)row.addView(btn("Save job",()->save(j)),new LinearLayout.LayoutParams(0,-2,1));
        else row.addView(btn("Update status",()->changeStatus(j)),new LinearLayout.LayoutParams(0,-2,1));
        c.addView(row);
    }
    void save(JSONObject j){for(JSONObject x:saved)if(x.optString("url").equals(j.optString("url"))){toast("Already saved");return;}try{JSONObject n=new JSONObject(j.toString());n.put("status","Saved");n.put("appliedDate","");saved.add(0,n);persist();toast("Job saved");}catch(Exception e){}}
    int appliedToday(){int n=0;for(JSONObject j:saved)if(j.optString("status").equals("Applied")&&j.optString("appliedDate").equals(today()))n++;return n;}
    void applications(){head("Applications");note("Keep your job search organised from saved roles to interviews and offers. Applied today: "+appliedToday()+" / "+LIMIT);content.addView(primaryBtn("＋ Add a job",this::manual));if(saved.isEmpty())note("No applications yet. Save a role from Discover or add one manually.");for(JSONObject j:saved)jobCard(j,false);}
    void changeStatus(JSONObject j){String[] a={"Saved","Reviewing","Applied","Interview","Rejected","Offer"};new AlertDialog.Builder(this).setTitle("Update status").setItems(a,(d,w)->{if(a[w].equals("Applied")&&!j.optString("status").equals("Applied")&&appliedToday()>=LIMIT){toast("Daily limit reached");return;}try{j.put("status",a[w]);if(a[w].equals("Applied"))j.put("appliedDate",today());persist();show("Applications");}catch(Exception e){}}).show();}
    void manual(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(dp(8),dp(8),dp(8),0);EditText co=field("Company"),ti=field("Job title"),url=field("Original job URL (optional)"),loc=field("Location"),sk=field("Skills or notes");url.setInputType(17);for(EditText e:new EditText[]{co,ti,url,loc,sk}){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(8);l.addView(e,p);}new AlertDialog.Builder(this).setTitle("Add a job").setView(l).setNegativeButton("Cancel",null).setPositiveButton("Save",(d,w)->{try{if(co.length()==0||ti.length()==0){toast("Company and title required");return;}String jobUrl=url.getText().toString().trim();if(!jobUrl.isEmpty()&&!jobUrl.startsWith("https://")&&!jobUrl.startsWith("http://")){toast("Enter a valid http or https URL");return;}JSONObject j=new JSONObject();j.put("company",co.getText());j.put("title",ti.getText());j.put("url",jobUrl);j.put("location",loc.getText());j.put("skills",sk.getText());j.put("description",sk.getText());j.put("source","Manual");j.put("status","Saved");saved.add(0,j);persist();show("Applications");}catch(Exception e){toast("Could not save job");}}).show();}
    void resume(){
        head("Resume");
        if(resumePath.isEmpty()){
            note("Add your PDF resume. Text is extracted on this phone so you can review it before using AI matching.");
            content.addView(primaryBtn("Import PDF resume",()->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("application/pdf").addCategory(Intent.CATEGORY_OPENABLE),PICK_PDF)));
        }else{
            note("Resume ready · "+resumeText.length()+" characters extracted");
            content.addView(txt(new File(resumePath).getName(),14,true));
            content.addView(btn("Preview extracted text",()->new AlertDialog.Builder(this).setTitle("Resume text preview").setMessage(resumeText.substring(0,Math.min(3000,resumeText.length()))).setPositiveButton("Close",null).show()));
            content.addView(btn("Replace PDF resume",()->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("application/pdf").addCategory(Intent.CATEGORY_OPENABLE),PICK_PDF)));
            content.addView(btn("Share original PDF",this::share));
            content.addView(btn("Update profile skills from resume",()->{String[] known={"C","C++","Linux","TCP/IP","UDP","DPDK","eBPF","5G Core","UPF","SMF","PFCP","GTP","DHCP","QoS","Ethernet","socket programming","multithreading","IPC","ARP","ICMP"};ArrayList<String> f=new ArrayList<>();for(String k:known)if(resumeText.toLowerCase(Locale.ROOT).contains(k.toLowerCase(Locale.ROOT)))f.add(k);prefs.edit().putString("skills",join(f)).apply();toast("Profile skills updated");}));
        }
        note("PDF text extraction runs locally. Scanned-image PDFs need OCR and may not produce readable text.");
    }
    String join(List<String> a){StringBuilder b=new StringBuilder();for(String x:a){if(b.length()>0)b.append(", ");b.append(x);}return b.toString();}
    void profile(){
        head("Profile");
        note("Keep your preferences current so your searches and AI match results stay relevant.");
        EditText name=field("Full name"),email=field("Email address"),phone=field("Mobile number");
        EditText role=field("Target role"),loc=field("Preferred location"),exp=field("Experience in years");
        EditText current=field("Current CTC (LPA)"),expected=field("Expected CTC (LPA)"),notice=field("Notice period (days)");
        EditText skills=new EditText(this);skills.setHint("Skills separated by commas");skills.setTextSize(15);skills.setTextColor(INK);skills.setHintTextColor(MUTED);skills.setPadding(dp(14),dp(12),dp(14),dp(12));skills.setMinLines(3);skills.setBackground(shape(SURFACE,12));
        EditText aiUrl=field("AI backend HTTPS URL");
        aiUrl.setText(prefs.getString("aiBackendUrl",""));
        name.setText(prefs.getString("candidateName",""));email.setText(prefs.getString("candidateEmail",""));email.setInputType(33);phone.setText(prefs.getString("candidatePhone",""));phone.setInputType(3);
        role.setText(prefs.getString("role","Senior C/C++ Network Engineer"));loc.setText(prefs.getString("location","Bengaluru"));
        exp.setText(prefs.getString("experience","3.5"));exp.setInputType(8194);current.setText(prefs.getString("currentCtc","7.8"));current.setInputType(8194);expected.setText(prefs.getString("expectedCtc","18"));expected.setInputType(8194);
        notice.setText(prefs.getString("noticePeriod","60"));notice.setInputType(2);
        skills.setText(prefs.getString("skills","C, C++, Linux, TCP/IP, DPDK, 5G Core, DHCP, QoS, PFCP, UPF, Ethernet"));
        head("Personal details");for(EditText e:new EditText[]{name,email,phone})addField(e);
        head("Job preferences");for(EditText e:new EditText[]{role,loc,exp,current,expected,notice})addField(e);
        LinearLayout.LayoutParams skillParams=new LinearLayout.LayoutParams(-1,dp(112));skillParams.bottomMargin=dp(10);content.addView(skills,skillParams);
        content.addView(primaryBtn("Save profile",()->{
            prefs.edit().putString("candidateName",name.getText().toString()).putString("candidateEmail",email.getText().toString())
            .putString("candidatePhone",phone.getText().toString()).putString("role",role.getText().toString())
            .putString("location",loc.getText().toString()).putString("experience",exp.getText().toString())
            .putString("currentCtc",current.getText().toString()).putString("expectedCtc",expected.getText().toString())
            .putString("noticePeriod",notice.getText().toString()).putString("skills",skills.getText().toString())
            .putString("aiBackendUrl",aiUrl.getText().toString().trim()).apply();toast("Profile saved on this phone");
        }));
        head("AI matching");
        note("Add your deployed HTTPS backend address. The access token is requested only when you match a job and stays in memory for this session. OpenAI credentials belong on the backend, never in this app.");
        addField(aiUrl);
        head("Job sources");
        note("Set job alerts on LinkedIn or Naukri and enable Gmail notifications. CareerPilot can import a job URL visible in a Gmail notification preview, or you can share a listing directly. It never asks for job-site passwords, OTPs or cookies.");
        content.addView(btn("Search matching jobs on LinkedIn",()->open(linkedinJobsUrl(personalizedQuery(),prefs.getString("location","Bengaluru")))));
        content.addView(btn("Search matching jobs on Naukri",()->open(naukriJobsUrl(personalizedQuery(),prefs.getString("location","Bengaluru")))));
        note("Your profile and resume stay on this phone unless you explicitly confirm an AI match. Then the extracted resume text and available job details are sent to your configured backend.");
    }
    String naukriJobsUrl(String keywords,String location){String k=keywords.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9+]+","-").replaceAll("^-|-$","");String l=location.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+","-").replaceAll("^-|-$","");String path=k.isEmpty()?"jobs":k+"-jobs";if(!l.isEmpty())path+="-in-"+l;return "https://www.naukri.com/"+path;}
    String linkedinJobsUrl(String keywords,String location){return Uri.parse("https://www.linkedin.com/jobs/search/").buildUpon().appendQueryParameter("keywords",keywords).appendQueryParameter("location",location).build().toString();}
    void open(String u){try{if(u.startsWith("https://")||u.startsWith("http://"))startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(u)));else toast("No valid URL");}catch(Exception e){toast("Cannot open link");}}
    void share(){if(resumePath.isEmpty()){toast("Import resume first");return;}try{Uri u=FileProvider.getUriForFile(this,getPackageName()+".fileprovider",new File(resumePath));Intent i=new Intent(Intent.ACTION_SEND);i.setType("application/pdf");i.putExtra(Intent.EXTRA_STREAM,u);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(Intent.createChooser(i,"Share resume"));}catch(Exception e){toast("Share failed");}}
    protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(r==PICK_PDF&&c==RESULT_OK&&d!=null&&d.getData()!=null){try{Uri u=d.getData();String name="resume.pdf";try(android.database.Cursor cur=getContentResolver().query(u,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){if(cur!=null&&cur.moveToFirst())name=cur.getString(0);}File dir=new File(getFilesDir(),"resumes");dir.mkdirs();File f=new File(dir,"original_resume.pdf");try(InputStream in=getContentResolver().openInputStream(u);OutputStream out=new FileOutputStream(f)){byte[] b=new byte[8192];int n;while((n=in.read(b))>0)out.write(b,0,n);}resumePath=f.getAbsolutePath();try(PDDocument doc=PDDocument.load(f)){resumeText=new PDFTextStripper().getText(doc);}prefs.edit().putString("resumePath",resumePath).putString("resumeText",resumeText).apply();toast("Imported "+name+"; extracted "+resumeText.length()+" characters");show("Resume");}catch(Exception e){toast("PDF import failed: "+e.getMessage());}}}

    void persistImportedJobs(){JSONArray all=new JSONArray();for(JSONObject item:results)all.put(item);prefs.edit().putString("importedJobs",all.toString()).apply();}
    void requestAiMatch(JSONObject job){
        if(busy){toast("An AI match is already running.");return;}
        String base=prefs.getString("aiBackendUrl","").trim();
        if(base.isEmpty()){toast("Set your deployed AI backend URL in Profile first.");show("Profile");return;}
        if(!base.startsWith("https://")){toast("AI backend URL must use HTTPS.");return;}
        if(resumeText.trim().isEmpty()){toast("Import a text-based PDF resume before AI matching.");show("Resume");return;}
        if(aiToken.isEmpty()){
            EditText token=field("Backend access token"); token.setInputType(129);
            LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(dp(18),dp(8),dp(18),0);
            box.addView(txt("Your resume text and this job description will be sent to your configured CareerPilot backend, which forwards them to OpenAI for matching. Do not continue unless you trust this backend.",12,false));box.addView(token);
            new AlertDialog.Builder(this).setTitle("Connect AI matching").setView(box).setNegativeButton("Cancel",null).setPositiveButton("Continue",(d,w)->{
                String entered=token.getText().toString().trim();if(entered.length()<32){toast("Access token must contain at least 32 characters.");return;}
                aiToken=entered;confirmAiSend(job);
            }).show();
        }else confirmAiSend(job);
    }
    void confirmAiSend(JSONObject job){
        new AlertDialog.Builder(this).setTitle("Send resume for AI matching?")
            .setMessage("CareerPilot will send your extracted resume text and this job's details to your configured backend and OpenAI. Continue?")
            .setNegativeButton("Cancel",null).setPositiveButton("Send and match",(d,w)->runAiMatch(job)).show();
    }
    void runAiMatch(JSONObject job){
        if(busy)return;busy=true;if(status!=null){status.setText("AI matching in progress…");status.setTextColor(BRAND);}
        show(currentTab);
        worker.execute(()->{
            HttpURLConnection conn=null;
            try{
                String base=prefs.getString("aiBackendUrl","").trim().replaceAll("/+$","");
                JSONObject req=new JSONObject();
                req.put("resumeText",resumeText.substring(0,Math.min(12000,resumeText.length())));
                req.put("targetRole",prefs.getString("role","Software Engineer"));
                req.put("preferredLocation",prefs.getString("location",""));
                req.put("experience",prefs.getString("experience",""));
                req.put("expectedSalary",prefs.getString("expectedCtc",""));
                req.put("jobTitle",job.optString("title","Job opening"));
                req.put("company",job.optString("company",""));
                req.put("jobLocation",job.optString("location",""));
                String description=job.optString("description",job.optString("skills",""));
                if(description.trim().isEmpty())description=job.optString("skills","");
                req.put("jobDescription",description.substring(0,Math.min(16000,description.length())));
                req.put("applicationUrl",job.optString("url",""));
                URL endpoint=new URL(base+"/api/v1/match");
                conn=(HttpURLConnection)endpoint.openConnection();conn.setRequestMethod("POST");
                conn.setConnectTimeout(15000);conn.setReadTimeout(60000);conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type","application/json; charset=utf-8");
                conn.setRequestProperty("Authorization","Bearer "+aiToken);
                byte[] payload=req.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
                try(OutputStream out=conn.getOutputStream()){out.write(payload);}
                int code=conn.getResponseCode();
                InputStream stream=code>=200&&code<300?conn.getInputStream():conn.getErrorStream();
                StringBuilder body=new StringBuilder();
                if(stream!=null)try(BufferedReader reader=new BufferedReader(new InputStreamReader(stream,java.nio.charset.StandardCharsets.UTF_8))){String line;while((line=reader.readLine())!=null)body.append(line);}
                if(code<200||code>=300)throw new IOException("Backend returned HTTP "+code+(body.length()>0?": "+body.toString():""));
                JSONObject response=new JSONObject(body.toString());
                int aiScore=response.optInt("score",-1);
                if(aiScore<0||aiScore>100)throw new IOException("AI service returned an invalid score.");
                job.put("aiScore",aiScore);job.put("aiRecommended",response.optBoolean("recommended",false));
                job.put("aiSummary",response.optString("summary",""));
                job.put("aiMatchedSkills",response.optJSONArray("matchedSkills")==null?"[]":response.optJSONArray("matchedSkills").toString());
                job.put("aiMissingSkills",response.optJSONArray("missingSkills")==null?"[]":response.optJSONArray("missingSkills").toString());
                job.put("aiReasons",response.optJSONArray("reasons")==null?"[]":response.optJSONArray("reasons").toString());
                job.put("aiResumeImprovements",response.optJSONArray("resumeImprovements")==null?"[]":response.optJSONArray("resumeImprovements").toString());
                runOnUiThread(()->{
                    busy=false;if(status!=null){status.setText("AI match complete · "+aiScore+"%");status.setTextColor(aiScore>=70&&job.optBoolean("aiRecommended",false)?0xff18794e: MUTED);}
                    if(aiScore<70||!job.optBoolean("aiRecommended",false)){results.remove(job);persistImportedJobs();}
                    else persistImportedJobs();
                    show("Discover");
                    String detail="AI match: "+aiScore+"%\n"+job.optString("aiSummary")+
                        "\n\nMatched skills: "+job.optString("aiMatchedSkills")+
                        "\nMissing skills: "+job.optString("aiMissingSkills")+
                        "\n\nReasons: "+job.optString("aiReasons")+
                        "\nResume improvements: "+job.optString("aiResumeImprovements");
                    new AlertDialog.Builder(this).setTitle(aiScore>=70&&job.optBoolean("aiRecommended",false)?"AI match recommended":"Below CareerPilot's 70% threshold").setMessage(detail).setPositiveButton("OK",null).show();
                });
            }catch(Exception e){runOnUiThread(()->{busy=false;if(status!=null){status.setText("AI matching failed · check backend settings");status.setTextColor(0xffb42318);}toast("AI matching failed: "+e.getMessage());show(currentTab);});}
            finally{if(conn!=null)conn.disconnect();}
        });
    }

    void loadImportedJobs(){try{JSONArray a=new JSONArray(prefs.getString("importedJobs","[]"));for(int i=0;i<a.length();i++)results.add(a.getJSONObject(i));}catch(Exception ignored){}}
    @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);handleIncomingShare(intent);}
    void handleIncomingShare(Intent intent){
        if(intent==null||!Intent.ACTION_SEND.equals(intent.getAction()))return;
        String shared=intent.getStringExtra(Intent.EXTRA_TEXT);
        if(shared==null||shared.trim().isEmpty())return;
        java.util.regex.Matcher matcher=java.util.regex.Pattern.compile("https?://[^\\s<>]+",java.util.regex.Pattern.CASE_INSENSITIVE).matcher(shared);
        String url="";while(matcher.find()){String candidate=matcher.group().replaceAll("[),.]+$","");try{Uri parsed=Uri.parse(candidate);String host=parsed.getHost()==null?"":parsed.getHost().toLowerCase(Locale.ROOT);String path=parsed.getPath()==null?"":parsed.getPath().toLowerCase(Locale.ROOT);boolean linkedInJob=(host.equals("linkedin.com")||host.endsWith(".linkedin.com"))&&path.contains("/jobs");boolean naukriJob=(host.equals("naukri.com")||host.endsWith(".naukri.com"))&&(path.contains("job-listings")||path.contains("/job/")||path.contains("job-details"));if(linkedInJob||naukriJob){url=candidate;break;}}catch(Exception ignored){}}
        if(url.isEmpty()){toast("Share a LinkedIn or Naukri job link to CareerPilot.");return;}
        for(JSONObject existing:results)if(existing.optString("url").equals(url)){toast("This job is already in CareerPilot.");show("Discover");return;}
        String title="Shared job opening";for(String line:shared.split("\\r?\\n")){String t=line.trim();if(!t.isEmpty()&&!t.startsWith("http")&&!t.toLowerCase(Locale.ROOT).contains("linkedin")&&!t.toLowerCase(Locale.ROOT).contains("naukri")&&!t.equalsIgnoreCase("share")){title=t;break;}}
        String source=url.contains("linkedin.com")?"LinkedIn":"Naukri";
        try{
            JSONObject job=new JSONObject();job.put("title",title);job.put("company","See original listing");job.put("url",url);job.put("location",prefs.getString("location","Bengaluru"));job.put("description",shared);job.put("skills",shared);job.put("source",source);job.put("status","Saved");
            results.add(0,job);persistImportedJobs();
            render();show("Discover");toast(source+" job imported. Run AI Match to evaluate it.");
        }catch(Exception e){toast("Could not import shared job: "+e.getMessage());}
    }
    void load(){try{JSONArray a=new JSONArray(prefs.getString("jobs","[]"));for(int i=0;i<a.length();i++)saved.add(a.getJSONObject(i));}catch(Exception e){}}
    void persist(){JSONArray a=new JSONArray();for(JSONObject j:saved)a.put(j);prefs.edit().putString("jobs",a.toString()).apply();}
    protected void onDestroy(){super.onDestroy();worker.shutdownNow();}
}
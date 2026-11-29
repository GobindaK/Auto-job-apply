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
    Button btn(String s,Runnable r){Button b=new Button(this);b.setText(s);b.setTextSize(13);b.setAllCaps(false);b.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));b.setGravity(android.view.Gravity.CENTER);b.setTextColor(BRAND);b.setMinHeight(dp(48));b.setPadding(dp(14),dp(9),dp(14),dp(9));b.setBackground(shape(0xffeef2ff,14));b.setContentDescription(s);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(8);b.setLayoutParams(p);b.setOnClickListener(v->r.run());return b;}
    Button primaryBtn(String s,Runnable r){Button b=btn(s,r);b.setTextColor(Color.WHITE);b.setBackground(shape(BRAND,14));return b;}
    EditText field(String h){EditText e=new EditText(this);e.setHint(h);e.setSingleLine(true);e.setTextSize(15);e.setTextColor(INK);e.setHintTextColor(MUTED);e.setPadding(dp(14),dp(11),dp(14),dp(11));e.setMinHeight(dp(50));e.setBackground(shape(SURFACE,12));e.setIncludeFontPadding(false);return e;}
    void addField(EditText e){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(10);content.addView(e,p);}
    void addLabeledField(String label,EditText input){
        TextView caption=txt(label,12,true);caption.setTextColor(MUTED);caption.setPadding(dp(2),dp(5),0,dp(5));content.addView(caption);
        addField(input);
    }
    String today(){return new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(new Date());}
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}

    public void onCreate(Bundle b){super.onCreate(b);PDFBoxResourceLoader.init(getApplicationContext());prefs=getSharedPreferences("careerpilot",0);resumePath=prefs.getString("resumePath","");resumeText=prefs.getString("resumeText","");aiToken=prefs.getString("backendAccessToken","");load();loadImportedJobs();render();handleIncomingShare(getIntent());}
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
        note("Search on LinkedIn or Naukri, then share a job to CareerPilot. AI Match keeps only recommended roles scoring 70% or higher.");
        head("AI matching");
        note("Import a PDF in Resume and add your deployed HTTPS backend in Profile. Each imported job card will then show Run AI match.");
        content.addView(btn("Open AI settings",()->show("Profile")));
        content.addView(primaryBtn("Enable Gmail job-alert access",()->{try{startActivity(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"));}catch(Exception e){toast("Open Android Settings → Notification access");}}));
        content.addView(btn("Refresh imported alerts",()->{results.clear();loadImportedJobs();show("Discover");toast("Loaded "+results.size()+" jobs");}));
        long lastAlert=prefs.getLong("lastJobAlertAt",0L);
        String alertLabel=lastAlert==0?"No Gmail job alert captured yet":"Last Gmail alert · "+new SimpleDateFormat("dd MMM, hh:mm a",Locale.getDefault()).format(new Date(lastAlert));
        content.addView(txt(alertLabel,12,false));
        head("Search job boards");
        LinearLayout searchRow=new LinearLayout(this);searchRow.setOrientation(0);
        LinearLayout.LayoutParams linkedinParams=new LinearLayout.LayoutParams(0,-2,1);linkedinParams.rightMargin=dp(4);
        LinearLayout.LayoutParams naukriParams=new LinearLayout.LayoutParams(0,-2,1);naukriParams.leftMargin=dp(4);
        searchRow.addView(btn("LinkedIn",()->open(linkedinJobsUrl(personalizedQuery(),prefs.getString("location","Bengaluru")))),linkedinParams);
        searchRow.addView(btn("Naukri",()->open(naukriJobsUrl(personalizedQuery(),prefs.getString("location","Bengaluru")))),naukriParams);
        content.addView(searchRow);
        note("Tip: choose Share → CareerPilot on a job listing. Gmail alert import reads notification previews only; it does not open your inbox or sign in to job sites.");
        head("AI-reviewed shortlist · "+results.size());
        if(results.isEmpty())note("Your shortlist is empty. Share a LinkedIn or Naukri job, or enable Gmail notification access for job-alert previews.");
        for(JSONObject j:results)jobCard(j,true);
    }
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
        c.addView(btn("Edit job details",()->editImportedJob(j)));
        Button match=primaryBtn(busy?"AI matching…":"Run AI match",()->requestAiMatch(j));match.setEnabled(!busy);c.addView(match);
        String d=j.optString("description");if(d.length()>220)d=d.substring(0,220)+"…";if(!d.isEmpty())c.addView(txt(d,12,false));
        LinearLayout row=new LinearLayout(this);row.setOrientation(0);
        LinearLayout.LayoutParams openParams=new LinearLayout.LayoutParams(0,-2,1);openParams.rightMargin=dp(4);
        LinearLayout.LayoutParams actionParams=new LinearLayout.LayoutParams(0,-2,1);actionParams.leftMargin=dp(4);
        row.addView(btn("Open listing",()->open(j.optString("url"))),openParams);
        if(canSave)row.addView(btn("Save job",()->save(j)),actionParams);
        else row.addView(btn("Update status",()->changeStatus(j)),actionParams);
        c.addView(row);
        c.addView(btn("Remove from list",()->confirmRemoveJob(j,canSave)));
    }
    void confirmRemoveJob(JSONObject job,boolean fromDiscover){
        new AlertDialog.Builder(this).setTitle("Remove this job?")
            .setMessage(fromDiscover?"This removes the job from your imported Discover shortlist.":"This removes the job from your Applications list.")
            .setNegativeButton("Cancel",null).setPositiveButton("Remove",(dialog,which)->{
                if(fromDiscover){results.remove(job);persistImportedJobs();show("Discover");}
                else{saved.remove(job);persist();show("Applications");}
                toast("Job removed from list");
            }).show();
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
        head("Your profile");
        note("Manage your personal details, job preferences and AI connection in one place. Job-board shortcuts are available on Discover.");
        EditText name=field("Full name"),email=field("Email address"),phone=field("Mobile number");
        EditText role=field("Target role"),loc=field("Preferred location"),exp=field("Experience in years");
        EditText current=field("Current CTC (LPA)"),expected=field("Expected CTC (LPA)"),notice=field("Notice period (days)");
        EditText skills=new EditText(this);skills.setHint("Skills separated by commas");skills.setTextSize(15);skills.setTextColor(INK);skills.setHintTextColor(MUTED);skills.setPadding(dp(14),dp(12),dp(14),dp(12));skills.setMinLines(3);skills.setBackground(shape(SURFACE,12));
        EditText aiUrl=field("AI backend HTTPS URL");
        aiUrl.setText(prefs.getString("aiBackendUrl",""));
        EditText backendToken=field("CareerPilot backend access token");
        backendToken.setInputType(129);
        backendToken.setText(prefs.getString("backendAccessToken",""));
        name.setText(prefs.getString("candidateName",""));email.setText(prefs.getString("candidateEmail",""));email.setInputType(33);phone.setText(prefs.getString("candidatePhone",""));phone.setInputType(3);
        role.setText(prefs.getString("role","Senior C/C++ Network Engineer"));loc.setText(prefs.getString("location","Bengaluru"));
        exp.setText(prefs.getString("experience","3.5"));exp.setInputType(8194);current.setText(prefs.getString("currentCtc","7.8"));current.setInputType(8194);expected.setText(prefs.getString("expectedCtc","18"));expected.setInputType(8194);
        notice.setText(prefs.getString("noticePeriod","60"));notice.setInputType(2);
        skills.setText(prefs.getString("skills","C, C++, Linux, TCP/IP, DPDK, 5G Core, DHCP, QoS, PFCP, UPF, Ethernet"));
        head("Personal details");
        note("Basic contact information for your profile.");
        addLabeledField("Full name",name);addLabeledField("Email address",email);addLabeledField("Mobile number",phone);
        head("Job preferences");
        note("These preferences are included when CareerPilot searches and evaluates a job.");
        addLabeledField("Target role",role);addLabeledField("Preferred location",loc);addLabeledField("Experience (years)",exp);
        addLabeledField("Current CTC (LPA)",current);addLabeledField("Expected CTC (LPA)",expected);addLabeledField("Notice period (days)",notice);
        addLabeledField("Skills",skills);
        head("AI matching connection");
        note("Configure this once. Every job uses the same backend URL and access token. The token is stored locally on this phone; keep your device protected. Your OpenAI API key stays on Render and must never be entered here.");
        addLabeledField("Backend HTTPS URL",aiUrl);
        addLabeledField("Shared backend access token",backendToken);
        content.addView(primaryBtn("Save profile",()->{
            prefs.edit().putString("candidateName",name.getText().toString()).putString("candidateEmail",email.getText().toString())
            .putString("candidatePhone",phone.getText().toString()).putString("role",role.getText().toString())
            .putString("location",loc.getText().toString()).putString("experience",exp.getText().toString())
            .putString("currentCtc",current.getText().toString()).putString("expectedCtc",expected.getText().toString())
            .putString("noticePeriod",notice.getText().toString()).putString("skills",skills.getText().toString())
            .putString("aiBackendUrl",aiUrl.getText().toString().trim())
            .putString("backendAccessToken",backendToken.getText().toString().trim()).apply();
            aiToken=backendToken.getText().toString().trim();toast("Profile and AI settings saved on this phone");
        }));
        note("Your profile and resume stay on this phone unless you confirm an AI match. Then selected preferences, extracted resume text and available job details are sent to your configured backend. The original listing URL stays on this phone.");
    }
    String naukriJobsUrl(String keywords,String location){String k=keywords.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9+]+","-").replaceAll("^-|-$","");String l=location.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+","-").replaceAll("^-|-$","");String path=k.isEmpty()?"jobs":k+"-jobs";if(!l.isEmpty())path+="-in-"+l;return "https://www.naukri.com/"+path;}
    String linkedinJobsUrl(String keywords,String location){return Uri.parse("https://www.linkedin.com/jobs/search/").buildUpon().appendQueryParameter("keywords",keywords).appendQueryParameter("location",location).build().toString();}
    void open(String u){try{if(u.startsWith("https://")||u.startsWith("http://"))startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(u)));else toast("No valid URL");}catch(Exception e){toast("Cannot open link");}}
    void share(){if(resumePath.isEmpty()){toast("Import resume first");return;}try{Uri u=FileProvider.getUriForFile(this,getPackageName()+".fileprovider",new File(resumePath));Intent i=new Intent(Intent.ACTION_SEND);i.setType("application/pdf");i.putExtra(Intent.EXTRA_STREAM,u);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(Intent.createChooser(i,"Share resume"));}catch(Exception e){toast("Share failed");}}
    protected void onActivityResult(int requestCode,int resultCode,Intent data){
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode!=PICK_PDF||resultCode!=RESULT_OK||data==null||data.getData()==null)return;
        final Uri selectedUri=data.getData();final String returnTab=currentTab;
        if(status!=null){status.setText("Importing PDF resume…");status.setTextColor(BRAND);}
        show("Resume");
        worker.execute(()->{
            try{
                String displayName="resume.pdf";
                try(android.database.Cursor cursor=getContentResolver().query(selectedUri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){
                    if(cursor!=null&&cursor.moveToFirst()){String found=cursor.getString(0);if(found!=null&&!found.trim().isEmpty())displayName=found;}
                }
                File directory=new File(getFilesDir(),"resumes");if(!directory.exists()&&!directory.mkdirs())throw new IOException("Could not create resume storage");
                File temporaryFile=new File(directory,"resume_import.tmp.pdf");
                File file=new File(directory,"original_resume.pdf");
                try(InputStream input=getContentResolver().openInputStream(selectedUri);OutputStream output=new FileOutputStream(temporaryFile)){
                    if(input==null)throw new IOException("Could not open selected PDF");
                    byte[] buffer=new byte[8192];int count;while((count=input.read(buffer))>0)output.write(buffer,0,count);
                }
                String extracted;
                try(PDDocument document=PDDocument.load(temporaryFile)){extracted=new PDFTextStripper().getText(document);}
                java.nio.file.Files.move(temporaryFile.toPath(),file.toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                final String finalName=displayName,finalText=extracted,finalPath=file.getAbsolutePath();
                prefs.edit().putString("resumePath",finalPath).putString("resumeText",finalText).apply();
                runOnUiThread(()->{
                    resumePath=finalPath;resumeText=finalText;
                    if(status!=null){status.setText("Resume imported · "+finalText.length()+" characters");status.setTextColor(0xff18794e);}
                    show(returnTab);toast("Imported "+finalName+" · "+finalText.length()+" characters extracted");
                });
            }catch(Exception error){
                runOnUiThread(()->{
                    if(status!=null){status.setText("Resume import failed · choose another PDF");status.setTextColor(0xffb42318);}
                    show(returnTab);toast("PDF import failed: "+error.getMessage());
                });
            }
        });
    }

    void persistImportedJobs(){JSONArray all=new JSONArray();for(JSONObject item:results)all.put(item);prefs.edit().putString("importedJobs",all.toString()).apply();}
    void editImportedJob(JSONObject job){
        LinearLayout form=new LinearLayout(this);form.setOrientation(1);form.setPadding(dp(8),dp(8),dp(8),0);
        EditText title=field("Job title");title.setText(job.optString("title",""));
        EditText company=field("Company");company.setText(job.optString("company",""));
        EditText location=field("Job location");location.setText(job.optString("location",""));
        EditText description=new EditText(this);description.setHint("Paste the full job description and requirements");description.setText(job.optString("description","").replaceAll("https?://[^\\s<>]+"," ").trim());description.setTextSize(14);description.setTextColor(INK);description.setHintTextColor(MUTED);description.setGravity(android.view.Gravity.TOP);description.setPadding(dp(14),dp(12),dp(14),dp(12));description.setMinLines(7);description.setMaxLines(12);description.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);description.setBackground(shape(SURFACE,12));
        for(EditText e:new EditText[]{title,company,location}){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(8);form.addView(e,p);}
        form.addView(txt("Paste the job responsibilities, required skills and qualifications from the LinkedIn listing. The listing URL remains saved separately.",12,false));
        LinearLayout.LayoutParams dpms=new LinearLayout.LayoutParams(-1,dp(190));dpms.topMargin=dp(8);form.addView(description,dpms);
        new AlertDialog.Builder(this).setTitle("Edit imported job").setView(form).setNegativeButton("Cancel",null).setPositiveButton("Save details",(dialog,which)->{
            String desc=description.getText().toString().trim();
            if(desc.isEmpty()){toast("Paste the job description before matching.");return;}
            try{job.put("title",title.getText().toString().trim().isEmpty()?"Job opening":title.getText().toString().trim());job.put("company",company.getText().toString().trim());job.put("location",location.getText().toString().trim());job.put("description",desc);job.put("skills",desc);if(results.contains(job))persistImportedJobs();else persist();show(currentTab);toast("Job details saved. You can run AI Match now.");}catch(Exception e){toast("Could not save job details.");}
        }).show();
    }

    void requestAiMatch(JSONObject job){
        if(busy){toast("An AI match is already running.");return;}
        String base=prefs.getString("aiBackendUrl","").trim();
        if(base.isEmpty()){toast("Set your deployed AI backend URL in Profile first.");show("Profile");return;}
        if(!base.startsWith("https://")){toast("AI backend URL must use HTTPS.");return;}
        if(resumeText.trim().isEmpty()){toast("Import a text-based PDF resume before AI matching.");show("Resume");return;}
        String availableDescription=job.optString("description",job.optString("skills","")).replaceAll("https?://[^\\s<>]+"," ").trim();
        if(availableDescription.isEmpty()){toast("This shared listing contains only a link. Add the full job description first.");editImportedJob(job);return;}
        aiToken=prefs.getString("backendAccessToken",aiToken);
        if(aiToken.isEmpty()){
            EditText token=field("Backend access token"); token.setInputType(129);
            LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(dp(18),dp(8),dp(18),0);
            box.addView(txt("Your resume text, selected job preferences and available job details will be sent to your configured CareerPilot backend and forwarded to OpenAI. The original listing URL is not sent for matching. Continue only if you trust this service.",12,false));box.addView(token);
            new AlertDialog.Builder(this).setTitle("Connect AI matching").setView(box).setNegativeButton("Cancel",null).setPositiveButton("Continue",(d,w)->{
                String entered=token.getText().toString().trim();if(entered.length()<32){toast("Access token must contain at least 32 characters.");return;}
                aiToken=entered;prefs.edit().putString("backendAccessToken",entered).apply();confirmAiSend(job);
            }).show();
        }else confirmAiSend(job);
    }
    void confirmAiSend(JSONObject job){
        new AlertDialog.Builder(this).setTitle("Send resume for AI matching?")
            .setMessage("CareerPilot will send your extracted resume text, target role, preferred location, experience, expected salary and available job details to your configured backend and OpenAI. The original listing URL stays on this phone. A short alert preview may not include the full job description, so verify the original listing. Continue?")
            .setNegativeButton("Cancel",null).setPositiveButton("Send and match",(d,w)->runAiMatch(job)).show();
    }
    void runAiMatch(JSONObject job){
        if(busy)return;final String returnTab=currentTab;final boolean fromDiscover=results.contains(job);
        busy=true;if(status!=null){status.setText("AI matching in progress…");status.setTextColor(BRAND);}
        show(returnTab);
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
                description=description.replaceAll("https?://[^\\s<>]+"," ").trim();
                req.put("jobDescription",description.substring(0,Math.min(16000,description.length())));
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
                    if(fromDiscover){
                        if(aiScore<70||!job.optBoolean("aiRecommended",false))results.remove(job);
                        persistImportedJobs();
                    }else persist();
                    show(returnTab);
                    String detail="AI match: "+aiScore+"%\n"+job.optString("aiSummary")+
                        "\n\nMatched skills: "+job.optString("aiMatchedSkills")+
                        "\nMissing skills: "+job.optString("aiMissingSkills")+
                        "\n\nReasons: "+job.optString("aiReasons")+
                        "\nResume improvements: "+job.optString("aiResumeImprovements");
                    new AlertDialog.Builder(this).setTitle(aiScore>=70&&job.optBoolean("aiRecommended",false)?"AI match recommended":"Below CareerPilot's 70% threshold").setMessage(detail).setPositiveButton("OK",null).show();
                });
            }catch(Exception e){runOnUiThread(()->{busy=false;if(status!=null){status.setText("AI matching failed · check backend settings");status.setTextColor(0xffb42318);}toast("AI matching failed: "+e.getMessage());show(returnTab);});}
            finally{if(conn!=null)conn.disconnect();}
        });
    }

    void loadImportedJobs(){try{JSONArray a=new JSONArray(prefs.getString("importedJobs","[]"));for(int i=0;i<a.length();i++)results.add(a.getJSONObject(i));}catch(Exception ignored){}}
    @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);handleIncomingShare(intent);}
    void handleIncomingShare(Intent intent){
        if(intent==null||!Intent.ACTION_SEND.equals(intent.getAction()))return;
        String shared=intent.getStringExtra(Intent.EXTRA_TEXT);
        if(shared==null||shared.trim().isEmpty())shared=intent.getStringExtra(Intent.EXTRA_SUBJECT);
        if(shared==null||shared.trim().isEmpty())return;
        java.util.regex.Matcher matcher=java.util.regex.Pattern.compile("https?://[^\\s<>]+",java.util.regex.Pattern.CASE_INSENSITIVE).matcher(shared);
        String url="";while(matcher.find()){String candidate=matcher.group().replaceAll("[),.]+$","");try{Uri parsed=Uri.parse(candidate);String host=parsed.getHost()==null?"":parsed.getHost().toLowerCase(Locale.ROOT);String path=parsed.getPath()==null?"":parsed.getPath().toLowerCase(Locale.ROOT);boolean linkedInJob=(host.equals("linkedin.com")||host.endsWith(".linkedin.com"))&&path.contains("/jobs");boolean naukriJob=(host.equals("naukri.com")||host.endsWith(".naukri.com"))&&(path.contains("job-listings")||path.contains("/job/")||path.contains("job-details"));if(linkedInJob||naukriJob){url=candidate;break;}}catch(Exception ignored){}}
        if(url.isEmpty()){toast("Share a LinkedIn or Naukri job link to CareerPilot.");return;}
        for(JSONObject existing:results)if(existing.optString("url").equals(url)){toast("This job is already in CareerPilot.");show("Discover");return;}
        String source=url.contains("linkedin.com")?"LinkedIn":"Naukri";
        JSONObject job=new JSONObject();
        try{
            String title=intent.getStringExtra(Intent.EXTRA_SUBJECT);
            if(title==null||title.trim().isEmpty()||title.equalsIgnoreCase("Share"))title=firstUsefulShareLine(shared);
            job.put("title",title.isEmpty()?"Importing job details…":title);
            job.put("company","");job.put("url",url);job.put("location",prefs.getString("location","Bengaluru"));
            String sharedDetails=removeSharedUrls(shared);
            job.put("description",sharedDetails);job.put("skills",sharedDetails);job.put("source",source);job.put("status","Saved");
            results.add(0,job);persistImportedJobs();render();show("Discover");
            toast("Importing job details automatically…");
            final String sharedPayload=shared;
            worker.execute(()->{
                JSONObject extracted=fetchPublicJobDetails(url);
                runOnUiThread(()->{
                    try{
                        if(extracted!=null){
                            String extractedTitle=extracted.optString("title","").trim();
                            String extractedDescription=extracted.optString("description","").trim();
                            if(!extractedTitle.isEmpty()&&!extractedTitle.equalsIgnoreCase("Job opening"))job.put("title",extractedTitle);
                            String company=extracted.optString("company","").trim();if(!company.isEmpty())job.put("company",company);
                            String location=extracted.optString("location","").trim();if(!location.isEmpty())job.put("location",location);
                            if(extractedDescription.length()>job.optString("description","").length())job.put("description",extractedDescription);
                        }
                        String description=job.optString("description","").trim();
                        job.put("skills",description);
                        persistImportedJobs();show("Discover");
                        if(description.length()>80)toast("Job imported with details. Ready for AI matching.");
                        else toast(source+" link imported. The site did not expose the full description; open the listing or use Edit only if needed.");
                    }catch(Exception e){toast("Job imported; some details could not be extracted.");}
                });
            });
        }catch(Exception e){toast("Could not import shared job: "+e.getMessage());}
    }
    String firstUsefulShareLine(String shared){
        for(String line:shared.split("\\r?\\n")){String t=line.trim();if(!t.isEmpty()&&!t.startsWith("http")&&!t.equalsIgnoreCase("share")&&!t.toLowerCase(Locale.ROOT).contains("linkedin")&&!t.toLowerCase(Locale.ROOT).contains("naukri"))return t;}
        return "Job opening";
    }
    String removeSharedUrls(String shared){return shared.replaceAll("https?://[^\\s<>]+"," ").replaceAll("(?i)\\b(share|linkedin|naukri)\\b"," ").trim();}
    JSONObject fetchPublicJobDetails(String address){
        HttpURLConnection connection=null;
        try{
            URL url=new URL(address);connection=(HttpURLConnection)url.openConnection();connection.setInstanceFollowRedirects(true);
            connection.setRequestMethod("GET");connection.setConnectTimeout(8000);connection.setReadTimeout(10000);
            connection.setRequestProperty("User-Agent","Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/124.0 Mobile Safari/537.36");
            connection.setRequestProperty("Accept","text/html,application/xhtml+xml");connection.setRequestProperty("Accept-Language","en-US,en;q=0.8");
            int code=connection.getResponseCode();if(code<200||code>=300)return null;
            String type=connection.getContentType();if(type!=null&&!type.toLowerCase(Locale.ROOT).contains("html"))return null;
            StringBuilder html=new StringBuilder();try(InputStream in=connection.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
                byte[] buffer=new byte[8192];int count,total=0;while((count=in.read(buffer))>0&&total<1200000){int allowed=Math.min(count,1200000-total);out.write(buffer,0,allowed);total+=allowed;if(total>=1200000)break;}
                html.append(new String(out.toByteArray(),java.nio.charset.StandardCharsets.UTF_8));
            }
            return parsePublicJobHtml(html.toString());
        }catch(Exception ignored){return null;}finally{if(connection!=null)connection.disconnect();}
    }
    JSONObject parsePublicJobHtml(String html){
        JSONObject result=new JSONObject();
        try{
            java.util.regex.Matcher scripts=java.util.regex.Pattern.compile("(?is)<script[^>]*type=[\\\"']application/ld\\+json[\\\"'][^>]*>(.*?)</script>").matcher(html);
            while(scripts.find()){
                String json=htmlDecode(scripts.group(1).trim());
                try{
                    Object root=new JSONTokener(json).nextValue();
                    JSONObject posting=findJobPosting(root);
                    if(posting!=null){
                        putIfPresent(result,"title",posting.optString("title",""));
                        putIfPresent(result,"description",htmlToText(posting.optString("description","")));
                        Object organization=posting.opt("hiringOrganization");if(organization instanceof JSONObject)putIfPresent(result,"company",((JSONObject)organization).optString("name",""));
                        Object place=posting.opt("jobLocation");JSONObject address=findAddress(place);if(address!=null){String locality=address.optString("addressLocality","");String region=address.optString("addressRegion","");putIfPresent(result,"location",(locality+" "+region).trim());}
                        if(result.length()>0)return result;
                    }
                }catch(Exception ignored){}
            }
            if(!result.has("title"))putIfPresent(result,"title",metaContent(html,"og:title"));
            if(!result.has("title")){java.util.regex.Matcher title=java.util.regex.Pattern.compile("(?is)<title[^>]*>(.*?)</title>").matcher(html);if(title.find())putIfPresent(result,"title",htmlToText(title.group(1)));}
            if(!result.has("description"))putIfPresent(result,"description",htmlToText(metaContent(html,"og:description")));
            if(!result.has("description"))putIfPresent(result,"description",htmlToText(metaContent(html,"description")));
            putIfPresent(result,"company",metaContent(html,"og:site_name"));
        }catch(Exception ignored){}
        return result.length()==0?null:result;
    }
    JSONObject findJobPosting(Object value){
        if(value instanceof JSONObject){
            JSONObject object=(JSONObject)value;Object type=object.opt("@type");
            if(type instanceof String&&((String)type).equalsIgnoreCase("JobPosting"))return object;
            if(type instanceof JSONArray){JSONArray types=(JSONArray)type;for(int i=0;i<types.length();i++)if("JobPosting".equalsIgnoreCase(types.optString(i)))return object;}
            if(object.has("@graph"))return findJobPosting(object.opt("@graph"));
            for(java.util.Iterator<String> it=object.keys();it.hasNext();){Object child=object.opt(it.next());JSONObject found=findJobPosting(child);if(found!=null)return found;}
        }else if(value instanceof JSONArray){JSONArray array=(JSONArray)value;for(int i=0;i<array.length();i++){JSONObject found=findJobPosting(array.opt(i));if(found!=null)return found;}}
        return null;
    }
    JSONObject findAddress(Object value){
        if(value instanceof JSONArray){JSONArray a=(JSONArray)value;for(int i=0;i<a.length();i++){JSONObject found=findAddress(a.opt(i));if(found!=null)return found;}}
        if(value instanceof JSONObject){JSONObject o=(JSONObject)value;if(o.has("address"))return findAddress(o.opt("address"));if(o.has("addressLocality")||o.has("addressRegion"))return o;}
        return null;
    }
    String metaContent(String html,String key){
        java.util.regex.Matcher tags=java.util.regex.Pattern.compile("(?is)<meta\\b[^>]*(?:property|name)=[\\\"']"+java.util.regex.Pattern.quote(key)+"[\\\"'][^>]*>").matcher(html);
        if(!tags.find())return "";java.util.regex.Matcher content=java.util.regex.Pattern.compile("(?is)content=[\\\"'](.*?)[\\\"']").matcher(tags.group());return content.find()?htmlDecode(content.group(1)):"";
    }
    String htmlToText(String html){return htmlDecode(html.replaceAll("(?is)<(script|style)[^>]*>.*?</\\\\1>"," ").replaceAll("(?i)<br\\s*/?>","\\n").replaceAll("(?i)</(p|div|li|h[1-6])>","\\n").replaceAll("<[^>]+>"," ").replaceAll("\\s+"," ").trim());}
    String htmlDecode(String value){return value.replace("&amp;","&").replace("&lt;","<").replace("&gt;",">").replace("&quot;","\\\"").replace("&#39;","'").replace("&nbsp;"," ").replace("&#x2F;","/").replace("\\u003c","<").replace("\\u003e",">").replace("\\u0026","&");}
    void putIfPresent(JSONObject object,String key,String value){if(value!=null&&!value.trim().isEmpty())try{object.put(key,value.trim());}catch(Exception ignored){}}
    void load(){try{JSONArray a=new JSONArray(prefs.getString("jobs","[]"));for(int i=0;i<a.length();i++)saved.add(a.getJSONObject(i));}catch(Exception e){}}
    void persist(){JSONArray a=new JSONArray();for(JSONObject j:saved)a.put(j);prefs.edit().putString("jobs",a.toString()).apply();}
    protected void onDestroy(){super.onDestroy();worker.shutdownNow();}
}
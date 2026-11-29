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
    LinearLayout content;
    ArrayList<JSONObject> saved=new ArrayList<>(), results=new ArrayList<>();
    ExecutorService worker=Executors.newSingleThreadExecutor();
    String resumePath="", resumeText="", aiToken="";
    TextView status;
    boolean busy=false;

    static final int INK=0xff17243b, MUTED=0xff64748b, BRAND=0xff3157d5, BG=0xfff5f7fb, SURFACE=0xffffffff;
    int dp(int x){return (int)(x*getResources().getDisplayMetrics().density);}
    GradientDrawable shape(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    TextView txt(String s,int z,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(z);t.setTextColor(bold?INK:MUTED);t.setPadding(0,dp(5),0,dp(5));t.setLineSpacing(dp(2),1f);if(bold)t.setTypeface(null,Typeface.BOLD);return t;}
    Button btn(String s,Runnable r){Button b=new Button(this);b.setText(s);b.setTextSize(13);b.setAllCaps(false);b.setTextColor(BRAND);b.setMinHeight(dp(48));b.setPadding(dp(12),dp(8),dp(12),dp(8));b.setBackground(shape(0xffe9efff,14));b.setOnClickListener(v->r.run());return b;}
    EditText field(String h){EditText e=new EditText(this);e.setHint(h);e.setSingleLine(true);return e;}
    String today(){return new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(new Date());}
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}

    public void onCreate(Bundle b){super.onCreate(b);PDFBoxResourceLoader.init(getApplicationContext());prefs=getSharedPreferences("careerpilot",0);resumePath=prefs.getString("resumePath","");resumeText=prefs.getString("resumeText","");load();loadImportedJobs();render();handleIncomingShare(getIntent());}
    void render(){
        ScrollView sc=new ScrollView(this);sc.setFillViewport(true);sc.setBackgroundColor(BG);
        LinearLayout page=new LinearLayout(this);page.setOrientation(1);page.setPadding(dp(18),dp(20),dp(18),dp(32));sc.addView(page);setContentView(sc);
        LinearLayout brand=new LinearLayout(this);brand.setOrientation(1);brand.setPadding(dp(16),dp(15),dp(16),dp(15));brand.setBackground(shape(SURFACE,18));
        TextView title=txt("CareerPilot",26,true);title.setTextColor(BRAND);brand.addView(title);
        brand.addView(txt("Your next opportunity starts here.",14,false));page.addView(brand);
        LinearLayout tabs=new LinearLayout(this);tabs.setPadding(0,dp(12),0,dp(8));
        for(String tab:new String[]{"Discover","Applications","Resume","Profile"}){Button b=btn(tab,()->show(tab));b.setTextSize(12);tabs.addView(b,new LinearLayout.LayoutParams(0,dp(48),1));}
        page.addView(tabs);
        status=txt("Ready",12,false);status.setPadding(dp(2),dp(4),0,dp(8));page.addView(status);
        content=new LinearLayout(this);content.setOrientation(1);page.addView(content);show("Discover");
    }
    void show(String tab){content.removeAllViews();if(tab.equals("Discover"))discover();else if(tab.equals("Applications"))applications();else if(tab.equals("Resume"))resume();else profile();}
    void head(String s){TextView h=txt(s,20,true);h.setPadding(0,dp(12),0,dp(8));content.addView(h);}
    void note(String s){TextView t=txt(s,13,false);t.setPadding(dp(12),dp(10),dp(12),dp(10));t.setBackground(shape(SURFACE,14));content.addView(t);}
    void gap(){Space v=new Space(this);content.addView(v,new LinearLayout.LayoutParams(1,dp(8)));}
    void discover(){
        head("Find your next role");
        note("Import jobs from LinkedIn or Naukri, then use AI Match to compare them with your resume. Only recommended matches of 70% or higher stay in your shortlist.");
        gap();
        content.addView(btn("Enable Gmail job-alert access",()->{try{startActivity(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"));}catch(Exception e){toast("Open Android Settings → Notification access");}}));
        content.addView(btn("Refresh job alerts",()->{results.clear();loadImportedJobs();show("Discover");toast("Loaded "+results.size()+" imported jobs");}));
        long lastAlert=prefs.getLong("lastLinkedInAlertAt",0L);
        content.addView(txt(lastAlert==0?"Waiting for a LinkedIn job-alert notification":"Last alert: "+new SimpleDateFormat("dd MMM, hh:mm a",Locale.getDefault()).format(new Date(lastAlert)),12,false));
        gap();
        head("Search jobs");
        content.addView(btn("Search LinkedIn",()->open(linkedinJobsUrl(personalizedQuery(),prefs.getString("location","Bengaluru")))));
        content.addView(btn("Search Naukri",()->open(naukriJobsUrl(personalizedQuery(),prefs.getString("location","Bengaluru")))));
        content.addView(txt("After finding a role, use Share → CareerPilot to add its original listing link.",12,false));
        gap();
        head("Your shortlist ("+results.size()+")");
        if(results.isEmpty())note("No jobs yet. Share a job from LinkedIn or Naukri, or wait for an eligible Gmail job alert.");
        for(JSONObject j:results)jobCard(j,true);
    }
    int score(JSONObject j){String p=candidateSkillText().toLowerCase(Locale.ROOT);String h=(j.optString("title")+" "+j.optString("description")+" "+j.optString("skills")).toLowerCase(Locale.ROOT);String[] a=p.split("[,;]+");int n=0,m=0;for(String x:a){x=x.trim();if(x.length()>1){n++;if(h.contains(x))m++;}}int skill=n==0?0:(m*65/n);String role=prefs.getString("role","").trim().toLowerCase(Locale.ROOT);int roleBonus=0;if(!role.isEmpty()){String[] rt=role.split("\\s+");for(String t:rt)if(t.length()>2&&h.contains(t))roleBonus+=7;roleBonus=Math.min(25,roleBonus);}String loc=prefs.getString("location","").trim().toLowerCase(Locale.ROOT);String jl=j.optString("location","").toLowerCase(Locale.ROOT);int locBonus=0;if(!loc.isEmpty()&&(jl.contains(loc)||loc.contains(jl)&&!jl.isEmpty()||jl.contains("remote")||jl.contains("india")))locBonus=10;return Math.min(100,skill+roleBonus+locBonus);}
    String candidateSkillText(){StringBuilder b=new StringBuilder(prefs.getString("skills","C, C++, Linux, TCP/IP, DPDK, 5G Core, DHCP, QoS, PFCP, UPF"));String[] known={"C++","Linux","TCP/IP","UDP","DPDK","eBPF","5G Core","UPF","SMF","PFCP","GTP","DHCP","QoS","Ethernet","socket programming","multithreading","IPC","ARP","ICMP"};String r=resumeText.toLowerCase(Locale.ROOT);for(String k:known)if(r.contains(k.toLowerCase(Locale.ROOT))&&!b.toString().toLowerCase(Locale.ROOT).contains(k.toLowerCase(Locale.ROOT)))b.append(", ").append(k);return b.toString();}
    String personalizedQuery(){String role=prefs.getString("role","Senior C/C++ Network Engineer");String skills=candidateSkillText();StringBuilder q=new StringBuilder(role);String[] a=skills.split("[,;]+");int count=0;for(String s:a){s=s.trim();if(s.length()>1&&count<6){q.append(" ").append(s);count++;}}String loc=prefs.getString("location","Bengaluru");if(!loc.isEmpty())q.append(" ").append(loc);return q.toString();}
    void jobCard(JSONObject j,boolean canSave){
        LinearLayout c=new LinearLayout(this);c.setOrientation(1);c.setPadding(dp(10),dp(8),dp(10),dp(8));c.setBackground(shape(SURFACE,16));c.setElevation(dp(1));content.addView(c);
        c.addView(txt(j.optString("title","Job opening"),16,true));
        c.addView(txt(j.optString("company","Company not identified")+" • "+j.optString("location",prefs.getString("location","Bengaluru")),12,false));
        int shownScore=j.has("aiScore")?j.optInt("aiScore"):score(j);
        String scoreLabel=j.has("aiScore")?"AI match "+shownScore+"% • "+(j.optBoolean("aiRecommended")?"Recommended":"Not recommended"):"Local estimate "+shownScore+"% • "+j.optString("source");
        c.addView(txt(scoreLabel,12,true));
        if(j.has("aiSummary"))c.addView(txt(j.optString("aiSummary"),12,false));
        c.addView(btn("Run AI match",()->requestAiMatch(j)));
        String d=j.optString("description");if(d.length()>260)d=d.substring(0,260)+"…";if(!d.isEmpty())c.addView(txt(d,12,false));
        LinearLayout row=new LinearLayout(this);
        row.addView(btn("Open application link",()->open(j.optString("url"))),new LinearLayout.LayoutParams(0,-2,1));
        if(canSave)row.addView(btn("Save",()->save(j)),new LinearLayout.LayoutParams(0,-2,1));
        else row.addView(btn("Status",()->changeStatus(j)),new LinearLayout.LayoutParams(0,-2,1));
        c.addView(row);
    }
    void save(JSONObject j){for(JSONObject x:saved)if(x.optString("url").equals(j.optString("url"))){toast("Already saved");return;}try{JSONObject n=new JSONObject(j.toString());n.put("status","Saved");n.put("appliedDate","");saved.add(0,n);persist();toast("Job saved");}catch(Exception e){}}
    int appliedToday(){int n=0;for(JSONObject j:saved)if(j.optString("status").equals("Applied")&&j.optString("appliedDate").equals(today()))n++;return n;}
    void applications(){head("Application tracker");note("Track every opportunity from saved to offer. Applications marked today: "+appliedToday()+" / "+LIMIT);gap();content.addView(btn("＋ Add a job",this::manual));gap();if(saved.isEmpty())note("Your tracker is empty. Save a job from Discover or add one manually.");for(JSONObject j:saved)jobCard(j,false);}
    void changeStatus(JSONObject j){String[] a={"Saved","Reviewing","Applied","Interview","Rejected","Offer"};new AlertDialog.Builder(this).setTitle("Update status").setItems(a,(d,w)->{if(a[w].equals("Applied")&&!j.optString("status").equals("Applied")&&appliedToday()>=LIMIT){toast("Daily limit reached");return;}try{j.put("status",a[w]);if(a[w].equals("Applied"))j.put("appliedDate",today());persist();show("Applications");}catch(Exception e){}}).show();}
    void manual(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);EditText co=field("Company"),ti=field("Job title"),url=field("Job URL"),loc=field("Location"),sk=field("Skills");for(EditText e:new EditText[]{co,ti,url,loc,sk})l.addView(e);new AlertDialog.Builder(this).setTitle("Add job").setView(l).setNegativeButton("Cancel",null).setPositiveButton("Save",(d,w)->{try{if(co.length()==0||ti.length()==0){toast("Company and title required");return;}JSONObject j=new JSONObject();j.put("company",co.getText());j.put("title",ti.getText());j.put("url",url.getText());j.put("location",loc.getText());j.put("skills",sk.getText());j.put("description",sk.getText());j.put("source","Manual");j.put("status","Saved");saved.add(0,j);persist();show("Applications");}catch(Exception e){}}).show();}
    void resume(){head("Your resume");note("Upload a text-based PDF so CareerPilot can compare your experience and skills with job descriptions.");gap();content.addView(txt(resumePath.isEmpty()?"No resume uploaded yet":new File(resumePath).getName(),14,true));content.addView(btn("Import original PDF",()->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("application/pdf").addCategory(Intent.CATEGORY_OPENABLE),PICK_PDF)));content.addView(btn("Share original PDF",this::share));if(!resumeText.isEmpty()){content.addView(txt("Extracted text preview",16,true));content.addView(txt(resumeText.substring(0,Math.min(3000,resumeText.length())),12,false));content.addView(btn("Update skills from resume",()->{String[] known={"C","C++","Linux","TCP/IP","UDP","DPDK","eBPF","5G Core","UPF","SMF","PFCP","GTP","DHCP","QoS","Ethernet","socket programming","multithreading","IPC","ARP","ICMP"};ArrayList<String> f=new ArrayList<>();for(String k:known)if(resumeText.toLowerCase(Locale.ROOT).contains(k.toLowerCase(Locale.ROOT)))f.add(k);prefs.edit().putString("skills",join(f)).apply();toast("Profile skills updated");}));}else content.addView(txt("Text-based PDF extraction runs locally. Scanned-image PDFs need OCR.",12,false));}
    String join(List<String> a){StringBuilder b=new StringBuilder();for(String x:a){if(b.length()>0)b.append(", ");b.append(x);}return b.toString();}
    void profile(){
        head("Profile & preferences");
        note("Keep your role, location, experience and salary preferences up to date to improve job discovery and AI matching.");
        EditText name=field("Full name"),email=field("Email address"),phone=field("Mobile number");
        EditText role=field("Target job title"),loc=field("Preferred locations"),exp=field("Total experience (years)");
        EditText current=field("Current CTC (LPA)"),expected=field("Expected CTC (LPA)"),notice=field("Notice period (days)");
        EditText ctc=field("Minimum salary filter (LPA)"),skills=new EditText(this);
        EditText aiUrl=field("AI backend HTTPS URL (e.g. https://your-service.example.com)");
        aiUrl.setText(prefs.getString("aiBackendUrl",""));
        name.setText(prefs.getString("candidateName",""));email.setText(prefs.getString("candidateEmail",""));phone.setText(prefs.getString("candidatePhone",""));
        role.setText(prefs.getString("role","Senior C/C++ Network Engineer"));loc.setText(prefs.getString("location","Bengaluru"));
        exp.setText(prefs.getString("experience","3.5"));current.setText(prefs.getString("currentCtc","7.8"));expected.setText(prefs.getString("expectedCtc","18"));
        notice.setText(prefs.getString("noticePeriod","60"));ctc.setText(prefs.getString("ctc","18"));
        skills.setHint("Skills separated by commas");skills.setMinLines(4);skills.setText(prefs.getString("skills","C, C++, Linux, TCP/IP, DPDK, 5G Core, DHCP, QoS, PFCP, UPF, Ethernet"));
        head("Personal details");for(EditText e:new EditText[]{name,email,phone})content.addView(e);
        head("AI matching backend");
        content.addView(aiUrl);
        content.addView(txt("Enter your deployed backend HTTPS address. The backend access token is requested only when you run AI matching and is kept in memory for this app session, not saved in preferences or embedded in the APK.",12,false));
        head("Job preferences");for(EditText e:new EditText[]{role,loc,exp,current,expected,notice,ctc,skills})content.addView(e);
        content.addView(btn("Save candidate profile",()->{
            prefs.edit().putString("candidateName",name.getText().toString()).putString("candidateEmail",email.getText().toString())
            .putString("candidatePhone",phone.getText().toString()).putString("role",role.getText().toString())
            .putString("location",loc.getText().toString()).putString("experience",exp.getText().toString())
            .putString("currentCtc",current.getText().toString()).putString("expectedCtc",expected.getText().toString())
            .putString("noticePeriod",notice.getText().toString()).putString("ctc",ctc.getText().toString())
            .putString("skills",skills.getText().toString()).putString("aiBackendUrl",aiUrl.getText().toString().trim()).apply();toast("Candidate profile saved");
        }));
        head("LinkedIn");
        content.addView(txt("CareerPilot's current LinkedIn intake uses Gmail notification previews after you explicitly enable Android notification access. For reliable alerts, enable Gmail notifications and configure LinkedIn job alerts in your LinkedIn account. This is not a direct LinkedIn account connection.",12,false));
        content.addView(btn("Search matching jobs on LinkedIn",()->open(linkedinJobsUrl(prefs.getString("role","Senior C/C++ Network Engineer")+" "+prefs.getString("skills",""),prefs.getString("location","Bengaluru")))));
        content.addView(btn("Open LinkedIn sign-in",()->open("https://www.linkedin.com/login")));
        content.addView(txt("LinkedIn does not provide a public job-search or job-application API to ordinary developers. CareerPilot will not collect your LinkedIn password, scrape private pages, or auto-submit applications.",12,false));
        head("Naukri account");
        content.addView(txt("Account access status: shortcut only; not connected to CareerPilot. Sign in on Naukri's official page. CareerPilot does not receive your password, OTP, cookies or private job-search session.",12,false));
        content.addView(btn("Open Naukri sign-in",()->open("https://www.naukri.com/mnj/dashboard")));
        content.addView(btn("Search LinkedIn jobs using my profile",()->{show("Discover");open(linkedinJobsUrl(personalizedQuery(),prefs.getString("location","Bengaluru")));}));
        content.addView(btn("Search Naukri jobs using my profile",()->{show("Discover");open(naukriJobsUrl(personalizedQuery(),prefs.getString("location","Bengaluru")));}));
        content.addView(txt("CareerPilot prepares a ranked review list. You must review each job and complete the application on the employer or Naukri page. Naukri's own NEO auto-apply is a separate Naukri360 Pro service.",12,false));
        content.addView(txt("Daily application target: "+LIMIT+" (tracker only). Profile details are stored locally on this phone.",12,false));
    }
    String naukriJobsUrl(String keywords,String location){String k=keywords.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9+]+","-").replaceAll("^-|-$","");String l=location.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+","-").replaceAll("^-|-$","");String path=k.isEmpty()?"jobs":k+"-jobs";if(!l.isEmpty())path+="-in-"+l;return "https://www.naukri.com/"+path;}
    String linkedinJobsUrl(String keywords,String location){return Uri.parse("https://www.linkedin.com/jobs/search/").buildUpon().appendQueryParameter("keywords",keywords).appendQueryParameter("location",location).build().toString();}
    void open(String u){try{if(u.startsWith("https://")||u.startsWith("http://"))startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(u)));else toast("No valid URL");}catch(Exception e){toast("Cannot open link");}}
    void share(){if(resumePath.isEmpty()){toast("Import resume first");return;}try{Uri u=FileProvider.getUriForFile(this,getPackageName()+".fileprovider",new File(resumePath));Intent i=new Intent(Intent.ACTION_SEND);i.setType("application/pdf");i.putExtra(Intent.EXTRA_STREAM,u);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(Intent.createChooser(i,"Share resume"));}catch(Exception e){toast("Share failed");}}
    protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(r==PICK_PDF&&c==RESULT_OK&&d!=null&&d.getData()!=null){try{Uri u=d.getData();String name="resume.pdf";try(android.database.Cursor cur=getContentResolver().query(u,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){if(cur!=null&&cur.moveToFirst())name=cur.getString(0);}File dir=new File(getFilesDir(),"resumes");dir.mkdirs();File f=new File(dir,"original_resume.pdf");try(InputStream in=getContentResolver().openInputStream(u);OutputStream out=new FileOutputStream(f)){byte[] b=new byte[8192];int n;while((n=in.read(b))>0)out.write(b,0,n);}resumePath=f.getAbsolutePath();try(PDDocument doc=PDDocument.load(f)){resumeText=new PDFTextStripper().getText(doc);}prefs.edit().putString("resumePath",resumePath).putString("resumeText",resumeText).apply();toast("Imported "+name+"; extracted "+resumeText.length()+" characters");show("Resume");}catch(Exception e){toast("PDF import failed: "+e.getMessage());}}}

    void persistImportedJobs(){JSONArray all=new JSONArray();for(JSONObject item:results)all.put(item);prefs.edit().putString("importedJobs",all.toString()).apply();}
    void requestAiMatch(JSONObject job){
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
        toast("AI matching started…");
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
            }catch(Exception e){runOnUiThread(()->toast("AI matching failed: "+e.getMessage()));}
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
        String url="";while(matcher.find()){String candidate=matcher.group().replaceAll("[),.]+$","");if(candidate.contains("linkedin.com")||candidate.contains("naukri.com")){url=candidate;break;}}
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
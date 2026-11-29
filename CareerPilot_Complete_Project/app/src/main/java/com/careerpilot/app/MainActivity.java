package com.careerpilot.app;

import android.app.*;
import android.os.*;
import android.content.*;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.graphics.Typeface;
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
    String resumePath="", resumeText="";
    TextView status;
    boolean busy=false;

    int dp(int x){return (int)(x*getResources().getDisplayMetrics().density);}
    TextView txt(String s,int z,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(z);t.setTextColor(0xff20242b);t.setPadding(0,dp(5),0,dp(5));if(bold)t.setTypeface(null,Typeface.BOLD);return t;}
    Button btn(String s,Runnable r){Button b=new Button(this);b.setText(s);b.setOnClickListener(v->r.run());return b;}
    EditText field(String h){EditText e=new EditText(this);e.setHint(h);e.setSingleLine(true);return e;}
    String today(){return new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(new Date());}
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}

    public void onCreate(Bundle b){super.onCreate(b);PDFBoxResourceLoader.init(getApplicationContext());prefs=getSharedPreferences("careerpilot",0);resumePath=prefs.getString("resumePath","");resumeText=prefs.getString("resumeText","");load();render();}
    void render(){
        ScrollView sc=new ScrollView(this);LinearLayout page=new LinearLayout(this);page.setOrientation(1);page.setPadding(dp(16),dp(18),dp(16),dp(30));sc.addView(page);setContentView(sc);
        TextView title=txt("CareerPilot",28,true);page.addView(title);page.addView(txt("Job discovery • resume matching • application tracking",13,false));
        LinearLayout tabs=new LinearLayout(this);for(String s:new String[]{"Discover","Applications","Resume","Profile"})tabs.addView(btn(s,()->show(s)),new LinearLayout.LayoutParams(0,-2,1));page.addView(tabs);
        status=txt("Ready",12,false);page.addView(status);content=new LinearLayout(this);content.setOrientation(1);page.addView(content);show("Discover");
    }
    void show(String tab){content.removeAllViews();if(tab.equals("Discover"))discover();else if(tab.equals("Applications"))applications();else if(tab.equals("Resume"))resume();else profile();}
    void head(String s){content.addView(txt(s,19,true));}
    void discover(){
        head("Search jobs on your preferred platforms");
        EditText q=field("Target role and skills");q.setText(prefs.getString("query",personalizedQuery()));content.addView(q);
        EditText loc=field("Preferred location");loc.setText(prefs.getString("location","Bengaluru"));content.addView(loc);
        content.addView(btn("Search LinkedIn jobs",()->{
            String query=q.getText().toString().trim();String place=loc.getText().toString().trim();
            prefs.edit().putString("query",query).putString("location",place).apply();
            open(linkedinJobsUrl(query,place));
        }));
        content.addView(btn("Search Naukri jobs",()->{
            String query=q.getText().toString().trim();String place=loc.getText().toString().trim();
            prefs.edit().putString("query",query).putString("location",place).apply();
            open(naukriJobsUrl(query,place));
        }));
        content.addView(txt("CareerPilot searches only LinkedIn and Naukri. Searches open on each platform's official website/app. Sign in there to view listings and apply.",12,false));
        content.addView(txt("Direct import of private job listings from these platforms is not available through ordinary public APIs. You can add a job manually in Applications to track it.",12,false));
    }
    void fetch(String query){
        if(busy){toast("Search already running");return;}busy=true;status.setText("Fetching listings…");
        worker.execute(()->{ArrayList<JSONObject> all=new ArrayList<>();String err="";
            try{JSONObject a=get("https://www.arbeitnow.com/api/job-board-api?page=1");JSONArray ar=a.optJSONArray("data");if(ar!=null)for(int i=0;i<ar.length();i++)all.add(normalize(ar.optJSONObject(i),"Arbeitnow"));}catch(Exception e){err=e.getMessage();}
            try{JSONObject a=get("https://remotive.com/api/remote-jobs?limit=100");JSONArray ar=a.optJSONArray("jobs");if(ar!=null)for(int i=0;i<ar.length();i++)all.add(normalize(ar.optJSONObject(i),"Remotive"));}catch(Exception e){err+=(err.isEmpty()?"":"; ")+e.getMessage();}
            LinkedHashMap<String,JSONObject> unique=new LinkedHashMap<>();for(JSONObject j:all){String u=j.optString("url");if(!u.isEmpty())unique.put(u,j);}
            ArrayList<JSONObject> filtered=new ArrayList<>();String[] terms=query.toLowerCase(Locale.ROOT).trim().split("\\s+");
            for(JSONObject j:unique.values()){String hay=(j.optString("title")+" "+j.optString("company")+" "+j.optString("description")+" "+j.optString("skills")).toLowerCase(Locale.ROOT);boolean match=query.trim().isEmpty();for(String t:terms)if(t.length()>1&&hay.contains(t))match=true;if(match)filtered.add(j);}
            Collections.sort(filtered,(x,y)->Integer.compare(score(y),score(x)));
            final String error=err;runOnUiThread(()->{busy=false;results.clear();results.addAll(filtered);status.setText("Found "+results.size()+" jobs • ranked by profile match"+(error.isEmpty()?"":" • Some feeds unavailable"));show("Discover");if(results.isEmpty())toast(error.isEmpty()?"No matches found":"Feeds unavailable: "+error);});
        });
    }
    JSONObject get(String u)throws Exception{HttpURLConnection c=(HttpURLConnection)new URL(u).openConnection();c.setConnectTimeout(15000);c.setReadTimeout(20000);c.setRequestProperty("User-Agent","CareerPilot/2.0");try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))>0)out.write(b,0,n);return new JSONObject(out.toString("UTF-8"));}finally{c.disconnect();}}
    JSONObject normalize(JSONObject r,String source){JSONObject j=new JSONObject();try{j.put("company",source.equals("Arbeitnow")?r.optString("company_name"):r.optString("company_name"));j.put("title",r.optString("title"));j.put("url",r.optString("url"));j.put("location",source.equals("Arbeitnow")?r.optString("location"):r.optString("candidate_required_location"));j.put("salary",r.optString("salary"));j.put("source",source);String d=r.optString("description");j.put("description",android.text.Html.fromHtml(d,android.text.Html.FROM_HTML_MODE_COMPACT).toString().replaceAll("\\s+"," "));j.put("skills",source.equals("Arbeitnow")?tags(r.optJSONArray("tags")):r.optString("category"));j.put("status","Saved");}catch(Exception e){}return j;}
    String tags(JSONArray a){StringBuilder b=new StringBuilder();if(a!=null)for(int i=0;i<a.length();i++){if(i>0)b.append(", ");b.append(a.optString(i));}return b.toString();}
    int score(JSONObject j){String p=candidateSkillText().toLowerCase(Locale.ROOT);String h=(j.optString("title")+" "+j.optString("description")+" "+j.optString("skills")).toLowerCase(Locale.ROOT);String[] a=p.split("[,;]+");int n=0,m=0;for(String x:a){x=x.trim();if(x.length()>1){n++;if(h.contains(x))m++;}}int skill=n==0?0:(m*65/n);String role=prefs.getString("role","").trim().toLowerCase(Locale.ROOT);int roleBonus=0;if(!role.isEmpty()){String[] rt=role.split("\\s+");for(String t:rt)if(t.length()>2&&h.contains(t))roleBonus+=7;roleBonus=Math.min(25,roleBonus);}String loc=prefs.getString("location","").trim().toLowerCase(Locale.ROOT);String jl=j.optString("location","").toLowerCase(Locale.ROOT);int locBonus=0;if(!loc.isEmpty()&&(jl.contains(loc)||loc.contains(jl)&&!jl.isEmpty()||jl.contains("remote")||jl.contains("india")))locBonus=10;return Math.min(100,skill+roleBonus+locBonus);}
    String candidateSkillText(){StringBuilder b=new StringBuilder(prefs.getString("skills","C, C++, Linux, TCP/IP, DPDK, 5G Core, DHCP, QoS, PFCP, UPF"));String[] known={"C++","Linux","TCP/IP","UDP","DPDK","eBPF","5G Core","UPF","SMF","PFCP","GTP","DHCP","QoS","Ethernet","socket programming","multithreading","IPC","ARP","ICMP"};String r=resumeText.toLowerCase(Locale.ROOT);for(String k:known)if(r.contains(k.toLowerCase(Locale.ROOT))&&!b.toString().toLowerCase(Locale.ROOT).contains(k.toLowerCase(Locale.ROOT)))b.append(", ").append(k);return b.toString();}
    String personalizedQuery(){String role=prefs.getString("role","Senior C/C++ Network Engineer");String skills=candidateSkillText();StringBuilder q=new StringBuilder(role);String[] a=skills.split("[,;]+");int count=0;for(String s:a){s=s.trim();if(s.length()>1&&count<6){q.append(" ").append(s);count++;}}String loc=prefs.getString("location","Bengaluru");if(!loc.isEmpty())q.append(" ").append(loc);return q.toString();}
    void jobCard(JSONObject j,boolean canSave){LinearLayout c=new LinearLayout(this);c.setOrientation(1);c.setPadding(dp(10),dp(8),dp(10),dp(8));c.setBackgroundColor(0xffeef2f7);content.addView(c);c.addView(txt(j.optString("title"),16,true));c.addView(txt(j.optString("company")+" • "+j.optString("location"),12,false));c.addView(txt("Match "+score(j)+"% • "+j.optString("source")+" • "+j.optString("salary"),12,false));String d=j.optString("description");if(d.length()>220)d=d.substring(0,220)+"…";c.addView(txt(d,12,false));LinearLayout row=new LinearLayout(this);row.addView(btn("View / Apply",()->open(j.optString("url"))),new LinearLayout.LayoutParams(0,-2,1));if(canSave)row.addView(btn("Save",()->save(j)),new LinearLayout.LayoutParams(0,-2,1));else row.addView(btn("Status",()->changeStatus(j)),new LinearLayout.LayoutParams(0,-2,1));c.addView(row);\n        c.addView(btn("Find this job on LinkedIn",()->open(linkedinJobsUrl(j.optString("title")+" "+j.optString("company"),j.optString("location").isEmpty()?prefs.getString("location","Bengaluru"):j.optString("location"))));}
    void save(JSONObject j){for(JSONObject x:saved)if(x.optString("url").equals(j.optString("url"))){toast("Already saved");return;}try{JSONObject n=new JSONObject(j.toString());n.put("status","Saved");n.put("appliedDate","");saved.add(0,n);persist();toast("Job saved");}catch(Exception e){}}
    int appliedToday(){int n=0;for(JSONObject j:saved)if(j.optString("status").equals("Applied")&&j.optString("appliedDate").equals(today()))n++;return n;}
    void applications(){head("Application tracker");content.addView(txt("Applications today: "+appliedToday()+" / "+LIMIT,14,true));content.addView(btn("Add job manually",this::manual));for(JSONObject j:saved)jobCard(j,false);}
    void changeStatus(JSONObject j){String[] a={"Saved","Reviewing","Applied","Interview","Rejected","Offer"};new AlertDialog.Builder(this).setTitle("Update status").setItems(a,(d,w)->{if(a[w].equals("Applied")&&!j.optString("status").equals("Applied")&&appliedToday()>=LIMIT){toast("Daily limit reached");return;}try{j.put("status",a[w]);if(a[w].equals("Applied"))j.put("appliedDate",today());persist();show("Applications");}catch(Exception e){}}).show();}
    void manual(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);EditText co=field("Company"),ti=field("Job title"),url=field("Job URL"),loc=field("Location"),sk=field("Skills");for(EditText e:new EditText[]{co,ti,url,loc,sk})l.addView(e);new AlertDialog.Builder(this).setTitle("Add job").setView(l).setNegativeButton("Cancel",null).setPositiveButton("Save",(d,w)->{try{if(co.length()==0||ti.length()==0){toast("Company and title required");return;}JSONObject j=new JSONObject();j.put("company",co.getText());j.put("title",ti.getText());j.put("url",url.getText());j.put("location",loc.getText());j.put("skills",sk.getText());j.put("description",sk.getText());j.put("source","Manual");j.put("status","Saved");saved.add(0,j);persist();show("Applications");}catch(Exception e){}}).show();}
    void resume(){head("Resume");content.addView(txt(resumePath.isEmpty()?"No resume imported":new File(resumePath).getName(),13,false));content.addView(btn("Import original PDF",()->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("application/pdf").addCategory(Intent.CATEGORY_OPENABLE),PICK_PDF)));content.addView(btn("Share original PDF",this::share));if(!resumeText.isEmpty()){content.addView(txt("Extracted text preview",16,true));content.addView(txt(resumeText.substring(0,Math.min(3000,resumeText.length())),12,false));content.addView(btn("Update skills from resume",()->{String[] known={"C","C++","Linux","TCP/IP","UDP","DPDK","eBPF","5G Core","UPF","SMF","PFCP","GTP","DHCP","QoS","Ethernet","socket programming","multithreading","IPC","ARP","ICMP"};ArrayList<String> f=new ArrayList<>();for(String k:known)if(resumeText.toLowerCase(Locale.ROOT).contains(k.toLowerCase(Locale.ROOT)))f.add(k);prefs.edit().putString("skills",join(f)).apply();toast("Profile skills updated");}));}else content.addView(txt("Text-based PDF extraction runs locally. Scanned-image PDFs need OCR.",12,false));}
    String join(List<String> a){StringBuilder b=new StringBuilder();for(String x:a){if(b.length()>0)b.append(", ");b.append(x);}return b.toString();}
    void profile(){
        head("Your candidate profile");
        EditText name=field("Full name"),email=field("Email address"),phone=field("Mobile number");
        EditText role=field("Target job title"),loc=field("Preferred locations"),exp=field("Total experience (years)");
        EditText current=field("Current CTC (LPA)"),expected=field("Expected CTC (LPA)"),notice=field("Notice period (days)");
        EditText ctc=field("Minimum salary filter (LPA)"),skills=new EditText(this);
        name.setText(prefs.getString("candidateName",""));email.setText(prefs.getString("candidateEmail",""));phone.setText(prefs.getString("candidatePhone",""));
        role.setText(prefs.getString("role","Senior C/C++ Network Engineer"));loc.setText(prefs.getString("location","Bengaluru"));
        exp.setText(prefs.getString("experience","3.5"));current.setText(prefs.getString("currentCtc","7.8"));expected.setText(prefs.getString("expectedCtc","18"));
        notice.setText(prefs.getString("noticePeriod","60"));ctc.setText(prefs.getString("ctc","18"));
        skills.setHint("Skills separated by commas");skills.setMinLines(4);skills.setText(prefs.getString("skills","C, C++, Linux, TCP/IP, DPDK, 5G Core, DHCP, QoS, PFCP, UPF, Ethernet"));
        head("Personal details");for(EditText e:new EditText[]{name,email,phone})content.addView(e);
        head("Job preferences");for(EditText e:new EditText[]{role,loc,exp,current,expected,notice,ctc,skills})content.addView(e);
        content.addView(btn("Save candidate profile",()->{
            prefs.edit().putString("candidateName",name.getText().toString()).putString("candidateEmail",email.getText().toString())
            .putString("candidatePhone",phone.getText().toString()).putString("role",role.getText().toString())
            .putString("location",loc.getText().toString()).putString("experience",exp.getText().toString())
            .putString("currentCtc",current.getText().toString()).putString("expectedCtc",expected.getText().toString())
            .putString("noticePeriod",notice.getText().toString()).putString("ctc",ctc.getText().toString())
            .putString("skills",skills.getText().toString()).apply();toast("Candidate profile saved");
        }));
        head("LinkedIn");
        content.addView(txt("LinkedIn job search opens in the official LinkedIn website/app using your target role, skills and preferred location. Review listings there, then use Add job manually in Applications to track a job.",12,false));
        content.addView(btn("Search matching jobs on LinkedIn",()->open(linkedinJobsUrl(prefs.getString("role","Senior C/C++ Network Engineer")+" "+prefs.getString("skills",""),prefs.getString("location","Bengaluru")))));
        content.addView(btn("Open LinkedIn sign-in",()->open("https://www.linkedin.com/login")));
        content.addView(txt("LinkedIn does not provide a public job-search or job-application API to ordinary developers. CareerPilot will not collect your LinkedIn password, scrape private pages, or auto-submit applications.",12,false));
        head("Naukri account");
        content.addView(txt("Sign in only on Naukri's official app or website. CareerPilot does not collect your password or OTP and cannot read your private Naukri dashboard without an approved integration.",12,false));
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
    void load(){try{JSONArray a=new JSONArray(prefs.getString("jobs","[]"));for(int i=0;i<a.length();i++)saved.add(a.getJSONObject(i));}catch(Exception e){}}
    void persist(){JSONArray a=new JSONArray();for(JSONObject j:saved)a.put(j);prefs.edit().putString("jobs",a.toString()).apply();}
    protected void onDestroy(){super.onDestroy();worker.shutdownNow();}
}
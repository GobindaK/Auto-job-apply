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
import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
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
    SharedPreferences prefs, securePrefs;
    LinearLayout content, navigation;
    ScrollView scroller;
    String currentTab="Discover";
    ArrayList<JSONObject> saved=new ArrayList<>(), results=new ArrayList<>();
    ExecutorService worker=Executors.newSingleThreadExecutor();
    String resumePath="", resumeText="", resumeName="", aiToken="";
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
        if(input.getId()==android.view.View.NO_ID)input.setId(android.view.View.generateViewId());
        TextView caption=txt(label,12,true);caption.setLabelFor(input.getId());caption.setTextColor(MUTED);caption.setPadding(dp(2),dp(5),0,dp(5));content.addView(caption);
        addField(input);
    }
    String today(){return new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(new Date());}
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}

    public void onCreate(Bundle b){
        super.onCreate(b);
        WindowCompat.setDecorFitsSystemWindows(getWindow(),false);
        PDFBoxResourceLoader.init(getApplicationContext());
        prefs=getSharedPreferences("careerpilot",0);
        // Keep the backend token encrypted at rest and reuse it for every job.
        try {
            MasterKey masterKey = new MasterKey.Builder(this)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build();
            securePrefs = EncryptedSharedPreferences.create(
                this, "careerpilot_secure", masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM);
            aiToken = securePrefs.getString("backendAccessToken", "");
        } catch (Exception securityError) {
            // Never fall back to storing the access token in plaintext preferences.
            securePrefs = null;
            aiToken = "";
        }
        resumePath=prefs.getString("resumePath","");
        resumeText=prefs.getString("resumeText","");
        resumeName=prefs.getString("resumeName",resumePath.isEmpty()?"":new File(resumePath).getName());
        load();loadImportedJobs();render();handleIncomingShare(getIntent());
    }
    void render(){
        LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(SURFACE);
        ViewCompat.setOnApplyWindowInsetsListener(root,(view,insets)->{
            androidx.core.graphics.Insets bars=insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(0,bars.top,0,bars.bottom);
            return insets;
        });
        ScrollView sc=new ScrollView(this);scroller=sc;sc.setFillViewport(true);sc.setBackgroundColor(BG);
        LinearLayout page=new LinearLayout(this);page.setOrientation(1);page.setPadding(dp(18),dp(18),dp(18),dp(28));sc.addView(page);
        LinearLayout brand=new LinearLayout(this);brand.setOrientation(1);brand.setPadding(dp(18),dp(16),dp(18),dp(16));brand.setBackground(shape(SURFACE,18));
        TextView title=txt("CareerPilot",25,true);title.setTextColor(BRAND);brand.addView(title);
        brand.addView(txt("A clearer path to your next opportunity.",13,false));page.addView(brand);
        status=txt("Ready to discover roles",12,false);status.setPadding(dp(12),dp(10),dp(12),dp(10));status.setGravity(android.view.Gravity.CENTER_VERTICAL);status.setAccessibilityLiveRegion(android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE);status.setBackground(shape(0xffeaf0ff,12));
        LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,-2);sp.topMargin=dp(10);page.addView(status,sp);
        content=new LinearLayout(this);content.setOrientation(1);LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.topMargin=dp(4);page.addView(content,cp);
        root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
        navigation=new LinearLayout(this);navigation.setOrientation(0);navigation.setGravity(android.view.Gravity.CENTER);navigation.setPadding(dp(8),dp(6),dp(8),dp(6));navigation.setBackgroundColor(SURFACE);navigation.setElevation(dp(10));
        String[] labels={"Jobs","Applied","Resume","Profile"};
        String[] targets={"Discover","Applications","Resume","Profile"};
        int[] icons={android.R.drawable.ic_menu_search,android.R.drawable.ic_menu_agenda,android.R.drawable.ic_menu_edit,android.R.drawable.ic_menu_manage};
        for(int i=0;i<labels.length;i++){
            final String target=targets[i];
            TextView item=txt(labels[i],11,true);
            item.setGravity(android.view.Gravity.CENTER);
            item.setMinHeight(dp(56));
            item.setFocusable(true);item.setClickable(true);item.setTag(target);
            item.setPadding(0,dp(3),0,dp(3));
            item.setCompoundDrawablePadding(dp(3));
            android.graphics.drawable.Drawable icon=getDrawable(icons[i]);
            if(icon!=null){icon=icon.mutate();icon.setTint(MUTED);item.setCompoundDrawablesWithIntrinsicBounds(null,icon,null,null);}
            item.setContentDescription(target+" tab");
            item.setOnClickListener(v->show(target));
            navigation.addView(item,new LinearLayout.LayoutParams(0,dp(56),1));
        }
        root.addView(navigation,new LinearLayout.LayoutParams(-1,dp(72)));
        setContentView(root);ViewCompat.requestApplyInsets(root);show("Discover");
    }
    String targetName(String target){return target.equals("Applications")?"Applications":target;}
    void updateNavigation(){
        if(navigation==null)return;
        for(int i=0;i<navigation.getChildCount();i++){
            TextView item=(TextView)navigation.getChildAt(i);String target=(String)item.getTag();boolean selected=target.equals(currentTab);
            item.setTextColor(selected?BRAND:MUTED);
            item.setTypeface(Typeface.create("sans-serif-medium",selected?Typeface.BOLD:Typeface.NORMAL));
            item.setBackground(selected?shape(0xffeaf0ff,13):shape(SURFACE,13));
            item.setSelected(selected);
            item.setContentDescription(targetName(target)+" tab"+(selected?", selected":""));
            android.graphics.drawable.Drawable icon=item.getCompoundDrawables()[1];
            if(icon!=null)icon.setTint(selected?BRAND:MUTED);
        }
    }
    void show(String tab){currentTab=tab;content.removeAllViews();if(tab.equals("Discover"))discover();else if(tab.equals("Applications"))applications();else if(tab.equals("Resume"))resume();else profile();updateNavigation();if(scroller!=null)scroller.post(()->scroller.scrollTo(0,0));}
    void head(String s){TextView h=txt(s,19,true);h.setPadding(0,dp(18),0,dp(9));content.addView(h);}
    void note(String s){TextView t=txt(s,13,false);t.setPadding(dp(14),dp(13),dp(14),dp(13));t.setBackground(shape(SURFACE,14));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(8);content.addView(t,p);}
    void gap(){Space v=new Space(this);content.addView(v,new LinearLayout.LayoutParams(1,dp(8)));}
    void discover(){
        head("Discover jobs");
        note("Search LinkedIn and Naukri using your target role and skills from your profile and uploaded resume. Set your preferred location in Profile to narrow results.");
        content.addView(primaryBtn("Enable Gmail job-alert previews",()->{try{startActivity(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"));}catch(Exception e){toast("Open Android Settings → Notification access");}}));
        content.addView(btn("Reload imported jobs",()->{results.clear();loadImportedJobs();show("Discover");toast("Loaded "+results.size()+" imported jobs");}));
        long lastAlert=prefs.getLong("lastJobAlertAt",0L);
        String alertLabel=lastAlert==0?"No Gmail job alert captured yet":"Last Gmail alert · "+new SimpleDateFormat("dd MMM, hh:mm a",Locale.getDefault()).format(new Date(lastAlert));
        content.addView(txt(alertLabel,12,false));
        head("Search job boards");
        LinearLayout searchRow=new LinearLayout(this);searchRow.setOrientation(0);
        LinearLayout.LayoutParams linkedinParams=new LinearLayout.LayoutParams(0,-2,1);linkedinParams.rightMargin=dp(4);
        LinearLayout.LayoutParams naukriParams=new LinearLayout.LayoutParams(0,-2,1);naukriParams.leftMargin=dp(4);
        searchRow.addView(btn("LinkedIn",()->open(linkedinJobsUrl(personalizedQuery(),prefs.getString("location","")))),linkedinParams);
        searchRow.addView(btn("Naukri",()->open(naukriJobsUrl(personalizedQuery(),prefs.getString("location","")))),naukriParams);
        content.addView(searchRow);
        note("Gmail import reads visible notification previews only. It does not open your inbox or sign in to job sites.");
        head("AI-reviewed shortlist · "+results.size());
        if(results.isEmpty())note("Your shortlist is empty. Share a LinkedIn or Naukri job, or enable Gmail notification access for job-alert previews.");
        for(JSONObject j:results)jobCard(j,true);
    }
    String candidateSkillText(){
        LinkedHashSet<String> skills = new LinkedHashSet<>();
        String profileSkills = prefs.getString("skills", "");
        for (String skill : profileSkills.split("[,;\\n]+")) {
            String value = skill.trim();
            if (value.length() > 1) skills.add(value);
        }
        String source = resumeText == null ? "" : resumeText;
        String lower = source.toLowerCase(Locale.ROOT);
        String[] known = {"C","C++","Java","Python","Linux","TCP/IP","UDP","DPDK","eBPF","5G Core","UPF","SMF","PFCP","GTP","DHCP","QoS","Ethernet","socket programming","multithreading","IPC","ARP","ICMP","REST API","Docker","Kubernetes","SQL","Git","Bash","network protocols","packet processing"};
        for (String skill : known) {
            String needle = skill.toLowerCase(Locale.ROOT);
            boolean found = skill.equals("C")
                ? java.util.regex.Pattern.compile("(?i)(?<![A-Za-z0-9])C(?![A-Za-z0-9])").matcher(source).find()
                : lower.contains(needle);
            if (found) skills.add(skill);
        }
        return join(new ArrayList<>(skills));
    }
    String personalizedQuery(){
        String role = prefs.getString("role", "").trim();
        String skills = candidateSkillText();
        LinkedHashSet<String> terms = new LinkedHashSet<>();
        if (!role.isEmpty()) terms.add(role);
        for (String skill : skills.split("[,;]+")) {
            String value = skill.trim();
            if (value.length() > 1 && terms.size() < 5) terms.add(value);
        }
        if (terms.isEmpty()) return "software engineer";
        return join(new ArrayList<>(terms));
    }
    void jobCard(JSONObject j,boolean canSave){
        LinearLayout card=new LinearLayout(this);card.setOrientation(1);
        card.setPadding(dp(16),dp(15),dp(16),dp(15));card.setBackground(shape(SURFACE,18));card.setElevation(dp(1));
        LinearLayout.LayoutParams cardParams=new LinearLayout.LayoutParams(-1,-2);cardParams.bottomMargin=dp(12);content.addView(card,cardParams);
        card.addView(txt(j.optString("title","Job opening"),17,true));
        String company=j.optString("company","").trim();
        String location=j.optString("location","").trim();
        if(company.isEmpty())company="Company not provided";
        if(location.isEmpty())location=prefs.getString("location","Location not provided");
        card.addView(txt(company+" · "+location,12,false));
        String source=j.optString("source","Job board");
        TextView sourceChip=txt(source,11,true);sourceChip.setTextColor(MUTED);
        sourceChip.setPadding(dp(9),dp(5),dp(9),dp(5));sourceChip.setBackground(shape(0xfff1f5f9,10));card.addView(sourceChip);
        if(!canSave){
            TextView state=txt("STATUS · "+j.optString("status","Saved").toUpperCase(Locale.ROOT),11,true);
            state.setTextColor(BRAND);state.setPadding(dp(9),dp(5),dp(9),dp(5));
            state.setBackground(shape(0xffeef2ff,10));card.addView(state);
        }
        if(j.has("aiScore")){
            String scoreLabel="AI match · "+j.optInt("aiScore")+"% · "+(j.optBoolean("aiRecommended")?"Recommended":"Below 70%");
            TextView score=txt(scoreLabel,12,true);score.setTextColor(j.optBoolean("aiRecommended")?0xff18794e:0xffb42318);
            score.setPadding(dp(10),dp(7),dp(10),dp(7));
            score.setBackground(shape(j.optBoolean("aiRecommended")?0xffeaf7ef:0xfffff1f0,11));card.addView(score);
        }else{
            TextView pending=txt("AI review pending",12,true);pending.setTextColor(MUTED);card.addView(pending);
        }
        if(j.has("aiSummary"))card.addView(txt(j.optString("aiSummary"),13,false));
        String description=j.optString("description","").trim();
        if(description.isEmpty())card.addView(txt("Add the job responsibilities and required skills before running AI Match.",12,false));
        else card.addView(txt(description.length()>240?description.substring(0,240)+"…":description,12,false));
        card.addView(btn("Edit details",()->editImportedJob(j)));
        Button match=primaryBtn(busy?"AI matching…":"Run AI match",()->requestAiMatch(j));
        match.setEnabled(!busy);card.addView(match);
        LinearLayout row=new LinearLayout(this);row.setOrientation(0);
        LinearLayout.LayoutParams openParams=new LinearLayout.LayoutParams(0,-2,1);openParams.rightMargin=dp(4);
        LinearLayout.LayoutParams actionParams=new LinearLayout.LayoutParams(0,-2,1);actionParams.leftMargin=dp(4);
        row.addView(btn("Open listing",()->open(j.optString("url"))),openParams);
        if(canSave)row.addView(btn("Save job",()->save(j)),actionParams);
        else row.addView(btn("Update status",()->changeStatus(j)),actionParams);
        card.addView(row);
        card.addView(btn("Remove job",()->confirmRemoveJob(j,canSave)));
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
    void save(JSONObject j){String key=JobShareParser.canonicalKey(j.optString("url"));for(JSONObject x:saved){String existing=JobShareParser.canonicalKey(x.optString("url"));if(!key.isEmpty()&&key.equals(existing)){toast("Already saved");return;}}try{JSONObject n=new JSONObject(j.toString());n.put("status","Saved");n.put("appliedDate","");saved.add(0,n);persist();toast("Job saved");}catch(Exception e){}}
    int appliedToday(){int n=0;for(JSONObject j:saved)if(j.optString("status").equals("Applied")&&j.optString("appliedDate").equals(today()))n++;return n;}
    void applications(){
        head("Applications");
        int interviews=0,offers=0;
        for(JSONObject job:saved){if("Interview".equals(job.optString("status")))interviews++;if("Offer".equals(job.optString("status")))offers++;}
        note("Applied today: "+appliedToday()+" / "+LIMIT+"   ·   Interviews: "+interviews+"   ·   Offers: "+offers);
        content.addView(primaryBtn("＋ Add a job",this::manual));
        if(saved.isEmpty())note("No applications yet. Save a role from Discover or add one manually.");
        for(JSONObject job:saved)jobCard(job,false);
    }
    void changeStatus(JSONObject j){String[] a={"Saved","Reviewing","Applied","Interview","Rejected","Offer"};new AlertDialog.Builder(this).setTitle("Update status").setItems(a,(d,w)->{if(a[w].equals("Applied")&&!j.optString("status").equals("Applied")&&appliedToday()>=LIMIT){toast("Daily limit reached");return;}try{j.put("status",a[w]);if(a[w].equals("Applied"))j.put("appliedDate",today());persist();show("Applications");}catch(Exception e){}}).show();}
    void manual(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(dp(8),dp(8),dp(8),0);EditText co=field("Company"),ti=field("Job title"),url=field("Original job URL (optional)"),loc=field("Location"),sk=field("Skills or notes");url.setInputType(17);for(EditText e:new EditText[]{co,ti,url,loc,sk}){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(8);l.addView(e,p);}new AlertDialog.Builder(this).setTitle("Add a job").setView(l).setNegativeButton("Cancel",null).setPositiveButton("Save",(d,w)->{try{if(co.length()==0||ti.length()==0){toast("Company and title required");return;}String jobUrl=url.getText().toString().trim();if(!jobUrl.isEmpty()&&!jobUrl.startsWith("https://")&&!jobUrl.startsWith("http://")){toast("Enter a valid http or https URL");return;}JSONObject j=new JSONObject();j.put("company",co.getText());j.put("title",ti.getText());j.put("url",jobUrl);j.put("location",loc.getText());j.put("skills",sk.getText());j.put("description",sk.getText());j.put("source","Manual");j.put("status","Saved");saved.add(0,j);persist();show("Applications");}catch(Exception e){toast("Could not save job");}}).show();}
    void resume(){
        head("Resume");
        if(resumePath.isEmpty()){
            note("Add your PDF resume. Text is extracted on this phone so you can review it before using AI matching.");
            content.addView(primaryBtn("Import PDF resume",()->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("application/pdf").addCategory(Intent.CATEGORY_OPENABLE),PICK_PDF)));
        }else{
            note("Resume ready · "+resumeText.length()+" characters extracted");
            content.addView(txt(resumeName.isEmpty()?new File(resumePath).getName():resumeName,14,true));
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
        aiUrl.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);
        aiUrl.setText(prefs.getString("aiBackendUrl",""));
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
        note("Set the HTTPS backend URL once. Enter your shared backend access token once when you first run AI Match; CareerPilot stores it encrypted on this phone and reuses it for all jobs. You can update or forget it here. Your OpenAI API key stays on the server and must never be entered here.");
        addLabeledField("Backend HTTPS URL",aiUrl);
        content.addView(btn(securePrefs != null && !aiToken.isEmpty() ? "Update backend access token" : "Set backend access token", this::promptForBackendToken));
        if (!aiToken.isEmpty()) content.addView(btn("Forget saved backend token", () -> {
            aiToken = "";
            if (securePrefs != null) securePrefs.edit().remove("backendAccessToken").apply();
            toast("Saved backend token removed from this phone");
            show("Profile");
        }));
        content.addView(primaryBtn("Save profile",()->{
            prefs.edit().putString("candidateName",name.getText().toString()).putString("candidateEmail",email.getText().toString())
            .putString("candidatePhone",phone.getText().toString()).putString("role",role.getText().toString())
            .putString("location",loc.getText().toString()).putString("experience",exp.getText().toString())
            .putString("currentCtc",current.getText().toString()).putString("expectedCtc",expected.getText().toString())
            .putString("noticePeriod",notice.getText().toString()).putString("skills",skills.getText().toString())
            .putString("aiBackendUrl",aiUrl.getText().toString().trim()).apply();
            toast("Profile and AI settings saved on this phone");
        }));
        note("Your profile and resume stay on this phone unless you confirm an AI match. Then selected preferences, extracted resume text and available job details are sent to your configured backend. The original listing URL stays on this phone.");
    }
    void promptForBackendToken() { promptForBackendToken(null); }
    void promptForBackendToken(Runnable afterSave) {
        if (securePrefs == null) {
            toast("Secure token storage is unavailable on this device. Update Android and try again.");
            return;
        }
        EditText token = field("Backend access token");
        token.setInputType(129);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(1); box.setPadding(dp(18), dp(8), dp(18), 0);
        box.addView(txt("This token is stored encrypted on this phone and reused for every AI match. It is not sent anywhere until you confirm an AI match.", 12, false));
        box.addView(token);
        new AlertDialog.Builder(this).setTitle("Save AI matching token").setView(box)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save", (dialog, which) -> {
                String entered = token.getText().toString().trim();
                if (entered.length() < 32) { toast("Access token must contain at least 32 characters."); return; }
                aiToken = entered;
                securePrefs.edit().putString("backendAccessToken", entered).apply();
                toast("Backend token saved securely for all jobs");
                show("Profile");
                if (afterSave != null) afterSave.run();
            }).show();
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
            File temporaryFile=null;
            try{
                String displayName="resume.pdf";
                try(android.database.Cursor cursor=getContentResolver().query(selectedUri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){
                    if(cursor!=null&&cursor.moveToFirst()){String found=cursor.getString(0);if(found!=null&&!found.trim().isEmpty())displayName=found;}
                }
                File directory=new File(getFilesDir(),"resumes");if(!directory.exists()&&!directory.mkdirs())throw new IOException("Could not create resume storage");
                temporaryFile=new File(directory,"resume_import.tmp.pdf");
                File file=new File(directory,"original_resume.pdf");
                try(InputStream input=getContentResolver().openInputStream(selectedUri);OutputStream output=new FileOutputStream(temporaryFile)){
                    if(input==null)throw new IOException("Could not open selected PDF");
                    byte[] buffer=new byte[8192];int count;while((count=input.read(buffer))>0)output.write(buffer,0,count);
                }
                String extracted;
                try(PDDocument document=PDDocument.load(temporaryFile)){extracted=new PDFTextStripper().getText(document);}
                if(extracted==null||extracted.trim().isEmpty())throw new IOException("This PDF has no selectable text. Scanned PDFs need OCR; your previous resume was kept.");
                java.nio.file.Files.move(temporaryFile.toPath(),file.toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                final String finalName=displayName,finalText=extracted,finalPath=file.getAbsolutePath();
                prefs.edit().putString("resumePath",finalPath).putString("resumeText",finalText).putString("resumeName",finalName).apply();
                runOnUiThread(()->{
                    resumePath=finalPath;resumeText=finalText;resumeName=finalName;
                    if(status!=null){status.setText("Resume imported · "+finalText.length()+" characters");status.setTextColor(0xff18794e);}
                    show(returnTab);toast("Imported "+finalName+" · "+finalText.length()+" characters extracted");
                });
            }catch(Exception error){
                if(temporaryFile!=null&&temporaryFile.exists())temporaryFile.delete();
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
        if(aiToken.isEmpty()){
            if (securePrefs == null) {
                toast("Secure token storage is unavailable. Open Profile to check your device settings.");
                show("Profile"); return;
            }
            EditText token=field("Backend access token"); token.setInputType(129);
            LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(dp(18),dp(8),dp(18),0);
            box.addView(txt("Enter this once. CareerPilot stores it encrypted on this phone and reuses it for every job. Your resume and job details are sent only after you confirm each match.",12,false));box.addView(token);
            new AlertDialog.Builder(this).setTitle("Connect AI matching").setView(box).setNegativeButton("Cancel",null).setPositiveButton("Save and continue",(d,w)->{
                String entered=token.getText().toString().trim();if(entered.length()<32){toast("Access token must contain at least 32 characters.");return;}
                aiToken=entered;securePrefs.edit().putString("backendAccessToken",entered).apply();confirmAiSend(job);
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
                req.put("targetRole",bounded(prefs.getString("role","Software Engineer"),300));
                req.put("preferredLocation",bounded(prefs.getString("location",""),120));
                req.put("experience",bounded(prefs.getString("experience",""),80));
                req.put("expectedSalary",bounded(prefs.getString("expectedCtc",""),80));
                req.put("jobTitle",bounded(job.optString("title","Job opening"),250));
                req.put("company",bounded(job.optString("company",""),250));
                req.put("jobLocation",bounded(job.optString("location",""),120));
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
                if(code<200||code>=300)throw new IOException(friendlyAiError(code,body.toString()));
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
                    showAiMatchResult(job, aiScore);
                });
            }catch(Exception e){runOnUiThread(()->{
                busy=false;
                String message=e.getMessage()==null||e.getMessage().trim().isEmpty()?"AI matching failed. Check your backend settings and try again.":e.getMessage();
                if(status!=null){status.setText(message);status.setTextColor(0xffb42318);}
                toast(message);show(returnTab);
            });}
            finally{if(conn!=null)conn.disconnect();}
        });
    }

    void showAiMatchResult(JSONObject job, int score) {
        boolean recommended = score >= 70 && job.optBoolean("aiRecommended", false);
        int accent = recommended ? 0xff18794e : 0xff3157d5;
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(1);
        panel.setPadding(dp(22), dp(18), dp(22), dp(8));
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        scroll.addView(panel);

        TextView scoreText = txt(score + "%", 34, true);
        scoreText.setTextColor(accent);
        scoreText.setGravity(android.view.Gravity.CENTER);
        panel.addView(scoreText);
        TextView verdict = txt(recommended ? "Good match for this role" : "More alignment needed", 15, true);
        verdict.setGravity(android.view.Gravity.CENTER);
        panel.addView(verdict);

        ProgressBar progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100); progress.setProgress(score);
        progress.setProgressTintList(android.content.res.ColorStateList.valueOf(accent));
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-1, dp(8));
        pp.topMargin = dp(12); pp.bottomMargin = dp(16);
        panel.addView(progress, pp);

        addResultText(panel, "Summary", job.optString("aiSummary", "No summary was returned."));
        addResultArray(panel, "Matched skills", job.optString("aiMatchedSkills", "[]"), "No matched skills identified");
        addResultArray(panel, "Skills to strengthen", job.optString("aiMissingSkills", "[]"), "No specific skill gaps identified");
        addResultArray(panel, "Why this score", job.optString("aiReasons", "[]"), "No additional reasons provided");
        addResultArray(panel, "Resume improvement suggestions", job.optString("aiResumeImprovements", "[]"), "No suggestions provided");

        new AlertDialog.Builder(this)
            .setTitle(recommended ? "AI match recommended" : "AI match results")
            .setView(scroll)
            .setPositiveButton("Done", null)
            .show();
    }

    void addResultText(LinearLayout panel, String heading, String value) {
        addResultHeading(panel, heading);
        TextView body = txt(value == null || value.trim().isEmpty() ? "Not available" : value.trim(), 14, false);
        body.setTextColor(INK);
        panel.addView(body);
    }

    void addResultArray(LinearLayout panel, String heading, String raw, String emptyMessage) {
        addResultHeading(panel, heading);
        try {
            JSONArray items = new JSONArray(raw == null || raw.trim().isEmpty() ? "[]" : raw);
            if (items.length() == 0) {
                TextView empty = txt(emptyMessage, 13, false);
                empty.setTextColor(MUTED); panel.addView(empty); return;
            }
            for (int i = 0; i < items.length(); i++) {
                String item = items.optString(i, "").trim();
                if (!item.isEmpty()) {
                    TextView bullet = txt("\\u2022  " + item, 14, false);
                    bullet.setTextColor(INK);
                    bullet.setPadding(0, dp(3), 0, dp(5));
                    panel.addView(bullet);
                }
            }
        } catch (Exception ignored) {
            addResultText(panel, heading, raw);
        }
    }

    void addResultHeading(LinearLayout panel, String heading) {
        TextView title = txt(heading, 14, true);
        title.setTextColor(BRAND);
        title.setPadding(0, dp(12), 0, dp(5));
        panel.addView(title);
    }

    void loadImportedJobs(){try{JSONArray a=new JSONArray(prefs.getString("importedJobs","[]"));for(int i=0;i<a.length();i++)results.add(a.getJSONObject(i));}catch(Exception ignored){}}
    @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);handleIncomingShare(intent);}
    void handleIncomingShare(Intent intent){
        if(intent==null||!Intent.ACTION_SEND.equals(intent.getAction()))return;
        StringBuilder sharedPayload=new StringBuilder();
        String plain=intent.getStringExtra(Intent.EXTRA_TEXT);
        String html=intent.getStringExtra(Intent.EXTRA_HTML_TEXT);
        String subject=intent.getStringExtra(Intent.EXTRA_SUBJECT);
        if(plain!=null)sharedPayload.append(plain).append("\\n");
        if(html!=null&&!html.equals(plain))sharedPayload.append(html).append("\\n");
        if(subject!=null)sharedPayload.append(subject).append("\\n");
        if(sharedPayload.length()==0){
            android.os.Parcelable stream=intent.getParcelableExtra(Intent.EXTRA_STREAM);
            if(stream instanceof Uri){
                try(InputStream in=getContentResolver().openInputStream((Uri)stream);
                    ByteArrayOutputStream out=new ByteArrayOutputStream()){
                    if(in!=null){byte[] buffer=new byte[4096];int n;while((n=in.read(buffer))!=-1&&out.size()<64000)out.write(buffer,0,n);sharedPayload.append(out.toString("UTF-8"));}
                }catch(Exception ignored){}
            }
        }
        String shared=sharedPayload.toString();
        if(shared.trim().isEmpty())return;
        JobShareParser.ParsedJob parsed=JobShareParser.parse(shared,subject);
        if(parsed==null){toast("Share a direct HTTPS LinkedIn or Naukri job listing.");return;}
        String sharedJobKey=JobShareParser.canonicalKey(parsed.url);
        for(JSONObject existing:results){
            if(sharedJobKey.equals(JobShareParser.canonicalKey(existing.optString("url")))){
                toast("This job is already in CareerPilot.");
                show("Discover");return;
            }
        }
        for(JSONObject existing:saved){
            if(!sharedJobKey.isEmpty()&&sharedJobKey.equals(JobShareParser.canonicalKey(existing.optString("url")))){
                toast("This job is already in Applications.");
                show("Applications");return;
            }
        }
        try{
            JSONObject job=new JSONObject();
            job.put("title",parsed.title);
            job.put("company",parsed.company);
            job.put("url",parsed.url);
            job.put("location",parsed.location.isEmpty()?prefs.getString("location","Bengaluru"):parsed.location);
            job.put("description",parsed.description);
            job.put("skills",parsed.description);
            job.put("source",parsed.source);
            job.put("status","New");
            results.add(0,job);
            persistImportedJobs();
            show("Discover");
            if(parsed.description.length()>80)toast("Shared preview imported. Fetching full public job details…");
            else toast("Job link imported. Fetching public job details automatically…");
            if(!prefs.getString("aiBackendUrl","").trim().isEmpty() && aiToken.isEmpty()){
                promptForBackendToken(() -> resolveSharedJobDetails(job));
            }else if(!aiToken.isEmpty()){
                resolveSharedJobDetails(job);
            }else{
                toast("Set the backend URL and access token once in Profile to enable automatic job-detail fetching.");
            }
        }catch(Exception e){toast("Could not import this shared job.");}
    }
    void resolveSharedJobDetails(JSONObject job) {
        String base=prefs.getString("aiBackendUrl","").trim().replaceAll("/+$","");
        if(base.isEmpty()||aiToken.isEmpty())return;
        worker.execute(()->{
            HttpURLConnection conn=null;
            try{
                URL endpoint=new URL(base+"/api/v1/jobs/resolve");
                conn=(HttpURLConnection)endpoint.openConnection();
                conn.setRequestMethod("POST");conn.setConnectTimeout(10000);conn.setReadTimeout(20000);conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type","application/json; charset=utf-8");
                conn.setRequestProperty("Authorization","Bearer "+aiToken);
                JSONObject payload=new JSONObject();payload.put("url",job.optString("url",""));
                try(OutputStream out=conn.getOutputStream()){out.write(payload.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));}
                int code=conn.getResponseCode();
                InputStream stream=code>=200&&code<300?conn.getInputStream():conn.getErrorStream();
                StringBuilder body=new StringBuilder();
                if(stream!=null)try(BufferedReader reader=new BufferedReader(new InputStreamReader(stream,java.nio.charset.StandardCharsets.UTF_8))){String line;while((line=reader.readLine())!=null)body.append(line);}
                if(code<200||code>=300)throw new IOException("Job detail service returned HTTP "+code);
                JSONObject details=new JSONObject(body.toString());
                String title=details.optString("title","").trim();
                String company=details.optString("company","").trim();
                String location=details.optString("location","").trim();
                String description=details.optString("description","").trim();
                if(!title.isEmpty()&&!title.equalsIgnoreCase("job opening"))job.put("title",title);
                if(!company.isEmpty())job.put("company",company);
                if(!location.isEmpty())job.put("location",location);
                if(description.length()>job.optString("description","").length())job.put("description",description);
                job.put("skills",job.optString("description",""));
                job.put("extractionStatus",details.optString("status","unavailable"));
                job.put("extractionMessage",details.optString("message",""));
                job.put("extractionSource",details.optString("source",job.optString("source","")));
                runOnUiThread(()->{
                    persistImportedJobs();show("Discover");
                    if(description.length()>=120)toast("Job details filled automatically. Review them before AI Match.");
                    else toast(details.optString("message","Only partial job details were available. Open the listing to review."));
                });
            }catch(Exception e){
                runOnUiThread(()->toast("Automatic extraction couldn't access this listing. Open the job and use Share with text, or paste the description."));
            }finally{if(conn!=null)conn.disconnect();}
        });
    }

    String bounded(String value,int max){if(value==null)return "";String clean=value.trim();return clean.length()>max?clean.substring(0,max):clean;}
    String friendlyAiError(int code,String body){
        String detail=body==null?"":body.toLowerCase(Locale.ROOT);
        if(detail.contains("insufficient_quota")||detail.contains("credit_balance_exhausted")||detail.contains("no credits remaining"))
            return "OpenAI API credits are exhausted. Add credits to the backend's OpenAI account, then retry.";
        if(code==429||detail.contains("rate_limit_exceeded"))
            return "OpenAI rate limit reached. Wait a little and try again.";
        if(code==401||detail.contains("invalid application token"))
            return "CareerPilot backend token is incorrect. Check the shared token in Profile.";
        if(detail.contains("backend app token is not configured")||detail.contains("ai provider is not configured"))
            return "The backend is missing its app token or server-side OpenAI API key. Check its environment settings.";
        if(detail.contains("jobdescription")||detail.contains("must not be blank"))
            return "Job description is missing. Open the listing, choose Edit details, and add the responsibilities before matching.";
        if(code==504)return "AI matching timed out. Check the backend and try again.";
        if(code==502)return "The AI backend could not complete this request. Check OpenAI billing and backend logs.";
        return "AI backend returned HTTP "+code+". Check Profile settings and try again.";
    }
    void load(){try{JSONArray a=new JSONArray(prefs.getString("jobs","[]"));for(int i=0;i<a.length();i++)saved.add(a.getJSONObject(i));}catch(Exception e){}}
    void persist(){JSONArray a=new JSONArray();for(JSONObject j:saved)a.put(j);prefs.edit().putString("jobs",a.toString()).apply();}
    protected void onDestroy(){super.onDestroy();worker.shutdownNow();}
}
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
    boolean resumeMigrationBusy=false;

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
    void addDialogLabel(LinearLayout parent,String label,EditText input){
        if(input.getId()==android.view.View.NO_ID)input.setId(android.view.View.generateViewId());
        TextView caption=txt(label,12,true);caption.setTextColor(MUTED);caption.setLabelFor(input.getId());
        caption.setPadding(dp(2),dp(5),0,dp(4));parent.addView(caption);
    }
    void addDialogField(LinearLayout parent,String label,EditText input){
        addDialogLabel(parent,label,input);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(8);parent.addView(input,p);
    }
    EditText multilineField(String hint,int minLines){
        EditText e=field(hint);e.setSingleLine(false);e.setMinLines(minLines);e.setMaxLines(8);
        e.setGravity(android.view.Gravity.TOP|android.view.Gravity.START);
        e.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE|android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        return e;
    }
    String today(){return new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(new Date());}
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    void setStatus(String message,int color){
        if(status==null)return;
        status.setText(message);
        status.setTextColor(color);
        status.setVisibility(android.view.View.VISIBLE);
    }
    boolean hasGmailPreviewAccess(){
        String enabled=android.provider.Settings.Secure.getString(getContentResolver(),"enabled_notification_listeners");
        if(enabled==null||enabled.isEmpty())return false;
        String expected=new ComponentName(this,LinkedInAlertNotificationListener.class).flattenToString();
        for(String component:enabled.split(":"))if(expected.equalsIgnoreCase(component.trim()))return true;
        return false;
    }
    void openNotificationAccessSettings(){
        try{startActivity(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"));}
        catch(Exception e){toast("Open Android Settings → Notification access");}
    }

    public void onCreate(Bundle b){
        super.onCreate(b);
        WindowCompat.setDecorFitsSystemWindows(getWindow(),false);
        PDFBoxResourceLoader.init(getApplicationContext());
        try {
            // One encrypted store protects the backend token, profile, tracker, imported jobs and resume text.
            prefs = CareerPilotStorage.openPreferences(this);
            securePrefs = prefs;
            aiToken = securePrefs.getString("backendAccessToken", "");
        } catch (Exception securityError) {
            // Fail closed: do not silently reopen the legacy plaintext store.
            new AlertDialog.Builder(this)
                .setTitle("Secure storage unavailable")
                .setMessage("CareerPilot could not open encrypted local storage. Your saved information has not been sent. Close the app and try again; if this continues, reinstall only after backing up information you still need.")
                .setCancelable(false)
                .setPositiveButton("Close", (dialog, which) -> finish())
                .show();
            return;
        }
        resumePath=prefs.getString("resumePath","");
        resumeText=prefs.getString("resumeText","");
        resumeName=prefs.getString("resumeName",resumePath.isEmpty()?"":new File(resumePath).getName());
        load();loadImportedJobs();render();clearTemporaryResumeShares();cleanupResumeImportTemps();migrateLegacyResumeFile();handleIncomingShare(getIntent());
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
        LinearLayout brand=new LinearLayout(this);brand.setOrientation(0);brand.setGravity(android.view.Gravity.CENTER_VERTICAL);brand.setPadding(dp(16),dp(11),dp(16),dp(11));brand.setBackground(shape(SURFACE,16));
        TextView title=txt("CareerPilot",22,true);title.setTextColor(BRAND);brand.addView(title);page.addView(brand);
        status=txt("",12,false);status.setPadding(dp(12),dp(10),dp(12),dp(10));status.setGravity(android.view.Gravity.CENTER_VERTICAL);status.setAccessibilityLiveRegion(android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE);status.setBackground(shape(0xffeaf0ff,12));status.setVisibility(android.view.View.GONE);
        LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,-2);sp.topMargin=dp(10);page.addView(status,sp);
        content=new LinearLayout(this);content.setOrientation(1);LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.topMargin=dp(4);page.addView(content,cp);
        root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
        navigation=new LinearLayout(this);navigation.setOrientation(0);navigation.setGravity(android.view.Gravity.CENTER);navigation.setPadding(dp(8),dp(6),dp(8),dp(6));navigation.setBackgroundColor(SURFACE);navigation.setElevation(dp(10));
        String[] labels={"Discover","Applications","Resume","Profile"};
        String[] targets={"Discover","Applications","Resume","Profile"};
        int[] icons={android.R.drawable.ic_menu_search,android.R.drawable.ic_menu_agenda,android.R.drawable.ic_menu_edit,android.R.drawable.ic_menu_manage};
        for(int i=0;i<labels.length;i++){
            final String target=targets[i];
            TextView item=txt(labels[i],10,true);
            item.setGravity(android.view.Gravity.CENTER);
            item.setMinHeight(dp(56));
            item.setFocusable(true);item.setClickable(true);item.setTag(target);
            item.setPadding(0,dp(3),0,dp(3));
            item.setCompoundDrawablePadding(dp(3));
            android.graphics.drawable.Drawable icon=getDrawable(icons[i]);
            if(icon!=null){icon=icon.mutate();icon.setTint(MUTED);item.setCompoundDrawablesWithIntrinsicBounds(null,icon,null,null);}
            item.setContentDescription(targetName(target)+" tab");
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
            if(Build.VERSION.SDK_INT>=30)item.setStateDescription(selected?"Selected":"");
            android.graphics.drawable.Drawable icon=item.getCompoundDrawables()[1];
            if(icon!=null)icon.setTint(selected?BRAND:MUTED);
        }
    }
    void show(String tab){currentTab=tab;content.removeAllViews();if(tab.equals("Discover"))discover();else if(tab.equals("Applications"))applications();else if(tab.equals("Resume"))resume();else profile();updateNavigation();if(scroller!=null)scroller.post(()->scroller.scrollTo(0,0));}
    void head(String s){TextView h=txt(s,19,true);h.setPadding(0,dp(18),0,dp(9));if(Build.VERSION.SDK_INT>=28)h.setAccessibilityHeading(true);content.addView(h);}
    void note(String s){TextView t=txt(s,13,false);t.setPadding(dp(14),dp(13),dp(14),dp(13));t.setBackground(shape(SURFACE,14));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(8);content.addView(t,p);}
    void gap(){Space v=new Space(this);content.addView(v,new LinearLayout.LayoutParams(1,dp(8)));}
    void discover(){
        head("Discover jobs");
        note("Search using your profile and resume skills. Open a listing on LinkedIn or Naukri, then use Android Share to import it.");
        if(hasGmailPreviewAccess()){
            note("Gmail job-alert previews are enabled. Only visible Gmail notifications containing a LinkedIn or Naukri job URL are imported.");
            content.addView(btn("Refresh Gmail imports",()->{results.clear();loadImportedJobs();show("Discover");toast("Loaded "+results.size()+" imported jobs");}));
        }else{
            note("Optional: import job links from Gmail alerts when the listing URL appears in the notification preview.");
            content.addView(primaryBtn("Enable Gmail alert previews",this::openNotificationAccessSettings));
        }
        long lastAlert=prefs.getLong("lastJobAlertAt",0L);
        if(lastAlert>0){
            String alertLabel="Last Gmail alert imported · "+new SimpleDateFormat("dd MMM, hh:mm a",Locale.getDefault()).format(new Date(lastAlert));
            content.addView(txt(alertLabel,12,false));
        }
        head("Search job boards");
        String searchLocation=prefs.getString("location","").trim();
        note("Search terms · "+personalizedQuery()+(searchLocation.isEmpty()?"":" · "+searchLocation));
        LinearLayout searchRow=new LinearLayout(this);searchRow.setOrientation(0);
        LinearLayout.LayoutParams linkedinParams=new LinearLayout.LayoutParams(0,-2,1);linkedinParams.rightMargin=dp(4);
        LinearLayout.LayoutParams naukriParams=new LinearLayout.LayoutParams(0,-2,1);naukriParams.leftMargin=dp(4);
        searchRow.addView(btn("LinkedIn",()->open(linkedinJobsUrl(personalizedQuery(),prefs.getString("location","")))),linkedinParams);
        searchRow.addView(btn("Naukri",()->open(naukriJobsUrl(personalizedQuery(),prefs.getString("location","")))),naukriParams);
        content.addView(searchRow);
        head("AI-reviewed shortlist · "+results.size());
        if(results.isEmpty()){
            note("No imported jobs yet. Open a LinkedIn or Naukri listing, tap Share, and choose CareerPilot.");
            if(resumeText.trim().isEmpty())content.addView(btn("Add your resume",()->show("Resume")));
        }
        for(JSONObject j:results)jobCard(j,true);
    }
    String candidateSkillText(){
        return CandidateSearchProfile.skillsText(prefs.getString("skills",""), resumeText);
    }
    String personalizedQuery(){
        return CandidateSearchProfile.searchQuery(
            prefs.getString("role",""),
            prefs.getString("skills",""),
            resumeText
        );
    }
    void jobCard(JSONObject j,boolean canSave){
        LinearLayout card=new LinearLayout(this);card.setOrientation(1);
        card.setPadding(dp(16),dp(15),dp(16),dp(15));card.setBackground(shape(SURFACE,18));card.setElevation(dp(1));
        LinearLayout.LayoutParams cardParams=new LinearLayout.LayoutParams(-1,-2);cardParams.bottomMargin=dp(12);content.addView(card,cardParams);
        card.addView(txt(j.optString("title","Job opening"),17,true));
        String company=j.optString("company","").trim();
        String location=j.optString("location","").trim();
        if(company.isEmpty())company="Company not provided";
        if(location.isEmpty())location=prefs.getString("location","").trim();
        if(location.isEmpty())location="Location not provided";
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
            int scoreValue=j.optInt("aiScore");
            String verdict=j.optBoolean("aiRecommended")?"Recommended":scoreValue>=70?"Needs more job detail":"Below 70%";
            String scoreLabel="AI match · "+scoreValue+"% · "+verdict;
            TextView score=txt(scoreLabel,12,true);score.setTextColor(j.optBoolean("aiRecommended")?0xff18794e:0xffb42318);
            score.setPadding(dp(10),dp(7),dp(10),dp(7));
            score.setBackground(shape(j.optBoolean("aiRecommended")?0xffeaf7ef:0xfffff1f0,11));card.addView(score);
        }else{
            TextView pending=txt("AI review pending",12,true);pending.setTextColor(MUTED);card.addView(pending);
        }
        String extractionStatus=j.optString("extractionStatus","");
        if(!extractionStatus.isEmpty()){
            String extractionMessage=j.optString("extractionMessage","");
            TextView extraction=txt("DETAILS · "+extractionStatus.toUpperCase(Locale.ROOT)+(extractionMessage.isEmpty()?"":" · "+extractionMessage),11,false);
            extraction.setTextColor("complete".equals(extractionStatus)?0xff18794e:MUTED);
            card.addView(extraction);
            if(!"complete".equals(extractionStatus)&&!"fetching".equals(extractionStatus)&&!j.optString("url","").isEmpty())
                card.addView(btn("Retry automatic details",()->resolveSharedJobDetails(j)));
        }
        String applicationStatus=j.optString("applicationStatus","");
        if(!applicationStatus.isEmpty())
            card.addView(txt("APPLICATION · "+applicationStatus.replace('_',' '),11,true));
        if(prefs.getBoolean("autoApplyEnabled",false)&&j.optJSONObject("applicationDraft")!=null)
            card.addView(txt("Auto-submit · "+autoSubmitBlockReason(j)+". CareerPilot will not submit this listing.",12,false));
        if(j.has("aiSummary"))card.addView(txt(j.optString("aiSummary"),13,false));
        String description=j.optString("description","").trim();
        if(description.isEmpty())card.addView(txt("Add the job responsibilities and required skills before running AI Match.",12,false));
        else card.addView(txt(description.length()>240?description.substring(0,240)+"…":description,12,false));
        card.addView(btn("Edit details",()->editImportedJob(j)));
        Button match=primaryBtn(busy?"AI matching…":"Run AI match",()->requestAiMatch(j));
        match.setEnabled(!busy);card.addView(match);
        card.addView(btn(j.optJSONObject("applicationDraft")==null?"Prepare application":"Review application draft",()->prepareApplication(j)));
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
    String jobIdentityKey(JSONObject job){return JobShareParser.identityKey(job.optString("url",""),job.optString("title",""),job.optString("company",""));}
    boolean containsJob(List<JSONObject> collection,JSONObject candidate){
        String key=jobIdentityKey(candidate);if(key.isEmpty())return false;
        for(JSONObject existing:collection)if(key.equals(jobIdentityKey(existing)))return true;
        return false;
    }
    void save(JSONObject job){
        if(containsJob(saved,job)){toast("Already in Applications.");return;}
        try{JSONObject copy=new JSONObject(job.toString());copy.put("status","Saved");copy.put("appliedDate","");saved.add(0,copy);persist();toast("Job saved to Applications.");}
        catch(Exception e){toast("Could not save this job.");}
    }
    int appliedToday(){int n=0;for(JSONObject j:saved)if(j.optString("status").equals("Applied")&&j.optString("appliedDate").equals(today()))n++;return n;}
    void applications(){
        head("Applications");
        int interviews=0,offers=0;
        for(JSONObject job:saved){if("Interview".equals(job.optString("status")))interviews++;if("Offer".equals(job.optString("status")))offers++;}
        note("Applied today: "+appliedToday()+" / "+LIMIT+"   ·   Interviews: "+interviews+"   ·   Offers: "+offers+"   ·   Drafts are not submitted automatically.");
        content.addView(primaryBtn("＋ Add a job",this::manual));
        if(saved.isEmpty())note("No applications yet. Save a role from Discover or add one manually.");
        for(JSONObject job:saved)jobCard(job,false);
    }
    void changeStatus(JSONObject j){String[] a={"Saved","Reviewing","Applied","Interview","Rejected","Offer"};new AlertDialog.Builder(this).setTitle("Update status").setItems(a,(d,w)->{if(a[w].equals("Applied")&&!j.optString("status").equals("Applied")&&appliedToday()>=LIMIT){toast("Daily limit reached");return;}try{j.put("status",a[w]);if(a[w].equals("Applied"))j.put("appliedDate",today());persist();show("Applications");}catch(Exception e){}}).show();}
    void manual(){
        LinearLayout form=new LinearLayout(this);form.setOrientation(1);form.setPadding(dp(8),dp(8),dp(8),0);
        EditText company=field("Company name"),title=field("Job title"),url=field("Original application URL (optional)"),location=field("Location"),description=multilineField("Job description or key requirements",3);
        url.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);
        addDialogField(form,"Company",company);addDialogField(form,"Job title",title);addDialogField(form,"Original application URL",url);
        addDialogField(form,"Location",location);addDialogField(form,"Job description or key requirements",description);
        new AlertDialog.Builder(this).setTitle("Add a job").setView(form).setNegativeButton("Cancel",null).setPositiveButton("Save",(d,w)->{
            try{
                String companyValue=company.getText().toString().trim(),titleValue=title.getText().toString().trim(),jobUrl=url.getText().toString().trim();
                if(companyValue.isEmpty()||titleValue.isEmpty()){toast("Company and job title are required.");return;}
                if(!jobUrl.isEmpty()&&!validHttpUrl(jobUrl)){toast("Enter a complete http or https application URL.");return;}
                JSONObject job=new JSONObject();job.put("company",companyValue);job.put("title",titleValue);job.put("url",jobUrl);
                job.put("location",location.getText().toString().trim());job.put("skills",description.getText().toString().trim());
                job.put("description",description.getText().toString().trim());job.put("source","Manual");job.put("status","Saved");
                if(containsJob(saved,job)||containsJob(results,job)){toast("This job is already in CareerPilot.");return;}
                saved.add(0,job);persist();show("Applications");toast("Job added to Applications.");
            }catch(Exception e){toast("Could not save job");}
        }).show();
    }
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
            content.addView(btn("Update profile skills from resume",()->{
                String detected=CandidateSearchProfile.skillsText("",resumeText);
                prefs.edit().putString("skills",detected).apply();
                toast(detected.isEmpty()?"No supported skills were detected. You can add skills in Profile.":"Profile skills updated from your resume");
                show("Profile");
            }));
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
        CheckBox autoApply=new CheckBox(this);
        autoApply.setText("Enable auto-submit for supported official integrations only");
        autoApply.setChecked(prefs.getBoolean("autoApplyEnabled",false));
        EditText autoApplyScore=field("Minimum AI match score (80–100)");
        autoApplyScore.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        autoApplyScore.setText(String.valueOf(prefs.getInt("autoApplyMinScore",80)));
        aiUrl.setText(prefs.getString("aiBackendUrl",""));
        name.setText(prefs.getString("candidateName",""));email.setText(prefs.getString("candidateEmail",""));email.setInputType(33);phone.setText(prefs.getString("candidatePhone",""));phone.setInputType(3);
        role.setText(prefs.getString("role",""));loc.setText(prefs.getString("location",""));
        exp.setText(prefs.getString("experience",""));exp.setInputType(8194);current.setText(prefs.getString("currentCtc",""));current.setInputType(8194);expected.setText(prefs.getString("expectedCtc",""));expected.setInputType(8194);
        notice.setText(prefs.getString("noticePeriod",""));notice.setInputType(2);
        skills.setText(prefs.getString("skills",""));
        head("Personal details");
        addLabeledField("Full name",name);addLabeledField("Email address",email);addLabeledField("Mobile number",phone);
        head("Job preferences");
        addLabeledField("Target role",role);addLabeledField("Preferred location",loc);addLabeledField("Experience (years)",exp);
        addLabeledField("Current CTC (LPA)",current);addLabeledField("Expected CTC (LPA)",expected);addLabeledField("Notice period (days)",notice);
        addLabeledField("Skills",skills);
        head("Application policy");
        note("Auto-submit is off by default. The setting applies only to verified official application integrations and never overrides per-job authorization. Current LinkedIn/Naukri shares use browser handoff only, so CareerPilot will prepare drafts but will not submit them.");
        content.addView(autoApply);
        addLabeledField("Minimum AI score for eligible official auto-submit",autoApplyScore);
        head("AI matching connection");
        note("Set the HTTPS backend URL and access token. The backend runs CareerPilot's local MiniLM matching model; no OpenAI API key is needed. Your token is encrypted on this phone.");
        addLabeledField("Backend HTTPS URL",aiUrl);
        content.addView(btn(securePrefs != null && !aiToken.isEmpty() ? "Update backend access token" : "Set backend access token", this::promptForBackendToken));
        if (!aiToken.isEmpty()) content.addView(btn("Forget saved backend token", () -> {
            aiToken = "";
            if (securePrefs != null) securePrefs.edit().remove("backendAccessToken").apply();
            toast("Saved backend token removed from this phone");
            show("Profile");
        }));
        content.addView(primaryBtn("Save profile",()->{
            int threshold=80;
            try{threshold=Integer.parseInt(autoApplyScore.getText().toString().trim());}catch(Exception ignored){}
            threshold=Math.max(80,Math.min(100,threshold));
            prefs.edit().putString("candidateName",name.getText().toString()).putString("candidateEmail",email.getText().toString())
            .putString("candidatePhone",phone.getText().toString()).putString("role",role.getText().toString())
            .putString("location",loc.getText().toString()).putString("experience",exp.getText().toString())
            .putString("currentCtc",current.getText().toString()).putString("expectedCtc",expected.getText().toString())
            .putString("noticePeriod",notice.getText().toString()).putString("skills",skills.getText().toString())
            .putBoolean("autoApplyEnabled",autoApply.isChecked()).putInt("autoApplyMinScore",threshold)
            .putString("aiBackendUrl",aiUrl.getText().toString().trim()).apply();
            invalidateAllApplicationAuthorizations();
            toast("Profile, application policy and AI settings saved on this phone. Existing application approvals need review.");
        }));
        note("Your resume and job details are sent to the configured backend only after you confirm each match. The matching model runs on that backend; the original listing URL stays on this phone.");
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
                if(afterSave!=null)afterSave.run();
            }).show();
    }
    String naukriJobsUrl(String keywords,String location){String k=keywords.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9+]+","-").replaceAll("^-|-$","");String l=location.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+","-").replaceAll("^-|-$","");String path=k.isEmpty()?"jobs":k+"-jobs";if(!l.isEmpty())path+="-in-"+l;return "https://www.naukri.com/"+path;}
    String linkedinJobsUrl(String keywords,String location){return Uri.parse("https://www.linkedin.com/jobs/search/").buildUpon().appendQueryParameter("keywords",keywords).appendQueryParameter("location",location).build().toString();}
    boolean validHttpUrl(String value){
        try{URI uri=new URI(value.trim());String scheme=uri.getScheme();return uri.getHost()!=null&&uri.getUserInfo()==null&&("https".equalsIgnoreCase(scheme)||"http".equalsIgnoreCase(scheme));}
        catch(Exception e){return false;}
    }
    boolean validHttpsUrl(String value){
        try{URI uri=new URI(value.trim());return "https".equalsIgnoreCase(uri.getScheme())&&uri.getHost()!=null&&uri.getUserInfo()==null;}
        catch(Exception e){return false;}
    }
    void open(String u){try{if(validHttpUrl(u))startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(u)));else toast("No valid URL");}catch(Exception e){toast("Cannot open link");}}
    void share(){
        if(resumePath.isEmpty()){toast("Import resume first");return;}
        if(resumeMigrationBusy){toast("Securing your existing resume. Try again shortly.");return;}
        File source=new File(resumePath);
        if(!source.isFile()){toast("Original PDF is unavailable. Import your resume again.");return;}
        if(!source.getName().toLowerCase(Locale.ROOT).endsWith(".enc")){
            migrateLegacyResumeFile();
            toast("Securing your existing resume before sharing. Try again shortly.");
            return;
        }
        toast("Preparing your encrypted resume…");
        worker.execute(()->{
            File shareDirectory=new File(getCacheDir(),"shared-resumes");
            if(!shareDirectory.exists()&&!shareDirectory.mkdirs()){
                runOnUiThread(()->toast("Could not prepare the resume for sharing."));
                return;
            }
            File shareFile=new File(shareDirectory,"CareerPilot-resume.pdf");
            try(InputStream input=CareerPilotStorage.encryptedFile(this,source).openFileInput();
                OutputStream output=new FileOutputStream(shareFile)){
                CareerPilotStorage.copy(input,output);
                runOnUiThread(()->launchResumeShare(shareFile));
            }catch(Exception error){
                shareFile.delete();
                runOnUiThread(()->toast("Could not decrypt the saved resume for sharing. Re-import the PDF if the problem continues."));
            }
        });
    }
    void launchResumeShare(File file){
        try{
            Uri uri=FileProvider.getUriForFile(this,getPackageName()+".fileprovider",file);
            Intent intent=new Intent(Intent.ACTION_SEND);
            intent.setType("application/pdf");
            intent.putExtra(Intent.EXTRA_STREAM,uri);
            intent.setClipData(ClipData.newRawUri("Resume",uri));
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(intent,"Share resume"));
        }catch(Exception error){toast("Share failed");}
    }
    void clearTemporaryResumeShares(){
        File directory=new File(getCacheDir(),"shared-resumes");
        File[] files=directory.listFiles();
        if(files!=null)for(File file:files)file.delete();
    }
    void cleanupResumeImportTemps(){
        File directory=new File(getFilesDir(),"resumes");
        File[] files=directory.listFiles();
        if(files!=null)for(File file:files){
            String name=file.getName();
            if(name.startsWith("resume-import-")&&(name.endsWith(".pdf")||name.endsWith(".enc")))file.delete();
        }
    }
    void migrateLegacyResumeFile(){
        if(resumePath.isEmpty()||resumePath.toLowerCase(Locale.ROOT).endsWith(".enc")||resumeMigrationBusy)return;
        File legacy=new File(resumePath);
        if(!legacy.isFile())return;
        resumeMigrationBusy=true;
        worker.execute(()->{
            File encryptedTarget=null;
            try{
                File directory=legacy.getParentFile();
                if(directory==null||(!directory.exists()&&!directory.mkdirs()))throw new IOException("Could not create secure resume storage");
                encryptedTarget=new File(directory,"resume-"+UUID.randomUUID()+".enc");
                try(InputStream input=new FileInputStream(legacy);
                    OutputStream output=CareerPilotStorage.encryptedFile(this,encryptedTarget).openFileOutput()){
                    CareerPilotStorage.copy(input,output);
                }
                String encryptedPath=encryptedTarget.getAbsolutePath();
                if(!prefs.edit().putString("resumePath",encryptedPath).commit())throw new IOException("Could not save the encrypted resume path");
                legacy.delete();
                runOnUiThread(()->{resumePath=encryptedPath;resumeMigrationBusy=false;});
            }catch(Exception error){
                if(encryptedTarget!=null)encryptedTarget.delete();
                runOnUiThread(()->{resumeMigrationBusy=false;toast("Could not secure the existing PDF. Re-import the resume to encrypt it.");});
            }
        });
    }
    protected void onActivityResult(int requestCode,int resultCode,Intent data){
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode!=PICK_PDF||resultCode!=RESULT_OK||data==null||data.getData()==null)return;
        final Uri selectedUri=data.getData();
        final String returnTab=currentTab;
        setStatus("Importing and encrypting PDF resume…",BRAND);
        show("Resume");
        worker.execute(()->{
            File temporaryPlain=null;
            File encryptedTarget=null;
            try{
                String displayName="resume.pdf";
                try(android.database.Cursor cursor=getContentResolver().query(selectedUri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){
                    if(cursor!=null&&cursor.moveToFirst()){
                        String found=cursor.getString(0);
                        if(found!=null&&!found.trim().isEmpty())displayName=found;
                    }
                }
                File directory=new File(getFilesDir(),"resumes");
                if(!directory.exists()&&!directory.mkdirs())throw new IOException("Could not create resume storage");
                temporaryPlain=File.createTempFile("resume-import-",".pdf",directory);
                try(InputStream input=getContentResolver().openInputStream(selectedUri);
                    OutputStream output=new FileOutputStream(temporaryPlain)){
                    if(input==null)throw new IOException("Could not open selected PDF");
                    CareerPilotStorage.copy(input,output);
                }
                String extracted;
                try(PDDocument document=PDDocument.load(temporaryPlain)){
                    extracted=new PDFTextStripper().getText(document);
                }
                if(extracted==null||extracted.trim().isEmpty())
                    throw new IOException("This PDF has no selectable text. Scanned PDFs need OCR; your previous resume was kept.");
                encryptedTarget=new File(directory,"resume-"+UUID.randomUUID()+".enc");
                try(InputStream input=new FileInputStream(temporaryPlain);
                    OutputStream output=CareerPilotStorage.encryptedFile(this,encryptedTarget).openFileOutput()){
                    CareerPilotStorage.copy(input,output);
                }
                String encryptedPath=encryptedTarget.getAbsolutePath();
                String previousPath=resumePath;
                boolean saved=prefs.edit().putString("resumePath",encryptedPath)
                    .putString("resumeText",extracted).putString("resumeName",displayName).commit();
                if(!saved)throw new IOException("Could not save the encrypted resume details");
                if(!previousPath.isEmpty()&&!previousPath.equals(encryptedPath))new File(previousPath).delete();
                final String finalName=displayName,finalText=extracted,finalPath=encryptedPath;
                runOnUiThread(()->{
                    resumePath=finalPath;resumeText=finalText;resumeName=finalName;
                    invalidateAllApplicationAuthorizations();
                    setStatus("Resume secured · "+finalText.length()+" characters extracted",0xff18794e);
                    show(returnTab);
                    toast("Imported "+finalName+" · text extracted and encrypted on this phone");
                });
            }catch(Exception error){
                if(encryptedTarget!=null)encryptedTarget.delete();
                runOnUiThread(()->{
                    setStatus("Resume import failed · your previous resume was kept",0xffb42318);
                    show(returnTab);
                    toast("PDF import failed: "+error.getMessage());
                });
            }finally{
                if(temporaryPlain!=null)temporaryPlain.delete();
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
        addDialogField(form,"Job title",title);addDialogField(form,"Company",company);addDialogField(form,"Location",location);
        form.addView(txt("Paste the responsibilities, required skills and qualifications. The original listing URL stays saved separately.",12,false));
        addDialogLabel(form,"Job description",description);
        LinearLayout.LayoutParams dpms=new LinearLayout.LayoutParams(-1,dp(190));dpms.topMargin=dp(4);dpms.bottomMargin=dp(8);form.addView(description,dpms);
        new AlertDialog.Builder(this).setTitle("Edit imported job").setView(form).setNegativeButton("Cancel",null).setPositiveButton("Save details",(dialog,which)->{
            String desc=description.getText().toString().trim();
            if(desc.isEmpty()){toast("Paste the job description before matching.");return;}
            try{job.put("title",title.getText().toString().trim().isEmpty()?"Job opening":title.getText().toString().trim());job.put("company",company.getText().toString().trim());job.put("location",location.getText().toString().trim());job.put("description",desc);job.put("skills",desc);invalidateApplicationAuthorization(job);if(results.contains(job))persistImportedJobs();else persist();show(currentTab);toast("Job details saved. Any previous application approval was cleared; review the draft again.");}catch(Exception e){toast("Could not save job details.");}
        }).show();
    }

    void requestAiMatch(JSONObject job){
        if(busy){toast("An AI match is already running.");return;}
        String base=prefs.getString("aiBackendUrl","").trim();
        if(base.isEmpty()){toast("Set your deployed AI backend URL in Profile first.");show("Profile");return;}
        if(!validHttpsUrl(base)){toast("Enter a valid HTTPS backend URL in Profile.");return;}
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
        new AlertDialog.Builder(this).setTitle("Send resume for matching?")
            .setMessage("CareerPilot will send your extracted resume text, selected job preferences and available job details to your configured backend. The backend uses a locally hosted MiniLM model; this data is not sent to OpenAI. The original listing URL stays on this phone. Verify the job description before continuing.")
            .setNegativeButton("Cancel",null).setPositiveButton("Send and match",(d,w)->runAiMatch(job)).show();
    }
    void runAiMatch(JSONObject job){
        if(busy)return;final String returnTab=currentTab;final boolean fromDiscover=results.contains(job);
        busy=true;setStatus("Matching in progress…",BRAND);
        show(returnTab);
        worker.execute(()->{
            HttpURLConnection conn=null;
            try{
                String base=prefs.getString("aiBackendUrl","").trim().replaceAll("/+$","");
                JSONObject req=new JSONObject();
                req.put("resumeText",resumeText.substring(0,Math.min(12000,resumeText.length())));
                String targetRole=prefs.getString("role","").trim();
                if(targetRole.isEmpty())targetRole=CandidateSearchProfile.inferredRole(prefs.getString("skills",""),resumeText);
                req.put("targetRole",bounded(targetRole,300));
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
                    busy=false;setStatus("AI match complete · "+aiScore+"%",aiScore>=70&&job.optBoolean("aiRecommended",false)?0xff18794e:MUTED);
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
                setStatus(message,0xffb42318);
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
                    TextView bullet = txt("•  " + item, 14, false);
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

    void loadImportedJobs(){
        boolean changed=false;
        try{JSONArray a=new JSONArray(prefs.getString("importedJobs","[]"));for(int i=0;i<a.length();i++){JSONObject job=a.getJSONObject(i);changed|=resetInterruptedExtraction(job);results.add(job);}}
        catch(Exception ignored){}
        if(changed)persistImportedJobs();
    }
    @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);handleIncomingShare(intent);}
    void handleIncomingShare(Intent intent){
        if(intent==null||!Intent.ACTION_SEND.equals(intent.getAction()))return;
        StringBuilder sharedPayload=new StringBuilder();
        CharSequence plainValue=intent.getCharSequenceExtra(Intent.EXTRA_TEXT);
        String plain=plainValue==null?"":plainValue.toString();
        String html=intent.getStringExtra(Intent.EXTRA_HTML_TEXT);
        String subject=intent.getStringExtra(Intent.EXTRA_SUBJECT);
        appendSharePart(sharedPayload,plain);
        if(html!=null&&!html.equals(plain))appendSharePart(sharedPayload,html);
        String streamed=readSharedStream(intent);
        if(!streamed.isEmpty()&&!streamed.equals(plain)&&!streamed.equals(html))appendSharePart(sharedPayload,streamed);
        appendSharePart(sharedPayload,subject);
        String shared=sharedPayload.toString();
        if(shared.trim().isEmpty())return;
        JobShareParser.ParsedJob parsed=JobShareParser.parse(shared,subject);
        if(parsed==null){toast("Share a direct HTTPS LinkedIn or Naukri job listing.");return;}
        String sharedJobKey=JobShareParser.identityKey(parsed.url,parsed.title,parsed.company);
        for(JSONObject existing:results){
            if(!sharedJobKey.isEmpty()&&sharedJobKey.equals(jobIdentityKey(existing))){
                mergeSharedPreview(existing,parsed);
                persistImportedJobs();
                toast("Updated the existing imported job.");
                show("Discover");
                if(shouldResolveSharedJob(existing))resolveSharedJobDetails(existing);
                return;
            }
        }
        for(JSONObject existing:saved){
            if(!sharedJobKey.isEmpty()&&sharedJobKey.equals(jobIdentityKey(existing))){
                mergeSharedPreview(existing,parsed);
                persist();
                toast("Updated the existing application job.");
                show("Applications");
                if(shouldResolveSharedJob(existing))resolveSharedJobDetails(existing);
                return;
            }
        }
        try{
            JSONObject job=new JSONObject();
            job.put("title",parsed.title);
            job.put("company",parsed.company);
            job.put("url",parsed.url);
            job.put("location",parsed.location.isEmpty()?prefs.getString("location",""):parsed.location);
            job.put("description",parsed.description);
            job.put("skills",parsed.description);
            job.put("source",parsed.source);
            job.put("status","New");
            job.put("extractionStatus","pending");
            job.put("extractionMessage","Checking publicly available job details.");
            results.add(0,job);
            persistImportedJobs();
            show("Discover");
            toast("Job imported. Fetching public job details automatically…");
            resolveSharedJobDetails(job);
        }catch(Exception e){toast("Could not import this job.");}
    }


    private boolean shouldResolveSharedJob(JSONObject job){
        return !"complete".equals(job.optString("extractionStatus",""))
            || job.optString("description","").trim().length()<120;
    }

    private void mergeSharedPreview(JSONObject existing,JobShareParser.ParsedJob parsed){
        try{
            String title=existing.optString("title","").trim();
            boolean changed=false;
            if((title.isEmpty()||"Job opening".equalsIgnoreCase(title))&&!parsed.title.isEmpty()){existing.put("title",parsed.title);changed=true;}
            if(existing.optString("company","").trim().isEmpty()&&!parsed.company.isEmpty()){existing.put("company",parsed.company);changed=true;}
            if(existing.optString("location","").trim().isEmpty()&&!parsed.location.isEmpty()){existing.put("location",parsed.location);changed=true;}
            if(parsed.description.length()>existing.optString("description","").length()){
                existing.put("description",parsed.description);
                existing.put("skills",parsed.description);
                changed=true;
            }
            if(changed)invalidateApplicationAuthorization(existing);
        }catch(Exception ignored){}
    }

    private void persistSharedJob(JSONObject job){
        if(results.contains(job))persistImportedJobs();
        if(saved.contains(job))persist();
    }

    void resolveSharedJobDetails(JSONObject job){
        if(job==null)return;
        String returnTab=currentTab;
        String listingUrl=job.optString("url","").trim();
        if(!validHttpsUrl(listingUrl)){
            try{job.put("extractionStatus","unavailable");job.put("extractionMessage","A direct HTTPS LinkedIn or Naukri job URL is required.");persistSharedJob(job);}catch(Exception ignored){}
            toast("This listing URL cannot be resolved automatically.");
            return;
        }
        String base=prefs.getString("aiBackendUrl","").trim().replaceAll("/+$","");
        if(base.isEmpty()||!validHttpsUrl(base)){
            try{job.put("extractionStatus","not_configured");job.put("extractionMessage","Set the HTTPS backend URL in Profile to enable public detail fetching.");persistSharedJob(job);}catch(Exception ignored){}
            toast("Set the HTTPS backend URL in Profile to fetch job details automatically.");
            return;
        }
        if(aiToken.isEmpty()){
            promptForBackendToken(()->{show(returnTab);resolveSharedJobDetails(job);});
            return;
        }
        if("fetching".equals(job.optString("extractionStatus","")))return;
        try{job.put("extractionStatus","fetching");job.put("extractionMessage","Checking the public listing page.");persistSharedJob(job);}catch(Exception ignored){}
        show(returnTab);
        worker.execute(()->{
            HttpURLConnection conn=null;
            try{
                URL endpoint=new URL(base+"/api/v1/jobs/resolve");
                conn=(HttpURLConnection)endpoint.openConnection();
                conn.setRequestMethod("POST");
                conn.setInstanceFollowRedirects(false);
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(20000);
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type","application/json; charset=utf-8");
                conn.setRequestProperty("Authorization","Bearer "+aiToken);
                JSONObject request=new JSONObject();
                request.put("url",listingUrl);
                try(OutputStream output=conn.getOutputStream()){
                    output.write(request.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
                }
                int code=conn.getResponseCode();
                if(code<200||code>=300)throw new IOException(resolverError(code));
                InputStream stream=conn.getInputStream();
                StringBuilder responseBody=new StringBuilder();
                if(stream!=null)try(BufferedReader reader=new BufferedReader(new InputStreamReader(stream,java.nio.charset.StandardCharsets.UTF_8))){
                    String line;
                    while((line=reader.readLine())!=null){
                        responseBody.append(line);
                        if(responseBody.length()>1048576)throw new IOException("The job detail response was larger than the supported limit.");
                    }
                }
                JSONObject details=new JSONObject(responseBody.toString());
                String title=details.optString("title","").trim();
                String company=details.optString("company","").trim();
                String location=details.optString("location","").trim();
                String description=details.optString("description","").trim();
                boolean jobFactsChanged=false;
                if(!title.isEmpty()&&("Job opening".equalsIgnoreCase(job.optString("title",""))||job.optString("title","").trim().isEmpty())){job.put("title",title);jobFactsChanged=true;}
                if(!company.isEmpty()&&job.optString("company","").trim().isEmpty()){job.put("company",company);jobFactsChanged=true;}
                if(!location.isEmpty()&&job.optString("location","").trim().isEmpty()){job.put("location",location);jobFactsChanged=true;}
                if(description.length()>job.optString("description","").length()){
                    job.put("description",description);
                    job.put("skills",description);
                    jobFactsChanged=true;
                }
                if(jobFactsChanged)invalidateApplicationAuthorization(job);
                String extractionStatusValue=details.optString("status","unavailable");
                if(!"complete".equals(extractionStatusValue)&&!"partial".equals(extractionStatusValue))extractionStatusValue="unavailable";
                final String extractionStatus=extractionStatusValue;
                job.put("extractionStatus",extractionStatus);
                job.put("extractionMessage",details.optString("message","Public job details were checked."));
                job.put("extractionSource",details.optString("source",job.optString("source","")));
                job.put("extractionCheckedAt",System.currentTimeMillis());
                runOnUiThread(()->{
                    persistSharedJob(job);
                    if(returnTab.equals(currentTab))show(returnTab);
                    if("complete".equals(extractionStatus))
                        toast("Public job details loaded. Review the description before AI Match.");
                    else
                        toast(job.optString("extractionMessage","Only partial public details were available."));
                });
            }catch(Exception failure){
                String message=failure instanceof IOException&&failure.getMessage()!=null
                    ?failure.getMessage():"Could not retrieve public job details. The board may require login or browser rendering.";
                try{job.put("extractionStatus","unavailable");job.put("extractionMessage",message);job.put("extractionCheckedAt",System.currentTimeMillis());}catch(Exception ignored){}
                runOnUiThread(()->{
                    persistSharedJob(job);
                    if(returnTab.equals(currentTab))show(returnTab);
                    toast(message);
                });
            }finally{
                if(conn!=null)conn.disconnect();
            }
        });
    }

    private String resolverError(int code){
        if(code==401)return "The saved backend access token is incorrect. Update it in Profile.";
        if(code==503)return "The backend access token is not configured on the server.";
        if(code==429)return "The job detail service is busy. Retry in a moment.";
        if(code==400)return "The backend rejected this URL. Share a direct LinkedIn or Naukri job listing.";
        if(code==404)return "This backend version does not include public job resolution yet. Deploy the CareerPilot backend update, then retry.";
        if(code==502||code==504)return "The public job page could not be fetched right now. Retry later or share its visible text.";
        return "Job detail service returned HTTP "+code+".";
    }


    private String resumeFileFingerprint(){
        if(resumePath.isEmpty())return "";
        File file=new File(resumePath);
        if(!file.isFile())return "";
        try(InputStream input=new FileInputStream(file)){
            java.security.MessageDigest digest=java.security.MessageDigest.getInstance("SHA-256");
            byte[] buffer=new byte[8192];int count;
            while((count=input.read(buffer))!=-1)digest.update(buffer,0,count);
            StringBuilder hex=new StringBuilder();
            for(byte value:digest.digest())hex.append(String.format("%02x",value&0xff));
            return hex.toString();
        }catch(Exception error){
            return resumeText.isEmpty()?"":ApplicationDraftBuilder.fingerprint("resume-text",Collections.singletonMap("text",resumeText),"");
        }
    }

    private void invalidateApplicationAuthorization(JSONObject job){
        if(job==null||job.optJSONObject("applicationDraft")==null)return;
        job.remove("applicationConsentFingerprint");
        job.remove("applicationConsentAt");
        try{job.put("applicationStatus","REVIEW_REQUIRED");}catch(Exception ignored){}
    }

    private void invalidateAllApplicationAuthorizations(){
        boolean savedChanged=false,resultsChanged=false;
        for(JSONObject job:saved){
            if(job.optJSONObject("applicationDraft")!=null){
                invalidateApplicationAuthorization(job);savedChanged=true;
            }
        }
        for(JSONObject job:results){
            if(job.optJSONObject("applicationDraft")!=null){
                invalidateApplicationAuthorization(job);resultsChanged=true;
            }
        }
        if(savedChanged)persist();
        if(resultsChanged)persistImportedJobs();
    }

    private Map<String,String> applicationProfile(){
        LinkedHashMap<String,String> values=new LinkedHashMap<>();
        values.put("fullName",prefs.getString("candidateName",""));
        values.put("email",prefs.getString("candidateEmail",""));
        values.put("phone",prefs.getString("candidatePhone",""));
        values.put("experience",prefs.getString("experience",""));
        values.put("preferredLocation",prefs.getString("location",""));
        values.put("currentCtc",prefs.getString("currentCtc",""));
        values.put("expectedCtc",prefs.getString("expectedCtc",""));
        values.put("noticePeriod",prefs.getString("noticePeriod",""));
        values.put("skills",candidateSkillText());
        values.put("resumeName",resumePath.isEmpty()?"":resumeName);
        values.put("resumeFingerprint",resumeFileFingerprint());
        return values;
    }

    private Map<String,String> applicationJob(JSONObject job){
        LinkedHashMap<String,String> values=new LinkedHashMap<>();
        values.put("jobTitle",job.optString("title",""));
        values.put("company",job.optString("company",""));
        values.put("jobLocation",job.optString("location",""));
        values.put("jobDescriptionFingerprint",ApplicationDraftBuilder.fingerprint("job-description",Collections.singletonMap("description",job.optString("description","")),""));
        values.put("originalListingUrl",job.optString("url",""));
        return values;
    }


    private String autoSubmitBlockReason(JSONObject job){
        int minimumScore=prefs.getInt("autoApplyMinScore",80);
        int score=job.optInt("aiScore",-1);
        boolean recommended=job.optBoolean("aiRecommended",false);
        if(!recommended||score<minimumScore)return "this job does not meet your score and recommendation policy";
        JSONObject draft=job.optJSONObject("applicationDraft");
        if(draft==null)return "prepare an application draft first";
        JSONObject serialized=draft.optJSONObject("fields");
        LinkedHashMap<String,String> fields=new LinkedHashMap<>();
        if(serialized!=null){
            java.util.Iterator<String> keys=serialized.keys();
            while(keys.hasNext()){
                String key=keys.next();
                fields.put(key,serialized.optString(key,""));
            }
        }
        String current=ApplicationDraftBuilder.fingerprint(jobIdentityKey(job),fields,draft.optString("coverLetter",""));
        String authorized=job.optString("applicationConsentFingerprint","");
        if(authorized.isEmpty()||!authorized.equals(current))return "exact job and application-data authorization is missing or stale";
        boolean permitted=ApplicationDraftBuilder.mayAutoSubmit(true,minimumScore,score,recommended,false,authorized,current);
        return permitted?"eligible when an approved integration is available":"no verified official submission integration is available";
    }

    private void addDraftField(LinearLayout parent,Map<String,EditText> editors,Map<String,String> values,
                               String key,String label,boolean multiline){
        EditText input=multiline?multilineField(label,3):field(label);
        input.setText(values.get(key)==null?"":values.get(key));
        editors.put(key,input);
        addDialogField(parent,label,input);
    }

    void prepareApplication(JSONObject job){
        Map<String,String> profile=applicationProfile();
        Map<String,String> jobFields=applicationJob(job);
        LinkedHashMap<String,String> fields=ApplicationDraftBuilder.build(profile,jobFields);
        boolean hasResume=!resumePath.isEmpty()&&new File(resumePath).isFile();
        List<String> missing=ApplicationDraftBuilder.missingRequiredFields(fields,hasResume);
        ScrollView scroll=new ScrollView(this);
        LinearLayout panel=new LinearLayout(this);
        panel.setOrientation(1);
        panel.setPadding(dp(18),dp(10),dp(18),dp(12));
        scroll.addView(panel);
        panel.addView(txt("Job · "+job.optString("title","Job opening")+" at "+job.optString("company","Company not provided"),14,true));
        panel.addView(txt("Location · "+job.optString("location","Not provided"),12,false));
        panel.addView(txt("Application route · original listing URL (verify the employer's official apply form)",12,false));
        panel.addView(txt(hasResume?"Resume available · "+resumeName:"Resume missing · import a PDF before applying",12,hasResume));
        if(!missing.isEmpty())panel.addView(txt("Missing information to review · "+join(missing),12,false));
        LinkedHashMap<String,EditText> editors=new LinkedHashMap<>();
        addDraftField(panel,editors,fields,"fullName","Full name",false);
        addDraftField(panel,editors,fields,"email","Email address",false);
        addDraftField(panel,editors,fields,"phone","Mobile number",false);
        addDraftField(panel,editors,fields,"experience","Experience",false);
        addDraftField(panel,editors,fields,"preferredLocation","Preferred location",false);
        addDraftField(panel,editors,fields,"currentCtc","Current CTC (LPA)",false);
        addDraftField(panel,editors,fields,"expectedCtc","Expected CTC (LPA)",false);
        addDraftField(panel,editors,fields,"noticePeriod","Notice period (days)",false);
        addDraftField(panel,editors,fields,"skills","Skills",true);
        EditText letter=multilineField("Cover letter",5);
        letter.setText(ApplicationDraftBuilder.coverLetter(fields,hasResume));
        addDialogField(panel,"Editable cover letter · generated only from your saved profile",letter);
        CheckBox authorization=new CheckBox(this);
        authorization.setText("I authorize this exact draft for use only through a verified official application integration.");
        authorization.setChecked(false);
        panel.addView(authorization);
        panel.addView(txt("CareerPilot will not submit this application automatically. LinkedIn/Naukri currently use browser handoff here; review the employer's form and submit it yourself. No passwords, cookies, CAPTCHA or OTP are collected.",12,false));
        new AlertDialog.Builder(this).setTitle("Review application draft").setView(scroll)
            .setNegativeButton("Cancel",null)
            .setNeutralButton("Save draft",(dialog,which)->saveApplicationDraft(job,fields,editors,letter,authorization,false,hasResume))
            .setPositiveButton("Save & open listing",(dialog,which)->saveApplicationDraft(job,fields,editors,letter,authorization,true,hasResume))
            .show();
    }

    private void saveApplicationDraft(JSONObject job,Map<String,String> baseFields,Map<String,EditText> editors,
                                      EditText letter,CheckBox authorization,boolean openAfter,boolean hasResume){
        try{
            LinkedHashMap<String,String> finalFields=new LinkedHashMap<>(baseFields);
            for(Map.Entry<String,EditText> entry:editors.entrySet())
                finalFields.put(entry.getKey(),entry.getValue().getText().toString().trim());
            String coverLetter=letter.getText().toString().trim();
            String fingerprint=ApplicationDraftBuilder.fingerprint(jobIdentityKey(job),finalFields,coverLetter);
            JSONObject serializedFields=new JSONObject();
            for(Map.Entry<String,String> entry:finalFields.entrySet())serializedFields.put(entry.getKey(),entry.getValue());
            JSONObject draft=new JSONObject();
            draft.put("fields",serializedFields);
            draft.put("coverLetter",coverLetter);
            draft.put("resumeName",hasResume?resumeName:"");
            draft.put("savedAt",System.currentTimeMillis());
            draft.put("fingerprint",fingerprint);
            job.put("applicationDraft",draft);
            job.put("applicationFingerprint",fingerprint);
            job.put("applicationStatus","READY_FOR_REVIEW");
            if(authorization.isChecked()){
                job.put("applicationConsentFingerprint",fingerprint);
                job.put("applicationConsentAt",System.currentTimeMillis());
            }else{
                job.remove("applicationConsentFingerprint");
                job.remove("applicationConsentAt");
            }
            JSONObject savedJob=null;
            String key=jobIdentityKey(job);
            for(JSONObject existing:saved){
                if(!key.isEmpty()&&key.equals(jobIdentityKey(existing))){savedJob=existing;break;}
            }
            if(savedJob==null){
                JSONObject copy=new JSONObject(job.toString());
                copy.put("status","Saved");
                saved.add(0,copy);
            }else if(savedJob!=job){
                savedJob.put("applicationDraft",draft);
                savedJob.put("applicationFingerprint",fingerprint);
                savedJob.put("applicationStatus","READY_FOR_REVIEW");
                if(authorization.isChecked()){
                    savedJob.put("applicationConsentFingerprint",fingerprint);
                    savedJob.put("applicationConsentAt",job.optLong("applicationConsentAt",System.currentTimeMillis()));
                }else{
                    savedJob.remove("applicationConsentFingerprint");
                    savedJob.remove("applicationConsentAt");
                }
            }
            persist();
            persistImportedJobs();
            List<String> missing=ApplicationDraftBuilder.missingRequiredFields(finalFields,hasResume);
            show("Applications");
            toast(missing.isEmpty()
                ?"Application draft saved. No application was submitted."
                :"Draft saved. Complete these details before applying: "+join(missing));
            if(openAfter){
                String listing=job.optString("url","").trim();
                if(validHttpUrl(listing))open(listing);
                else toast("No original listing URL is available to open.");
            }
        }catch(Exception error){
            toast("Could not save the application draft. Your existing job record was kept.");
        }
    }

    private void appendSharePart(StringBuilder target,String value){
        if(value==null||value.trim().isEmpty())return;
        if(target.length()>0)target.append('\n');
        target.append(value.trim());
    }

    private String readSharedStream(Intent intent){
        String type=intent.getType();
        if(type==null||!(type.equalsIgnoreCase("text/plain")
            ||type.equalsIgnoreCase("text/html")||type.equalsIgnoreCase("text/uri-list")))return "";
        android.os.Parcelable stream=intent.getParcelableExtra(Intent.EXTRA_STREAM);
        if(!(stream instanceof Uri))return "";
        try(InputStream input=getContentResolver().openInputStream((Uri)stream);
            ByteArrayOutputStream output=new ByteArrayOutputStream()){
            if(input==null)return "";
            byte[] buffer=new byte[4096];int count;
            while((count=input.read(buffer))!=-1){
                int remaining=65536-output.size();
                if(remaining<=0)break;
                int write=Math.min(count,remaining);
                output.write(buffer,0,write);
                if(write<count)break;
            }
            return output.toString("UTF-8");
        }catch(Exception ignored){return "";}
    }
    String bounded(String value,int max){if(value==null)return "";String clean=value.trim();return clean.length()>max?clean.substring(0,max):clean;}
    String friendlyAiError(int code,String body){
        String detail=body==null?"":body.toLowerCase(Locale.ROOT);
        if(code==401||detail.contains("invalid application token"))
            return "CareerPilot backend token is incorrect. Check the saved token in Profile.";
        if(code==503||detail.contains("backend app token is not configured"))
            return "The backend access token is not configured on the server. Check its environment settings.";
        if(detail.contains("jobdescription")||detail.contains("must not be blank"))
            return "Job description is missing. Open the listing, choose Edit details, and add the responsibilities before matching.";
        if(code==429)
            return "The matching service is busy or rate-limited. Wait a moment and try again.";
        if(code==504)
            return "Matching timed out. The backend may be starting or loading its local model; try again shortly.";
        if(code==502)
            return "The matching backend could not complete this request. Check its health and server logs.";
        return "Matching backend returned HTTP "+code+". Check Profile settings and try again.";
    }
    private boolean resetInterruptedExtraction(JSONObject job){
        if("fetching".equals(job.optString("extractionStatus",""))){
            try{job.put("extractionStatus","unavailable");job.put("extractionMessage","The previous public detail fetch was interrupted. Retry to continue.");return true;}catch(Exception ignored){}
        }
        return false;
    }
    void load(){
        boolean changed=false;
        try{JSONArray a=new JSONArray(prefs.getString("jobs","[]"));for(int i=0;i<a.length();i++){JSONObject job=a.getJSONObject(i);changed|=resetInterruptedExtraction(job);saved.add(job);}}
        catch(Exception e){}
        if(changed)persist();
    }
    void persist(){JSONArray a=new JSONArray();for(JSONObject j:saved)a.put(j);prefs.edit().putString("jobs",a.toString()).apply();}
    protected void onDestroy(){super.onDestroy();worker.shutdownNow();}
}
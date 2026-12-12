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
    static final int PICK_PDF=41, PICK_JOB_IMAGES=42, LIMIT=20;
    private static final int MAX_JOB_SCREENSHOTS=12;
    private String screenshotTargetJobId="";
    private boolean screenshotReplaceMode=false;
    private boolean screenshotPickIsJobScoped=false;
    SharedPreferences prefs, securePrefs;
    LinearLayout content, navigation;
    final ArrayList<TextView> navigationItems = new ArrayList<>();
    boolean expandedNavigation = false;
    ScrollView scroller;
    String currentTab="Discover";
    ArrayList<JSONObject> saved=new ArrayList<>(), results=new ArrayList<>();
    ExecutorService worker=Executors.newSingleThreadExecutor();
    String resumePath="", resumeText="", resumeName="", aiToken="";
    TextView status;
    boolean busy=false;
    JSONObject matchingJob=null;
    boolean resumeMigrationBusy=false;

    static final int INK=0xff17243b, MUTED=0xff64748b, BRAND=0xff3157d5, BG=0xfff4f6fb, SURFACE=0xffffffff, BORDER=0xffe2e8f0;
    int dp(int x){return (int)(x*getResources().getDisplayMetrics().density);}
    GradientDrawable shape(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));d.setStroke(dp(1),BORDER);return d;}
    android.graphics.drawable.Drawable rippleBackground(int color,int radius,boolean primary){
        GradientDrawable mask=new GradientDrawable();mask.setColor(Color.WHITE);mask.setCornerRadius(dp(radius));
        return new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(CareerPilotUiPolicy.rippleColorFor(primary)),
            shape(color,radius),mask);
    }
    TextView txt(String s,int z,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(z);t.setTextColor(bold?INK:MUTED);t.setPadding(0,dp(4),0,dp(4));t.setIncludeFontPadding(false);t.setLineSpacing(dp(3),1f);if(bold)t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));return t;}
    Button btn(String s,Runnable r){Button b=new Button(this);b.setText(s);b.setTextSize(13);b.setAllCaps(false);b.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));b.setGravity(android.view.Gravity.CENTER);b.setTextColor(BRAND);b.setMinHeight(dp(48));b.setPadding(dp(14),dp(9),dp(14),dp(9));b.setBackground(rippleBackground(0xffeef2ff,14,false));b.setContentDescription(s);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(8);b.setLayoutParams(p);b.setOnClickListener(v->r.run());return b;}
    Button primaryBtn(String s,Runnable r){Button b=btn(s,r);b.setTextColor(Color.WHITE);b.setBackground(rippleBackground(BRAND,14,true));return b;}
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
        status.setContentDescription("Status: "+message);
        status.setBackground(shape(CareerPilotUiPolicy.statusSurfaceFor(color),12));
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
        if(b!=null){
            screenshotTargetJobId=b.getString("pendingScreenshotJobId","");
            screenshotReplaceMode=b.getBoolean("pendingScreenshotReplace",false);
            screenshotPickIsJobScoped=b.getBoolean("pendingScreenshotJobScoped",false);
        }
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
        load();loadImportedJobs();targetProfilesJson();if(backfillStoredIdentityUrls()){persist();persistImportedJobs();}recoverInterruptedPublicAtsLookups();render();clearTemporaryResumeShares();cleanupResumeImportTemps();migrateLegacyResumeFile();consumeIncomingShare(getIntent());
    }
    private void recoverInterruptedPublicAtsLookups() {
        boolean changed = false;
        for (JSONObject job : saved) changed |= recoverInterruptedPublicAtsLookup(job);
        for (JSONObject job : results) changed |= recoverInterruptedPublicAtsLookup(job);
        if (changed) {
            persist();
            persistImportedJobs();
        }
    }

    private boolean recoverInterruptedPublicAtsLookup(JSONObject job) {
        if (job == null || !"FETCHING".equals(job.optString("jobResolutionStatus", ""))) return false;
        try {
            job.put("jobResolutionStatus", "interrupted");
            job.put("jobResolutionMessage", "The public ATS lookup did not finish. Reopen the application draft and explicitly allow the lookup again to retry.");
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    void render(){
        LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(SURFACE);
        ViewCompat.setOnApplyWindowInsetsListener(root,(view,insets)->{
            androidx.core.graphics.Insets bars=insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(0,bars.top,0,bars.bottom);
            return insets;
        });
        ScrollView sc=new ScrollView(this);scroller=sc;sc.setFillViewport(true);sc.setBackgroundColor(BG);
        int windowWidthDp=getResources().getConfiguration().screenWidthDp;
        float fontScale=getResources().getConfiguration().fontScale;
        int pageGutterDp=CareerPilotUiPolicy.pageHorizontalPaddingDp(windowWidthDp);
        int innerWidthDp=Math.max(0,windowWidthDp-pageGutterDp*2);
        int contentWidthDp=CareerPilotUiPolicy.maxContentWidthDp(innerWidthDp,fontScale);
        int contentWidth=contentWidthDp<0?-1:dp(contentWidthDp);
        LinearLayout page=new LinearLayout(this);page.setOrientation(1);page.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
        page.setPadding(dp(pageGutterDp),dp(18),dp(pageGutterDp),dp(28));sc.addView(page);
        LinearLayout brand=new LinearLayout(this);brand.setOrientation(0);brand.setGravity(android.view.Gravity.CENTER_VERTICAL);brand.setPadding(dp(16),dp(11),dp(16),dp(11));brand.setBackground(shape(SURFACE,16));
        TextView title=txt("CareerPilot",22,true);title.setTextColor(BRAND);brand.addView(title);
        page.addView(brand,new LinearLayout.LayoutParams(contentWidth,-2));
        status=txt("",12,false);status.setPadding(dp(12),dp(10),dp(12),dp(10));status.setGravity(android.view.Gravity.CENTER_VERTICAL);status.setAccessibilityLiveRegion(android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE);status.setBackground(shape(0xffeaf0ff,12));status.setVisibility(android.view.View.GONE);
        LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(contentWidth,-2);sp.topMargin=dp(10);page.addView(status,sp);
        content=new LinearLayout(this);content.setOrientation(1);LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(contentWidth,-2);cp.topMargin=dp(4);page.addView(content,cp);
        root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
        navigation=new LinearLayout(this);
        expandedNavigation=CareerPilotUiPolicy.usesExpandedNavigation(fontScale);
        navigation.setOrientation(expandedNavigation?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);
        navigation.setGravity(android.view.Gravity.CENTER);
        int navigationRowHeight=expandedNavigation
            ? CareerPilotUiPolicy.navigationRowHeightDp(fontScale) : 60;
        navigation.setPadding(dp(8),dp(expandedNavigation?4:6),dp(8),dp(expandedNavigation?4:6));
        navigation.setBackgroundColor(SURFACE);
        navigation.setElevation(dp(10));
        String[] labels={"Discover","Applications","Resume","Profile"};
        String[] targets={"Discover","Applications","Resume","Profile"};
        int[] icons={R.drawable.ic_nav_discover,R.drawable.ic_nav_applications,R.drawable.ic_nav_resume,R.drawable.ic_nav_profile};
        navigationItems.clear();
        LinearLayout expandedRow=null;
        for(int i=0;i<labels.length;i++){
            if(expandedNavigation && i%2==0){
                expandedRow=new LinearLayout(this);
                expandedRow.setOrientation(LinearLayout.HORIZONTAL);
                expandedRow.setGravity(android.view.Gravity.CENTER);
                navigation.addView(expandedRow,new LinearLayout.LayoutParams(-1,dp(navigationRowHeight)));
            }
            final String target=targets[i];
            TextView item=txt(labels[i],12,true);
            item.setGravity(android.view.Gravity.CENTER);
            item.setTextAlignment(android.view.View.TEXT_ALIGNMENT_CENTER);
            item.setMinHeight(dp(navigationRowHeight));
            item.setMinWidth(dp(expandedNavigation?0:64));
            item.setMaxLines(expandedNavigation?2:1);
            item.setEllipsize(android.text.TextUtils.TruncateAt.END);
            item.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_YES);
            item.setFocusable(true);
            item.setClickable(true);
            item.setTag(target);
            item.setPadding(dp(expandedNavigation?6:0),dp(3),dp(expandedNavigation?6:0),dp(3));
            item.setCompoundDrawablePadding(dp(expandedNavigation?6:3));
            android.graphics.drawable.Drawable icon=getDrawable(icons[i]);
            if(icon!=null){
                icon=icon.mutate();
                icon.setTint(MUTED);
                if(expandedNavigation)item.setCompoundDrawablesWithIntrinsicBounds(icon,null,null,null);
                else item.setCompoundDrawablesWithIntrinsicBounds(null,icon,null,null);
            }
            item.setContentDescription(targetName(target)+" tab");
            item.setBackground(rippleBackground(SURFACE,13,false));
            item.setAccessibilityDelegate(new android.view.View.AccessibilityDelegate(){
                @Override public void onInitializeAccessibilityNodeInfo(android.view.View host,
                        android.view.accessibility.AccessibilityNodeInfo info){
                    super.onInitializeAccessibilityNodeInfo(host,info);
                    info.setClassName("android.widget.Button");
                    info.setSelected(target.equals(currentTab));
                }
            });
            item.setOnClickListener(v->show(target));
            navigationItems.add(item);
            LinearLayout parent=expandedNavigation?expandedRow:navigation;
            parent.addView(item,new LinearLayout.LayoutParams(0,dp(navigationRowHeight),1));
        }
        int navigationHeight=expandedNavigation?navigationRowHeight*2+8:72;
        root.addView(navigation,new LinearLayout.LayoutParams(-1,dp(navigationHeight)));
        setContentView(root);ViewCompat.requestApplyInsets(root);show("Discover");
    }
    String targetName(String target){return target.equals("Applications")?"Applications":target;}
    void updateNavigation(){
        if(navigation==null)return;
        for(TextView item:navigationItems){
            String target=(String)item.getTag();
            boolean selected=target.equals(currentTab);
            item.setTextColor(selected?BRAND:MUTED);
            item.setTypeface(Typeface.create("sans-serif-medium",selected?Typeface.BOLD:Typeface.NORMAL));
            item.setBackground(rippleBackground(selected?0xffeaf0ff:SURFACE,13,false));
            item.setSelected(selected);
            item.setContentDescription(targetName(target)+" tab"+(selected?", selected":""));
            if(Build.VERSION.SDK_INT>=30)item.setStateDescription(selected?"Selected":"");
            android.graphics.drawable.Drawable[] drawables=item.getCompoundDrawables();
            android.graphics.drawable.Drawable icon=expandedNavigation?drawables[0]:drawables[1];
            if(icon!=null)icon.setTint(selected?BRAND:MUTED);
        }
    }
    void show(String tab){currentTab=tab;content.removeAllViews();if(tab.equals("Discover"))discover();else if(tab.equals("Applications"))applications();else if(tab.equals("Resume"))resume();else profile();updateNavigation();if(scroller!=null)scroller.post(()->scroller.scrollTo(0,0));}
    void head(String s){boolean firstSection=content.getChildCount()==0;TextView h=txt(s,19,true);h.setPadding(0,dp(CareerPilotUiPolicy.sectionHeadingTopSpacingDp(firstSection)),0,dp(9));if(Build.VERSION.SDK_INT>=28)h.setAccessibilityHeading(true);content.addView(h);}
    void note(String s){TextView t=txt(s,13,false);t.setPadding(dp(14),dp(13),dp(14),dp(13));t.setBackground(shape(SURFACE,14));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(8);content.addView(t,p);}
    /** Compact supporting copy for secondary settings and handoff guidance. */
    void helperText(String s){TextView t=txt(s,12,false);t.setTextColor(MUTED);t.setPadding(dp(2),dp(2),dp(2),dp(8));content.addView(t,new LinearLayout.LayoutParams(-1,-2));}
    private void emptyState(int iconResource,String titleText,String description,String action,Runnable onClick){
        LinearLayout card=new LinearLayout(this);
        card.setOrientation(1);
        card.setGravity(android.view.Gravity.CENTER);
        card.setPadding(dp(20),dp(22),dp(20),dp(20));
        card.setBackground(shape(SURFACE,18));
        card.setElevation(dp(1));
        ImageView icon=new ImageView(this);
        android.graphics.drawable.Drawable drawable=getDrawable(iconResource);
        if(drawable!=null){drawable=drawable.mutate();drawable.setTint(BRAND);icon.setImageDrawable(drawable);}
        icon.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams iconParams=new LinearLayout.LayoutParams(dp(38),dp(38));
        iconParams.bottomMargin=dp(12);
        card.addView(icon,iconParams);
        TextView heading=txt(titleText,16,true);
        heading.setGravity(android.view.Gravity.CENTER);
        if(Build.VERSION.SDK_INT>=28)heading.setAccessibilityHeading(true);
        card.addView(heading);
        TextView body=txt(description,13,false);
        body.setGravity(android.view.Gravity.CENTER);
        LinearLayout.LayoutParams bodyParams=new LinearLayout.LayoutParams(-1,-2);
        bodyParams.topMargin=dp(5);
        bodyParams.bottomMargin=dp(14);
        card.addView(body,bodyParams);
        if(action!=null&&!action.trim().isEmpty()&&onClick!=null){
            Button actionButton=primaryBtn(action,onClick);
            card.addView(actionButton,new LinearLayout.LayoutParams(-1,-2));
        }
        LinearLayout.LayoutParams cardParams=new LinearLayout.LayoutParams(-1,-2);
        cardParams.bottomMargin=dp(12);
        content.addView(card,cardParams);
    }
    private void showShareHelp(){
        new AlertDialog.Builder(this).setTitle("Share a job with CareerPilot")
            .setMessage("1. Open a job listing in LinkedIn or Naukri.\n2. Tap Share and choose CareerPilot.\n3. Check the imported title and description. If the board shares only a link or short preview, add the full requirements yourself. CareerPilot does not fetch private job-board pages.")
            .setPositiveButton("Got it",null).show();
    }
    void gap(){Space v=new Space(this);content.addView(v,new LinearLayout.LayoutParams(1,dp(8)));}
    void discover(){
        head("Discover jobs");
        helperText("Find roles, import listings, and review matches.");
        content.addView(primaryBtn("Import screenshots",this::pickJobScreenshots));
        helperText("Review extracted text before saving an imported job.");
        head("Job alerts");
        if(hasGmailPreviewAccess()){
            helperText("Notification previews only · no inbox access.");
            content.addView(btn("Refresh job alerts",()->{results.clear();loadImportedJobs();show("Discover");toast("Loaded "+results.size()+" imported jobs");}));
        }else{
            helperText("Optional · CareerPilot reads visible job-alert notification text only.");
            content.addView(btn("Enable job-alert previews",this::openNotificationAccessSettings));
        }
        long lastAlert=prefs.getLong("lastJobAlertAt",0L);
        if(lastAlert>0){
            String alertLabel="Last Gmail alert imported · "+new SimpleDateFormat("dd MMM, hh:mm a",Locale.getDefault()).format(new Date(lastAlert));
            content.addView(txt(alertLabel,12,false));
        }
        head("Search job boards");
        String searchLocation=prefs.getString("location","").trim();
        helperText("Personalized query · "+personalizedQuery()+(searchLocation.isEmpty()?"":" · "+searchLocation));
        boolean stackedSearch=CareerPilotUiPolicy.usesStackedSearchActions(getResources().getConfiguration().fontScale);
        LinearLayout searchRow=new LinearLayout(this);searchRow.setOrientation(stackedSearch?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams linkedinParams=stackedSearch
            ?new LinearLayout.LayoutParams(-1,-2)
            :new LinearLayout.LayoutParams(0,-2,1);
        LinearLayout.LayoutParams naukriParams=stackedSearch
            ?new LinearLayout.LayoutParams(-1,-2)
            :new LinearLayout.LayoutParams(0,-2,1);
        if(!stackedSearch){linkedinParams.rightMargin=dp(4);naukriParams.leftMargin=dp(4);}
        Button linkedinSearch=btn(stackedSearch?"Search LinkedIn jobs":"LinkedIn",
            ()->open(linkedinJobsUrl(personalizedQuery(),prefs.getString("location",""))));
        Button naukriSearch=btn(stackedSearch?"Search Naukri jobs":"Naukri",
            ()->open(naukriJobsUrl(personalizedQuery(),prefs.getString("location",""))));
        searchRow.addView(linkedinSearch,linkedinParams);
        searchRow.addView(naukriSearch,naukriParams);
        content.addView(searchRow);
        head("Imported jobs · "+results.size());
        if(results.isEmpty()){
            emptyState(android.R.drawable.ic_menu_search,"No jobs imported yet",
                "Share a listing from LinkedIn or Naukri. CareerPilot uses only the text and URL Android shares.",
                "How to share a job",this::showShareHelp);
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
        int cardGutter=CareerPilotUiPolicy.jobCardHorizontalPaddingDp(getResources().getConfiguration().screenWidthDp);
        card.setPadding(dp(cardGutter),dp(15),dp(cardGutter),dp(15));card.setBackground(shape(SURFACE,18));card.setElevation(dp(1));
        LinearLayout.LayoutParams cardParams=new LinearLayout.LayoutParams(-1,-2);cardParams.bottomMargin=dp(12);content.addView(card,cardParams);
        String fullJobTitle=j.optString("title","Job opening");
        TextView jobTitle=txt(fullJobTitle,17,true);
        jobTitle.setMaxLines(JobCardTitlePolicy.maxVisibleLines(
            getResources().getConfiguration().fontScale));
        jobTitle.setEllipsize(android.text.TextUtils.TruncateAt.END);
        jobTitle.setContentDescription(JobCardTitlePolicy.accessibilityDescription(fullJobTitle));
        if(Build.VERSION.SDK_INT>=28)jobTitle.setAccessibilityHeading(true);
        card.addView(jobTitle);
        String company=j.optString("company","").trim();
        String location=j.optString("location","").trim();
        if(company.isEmpty())company="Company not provided";
        if(location.isEmpty())location=prefs.getString("location","").trim();
        if(location.isEmpty())location="Location not provided";
        card.addView(txt(company+" · "+location,12,false));
        String source=j.optString("source","Job board");
        TextView sourceChip=txt(source,11,true);sourceChip.setContentDescription("Job source: "+source);sourceChip.setTextColor(MUTED);
        sourceChip.setPadding(dp(9),dp(5),dp(9),dp(5));sourceChip.setBackground(shape(0xfff1f5f9,10));card.addView(sourceChip);
        if(!j.optString("targetProfileName","").trim().isEmpty())
            card.addView(txt("Target profile · "+j.optString("targetProfileName"),12,true));
        if(!canSave){
            String jobStatus=j.optString("status","Saved");
            boolean userConfirmedSubmission=ApplicationStatusChipPolicy.isUserConfirmedApplied(
                jobStatus,j.optString("submissionConfirmation",""));
            TextView state=txt(ApplicationStatusChipPolicy.label(jobStatus,userConfirmedSubmission),11,true);
            state.setContentDescription(ApplicationStatusChipPolicy.accessibilityDescription(
                jobStatus,userConfirmedSubmission));
            int statusColor=ApplicationStatusChipPolicy.foreground(jobStatus,userConfirmedSubmission);
            state.setTextColor(statusColor);state.setPadding(dp(8),dp(4),dp(8),dp(4));
            state.setBackground(shape(CareerPilotUiPolicy.statusSurfaceFor(statusColor),10));
            state.setMaxLines(1);state.setEllipsize(android.text.TextUtils.TruncateAt.END);
            card.addView(state);
        }
        if(j.has("aiScore")){
            int scoreValue=j.optInt("aiScore");
            boolean recommended=MatchEligibility.isRecommended(scoreValue,j.optBoolean("aiRecommended"));
            String verdict=recommended?"Recommended":scoreValue>=70?"Not recommended":"Below 70%";
            String scoreLabel="AI match · "+scoreValue+"% · "+verdict;
            TextView score=txt(scoreLabel,12,true);score.setContentDescription("AI match score "+scoreValue+" percent. "+verdict);score.setTextColor(recommended?0xff18794e:0xffb42318);
            score.setPadding(dp(10),dp(7),dp(10),dp(7));
            score.setBackground(shape(recommended?0xffeaf7ef:0xfffff1f0,11));card.addView(score);
        }else{
            TextView pending=txt("AI review pending",12,true);pending.setTextColor(MUTED);card.addView(pending);
        }
        String description=j.optString("description","").trim();
        if(description.isEmpty())description=j.optString("skills","").trim();
        if(j.has("aiSummary"))card.addView(txt(j.optString("aiSummary"),13,false));
        if(!MatchEligibility.hasSufficientJobDescription(description)){
            card.addView(txt("Add the full responsibilities and required skills before matching.",12,false));
            Button details=btn("Add job details",()->editImportedJob(j));
            details.setContentDescription("Add the full job description before AI matching");
            card.addView(details);
        }else{
            TextView descriptionPreview=txt(JobCardTextPolicy.preview(description,240),12,false);
            descriptionPreview.setContentDescription(JobCardTextPolicy.accessibilityPreview(description));
            card.addView(descriptionPreview);
            boolean matchingThisJob=busy&&matchingJob==j;
            String matchLabel=AiMatchUiPolicy.actionLabel(busy,matchingThisJob,j.has("aiScore"));
            if(AiMatchUiPolicy.showProgress(busy,matchingThisJob)){
                LinearLayout progressRow=new LinearLayout(this);
                progressRow.setOrientation(LinearLayout.HORIZONTAL);
                progressRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
                progressRow.setPadding(dp(2),dp(5),dp(2),dp(5));
                ProgressBar progress=new ProgressBar(this,null,android.R.attr.progressBarStyleSmall);
                progress.setIndeterminate(true);
                // The spinner and visible caption are one semantic progress group.
                // Avoid duplicate TalkBack announcements from each child.
                progress.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                progressRow.setScreenReaderFocusable(true);
                progressRow.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_YES);
                progressRow.setContentDescription(AiMatchUiPolicy.progressDescription(
                    j.optString("title","Job opening"),j.optString("company","")));
                progressRow.setAccessibilityLiveRegion(android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE);
                progressRow.addView(progress,new LinearLayout.LayoutParams(dp(24),dp(24)));
                TextView progressLabel=txt("Matching your resume to this role…",12,false);
                progressLabel.setTextColor(BRAND);
                progressLabel.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                LinearLayout.LayoutParams labelParams=new LinearLayout.LayoutParams(-2,-2);
                labelParams.leftMargin=dp(8);
                progressRow.addView(progressLabel,labelParams);
                card.addView(progressRow);
            }
            Button match=primaryBtn(matchLabel,()->requestAiMatch(j));
            match.setContentDescription(AiMatchUiPolicy.actionDescription(busy,matchingThisJob,j.has("aiScore")));
            match.setEnabled(!busy);
            if(Build.VERSION.SDK_INT>=30&&busy&&!matchingThisJob)match.setStateDescription("Unavailable while another job is being matched");
            card.addView(match);
        }
        String applicationStatus=j.optString("applicationStatus","");
        if(!applicationStatus.isEmpty()){
            TextView applicationState=txt(ApplicationHandoffPolicy.displayStatus(applicationStatus),11,true);
            applicationState.setContentDescription("Application preparation status: "
                +ApplicationHandoffPolicy.displayStatus(applicationStatus));
            int statusColor="READY_FOR_REVIEW".equals(applicationStatus)?0xff18794e
                :"OPEN_FAILED".equals(applicationStatus)?0xffb45309:MUTED;
            applicationState.setTextColor(statusColor);
            card.addView(applicationState);
        }
        String applicationError=j.optString("applicationError","");
        if(!applicationError.isEmpty())card.addView(txt("Route error · "+applicationError,11,false));
        if(!canSave){
            boolean hasDraft=j.optJSONObject("applicationDraft")!=null;
            Button draftButton=btn(hasDraft?"Review application draft":"Prepare application draft",()->prepareApplication(j));
            draftButton.setContentDescription(AiMatchUiPolicy.draftDescription(hasDraft,
                j.optString("title","Job opening"),j.optString("company","")));
            card.addView(draftButton);
        }
        LinearLayout row=new LinearLayout(this);row.setOrientation(0);
        LinearLayout.LayoutParams openParams=new LinearLayout.LayoutParams(0,-2,1);openParams.rightMargin=dp(4);
        LinearLayout.LayoutParams actionParams=new LinearLayout.LayoutParams(0,-2,1);actionParams.leftMargin=dp(4);actionParams.rightMargin=dp(4);
        LinearLayout.LayoutParams moreParams=new LinearLayout.LayoutParams(0,-2,1);moreParams.leftMargin=dp(4);
        Button openButton=btn("Open",()->open(j.optString("url")));
        openButton.setContentDescription(AiMatchUiPolicy.openOriginalDescription(
            j.optString("title","Job opening"),j.optString("company","")));
        boolean alreadySaved=canSave&&containsJob(saved,j);
        Button actionButton;
        if(canSave){
            actionButton=btn(alreadySaved?"Saved":"Save",alreadySaved?()->{}:()->save(j));
            actionButton.setContentDescription(alreadySaved
                ?AiMatchUiPolicy.alreadySavedDescription(j.optString("title","Job opening"),j.optString("company",""))
                :AiMatchUiPolicy.saveDescription(j.optString("title","Job opening"),j.optString("company","")));
            if(alreadySaved){actionButton.setEnabled(false);actionButton.setAlpha(0.58f);}
        }else{
            actionButton=btn("Status",()->changeStatus(j));
            actionButton.setContentDescription(AiMatchUiPolicy.statusDescription(
                j.optString("title","Job opening"),j.optString("company","")));
        }
        Button more=btn("More",()->showJobActionsMenu(j,canSave));
        more.setContentDescription(AiMatchUiPolicy.moreActionsDescription(
            j.optString("title","Job opening"),j.optString("company","")));
        boolean stackJobActions=CareerPilotUiPolicy.usesStackedJobActions(
            getResources().getConfiguration().fontScale,
            getResources().getConfiguration().screenWidthDp);
        if(stackJobActions){
            row.addView(openButton,openParams);
            row.addView(actionButton,actionParams);
            card.addView(row);
            more.setText("More actions");
            card.addView(more);
        }else{
            row.addView(openButton,openParams);
            row.addView(actionButton,actionParams);
            row.addView(more,moreParams);
            card.addView(row);
        }
    }
    private void showJobActionsMenu(JSONObject job, boolean fromDiscover) {
        ArrayList<String> labels = new ArrayList<>();
        ArrayList<Runnable> actions = new ArrayList<>();
        labels.add("Edit details");
        actions.add(() -> editImportedJob(job));
        JSONArray jobScreenshots=job.optJSONArray("screenshotUris");
        labels.add("Screenshots · "+(jobScreenshots==null?0:jobScreenshots.length()));
        actions.add(() -> manageJobScreenshots(job));
        String selectedProfileName=job.optString("targetProfileName","Choose profile");
        labels.add("Target profile · "+selectedProfileName);
        actions.add(() -> chooseTargetProfile(job,true,null));
        if (fromDiscover) {
            labels.add(job.optJSONObject("applicationDraft") == null
                ? "Prepare application draft" : "Review application draft");
            actions.add(() -> prepareApplication(job));
        }
        if (job.optJSONObject("applicationDraft") != null) {
            labels.add(ApplicationHandoffPolicy.routeActionLabel(job.optString("applicationStatus", "")));
            actions.add(() -> openApplicationListing(job));
        }
        labels.add("Remove job");
        actions.add(() -> confirmRemoveJob(job, fromDiscover));
        new AlertDialog.Builder(this)
            .setItems(labels.toArray(new String[0]), (dialog, which) -> actions.get(which).run())
            .show();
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
    String jobIdentityKey(JSONObject job){return JobShareParser.identityKey(job.optString("url",""),job.optString("identityUrl",""),job.optString("title",""),job.optString("company",""));}
    boolean containsJob(List<JSONObject> collection,JSONObject candidate){
        String recordId=ensureJobRecordId(candidate);
        for(JSONObject existing:collection)if(JobRecordSyncPolicy.isSameRecord(recordId,ensureJobRecordId(existing)))return true;
        return false;
    }
    private boolean backfillStoredIdentityUrl(JSONObject job) {
        if (job == null || !job.optString("identityUrl", "").trim().isEmpty()) return false;
        String normalized = JobShareParser.identityUrlFor(job.optString("url", ""));
        if (normalized.isEmpty()) return false;
        try {
            job.put("identityUrl", normalized);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    private boolean backfillStoredIdentityUrls() {
        boolean changed = false;
        for (JSONObject job : saved) changed |= backfillStoredIdentityUrl(job);
        for (JSONObject job : results) changed |= backfillStoredIdentityUrl(job);
        return changed;
    }

    void save(JSONObject job){
        ensureJobRecordId(job);
        if(containsJob(saved,job)){
            show(currentTab);
            toast("Already in Applications.");
            return;
        }
        try{
            JSONObject copy=new JSONObject(job.toString());
            copy.put("status","Saved");
            copy.put("appliedDate","");
            saved.add(0,copy);
            persist();
            show(currentTab);
            toast("Job saved to Applications.");
        }catch(Exception e){
            toast("Could not save this job.");
        }
    }
    int appliedToday(){int n=0;for(JSONObject j:saved)if(j.optString("status").equals("Applied")&&j.optString("appliedDate").equals(today()))n++;return n;}
    void applications(){
        head("Applications");
        int interviews=0,offers=0;
        for(JSONObject job:saved){
            if("Interview".equals(job.optString("status")))interviews++;
            if("Offer".equals(job.optString("status")))offers++;
        }
        LinearLayout metrics=new LinearLayout(this);
        float fontScale=getResources().getConfiguration().fontScale;
        int availableWidthDp=getResources().getConfiguration().screenWidthDp;
        if(CareerPilotUiPolicy.applicationMetricColumns(fontScale,availableWidthDp)==2){
            metrics.setOrientation(LinearLayout.VERTICAL);
            LinearLayout firstRow=new LinearLayout(this);
            firstRow.setOrientation(LinearLayout.HORIZONTAL);
            addMetric(firstRow,"Applied today",appliedToday()+" / "+LIMIT,true);
            addMetric(firstRow,"Interviews",String.valueOf(interviews),false);
            metrics.addView(firstRow,new LinearLayout.LayoutParams(-1,-2));
            LinearLayout secondRow=new LinearLayout(this);
            secondRow.setOrientation(LinearLayout.HORIZONTAL);
            addMetric(secondRow,"Offers",String.valueOf(offers),true);
            Space filler=new Space(this);
            filler.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            secondRow.addView(filler,new LinearLayout.LayoutParams(0,1,1f));
            LinearLayout.LayoutParams secondRowParams=new LinearLayout.LayoutParams(-1,-2);
            secondRowParams.topMargin=dp(6);
            metrics.addView(secondRow,secondRowParams);
        }else{
            metrics.setOrientation(LinearLayout.HORIZONTAL);
            metrics.setWeightSum(3f);
            addMetric(metrics,"Applied today",appliedToday()+" / "+LIMIT,true);
            addMetric(metrics,"Interviews",String.valueOf(interviews),false);
            addMetric(metrics,"Offers",String.valueOf(offers),false);
        }
        content.addView(metrics);
        helperText("Drafts stay on this phone. Review and submit on the employer's site.");
        if(saved.isEmpty()){
            emptyState(android.R.drawable.ic_menu_agenda,"No applications tracked yet",
                "Save a role from Discover or add one manually. Your status and draft stay on this device.",
                "Add a job",this::manual);
        }else{
            content.addView(primaryBtn("＋ Add a job",this::manual));
        }
        for(JSONObject job:saved)jobCard(job,false);
    }
    private void addMetric(LinearLayout row,String label,String value,boolean first){
        LinearLayout card=new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(11),dp(12),dp(11),dp(12));
        card.setBackground(shape(SURFACE,14));
        card.setElevation(dp(1));
        TextView number=txt(value,18,true);
        number.setTextColor(BRAND);
        TextView caption=txt(label,11,false);
        caption.setTextColor(MUTED);
        card.addView(number);
        card.addView(caption);
        card.setFocusable(true);
        card.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        card.setContentDescription(CareerPilotUiPolicy.applicationMetricAccessibilityLabel(label,value));
        number.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        caption.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(0,-2,1f);
        if(!first)params.leftMargin=dp(6);
        row.addView(card,params);
    }
    void changeStatus(JSONObject j){
        String[] statuses={"Saved","Reviewing","Applied","Interview","Rejected","Offer"};
        new AlertDialog.Builder(this).setTitle("Update status").setItems(statuses,(dialog,which)->{
            String target=statuses[which];
            String current=j.optString("status","");
            if("Applied".equals(target)){
                new AlertDialog.Builder(this)
                    .setTitle("Confirm application submitted")
                    .setMessage(JobStatusPolicy.submissionConfirmationMessage())
                    .setNegativeButton("Not yet",null)
                    .setPositiveButton("I completed Submit",(confirmation,confirmWhich)->{
                        if(!JobStatusPolicy.canRecordAppliedAfterUserConfirmation(
                                current,appliedToday(),LIMIT,true)){
                            toast("Daily tracker limit reached. The job was not marked Applied.");
                            return;
                        }
                        syncJobStatusCopies(j,target,JobStatusPolicy.appliedDateFor(target,today()));
                        show("Applications");
                        toast("Marked Applied based on your confirmation. CareerPilot cannot verify employer receipt.");
                    }).show();
                return;
            }
            syncJobStatusCopies(j,target,JobStatusPolicy.appliedDateFor(target,today()));
            show("Applications");
        }).show();
    }
    private void syncJobStatusCopies(JSONObject source,String targetStatus,String appliedDate){
        String key=ensureJobRecordId(source);
        long confirmedAt="Applied".equals(targetStatus)?System.currentTimeMillis():0L;
        updateJobStatusFields(source,targetStatus,appliedDate,confirmedAt);
        syncJobStatusCopiesIn(saved,source,key,targetStatus,appliedDate,confirmedAt);
        syncJobStatusCopiesIn(results,source,key,targetStatus,appliedDate,confirmedAt);
        persist();
        persistImportedJobs();
    }
    private void syncJobStatusCopiesIn(List<JSONObject> collection,JSONObject source,String key,
                                       String targetStatus,String appliedDate,long confirmedAt){
        if(key==null||key.isEmpty())return;
        for(JSONObject existing:collection){
            if(existing==source||!JobRecordSyncPolicy.isSameRecord(key,ensureJobRecordId(existing)))continue;
            updateJobStatusFields(existing,targetStatus,appliedDate,confirmedAt);
        }
    }
    private void updateJobStatusFields(JSONObject job,String targetStatus,String appliedDate,long confirmedAt){
        try{
            job.put("status",targetStatus);
            job.put("appliedDate",appliedDate==null?"":appliedDate);
            if("Applied".equals(targetStatus)){
                job.put("submissionConfirmation","USER_CONFIRMED");
                job.put("submissionConfirmedAt",confirmedAt);
            }else{
                job.remove("submissionConfirmation");
                job.remove("submissionConfirmedAt");
            }
        }catch(Exception ignored){ }
    }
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
            emptyState(android.R.drawable.ic_menu_edit,"Add your resume",
                "Choose a text-based PDF. CareerPilot extracts the text on this phone and keeps the original PDF encrypted.",
                "Import PDF resume",()->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
                    .setType("application/pdf").addCategory(Intent.CATEGORY_OPENABLE),PICK_PDF));
        }else{
            note("Resume ready · "+resumeText.length()+" characters extracted");
            content.addView(txt(resumeName.isEmpty()?new File(resumePath).getName():resumeName,14,true));
            content.addView(btn("Preview extracted text",()->new AlertDialog.Builder(this).setTitle("Resume text preview").setMessage(resumeText.substring(0,Math.min(3000,resumeText.length()))).setPositiveButton("Close",null).show()));
            content.addView(btn("Replace PDF resume",()->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("application/pdf").addCategory(Intent.CATEGORY_OPENABLE),PICK_PDF)));
            content.addView(btn("Share original PDF",this::share));
            content.addView(primaryBtn("Create job-focused resume copy",this::chooseTailoredResumeJob));
            String tailoredPath=prefs.getString("tailoredResumePath","");
            if(!tailoredPath.isEmpty()&&new File(tailoredPath).isFile()){
                String tailoredJob=prefs.getString("tailoredResumeJobTitle","Job opening");
                String tailoredCompany=prefs.getString("tailoredResumeCompany","");
                if(isTailoredResumeCurrent()){
                    note("Job-focused copy ready · "+tailoredJob+(tailoredCompany.isEmpty()?"":" · "+tailoredCompany));
                    content.addView(btn("Share job-focused PDF",this::shareTailoredResume));
                }else{
                    note("Saved job-focused copy is out of date. The resume or job details changed; recreate it before sharing.");
                }
                content.addView(btn("Remove job-focused copy",this::removeTailoredResume));
            }
            content.addView(btn("Update profile skills from resume",()->{
                String detected=CandidateSearchProfile.skillsText("",resumeText);
                prefs.edit().putString("skills",detected).apply();
                invalidateAllApplicationDrafts();
                invalidateAllAiMatches();
                toast(detected.isEmpty()?"No supported skills were detected. You can add skills in Profile.":"Profile skills updated from your resume. Existing drafts and AI matches need review.");
                show("Profile");
            }));
        }
        helperText("PDF text is extracted on this phone. Scanned-image PDFs need OCR.");
    }

    private void chooseTailoredResumeJob() {
        if (resumeMigrationBusy) {
            toast("Secure resume migration is still running. Try again shortly.");
            return;
        }
        if (resumePath.isEmpty() || !new File(resumePath).isFile()) {
            toast("Import your PDF resume first.");
            return;
        }

        LinkedHashMap<String,JSONObject> unique = new LinkedHashMap<>();
        for (JSONObject job : saved) addTailoringCandidate(unique, job);
        for (JSONObject job : results) addTailoringCandidate(unique, job);
        ArrayList<JSONObject> candidates = new ArrayList<>(unique.values());
        if (candidates.isEmpty()) {
            toast("Share a job or add a job description of at least 80 characters first.");
            return;
        }

        String[] labels = new String[candidates.size()];
        for (int i = 0; i < candidates.size(); i++) {
            JSONObject job = candidates.get(i);
            String title = job.optString("title", "Job opening");
            String company = job.optString("company", "Company not provided");
            String score = job.has("aiScore") ? " · AI " + job.optInt("aiScore") + "%" : "";
            labels[i] = title + " · " + company + score;
        }
        new AlertDialog.Builder(this).setTitle("Choose a job to focus the resume")
            .setItems(labels, (dialog, which) -> confirmCreateTailoredResume(candidates.get(which)))
            .show();
    }

    private void addTailoringCandidate(Map<String,JSONObject> unique, JSONObject job) {
        if (job == null) return;
        String description = job.optString("description", job.optString("skills", "")).trim();
        if (description.length() < 80) return;
        String key = tailoringJobKey(job);
        JSONObject previous = unique.get(key);
        if (previous == null || description.length()
            > previous.optString("description", previous.optString("skills", "")).trim().length()) {
            unique.put(key, job);
        }
    }

    private void confirmCreateTailoredResume(JSONObject job) {
        String description = job.optString("description", job.optString("skills", "")).trim();
        if (description.length() < 80) {
            toast("Add the full job responsibilities and requirements before tailoring.");
            return;
        }
        new AlertDialog.Builder(this)
            .setTitle("Create a job-focused resume copy?")
            .setMessage("CareerPilot will add a first page listing only recognized terms found in both the job description and your extracted resume text, plus short verbatim resume excerpts. Every original PDF page is retained after that page. This is a local keyword index, not a proficiency claim or an AI fit score. No resume or job text is uploaded.")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Create PDF", (dialog, which) -> createTailoredResume(job))
            .show();
    }

    private void createTailoredResume(JSONObject job) {
        final String sourcePath = resumePath;
        final String sourceFingerprint = resumeFileFingerprint();
        final String jobKey = tailoringJobKey(job);
        final String title = job.optString("title", "Job opening").trim();
        final String company = job.optString("company", "").trim();
        final String description = job.optString("description", job.optString("skills", "")).trim();
        final String resumeTextSnapshot = resumeText;
        final String jobFingerprint = tailoringJobFingerprint(job);
        if (sourcePath.isEmpty() || sourceFingerprint.isEmpty()) {
            toast("The saved PDF is unavailable. Import your resume again.");
            return;
        }
        if (description.length() < 80) {
            toast("Add the full job description before creating a targeted copy.");
            return;
        }

        setStatus("Creating a local job-focused PDF…", BRAND);
        worker.execute(() -> {
            File sourceTemp = null;
            File outputTemp = null;
            File encryptedTarget = null;
            try {
                File directory = new File(getFilesDir(), "resumes");
                if (!directory.exists() && !directory.mkdirs()) {
                    throw new IOException("Could not create private resume storage.");
                }
                sourceTemp = File.createTempFile("tailor-source-", ".pdf", directory);
                File savedSource = new File(sourcePath);
                InputStream sourceInput = savedSource.getName().toLowerCase(Locale.ROOT).endsWith(".enc")
                    ? CareerPilotStorage.encryptedFile(this, savedSource).openFileInput()
                    : new FileInputStream(savedSource);
                try (InputStream input = sourceInput; OutputStream output = new FileOutputStream(sourceTemp)) {
                    CareerPilotStorage.copy(input, output);
                }

                TailoredResumePlanner.Plan plan = TailoredResumePlanner.create(
                    title, company, description, resumeTextSnapshot);
                outputTemp = File.createTempFile("tailor-output-", ".pdf", directory);
                TailoredResumePdfBuilder.create(sourceTemp, outputTemp, plan);

                encryptedTarget = new File(directory, "targeted-resume-" + UUID.randomUUID() + ".enc");
                try (InputStream input = new FileInputStream(outputTemp);
                     OutputStream output = CareerPilotStorage.encryptedFile(this, encryptedTarget).openFileOutput()) {
                    CareerPilotStorage.copy(input, output);
                }

                final File completedTarget = encryptedTarget;
                final String completedPath = encryptedTarget.getAbsolutePath();
                final String outputName = "CareerPilot-" + safeFilePart(title) + "-job-focused.pdf";
                runOnUiThread(() -> {
                    if (!sourcePath.equals(resumePath)
                        || !sourceFingerprint.equals(resumeFileFingerprint())
                        || !jobSnapshotStillCurrent(jobKey, jobFingerprint)) {
                        completedTarget.delete();
                        setStatus("Resume or job details changed during export. Create the copy again.", 0xffb42318);
                        toast("The source changed while the PDF was being prepared. No copy was saved.");
                        return;
                    }

                    String previousPath = prefs.getString("tailoredResumePath", "");
                    boolean savedArtifact = prefs.edit()
                        .putString("tailoredResumePath", completedPath)
                        .putString("tailoredResumeName", outputName)
                        .putString("tailoredResumeJobTitle", title)
                        .putString("tailoredResumeCompany", company)
                        .putString("tailoredResumeJobKey", jobKey)
                        .putString("tailoredResumeJobFingerprint", jobFingerprint)
                        .putString("tailoredResumeSourceFingerprint", sourceFingerprint)
                        .putLong("tailoredResumeCreatedAt", System.currentTimeMillis())
                        .commit();
                    if (!savedArtifact) {
                        completedTarget.delete();
                        setStatus("Could not save the encrypted job-focused PDF.", 0xffb42318);
                        toast("The new PDF was not saved. Your previous copy was kept.");
                        return;
                    }
                    if (!previousPath.isEmpty() && !previousPath.equals(completedPath)) {
                        new File(previousPath).delete();
                    }
                    setStatus("Job-focused PDF created and encrypted on this device.", 0xff18794e);
                    show("Resume");
                    toast("Created a local evidence index. Your original resume pages were retained.");
                });
            } catch (Exception error) {
                if (encryptedTarget != null) encryptedTarget.delete();
                runOnUiThread(() -> {
                    setStatus("Could not create the job-focused PDF. Your original resume was kept.", 0xffb42318);
                    toast("PDF export failed. Check that the source is a readable, text-based PDF.");
                });
            } finally {
                if (sourceTemp != null) sourceTemp.delete();
                if (outputTemp != null) outputTemp.delete();
            }
        });
    }

    private boolean jobSnapshotStillCurrent(String jobKey, String jobFingerprint) {
        if (jobKey == null || jobKey.isEmpty()) return false;
        for (JSONObject job : saved) {
            if (jobKey.equals(tailoringJobKey(job)) && jobFingerprint.equals(tailoringJobFingerprint(job))) return true;
        }
        for (JSONObject job : results) {
            if (jobKey.equals(tailoringJobKey(job)) && jobFingerprint.equals(tailoringJobFingerprint(job))) return true;
        }
        return false;
    }

    private String tailoringJobKey(JSONObject job) {
        return "record:" + ensureJobRecordId(job);
    }

    private String tailoringJobFingerprint(JSONObject job) {
        LinkedHashMap<String,String> values = new LinkedHashMap<>();
        values.put("title", job.optString("title", ""));
        values.put("company", job.optString("company", ""));
        values.put("description", job.optString("description", job.optString("skills", "")));
        return ApplicationDraftBuilder.fingerprint(tailoringJobKey(job), values, "");
    }

    private String safeFilePart(String value) {
        String part = value == null ? "" : value.trim().replaceAll("[^A-Za-z0-9._-]+", "-");
        part = part.replaceAll("^-+|-+$", "");
        if (part.isEmpty()) part = "job";
        return part.substring(0, Math.min(36, part.length()));
    }

    private boolean isTailoredResumeCurrent() {
        String path = prefs.getString("tailoredResumePath", "");
        if (path.isEmpty() || !new File(path).isFile()) return false;
        String sourceFingerprint = prefs.getString("tailoredResumeSourceFingerprint", "");
        String jobKey = prefs.getString("tailoredResumeJobKey", "");
        String jobFingerprint = prefs.getString("tailoredResumeJobFingerprint", "");
        return !sourceFingerprint.isEmpty()
            && sourceFingerprint.equals(resumeFileFingerprint())
            && jobSnapshotStillCurrent(jobKey, jobFingerprint);
    }

    private void shareTailoredResume() {
        if (!isTailoredResumeCurrent()) {
            toast("The source resume or job details changed. Recreate the job-focused PDF before sharing.");
            show("Resume");
            return;
        }
        String path = prefs.getString("tailoredResumePath", "");
        if (path.isEmpty() || !new File(path).isFile()) {
            toast("The job-focused PDF is unavailable. Create it again.");
            return;
        }
        shareEncryptedPdf(path, "CareerPilot-job-focused-resume.pdf", "Share job-focused resume");
    }

    private void removeTailoredResume() {
        new AlertDialog.Builder(this).setTitle("Remove job-focused copy?")
            .setMessage("This removes the encrypted generated copy from this phone. Your original resume is not changed.")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Remove", (dialog, which) -> {
                clearTailoredResumeArtifact();
                show("Resume");
                toast("Job-focused copy removed. Your original resume is unchanged.");
            }).show();
    }

    private void clearTailoredResumeArtifact() {
        String path = prefs.getString("tailoredResumePath", "");
        if (!path.isEmpty()) new File(path).delete();
        prefs.edit()
            .remove("tailoredResumePath")
            .remove("tailoredResumeName")
            .remove("tailoredResumeJobTitle")
            .remove("tailoredResumeCompany")
            .remove("tailoredResumeJobKey")
            .remove("tailoredResumeJobFingerprint")
            .remove("tailoredResumeSourceFingerprint")
            .remove("tailoredResumeCreatedAt")
            .commit();
    }

    String join(List<String> a){StringBuilder b=new StringBuilder();for(String x:a){if(b.length()>0)b.append(", ");b.append(x);}return b.toString();}
    void profile(){
        head("Your profile");
        note("Keep your contact details and job preferences up to date.");
        EditText name=field("Full name"),email=field("Email address"),phone=field("Mobile number");
        EditText role=field("Target role"),loc=field("Preferred location"),exp=field("Experience in years");
        EditText current=field("Current CTC (LPA)"),expected=field("Expected CTC (LPA)"),notice=field("Notice period (days)");
        EditText skills=multilineField("Skills separated by commas",3);
        EditText aiUrl=field("AI backend HTTPS URL");
        aiUrl.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);
        aiUrl.setText(prefs.getString("aiBackendUrl",""));
        name.setText(prefs.getString("candidateName",""));name.setAutofillHints(android.view.View.AUTOFILL_HINT_NAME);name.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_CAP_WORDS|android.text.InputType.TYPE_TEXT_FLAG_AUTO_CORRECT);name.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_NEXT);email.setText(prefs.getString("candidateEmail",""));email.setInputType(33);email.setAutofillHints(android.view.View.AUTOFILL_HINT_EMAIL_ADDRESS);email.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_NEXT);phone.setText(prefs.getString("candidatePhone",""));phone.setInputType(3);phone.setAutofillHints(android.view.View.AUTOFILL_HINT_PHONE);phone.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_NEXT);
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
        renderTargetProfiles();
        head("Matching backend");
        helperText("Optional · Connect your HTTPS matching backend. MiniLM runs server-side; no OpenAI key is used in this build. Token storage is encrypted.");
        addLabeledField("Backend HTTPS URL",aiUrl);
        head("Application handoff");
        helperText("Drafts are editable. Verify the employer link, then review and submit on its website. Automatic submission requires an approved integration and exact per-job authorization.");
        content.addView(btn(securePrefs != null && !aiToken.isEmpty() ? "Update backend access token" : "Set backend access token", this::promptForBackendToken));
        if (!aiToken.isEmpty()) content.addView(btn("Forget saved backend token", () -> {
            aiToken = "";
            if (securePrefs != null) securePrefs.edit().remove("backendAccessToken").apply();
            invalidateAllAiMatches();
            toast("Saved backend token removed. Previous match results were cleared.");
            show("Profile");
        }));
        content.addView(primaryBtn("Save profile",()->{
            email.setError(null);phone.setError(null);exp.setError(null);
            current.setError(null);expected.setError(null);notice.setError(null);
            String emailValue=email.getText().toString().trim();
            if(!ProfileInputPolicy.isOptionalEmailValid(emailValue)){
                email.setError("Enter a valid email address");
                email.requestFocus();
                toast("Check the email address before saving your profile.");
                return;
            }
            String phoneValue=phone.getText().toString().trim();
            if(!ProfileInputPolicy.isOptionalPhoneValid(phoneValue)){
                phone.setError("Enter a phone number with 7–15 digits");
                phone.requestFocus();
                toast("Check the mobile number before saving your profile.");
                return;
            }
            if(!ProfileInputPolicy.isOptionalNonNegativeDecimal(exp.getText().toString())){
                exp.setError("Use a non-negative number, e.g. 3.5");
                exp.requestFocus();
                toast("Check your experience value before saving.");
                return;
            }
            if(!ProfileInputPolicy.isOptionalNonNegativeDecimal(current.getText().toString())){
                current.setError("Use a non-negative amount with up to 2 decimal places");
                current.requestFocus();
                toast("Check your current CTC before saving.");
                return;
            }
            if(!ProfileInputPolicy.isOptionalNonNegativeDecimal(expected.getText().toString())){
                expected.setError("Use a non-negative amount with up to 2 decimal places");
                expected.requestFocus();
                toast("Check your expected CTC before saving.");
                return;
            }
            if(!ProfileInputPolicy.isOptionalNonNegativeInteger(notice.getText().toString())){
                notice.setError("Enter whole days, e.g. 60");
                notice.requestFocus();
                toast("Check your notice period before saving.");
                return;
            }
            String backendUrl=ApplicationRoutePolicy.normalizeBackendBaseUrl(aiUrl.getText().toString());
            if(!backendUrl.isEmpty()&&!ApplicationRoutePolicy.isSafeBackendBaseUrl(backendUrl)){
                toast("Use a public HTTPS backend URL without credentials, query parameters or a fragment.");
                return;
            }
            boolean backendChanged=!ApplicationRoutePolicy.normalizeBackendBaseUrl(
                prefs.getString("aiBackendUrl","")).equals(backendUrl);
            boolean draftProfileChanged=
                !prefs.getString("candidateName","").equals(name.getText().toString())
                ||!prefs.getString("candidateEmail","").equals(email.getText().toString())
                ||!prefs.getString("candidatePhone","").equals(phone.getText().toString())
                ||!prefs.getString("role","").equals(role.getText().toString().trim())
                ||!prefs.getString("location","").equals(loc.getText().toString().trim())
                ||!prefs.getString("experience","").equals(exp.getText().toString().trim())
                ||!prefs.getString("currentCtc","").equals(current.getText().toString().trim())
                ||!prefs.getString("expectedCtc","").equals(expected.getText().toString().trim())
                ||!prefs.getString("noticePeriod","").equals(notice.getText().toString().trim())
                ||!prefs.getString("skills","").equals(skills.getText().toString().trim());
            boolean matchingProfileChanged=backendChanged
                ||!prefs.getString("role","").equals(role.getText().toString().trim())
                ||!prefs.getString("location","").equals(loc.getText().toString().trim())
                ||!prefs.getString("experience","").equals(exp.getText().toString().trim())
                ||!prefs.getString("expectedCtc","").equals(expected.getText().toString().trim())
                ||!prefs.getString("skills","").equals(skills.getText().toString().trim());
            prefs.edit()
            .putString("candidateName",name.getText().toString().trim())
            .putString("candidateEmail",email.getText().toString().trim())
            .putString("candidatePhone",phone.getText().toString().trim())
            .putString("role",role.getText().toString().trim())
            .putString("location",loc.getText().toString().trim())
            .putString("experience",exp.getText().toString().trim())
            .putString("currentCtc",current.getText().toString().trim())
            .putString("expectedCtc",expected.getText().toString().trim())
            .putString("noticePeriod",notice.getText().toString().trim())
            .putString("skills",skills.getText().toString().trim())
            .putString("aiBackendUrl",backendUrl)
            .remove("autoApplyOptIn")
            .remove("autoApplyMinimumScore").apply();
            syncMasterTargetProfile(role.getText().toString().trim(),skills.getText().toString().trim());
            if(draftProfileChanged)invalidateAllApplicationDrafts();
            if(matchingProfileChanged)invalidateAllAiMatches();
            toast(draftProfileChanged||matchingProfileChanged
                ?"Profile saved. Changed details may require draft or match review."
                :"Profile saved.");
        }));
    }
    private JSONArray targetProfilesJson(){
        JSONArray array;
        try{array=new JSONArray(prefs.getString("targetProfiles","[]"));}catch(Exception e){array=new JSONArray();}
        if(array.length()==0){
            try{JSONObject p=new JSONObject();p.put("id","master-default");p.put("name","Main target profile");
                p.put("role",prefs.getString("role",""));p.put("skills",prefs.getString("skills",""));
                array.put(p);prefs.edit().putString("targetProfiles",array.toString()).apply();}catch(Exception ignored){}
        }
        return array;
    }
    private List<TargetProfilePolicy.Profile> targetProfiles(){
        JSONArray array=targetProfilesJson();List<TargetProfilePolicy.Profile> list=new ArrayList<>();
        for(int i=0;i<array.length();i++){JSONObject p=array.optJSONObject(i);if(p!=null)
            list.add(new TargetProfilePolicy.Profile(p.optString("id"),p.optString("name"),p.optString("role"),p.optString("skills")));}
        return list;
    }
    private JSONObject profileJsonById(String id){
        JSONArray a=targetProfilesJson();for(int i=0;i<a.length();i++){JSONObject p=a.optJSONObject(i);if(p!=null&&id.equals(p.optString("id")))return p;}return null;
    }
    private TargetProfilePolicy.Profile profileForJob(JSONObject job){
        JSONObject p=profileJsonById(job.optString("targetProfileId",""));
        return p==null?null:new TargetProfilePolicy.Profile(p.optString("id"),p.optString("name"),p.optString("role"),p.optString("skills"));
    }
    private void renderTargetProfiles(){
        head("Target profiles");
        helperText("Create role-focused profiles once. Your master resume and contact details stay shared; each job remembers its selected target.");
        JSONArray profiles=targetProfilesJson();
        for(int i=0;i<profiles.length();i++){
            JSONObject p=profiles.optJSONObject(i);if(p==null)continue;
            LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            LinearLayout labels=new LinearLayout(this);labels.setOrientation(LinearLayout.VERTICAL);
            labels.addView(txt(p.optString("name","Target profile"),14,true));
            labels.addView(txt((p.optString("role","").isEmpty()?"Role not set":p.optString("role"))+" · "+p.optString("skills",""),12,false));
            row.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
            if(!"master-default".equals(p.optString("id"))){Button edit=btn("Edit",()->editTargetProfile(p));edit.setContentDescription(TargetProfilePolicy.editActionLabel(p.optString("name","")));row.addView(edit);}
            LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,-2);rp.bottomMargin=dp(6);content.addView(row,rp);
        }
        content.addView(btn("Add target profile",()->editTargetProfile(null)));
    }
    private void editTargetProfile(JSONObject existing){
        boolean master=existing!=null&&"master-default".equals(existing.optString("id"));
        EditText name=field("Profile name"),role=field("Target role"),skills=multilineField("Role-specific skills",3);
        if(existing!=null){name.setText(existing.optString("name",""));role.setText(existing.optString("role",""));skills.setText(existing.optString("skills",""));}
        LinearLayout form=new LinearLayout(this);form.setOrientation(1);form.setPadding(dp(16),dp(8),dp(16),0);
        addDialogField(form,"Profile name",name);addDialogField(form,"Target role",role);addDialogField(form,"Skills",skills);
        if(master)form.addView(txt("The main target profile follows the role and skills in My Profile.",12,false));
        AlertDialog.Builder builder=new AlertDialog.Builder(this).setTitle(existing==null?"Add target profile":"Edit target profile").setView(form)
            .setNegativeButton("Cancel",null).setPositiveButton("Save",(d,w)->{
                String n=name.getText().toString().trim(),r=role.getText().toString().trim(),sk=skills.getText().toString().trim();
                if(n.isEmpty()||(r.isEmpty()&&sk.isEmpty())){toast("Enter a name and at least a target role or skill.");return;}
                JSONArray a=targetProfilesJson();JSONObject p=existing;
                try{if(p==null){p=new JSONObject();p.put("id",UUID.randomUUID().toString());a.put(p);}
                    p.put("name",n);p.put("role",r);p.put("skills",sk);prefs.edit().putString("targetProfiles",a.toString()).apply();
                    if(existing!=null)invalidateJobsUsingProfile(p.optString("id"));
                    toast("Target profile saved. Jobs using changed criteria will be rematched.");show("Profile");
                }catch(Exception e){toast("Could not save target profile.");}
            });
        if(existing!=null&&!master)builder.setNeutralButton("Remove",(d,w)->{
            new AlertDialog.Builder(this).setTitle("Remove target profile?")
                .setMessage("Jobs using this profile will ask you to choose another profile before matching.")
                .setNegativeButton("Keep",null).setPositiveButton("Remove",(dialog,which)->{
                    JSONArray a=targetProfilesJson(),next=new JSONArray();
                    for(int i=0;i<a.length();i++){JSONObject p=a.optJSONObject(i);if(p!=null&&!existing.optString("id").equals(p.optString("id")))next.put(p);}
                    prefs.edit().putString("targetProfiles",next.toString()).apply();
                    clearDeletedProfileSelections(existing.optString("id"));show("Profile");
                }).show();
        });
        builder.show();
    }

    private void invalidateJobsUsingProfile(String profileId){
        for(JSONObject j:saved)if(profileId.equals(j.optString("targetProfileId"))){invalidateApplicationDraft(j);invalidateAiMatch(j);}
        for(JSONObject j:results)if(profileId.equals(j.optString("targetProfileId"))){invalidateApplicationDraft(j);invalidateAiMatch(j);}
        persist();persistImportedJobs();
    }
    private void clearDeletedProfileSelections(String profileId){
        for(JSONObject j:saved)if(profileId.equals(j.optString("targetProfileId"))){
            j.remove("targetProfileId");j.remove("targetProfileName");invalidateApplicationDraft(j);invalidateAiMatch(j);
        }
        for(JSONObject j:results)if(profileId.equals(j.optString("targetProfileId"))){
            j.remove("targetProfileId");j.remove("targetProfileName");invalidateApplicationDraft(j);invalidateAiMatch(j);
        }
        persist();persistImportedJobs();
    }
    private boolean ensureTargetProfileForJob(JSONObject job,boolean forceChoice,Runnable continuation){
        List<TargetProfilePolicy.Profile> profiles=targetProfiles();
        String selected=job.optString("targetProfileId","");
        for(TargetProfilePolicy.Profile p:profiles)if(p.id.equals(selected)&&!forceChoice)return true;
        TargetProfilePolicy.Decision decision=TargetProfilePolicy.decide(profiles,job.optString("title",""),job.optString("description",""),selected);
        if(!forceChoice&&!decision.requiresChoice&&decision.suggested!=null){
            setJobProfile(job,decision.suggested);persistJobWorkspace(job);return true;
        }
        if(profiles.isEmpty()){toast("Add a target profile in My Profile before matching.");show("Profile");return false;}
        String[] labels=new String[profiles.size()];int checked=-1;
        for(int i=0;i<profiles.size();i++){TargetProfilePolicy.Profile p=profiles.get(i);labels[i]=p.name+" · "+p.role+(p.skills.isEmpty()?"":" · "+bounded(p.skills,90));if(p.id.equals(selected)||(!forceChoice&&decision.suggested!=null&&p.id.equals(decision.suggested.id)))checked=i;}
        String title=decision.requiresChoice?"Choose the target profile":"Suggested profile · review";
        String message=decision.requiresChoice?"More than one profile may fit this job. Choose the one to use; CareerPilot will remember it for this job.": "CareerPilot found one clear profile match. You can confirm it or choose another.";
        final int[] choice={checked};
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(title).setMessage(message)
            .setSingleChoiceItems(labels,checked,(d,which)->choice[0]=which)
            .setNegativeButton("Cancel",null).setPositiveButton("Use profile",(d,w)->{
                if(choice[0]<0){toast("Choose a target profile first.");return;}
                setJobProfile(job,profiles.get(choice[0]));persistJobWorkspace(job);show(currentTab);
                if(continuation!=null)continuation.run();
            }).create();dialog.show();return false;
    }
    private void syncMasterTargetProfile(String role,String skills){
        JSONArray a=targetProfilesJson();for(int i=0;i<a.length();i++){JSONObject p=a.optJSONObject(i);
            if(p!=null&&"master-default".equals(p.optString("id"))){try{p.put("role",role);p.put("skills",skills);}catch(Exception ignored){}break;}}
        prefs.edit().putString("targetProfiles",a.toString()).apply();
    }
    private void setJobProfile(JSONObject job,TargetProfilePolicy.Profile p){
        try{if(!p.id.equals(job.optString("targetProfileId",""))){invalidateApplicationDraft(job);invalidateAiMatch(job);}
            job.put("targetProfileId",p.id);job.put("targetProfileName",p.name);
            job.put("targetProfileSuggestedAt",System.currentTimeMillis());}catch(Exception ignored){}
    }
    private void chooseTargetProfile(JSONObject job,boolean force,Runnable continuation){
        ensureTargetProfileForJob(job,force,continuation);
    }
    private String ensureJobRecordId(JSONObject job){
        String id=job.optString("jobId","").trim();if(!id.isEmpty())return id;
        id=UUID.randomUUID().toString();try{job.put("jobId",id);}catch(Exception ignored){}return id;
    }
    private JobWorkspacePolicy.JobRecord workspaceFromJson(JSONObject job){
        List<String> uris=new ArrayList<>();JSONArray a=job.optJSONArray("screenshotUris");
        if(a!=null)for(int i=0;i<a.length();i++)uris.add(a.optString(i));
        return new JobWorkspacePolicy.JobRecord(ensureJobRecordId(job),job.optString("url",""),job.optString("description",""),job.optString("targetProfileId",""),uris);
    }
    private void persistJobWorkspace(JSONObject job){
        String id=ensureJobRecordId(job);
        for(JSONObject copy:saved)if(id.equals(copy.optString("jobId")))copyWorkspaceFields(job,copy);
        for(JSONObject copy:results)if(id.equals(copy.optString("jobId")))copyWorkspaceFields(job,copy);
        if(saved.contains(job))persist();
        if(results.contains(job))persistImportedJobs();
    }
    private void copyWorkspaceFields(JSONObject from,JSONObject to){
        String[] keys={"jobId","url","identityUrl","title","company","location","description","skills","source","screenshotUris","targetProfileId","targetProfileName","targetProfileSuggestedAt"};
        for(String key:keys)try{if(from.has(key))to.put(key,from.get(key));else to.remove(key);}catch(Exception ignored){}
    }
    private void promptOcrFailure(ArrayList<Uri> selected,String context,String targetId,boolean replace){
        new AlertDialog.Builder(this).setTitle("Screenshot OCR failed")
            .setMessage("No job data was saved. Retry with clearer screenshots, or enter the job description manually. Your profile and other jobs were not changed.")
            .setNegativeButton("Close",(d,w)->releaseUncommittedScreenshotGrants(selected,targetId))
            .setNeutralButton("Manual edit",(d,w)->showScreenshotReview("",context,selected.size(),targetId,selected,replace))
            .setPositiveButton("Retry OCR",(d,w)->processJobScreenshots(selected,context,targetId,replace)).show();
    }
    void promptForBackendToken() {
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
                boolean tokenChanged = !entered.equals(aiToken);
                aiToken = entered;
                securePrefs.edit().putString("backendAccessToken", entered).apply();
                if (tokenChanged) invalidateAllAiMatches();
                toast(tokenChanged
                    ? "Backend token updated. Previous match results were cleared."
                    : "Backend token saved securely for all jobs");
                show("Profile");
            }).show();
    }
    String naukriJobsUrl(String keywords,String location){String k=keywords.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9+]+","-").replaceAll("^-|-$","");String l=location.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+","-").replaceAll("^-|-$","");String path=k.isEmpty()?"jobs":k+"-jobs";if(!l.isEmpty())path+="-in-"+l;return "https://www.naukri.com/"+path;}
    String linkedinJobsUrl(String keywords,String location){return Uri.parse("https://www.linkedin.com/jobs/search/").buildUpon().appendQueryParameter("keywords",keywords).appendQueryParameter("location",location).build().toString();}
    boolean validHttpUrl(String value){
        try{URI uri=new URI(value.trim());String scheme=uri.getScheme();return uri.getHost()!=null&&uri.getUserInfo()==null&&("https".equalsIgnoreCase(scheme)||"http".equalsIgnoreCase(scheme));}
        catch(Exception e){return false;}
    }
    boolean validHttpsUrl(String value){
        return ApplicationRoutePolicy.isSafeHttpsUrl(value);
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
        shareEncryptedPdf(resumePath,"CareerPilot-resume.pdf","Share resume");
    }
    private void shareEncryptedPdf(String encryptedPath,String outputName,String chooserTitle){
        File source=new File(encryptedPath);
        if(!source.isFile()||!source.getName().toLowerCase(Locale.ROOT).endsWith(".enc")){
            toast("The encrypted PDF is unavailable. Create or import it again.");
            return;
        }
        toast("Preparing your encrypted PDF…");
        worker.execute(()->{
            File shareDirectory=new File(getCacheDir(),"shared-resumes");
            if(!shareDirectory.exists()&&!shareDirectory.mkdirs()){
                runOnUiThread(()->toast("Could not prepare the PDF for sharing."));
                return;
            }
            File shareFile=new File(shareDirectory,outputName);
            try(InputStream input=CareerPilotStorage.encryptedFile(this,source).openFileInput();
                OutputStream output=new FileOutputStream(shareFile)){
                CareerPilotStorage.copy(input,output);
                runOnUiThread(()->launchResumeShare(shareFile,chooserTitle));
            }catch(Exception error){
                shareFile.delete();
                runOnUiThread(()->toast("Could not decrypt the saved PDF for sharing. Try creating it again."));
            }
        });
    }
    void launchResumeShare(File file){launchResumeShare(file,"Share resume");}
    void launchResumeShare(File file,String chooserTitle){
        try{
            Uri uri=FileProvider.getUriForFile(this,getPackageName()+".fileprovider",file);
            Intent intent=new Intent(Intent.ACTION_SEND);
            intent.setType("application/pdf");
            intent.putExtra(Intent.EXTRA_STREAM,uri);
            intent.setClipData(ClipData.newRawUri("Resume",uri));
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(intent,chooserTitle));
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
        String retainedTailoredPath=prefs.getString("tailoredResumePath","");
        if(files!=null)for(File file:files){
            String name=file.getName();
            if((name.startsWith("resume-import-")&&(name.endsWith(".pdf")||name.endsWith(".enc")))
                ||name.startsWith("tailor-source-")||name.startsWith("tailor-output-")
                ||(name.startsWith("targeted-resume-")&&!file.getAbsolutePath().equals(retainedTailoredPath)))file.delete();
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
    private void pickJobScreenshots(){ pickJobScreenshots(null,false); }
    private void pickJobScreenshots(JSONObject job,boolean replace){
        screenshotTargetJobId=job==null?"":ensureJobRecordId(job);
        screenshotReplaceMode=replace;
        screenshotPickIsJobScoped=job!=null;
        Intent picker=new Intent(Intent.ACTION_OPEN_DOCUMENT);
        picker.setType("image/*");picker.addCategory(Intent.CATEGORY_OPENABLE);
        picker.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);
        picker.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        try{startActivityForResult(picker,PICK_JOB_IMAGES);}
        catch(Exception error){screenshotTargetJobId="";screenshotReplaceMode=false;toast("Could not open the screenshot picker.");}
    }
    private void manageJobScreenshots(JSONObject job){
        JSONArray current=job.optJSONArray("screenshotUris");
        int count=current==null?0:current.length();
        String[] options={"Add screenshots","Replace screenshots", "View saved screenshot references"};
        new AlertDialog.Builder(this).setTitle("Job screenshots · "+count)
            .setItems(options,(d,which)->{
                if(which==0)pickJobScreenshots(job,false);
                else if(which==1)pickJobScreenshots(job,true);
                else {
                    new AlertDialog.Builder(this).setTitle("Screenshots saved for this job")
                        .setMessage(count==0?"No screenshots saved yet.":"This job has "+count+" screenshot reference(s). Use Add or Replace to update only this job.")
                        .setPositiveButton("Done",null).show();
                }
            }).show();
    }

    protected void onActivityResult(int requestCode,int resultCode,Intent data){
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode==PICK_JOB_IMAGES){
            if(resultCode!=RESULT_OK||data==null){
                clearPendingScreenshotPick();
                toast("No screenshots selected.");return;
            }
            ArrayList<Uri> images=new ArrayList<>();
            if(data.getClipData()!=null){
                ClipData clip=data.getClipData();
                for(int i=0;i<clip.getItemCount()&&images.size()<MAX_JOB_SCREENSHOTS;i++){
                    Uri uri=clip.getItemAt(i).getUri();if(uri!=null)images.add(uri);
                }
            }else if(data.getData()!=null)images.add(data.getData());
            if(images.isEmpty()){
                clearPendingScreenshotPick();
                toast("Choose image screenshots to import.");return;
            }
            int grantFlags=data.getFlags();
            if(!ScreenshotSelectionPolicy.hasPersistableReadGrant(grantFlags,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)){
                clearPendingScreenshotPick();
                toast("Android did not grant lasting access to these screenshots. Please select them again.");return;
            }
            try{
                PersistableUriGrantTransaction.acquireAll(images,
                    new PersistableUriGrantTransaction.GrantOps<Uri>() {
                        @Override public void take(Uri uri) {
                            getContentResolver().takePersistableUriPermission(
                                uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        }
                        @Override public void release(Uri uri) {
                            getContentResolver().releasePersistableUriPermission(
                                uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        }
                    });
            }catch(Exception grantError){
                clearPendingScreenshotPick();
                toast("Could not keep screenshot access after restart. Nothing was imported; please retry.");return;
            }
            if(!ScreenshotPickerTargetPolicy.canProcess(screenshotPickIsJobScoped,screenshotTargetJobId)){
                releaseUncommittedScreenshotGrants(images,screenshotTargetJobId);
                clearPendingScreenshotPick();
                toast("This job was not restored after Android reclaimed the screen. Reopen the job and select screenshots again.");return;
            }
            processJobScreenshots(images,"",screenshotTargetJobId,screenshotReplaceMode);
            clearPendingScreenshotPick();return;
        }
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
                    clearTailoredResumeArtifact();
                    invalidateAllApplicationDrafts();
                    invalidateAllAiMatches();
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
        form.addView(btn("Add or replace screenshots for this job",()->manageJobScreenshots(job)));
        form.addView(txt("Paste the responsibilities, required skills and qualifications. The original listing URL stays saved separately.",12,false));
        addDialogLabel(form,"Job description",description);
        LinearLayout.LayoutParams dpms=new LinearLayout.LayoutParams(-1,dp(190));dpms.topMargin=dp(4);dpms.bottomMargin=dp(8);form.addView(description,dpms);
        new AlertDialog.Builder(this).setTitle("Edit imported job").setView(form).setNegativeButton("Cancel",null).setPositiveButton("Save details",(dialog,which)->{
            String desc=description.getText().toString().trim();
            if(desc.isEmpty()){toast("Paste the job description before matching.");return;}
            try{
                String previousJobId=ensureJobRecordId(job);
                job.put("title",title.getText().toString().trim().isEmpty()?"Job opening":title.getText().toString().trim());
                job.put("company",company.getText().toString().trim());
                job.put("location",location.getText().toString().trim());
                job.put("description",desc);
                job.put("skills",desc);
                invalidateApplicationDraft(job);
                invalidateAiMatch(job);
                syncEditedJobCopies(job,previousJobId);
                persist();
                persistImportedJobs();
                show(currentTab);
                toast("Job details saved. Matching saved copies and drafts were updated for review.");
            }catch(Exception e){toast("Could not save job details.");}
        }).show();
    }

    private void syncEditedJobCopies(JSONObject source, String previousJobId) {
        if (source == null || previousJobId == null || previousJobId.trim().isEmpty()) return;
        syncEditedJobCopiesIn(saved, source, previousJobId);
        syncEditedJobCopiesIn(results, source, previousJobId);
    }

    private void syncEditedJobCopiesIn(List<JSONObject> collection, JSONObject source,
                                       String previousJobId) {
        for (JSONObject existing : collection) {
            // Saved and imported arrays may hold two serialized views of the same job.
            // Stable IDs identify those mirrors; URL/company identity does not, because
            // separate application records can legitimately share a listing URL.
            if (existing == source || !JobRecordSyncPolicy.isSameRecord(
                    previousJobId, existing.optString("jobId", ""))) continue;
            try {
                existing.put("title", source.optString("title", ""));
                existing.put("company", source.optString("company", ""));
                existing.put("location", source.optString("location", ""));
                existing.put("description", source.optString("description", ""));
                existing.put("skills", source.optString("skills", ""));
                copyPublicAtsMetadata(source, existing);
                invalidateApplicationDraft(existing);
                invalidateAiMatch(existing);
            } catch (Exception ignored) { }
        }
    }

    private boolean mergeSharedPreview(JSONObject existing, JobShareParser.ParsedJob parsed) {
        boolean changed = false;
        try {
            if (existing.optString("identityUrl", "").trim().isEmpty() && !parsed.identityUrl.isEmpty()) {
                existing.put("identityUrl", parsed.identityUrl);
                changed = true;
            }
            String title = existing.optString("title", "").trim();
            if ((title.isEmpty() || "Job opening".equalsIgnoreCase(title)) && !parsed.title.isEmpty()) {
                existing.put("title", parsed.title);
                changed = true;
            }
            if (existing.optString("company", "").trim().isEmpty() && !parsed.company.isEmpty()) {
                existing.put("company", parsed.company);
                changed = true;
            }
            if (existing.optString("location", "").trim().isEmpty() && !parsed.location.isEmpty()) {
                existing.put("location", parsed.location);
                changed = true;
            }
            String previousDescription = existing.optString("description", "");
            if (parsed.description.length() > previousDescription.length()) {
                existing.put("description", parsed.description);
                existing.put("skills", parsed.description);
                changed = true;
            }
            if (changed) {
                invalidateApplicationDraft(existing);
                invalidateAiMatch(existing);
            }
        } catch (Exception ignored) { }
        return changed;
    }

    /** Store only a candidate found in the user-shared payload; it is never trusted or auto-opened. */
    private boolean mergeCandidateApplicationLink(JSONObject job, SharedApplicationLinkParser.Result candidate) {
        if (job == null || candidate == null || !candidate.hasCandidate()) return false;
        if ("USER_VERIFIED_EMPLOYER_URL".equals(job.optString("applicationRouteSource"))
            && !job.optString("applicationUrl", "").trim().isEmpty()) return false;
        try {
            String existingUrl = job.optString("candidateApplicationUrl", "").trim();
            String existingStatus = job.optString("candidateApplicationStatus", "");
            if ("AMBIGUOUS".equals(existingStatus)) {
                int oldCount = job.optInt("candidateApplicationCount", 2);
                if (candidate.ambiguous && candidate.matchCount > oldCount) {
                    job.put("candidateApplicationCount", candidate.matchCount);
                    return true;
                }
                return false;
            }
            if ("UNVERIFIED".equals(existingStatus) && !existingUrl.isEmpty()) {
                if (!candidate.ambiguous && existingUrl.equals(candidate.url)) return false;
                job.put("candidateApplicationUrl", "");
                job.put("candidateApplicationLabel", "Multiple possible Apply links");
                job.put("candidateApplicationStatus", "AMBIGUOUS");
                job.put("candidateApplicationCount", Math.max(2, candidate.matchCount + 1));
                return true;
            }
            if (candidate.ambiguous) {
                job.put("candidateApplicationUrl", "");
                job.put("candidateApplicationLabel", "Multiple possible Apply links");
                job.put("candidateApplicationStatus", "AMBIGUOUS");
                job.put("candidateApplicationCount", candidate.matchCount);
            } else {
                job.put("candidateApplicationUrl", candidate.url);
                job.put("candidateApplicationLabel", candidate.label);
                job.put("candidateApplicationStatus", "UNVERIFIED");
                job.put("candidateApplicationCount", 1);
            }
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    private Map<String,String> applicationProfile() {
        LinkedHashMap<String,String> values = new LinkedHashMap<>();
        values.put("fullName", prefs.getString("candidateName", ""));
        values.put("email", prefs.getString("candidateEmail", ""));
        values.put("phone", prefs.getString("candidatePhone", ""));
        values.put("experience", prefs.getString("experience", ""));
        values.put("preferredLocation", prefs.getString("location", ""));
        values.put("currentCtc", prefs.getString("currentCtc", ""));
        values.put("expectedCtc", prefs.getString("expectedCtc", ""));
        values.put("noticePeriod", prefs.getString("noticePeriod", ""));
        values.put("skills", prefs.getString("skills", ""));
        values.put("resumeName", resumePath.isEmpty() ? "" : resumeName);
        values.put("resumeFingerprint", resumeFileFingerprint());
        return values;
    }

    private Map<String,String> applicationJob(JSONObject job) {
        LinkedHashMap<String,String> values = new LinkedHashMap<>();
        values.put("jobTitle", job.optString("title", ""));
        values.put("company", job.optString("company", ""));
        values.put("jobLocation", job.optString("location", ""));
        String description = job.optString("description", job.optString("skills", ""));
        values.put("jobDescriptionFingerprint", ApplicationDraftBuilder.fingerprint(
            "job-description", Collections.singletonMap("description", description), ""));
        List<String> jobTerms = CandidateSearchProfile.extractResumeSkills(description);
        Set<String> resumeTerms = new LinkedHashSet<>(CandidateSearchProfile.extractResumeSkills(resumeText));
        List<String> relevantTerms = new ArrayList<>();
        for (String term : jobTerms) if (resumeTerms.contains(term)) relevantTerms.add(term);
        values.put("relevantSkills", String.join(", ", relevantTerms));
        String originalListingUrl = job.optString("url", "").trim();
        values.put("originalListingUrl", validHttpsUrl(originalListingUrl) ? originalListingUrl : "");
        values.put("applicationUrl", job.optString("applicationUrl", ""));
        values.put("applicationRouteVerified",
            "USER_VERIFIED_EMPLOYER_URL".equals(job.optString("applicationRouteSource")) ? "true" : "false");
        return values;
    }

    private String resumeFileFingerprint() {
        if (resumePath == null || resumePath.trim().isEmpty()) return "";
        File file = new File(resumePath);
        if (!file.isFile()) return "";
        try (InputStream input = new FileInputStream(file)) {
            java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[8192];
            int count;
            while ((count = input.read(buffer)) != -1) digest.update(buffer, 0, count);
            StringBuilder hex = new StringBuilder();
            for (byte value : digest.digest()) hex.append(String.format(Locale.ROOT, "%02x", value & 0xff));
            return hex.toString();
        } catch (Exception ignored) {
            return "";
        }
    }

    private void addDraftField(LinearLayout parent, Map<String,EditText> editors,
                               Map<String,String> values, String key, String label, boolean multiline) {
        EditText input = multiline ? multilineField(label, 3) : field(label);
        input.setText(values.get(key) == null ? "" : values.get(key));
        editors.put(key, input);
        addDialogField(parent, label, input);
    }

    void prepareApplication(JSONObject job) {
        if(!ensureTargetProfileForJob(job,false,()->prepareApplication(job)))return;
        Map<String,String> profile = applicationProfile();
        Map<String,String> jobValues = applicationJob(job);
        LinkedHashMap<String,String> fields = ApplicationDraftBuilder.build(profile, jobValues);
        boolean hasResume = !resumePath.isEmpty() && new File(resumePath).isFile();
        JSONObject previousDraft = job.optJSONObject("applicationDraft");
        boolean reusePrevious = previousDraft != null
            && !"REVIEW_REQUIRED".equals(job.optString("applicationStatus", ""));
        if (reusePrevious) {
            JSONObject previousFields = previousDraft.optJSONObject("fields");
            if (previousFields != null) {
                java.util.Iterator<String> keys = previousFields.keys();
                while (keys.hasNext()) {
                    String key = keys.next();
                    fields.put(key, previousFields.optString(key, ""));
                }
            }
        }

        List<String> missing = ApplicationDraftBuilder.missingRequiredFields(fields, hasResume);
        ScrollView scroll = new ScrollView(this);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(1);
        panel.setPadding(dp(18), dp(10), dp(18), dp(12));
        scroll.addView(panel);
        panel.addView(txt("Job · " + job.optString("title", "Job opening")
            + " at " + job.optString("company", "Company not provided"), 14, true));
        panel.addView(txt("Location · " + job.optString("location", "Not provided"), 12, false));
        panel.addView(txt("Target profile · "+job.optString("targetProfileName","Not selected"),12,true));
        String route = fields.get("applicationUrl");
        boolean savedEmployerRouteVerified = ApplicationRoutePolicy.mayUseEmployerRoute(
            route, "USER_VERIFIED_EMPLOYER_URL".equals(job.optString("applicationRouteSource")));
        panel.addView(txt(savedEmployerRouteVerified
            ? "Route · employer application URL previously verified by you"
            : "Route · original listing URL; employer application form is not verified",
            12, false));

        String candidateStatus = job.optString("candidateApplicationStatus", "");
        String candidateUrl = job.optString("candidateApplicationUrl", "").trim();
        if ("UNVERIFIED".equals(candidateStatus)
            && SharedApplicationLinkParser.isSafeExternalHttpsUrl(candidateUrl)) {
            panel.addView(txt("Possible Apply link found in shared content · NOT VERIFIED", 12, true));
            String candidateLabel = job.optString("candidateApplicationLabel", "Apply link");
            TextView candidateLinkText = txt(candidateLabel + " · " + candidateUrl, 12, false);
            candidateLinkText.setTextIsSelectable(true);
            panel.addView(candidateLinkText);
            panel.addView(btn("Open unverified link to inspect", () ->
                openUnverifiedApplicationCandidate(candidateUrl)));
        } else if ("AMBIGUOUS".equals(candidateStatus)) {
            panel.addView(txt("Multiple possible Apply links were found in the shared content. CareerPilot did not choose one; verify the employer route manually.",
                12, false));
        }
        panel.addView(txt(hasResume ? "Resume available · " + resumeName
            : "Resume missing · import a PDF before applying", 12, hasResume));
        if (!missing.isEmpty()) {
            panel.addView(txt("Information to complete · " + join(missing), 12, false));
        }

        LinkedHashMap<String,EditText> editors = new LinkedHashMap<>();
        addDraftField(panel, editors, fields, "fullName", "Full name", false);
        addDraftField(panel, editors, fields, "email", "Email address", false);
        addDraftField(panel, editors, fields, "phone", "Mobile number", false);
        addDraftField(panel, editors, fields, "experience", "Experience (years)", false);
        addDraftField(panel, editors, fields, "preferredLocation", "Preferred location", false);
        addDraftField(panel, editors, fields, "currentCtc", "Current CTC (LPA)", false);
        addDraftField(panel, editors, fields, "expectedCtc", "Expected CTC (LPA)", false);
        addDraftField(panel, editors, fields, "noticePeriod", "Notice period (days)", false);
        addDraftField(panel, editors, fields, "skills", "Skills", true);
        addDraftField(panel, editors, fields, "relevantSkills", "Job-related terms found in both documents (review and edit)", true);
        addDraftField(panel, editors, fields, "applicationUrl",
            "Employer application URL (inspect suggested link before confirming it)", false);

        String initialEmployerUrl = fields.get("applicationUrl") == null
            ? "" : fields.get("applicationUrl").trim();
        CheckBox routeVerification = new CheckBox(this);
        routeVerification.setText("I checked that this is the official employer application page");
        routeVerification.setTextSize(12);
        routeVerification.setTextColor(INK);
        routeVerification.setChecked(ApplicationRoutePolicy.mayUseEmployerRoute(
            initialEmployerUrl, "USER_VERIFIED_EMPLOYER_URL".equals(job.optString("applicationRouteSource"))));
        EditText employerUrlEditor = editors.get("applicationUrl");
        CheckBox publicAtsLookupConsent = new CheckBox(this);
        publicAtsLookupConsent.setText("Allow public Greenhouse / Lever / Ashby / SmartRecruiters job-detail lookup for this verified URL");
        publicAtsLookupConsent.setTextSize(12);
        publicAtsLookupConsent.setTextColor(INK);
        publicAtsLookupConsent.setChecked(false);
        publicAtsLookupConsent.setEnabled(false);
        Runnable updatePublicAtsConsent = () -> {
            String currentUrl = employerUrlEditor == null ? "" : employerUrlEditor.getText().toString().trim();
            boolean enabled = routeVerification.isChecked() && PublicAtsUrlPolicy.isSupported(currentUrl);
            publicAtsLookupConsent.setEnabled(enabled);
            if (!enabled) publicAtsLookupConsent.setChecked(false);
        };
        routeVerification.setOnCheckedChangeListener((button, checked) -> updatePublicAtsConsent.run());
        if (employerUrlEditor != null) {
            employerUrlEditor.addTextChangedListener(new android.text.TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                    if (!s.toString().trim().equals(initialEmployerUrl)) routeVerification.setChecked(false);
                    updatePublicAtsConsent.run();
                }
                @Override public void afterTextChanged(android.text.Editable s) { }
            });
        }
        updatePublicAtsConsent.run();
        panel.addView(routeVerification);
        panel.addView(txt("If you do not confirm this URL, CareerPilot keeps the original job listing as the application route.",
            11, false));
        panel.addView(txt("Public ATS lookup uses only the verified job URL and your configured CareerPilot backend. Your resume and profile are not sent for this lookup. Only published Greenhouse, Lever, Ashby and SmartRecruiters postings are supported.",
            11, false));
        panel.addView(publicAtsLookupConsent);
        JSONArray atsQuestions = job.optJSONArray("atsQuestions");
        addPublicAtsQuestionDraftEditor(panel, atsQuestions, fields, editors);
        int atsQuestionCount = job.optInt("atsQuestionCount", 0);
        if ((atsQuestions == null || atsQuestions.length() == 0) && atsQuestionCount > 0) {
            panel.addView(txt("The Greenhouse public API lists " + atsQuestionCount
                + " employer-defined questions. CareerPilot will not invent answers; review them on the employer site.", 12, false));
        }
        String atsApplyCandidate = job.optString("atsApplyUrlCandidate", "").trim();
        if ("UNVERIFIED".equals(job.optString("atsApplyUrlStatus", ""))
            && SharedApplicationLinkParser.isSafeExternalHttpsUrl(atsApplyCandidate)) {
            panel.addView(txt("Possible application URL returned by the public ATS API · NOT VERIFIED", 12, true));
            panel.addView(txt(atsApplyCandidate, 12, false));
            panel.addView(btn("Open unverified ATS application URL", () ->
                openUnverifiedApplicationCandidate(atsApplyCandidate)));
        }
        String resolutionStatus = job.optString("jobResolutionStatus", "");
        if (!resolutionStatus.isEmpty()) {
            panel.addView(txt("Public ATS lookup · " + resolutionStatus.toUpperCase(Locale.ROOT)
                + " · " + job.optString("jobResolutionMessage", ""), 12, false));
        }

        EditText letter = multilineField("Cover letter", 5);
        letter.setText(reusePrevious
            ? previousDraft.optString("coverLetter", ApplicationDraftBuilder.coverLetter(fields, hasResume))
            : ApplicationDraftBuilder.coverLetter(fields, hasResume));
        addDialogField(panel, "Editable cover letter · based on saved facts and job-related terms from both documents", letter);
        panel.addView(txt("This is a local draft. CareerPilot does not fill or submit website forms. Review the employer's form and submit directly on its official site. No passwords, cookies, CAPTCHA or OTP are collected.", 12, false));

        new AlertDialog.Builder(this).setTitle("Review application draft").setView(scroll)
            .setNegativeButton("Cancel", null)
            .setNeutralButton("Save draft", (dialog, which) ->
                saveApplicationDraft(job, fields, editors, letter, false, hasResume,
                    routeVerification.isChecked(), publicAtsLookupConsent.isChecked()))
            .setPositiveButton("Save & open route", (dialog, which) ->
                saveApplicationDraft(job, fields, editors, letter, true, hasResume,
                    routeVerification.isChecked(), publicAtsLookupConsent.isChecked()))
            .show();
    }

    private void saveApplicationDraft(JSONObject job, Map<String,String> baseFields,
                                      Map<String,EditText> editors, EditText letter,
                                      boolean openAfter, boolean hasResume, boolean employerRouteVerified,
                                      boolean publicAtsLookupConsent) {
        try {
            LinkedHashMap<String,String> finalFields = new LinkedHashMap<>(baseFields);
            for (Map.Entry<String,EditText> entry : editors.entrySet()) {
                finalFields.put(entry.getKey(), entry.getValue().getText().toString().trim());
            }
            String employerUrl = finalFields.get("applicationUrl") == null
                ? "" : finalFields.get("applicationUrl").trim();
            if (!employerUrl.isEmpty()
                && !ApplicationRoutePolicy.mayUseEmployerRoute(employerUrl, employerRouteVerified)) {
                toast(employerRouteVerified
                    ? "The employer URL must be a safe HTTPS address on a public domain."
                    : "Confirm that you verified this is the official employer application page.");
                return;
            }
            job.put("applicationUrl", employerUrl);
            job.put("applicationRouteSource", employerUrl.isEmpty()
                ? "ORIGINAL_LISTING" : "USER_VERIFIED_EMPLOYER_URL");
            if (employerUrl.isEmpty()) job.remove("applicationRouteVerifiedAt");
            else job.put("applicationRouteVerifiedAt", System.currentTimeMillis());

            String coverLetter = letter.getText().toString().trim();
            String fingerprint = ApplicationDraftBuilder.fingerprint("record:" + ensureJobRecordId(job), finalFields, coverLetter);
            JSONObject serializedFields = new JSONObject();
            for (Map.Entry<String,String> entry : finalFields.entrySet()) {
                serializedFields.put(entry.getKey(), entry.getValue());
            }
            JSONObject draft = new JSONObject();
            draft.put("fields", serializedFields);
            draft.put("coverLetter", coverLetter);
            draft.put("resumeName", hasResume ? resumeName : "");
            draft.put("savedAt", System.currentTimeMillis());
            draft.put("fingerprint", fingerprint);
            draft.put("routeSource", job.optString("applicationRouteSource", "ORIGINAL_LISTING"));
            draft.put("routeVerified", !employerUrl.isEmpty() && employerRouteVerified);

            job.put("applicationDraft", draft);
            job.put("applicationFingerprint", fingerprint);
            List<String> missing = ApplicationDraftBuilder.missingRequiredFields(finalFields, hasResume);
            missing.addAll(PublicAtsQuestionDraft.missingRequiredAnswers(
                parsePublicAtsQuestions(job.optJSONArray("atsQuestions")), finalFields));
            job.put("applicationStatus", missing.isEmpty() ? "READY_FOR_REVIEW" : "NEEDS_INFORMATION");
            job.remove("applicationError");

            JSONObject savedJob = null;
            String key = ensureJobRecordId(job);
            for (JSONObject existing : saved) {
                if (JobRecordSyncPolicy.isSameRecord(key,ensureJobRecordId(existing))) {
                    savedJob = existing;
                    break;
                }
            }
            if (savedJob == null) {
                savedJob = new JSONObject(job.toString());
                savedJob.put("status", "Saved");
                saved.add(0, savedJob);
            } else if (savedJob != job) {
                savedJob.put("applicationUrl", employerUrl);
                savedJob.put("applicationRouteSource", job.optString("applicationRouteSource", "ORIGINAL_LISTING"));
                if (job.has("applicationRouteVerifiedAt"))
                    savedJob.put("applicationRouteVerifiedAt", job.optLong("applicationRouteVerifiedAt"));
                else savedJob.remove("applicationRouteVerifiedAt");
                savedJob.put("applicationDraft", new JSONObject(draft.toString()));
                savedJob.put("applicationFingerprint", fingerprint);
                savedJob.put("applicationStatus", missing.isEmpty() ? "READY_FOR_REVIEW" : "NEEDS_INFORMATION");
                savedJob.remove("applicationError");
            }

            persist();
            persistImportedJobs();
            show("Applications");
            toast(missing.isEmpty()
                ? "Application draft saved for review. No application was submitted."
                : "Draft saved. Complete these details before applying: " + join(missing));
            if (employerRouteVerified && publicAtsLookupConsent
                && PublicAtsUrlPolicy.isSupported(employerUrl)) {
                resolvePublicAtsDetails(savedJob, employerUrl);
            }
            if (openAfter) openApplicationListing(savedJob);
        } catch (Exception error) {
            toast("Could not save the application draft. Your existing job record was kept.");
        }
    }

    private void resolvePublicAtsDetails(JSONObject job, String verifiedUrl) {
        if (job == null || !PublicAtsUrlPolicy.isSupported(verifiedUrl)
            || !ApplicationRoutePolicy.mayUseEmployerRoute(verifiedUrl, true)) return;
        if ("FETCHING".equals(job.optString("jobResolutionStatus", ""))
            && verifiedUrl.trim().equals(job.optString("jobResolutionUrl", ""))) {
            toast("Public ATS lookup is already running for this job.");
            return;
        }
        String base = ApplicationRoutePolicy.normalizeBackendBaseUrl(prefs.getString("aiBackendUrl", ""));
        if (!ApplicationRoutePolicy.isSafeBackendBaseUrl(base)) {
            toast("Configure a valid HTTPS CareerPilot backend in Profile before public ATS lookup.");
            show("Profile");
            return;
        }
        String accessToken = aiToken == null ? "" : aiToken;
        if (accessToken.length() < 32) {
            toast("Set your CareerPilot backend access token in Profile before public ATS lookup.");
            show("Profile");
            return;
        }
        final String requestUrl = verifiedUrl.trim();
        final String requestBase = base;
        final String requestToken = accessToken;
        try {
            if (!requestUrl.equals(job.optString("jobResolutionUrl", ""))) {
                job.remove("atsQuestions");
                job.put("atsQuestionCount", 0);
                job.remove("atsApplyUrlCandidate");
                job.remove("atsApplyUrlStatus");
            }
            job.put("jobResolutionStatus", "FETCHING");
            job.put("jobResolutionMessage", "Requesting published job details from the official ATS public API.");
            job.put("jobResolutionUrl", requestUrl);
            persist();
            persistImportedJobs();
            setStatus("Fetching public job details…", BRAND);
            worker.execute(() -> {
                HttpURLConnection connection = null;
                try {
                    URL endpoint = new URL(requestBase + "/api/v1/jobs/resolve");
                    connection = (HttpURLConnection) endpoint.openConnection();
                    connection.setInstanceFollowRedirects(false);
                    connection.setRequestMethod("POST");
                    connection.setConnectTimeout(8000);
                    connection.setReadTimeout(12000);
                    connection.setDoOutput(true);
                    connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                    connection.setRequestProperty("Accept", "application/json");
                    connection.setRequestProperty("Authorization", "Bearer " + requestToken);
                    byte[] payload = new JSONObject().put("url", requestUrl).toString()
                        .getBytes(java.nio.charset.StandardCharsets.UTF_8);
                    try (OutputStream output = connection.getOutputStream()) { output.write(payload); }
                    int code = connection.getResponseCode();
                    if (code < 200 || code >= 300) {
                        throw new IOException(publicAtsHttpError(code));
                    }
                    String responseBody;
                    try (InputStream input = connection.getInputStream()) {
                        responseBody = BoundedHttpResponseReader.readUtf8(input, 262144);
                    }
                    JSONObject response = new JSONObject(responseBody);
                    runOnUiThread(() -> finishPublicAtsDetails(job, requestUrl, requestBase,
                        requestToken, response, ""));
                } catch (Exception error) {
                    String message = error instanceof IOException
                        ? error.getMessage() : "Could not reach the public ATS resolver. Retry later.";
                    if (message == null || message.isEmpty()) message = "Could not retrieve public ATS details. Retry later.";
                    final String safeMessage = message;
                    runOnUiThread(() -> finishPublicAtsDetails(job, requestUrl, requestBase,
                        requestToken, null, safeMessage));
                } finally {
                    if (connection != null) connection.disconnect();
                }
            });
        } catch (Exception error) {
            try {
                job.put("jobResolutionStatus", "unavailable");
                job.put("jobResolutionMessage", "Could not queue the public ATS lookup.");
            } catch (Exception ignored) { }
            persist();
            persistImportedJobs();
            toast("Could not start the public ATS lookup. You can retry by saving the verified route again.");
        }
    }

    private String publicAtsHttpError(int code) {
        if (code == 401) return "CareerPilot backend rejected the access token. Update it in Profile.";
        if (code == 503) return "CareerPilot backend token is not configured. Check the Render environment.";
        if (code == 404) return "The public ATS resolver endpoint is not deployed on this backend yet. Update the backend after the CareerPilot release.";
        if (code == 429) return "The public ATS rate limit was reached. Retry later.";
        return "The public ATS resolver is temporarily unavailable (HTTP " + code + ").";
    }

    private void finishPublicAtsDetails(JSONObject job, String requestedUrl, String requestBase,
                                        String requestToken, JSONObject response, String error) {
        try {
        if (!requestToken.equals(aiToken)
            || !requestBase.equals(ApplicationRoutePolicy.normalizeBackendBaseUrl(prefs.getString("aiBackendUrl", "")))) {
            toast("Public ATS result was discarded because the backend configuration changed.");
            return;
        }
        if (job == null || (!saved.contains(job) && !results.contains(job))) {
            toast("The job was removed before public ATS lookup completed. No details were saved.");
            return;
        }
        if (!requestedUrl.equals(job.optString("applicationUrl", "").trim())
            || !requestedUrl.equals(job.optString("jobResolutionUrl", ""))
            || !"USER_VERIFIED_EMPLOYER_URL".equals(job.optString("applicationRouteSource"))) {
            job.put("jobResolutionStatus", "REVIEW_REQUIRED");
            job.put("jobResolutionMessage", "The verified employer route changed during lookup. Review it before retrying.");
            persist();
            persistImportedJobs();
            toast("Employer route changed. The public ATS result was not applied.");
            return;
        }
        if (error != null && !error.isEmpty()) {
            job.put("jobResolutionStatus", "unavailable");
            job.put("jobResolutionMessage", error);
            persist();
            persistImportedJobs();
            setStatus(error, 0xffb45309);
            toast(error);
            show(currentTab);
            return;
        }
        if (response == null || !requestedUrl.equals(response.optString("originalUrl", ""))) {
            job.put("jobResolutionStatus", "unavailable");
            job.put("jobResolutionMessage", "The resolver response did not match the verified URL.");
            persist();
            persistImportedJobs();
            toast("Public ATS response did not match the verified job URL.");
            return;
        }

        String resolutionStatus = response.optString("status", "unavailable");
        String provider = response.optString("provider", "");
        String message = response.optString("message", "Public ATS lookup completed.");
        if (!"complete".equals(resolutionStatus) && !"partial".equals(resolutionStatus)) {
            job.put("jobResolutionStatus", resolutionStatus);
            job.put("jobResolutionProvider", provider);
            job.put("jobResolutionMessage", message);
            job.put("jobResolutionAt", System.currentTimeMillis());
            syncJobResolutionMetadata(job, ensureJobRecordId(job));
            persist();
            persistImportedJobs();
            toast(message);
            show(currentTab);
            return;
        }

        String previousKey = ensureJobRecordId(job);
        boolean changed = false;
        String title = response.optString("title", "").trim();
        if (!title.isEmpty() && (job.optString("title", "").trim().isEmpty()
            || "Job opening".equalsIgnoreCase(job.optString("title", "").trim()))) {
            job.put("title", title);
            changed = true;
        }
        String company = response.optString("company", "").trim();
        if (!company.isEmpty() && (job.optString("company", "").trim().isEmpty()
            || "Company not provided".equalsIgnoreCase(job.optString("company", "").trim()))) {
            job.put("company", company);
            changed = true;
        }
        String location = response.optString("location", "").trim();
        if (!location.isEmpty() && (job.optString("location", "").trim().isEmpty()
            || "Not provided".equalsIgnoreCase(job.optString("location", "").trim()))) {
            job.put("location", location);
            changed = true;
        }
        String description = response.optString("description", "").trim();
        String existingDescription = job.optString("description", "").trim();
        if (!description.isEmpty() && description.length() > existingDescription.length()) {
            job.put("description", description);
            if (job.optString("skills", "").length() <= existingDescription.length()) {
                job.put("skills", description);
            }
            changed = true;
        }
        String applyCandidate = response.optString("applyUrlCandidate", "").trim();
        if (SharedApplicationLinkParser.isSafeExternalHttpsUrl(applyCandidate)
            && !applyCandidate.equals(requestedUrl)) {
            job.put("atsApplyUrlCandidate", applyCandidate);
            job.put("atsApplyUrlStatus", "UNVERIFIED");
        }
        JSONArray questions = response.optJSONArray("questions");
        JSONArray questionSnapshot = new JSONArray();
        if (questions != null) {
            for (int i = 0; i < Math.min(questions.length(), PublicAtsQuestionPreview.MAX_QUESTIONS); i++) {
                JSONObject question = questions.optJSONObject(i);
                if (question != null) questionSnapshot.put(question);
            }
        }
        String oldQuestionSnapshot = publicAtsQuestionSchemaFingerprint(job.optJSONArray("atsQuestions"));
        boolean questionSchemaChanged = !oldQuestionSnapshot.equals(
            publicAtsQuestionSchemaFingerprint(questionSnapshot));
        job.put("atsQuestions", questionSnapshot);
        job.put("atsQuestionCount", questionSnapshot.length());
        job.put("jobResolutionStatus", resolutionStatus);
        job.put("jobResolutionProvider", provider);
        job.put("jobResolutionMessage", message);
        job.put("jobResolutionUrl", requestedUrl);
        job.put("jobResolutionAt", System.currentTimeMillis());
        if (changed || questionSchemaChanged) invalidateApplicationDraft(job);
        if (changed) {
            invalidateAiMatch(job);
            syncEditedJobCopies(job, previousKey);
        } else {
            syncJobResolutionMetadata(job, ensureJobRecordId(job));
        }
        persist();
        persistImportedJobs();
        setStatus("Public ATS details " + resolutionStatus + " · " + provider, 0xff18794e);
        toast(changed
            ? "Public ATS details added. Review the updated job and run AI Match again."
            : "Public ATS lookup completed. Existing job details were already as complete or more complete.");
        show(currentTab);
        } catch (Exception saveError) {
            toast("Public ATS details could not be saved. The original job data was preserved.");
        }
    }


    private List<PublicAtsQuestionPreview.Question> parsePublicAtsQuestions(JSONArray questions) {
        List<PublicAtsQuestionPreview.Question> parsed = new ArrayList<>();
        if (questions == null) return parsed;
        int questionLimit = Math.min(questions.length(), PublicAtsQuestionPreview.MAX_QUESTIONS);
        for (int i = 0; i < questionLimit; i++) {
            JSONObject question = questions.optJSONObject(i);
            if (question == null) continue;
            String label = question.optString("label", "").trim();
            if (label.isEmpty()) continue;
            List<PublicAtsQuestionPreview.Field> fields = new ArrayList<>();
            JSONArray fieldArray = question.optJSONArray("fields");
            if (fieldArray != null) {
                int fieldLimit = Math.min(fieldArray.length(), PublicAtsQuestionPreview.MAX_FIELDS_PER_QUESTION);
                for (int j = 0; j < fieldLimit; j++) {
                    JSONObject field = fieldArray.optJSONObject(j);
                    if (field == null) continue;
                    String name = field.optString("name", "").trim();
                    String type = field.optString("type", "").trim();
                    List<String> options = new ArrayList<>();
                    JSONArray values = field.optJSONArray("options");
                    if (values != null) {
                        int optionLimit = Math.min(values.length(), PublicAtsQuestionPreview.MAX_OPTIONS_PER_FIELD);
                        for (int k = 0; k < optionLimit; k++) {
                            String option = values.optString(k, "").trim();
                            if (!option.isEmpty()) options.add(option);
                        }
                    }
                    fields.add(new PublicAtsQuestionPreview.Field(name, type, options));
                }
            }
            parsed.add(new PublicAtsQuestionPreview.Question(label,
                question.optBoolean("required", false), fields));
        }
        return parsed;
    }

    private void addPublicAtsQuestionDraftEditor(LinearLayout panel, JSONArray questions,
                                                  Map<String,String> profileFields,
                                                  Map<String,EditText> editors) {
        List<PublicAtsQuestionPreview.Question> parsed = parsePublicAtsQuestions(questions);
        if (panel == null || parsed.isEmpty()) return;

        LinearLayout section = new LinearLayout(this);
        section.setOrientation(1);
        section.setPadding(dp(14), dp(14), dp(14), dp(10));
        section.setBackground(shape(SURFACE, 16));
        section.setElevation(dp(1));
        LinearLayout.LayoutParams sectionParams = new LinearLayout.LayoutParams(-1, -2);
        sectionParams.topMargin = dp(8);
        sectionParams.bottomMargin = dp(10);
        panel.addView(section, sectionParams);

        TextView sectionTitle = txt("Employer questions · local draft", 14, true);
        if (Build.VERSION.SDK_INT >= 28) sectionTitle.setAccessibilityHeading(true);
        section.addView(sectionTitle);
        section.addView(txt(
            "Only exact contact fields can be suggested from your profile. You choose any listed single- or multiple-choice answers yourself. Unsupported and file-upload fields stay on the employer site; nothing is sent by CareerPilot.",
            11, false));

        for (int i = 0; i < parsed.size(); i++) {
            PublicAtsQuestionPreview.Question question = parsed.get(i);
            LinearLayout questionCard = new LinearLayout(this);
            questionCard.setOrientation(1);
            questionCard.setPadding(dp(12), dp(10), dp(12), dp(8));
            questionCard.setBackground(shape(0xfff7f9ff, 12));
            LinearLayout.LayoutParams questionParams = new LinearLayout.LayoutParams(-1, -2);
            questionParams.topMargin = dp(8);
            section.addView(questionCard, questionParams);

            TextView questionTitle = txt(question.label
                + (question.required ? " · Required" : " · Optional"), 13, true);
            if (Build.VERSION.SDK_INT >= 28) questionTitle.setAccessibilityHeading(true);
            questionCard.addView(questionTitle);

            if (question.fields == null || question.fields.isEmpty()) {
                questionCard.addView(txt(
                    "No public field schema is available. Complete this question directly on the employer site.",
                    11, false));
                continue;
            }

            int fieldLimit = Math.min(question.fields.size(), PublicAtsQuestionPreview.MAX_FIELDS_PER_QUESTION);
            for (int j = 0; j < fieldLimit; j++) {
                PublicAtsQuestionPreview.Field fieldSchema = question.fields.get(j);
                if (fieldSchema == null) continue;
                String type = fieldSchema.type == null ? "" : fieldSchema.type.trim();
                String fieldName = fieldSchema.name == null || fieldSchema.name.trim().isEmpty()
                    ? "Answer " + (j + 1) : fieldSchema.name.trim().replace('_', ' ');
                if (fieldName.length() > 100) fieldName = fieldName.substring(0, 100);
                String key = PublicAtsQuestionDraft.answerKey(i, j);
                String savedAnswer = profileFields == null ? "" : profileFields.get(key);

                if (PublicAtsQuestionDraft.supportsChoiceAnswer(type)) {
                    List<String> options = PublicAtsQuestionDraft.cleanOptions(fieldSchema.options);
                    if (options.isEmpty()) {
                        questionCard.addView(txt(fieldName
                            + " · No usable public choices; complete this field on the employer site.", 11, false));
                        continue;
                    }
                    boolean multiSelect = PublicAtsQuestionDraft.supportsMultiChoiceAnswer(type);
                    EditText storedAnswer = new EditText(this);
                    storedAnswer.setVisibility(android.view.View.GONE);
                    List<String> selected = PublicAtsQuestionDraft.decodeSelection(savedAnswer, options, multiSelect);
                    storedAnswer.setText(PublicAtsQuestionDraft.encodeSelection(selected, options, multiSelect));
                    editors.put(key, storedAnswer);

                    TextView fieldTitle = txt(fieldName
                        + (multiSelect ? " · Select all that apply" : " · Select one"), 12, true);
                    questionCard.addView(fieldTitle);

                    if (!multiSelect) {
                        RadioGroup choices = new RadioGroup(this);
                        choices.setOrientation(RadioGroup.VERTICAL);
                        for (String option : options) {
                            RadioButton choice = new RadioButton(this);
                            choice.setId(android.view.View.generateViewId());
                            choice.setTag(option);
                            choice.setText(option);
                            choice.setTextSize(13);
                            choice.setTextColor(INK);
                            choices.addView(choice);
                            if (selected.contains(option)) choice.setChecked(true);
                        }
                        choices.setOnCheckedChangeListener((group, checkedId) -> {
                            RadioButton checked = group.findViewById(checkedId);
                            Object tag = checked == null ? null : checked.getTag();
                            List<String> chosen = tag == null
                                ? Collections.emptyList() : Collections.singletonList(String.valueOf(tag));
                            storedAnswer.setText(PublicAtsQuestionDraft.encodeSelection(chosen, options, false));
                        });
                        questionCard.addView(choices);
                    } else {
                        LinearLayout choices = new LinearLayout(this);
                        choices.setOrientation(LinearLayout.VERTICAL);
                        List<CheckBox> boxes = new ArrayList<>();
                        for (String option : options) {
                            CheckBox choice = new CheckBox(this);
                            choice.setText(option);
                            choice.setTextSize(13);
                            choice.setTextColor(INK);
                            choice.setChecked(selected.contains(option));
                            boxes.add(choice);
                            choices.addView(choice);
                        }
                        Runnable saveChoices = () -> {
                            List<String> chosen = new ArrayList<>();
                            for (int k = 0; k < boxes.size(); k++) {
                                if (boxes.get(k).isChecked()) chosen.add(options.get(k));
                            }
                            storedAnswer.setText(PublicAtsQuestionDraft.encodeSelection(chosen, options, true));
                        };
                        for (CheckBox choice : boxes) choice.setOnCheckedChangeListener((button, checked) -> saveChoices.run());
                        questionCard.addView(choices);
                    }
                    continue;
                }

                if (!PublicAtsQuestionDraft.supportsEditableAnswer(type)) {
                    questionCard.addView(txt(fieldName + " · Complete directly on the employer site.", 11, false));
                    continue;
                }

                String suggested = PublicAtsQuestionDraft.suggestedAnswer(fieldSchema.name, type, profileFields);
                String initial = savedAnswer == null || savedAnswer.trim().isEmpty() ? suggested : savedAnswer;
                boolean multiline = "input_textarea".equalsIgnoreCase(type) || "textarea".equalsIgnoreCase(type);
                EditText answer = multiline ? multilineField("Enter your answer", 3) : field("Enter your answer");
                if ("input_email".equalsIgnoreCase(type)) {
                    answer.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                        | android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
                } else if ("input_phone".equalsIgnoreCase(type)) {
                    answer.setInputType(android.text.InputType.TYPE_CLASS_PHONE);
                } else if (!multiline) {
                    answer.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                        | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
                }
                answer.setFilters(new android.text.InputFilter[] {
                    new android.text.InputFilter.LengthFilter(2000)
                });
                answer.setText(initial == null ? "" : initial);
                editors.put(key, answer);
                addDialogField(questionCard, fieldName, answer);
                if (!suggested.isEmpty() && (savedAnswer == null || savedAnswer.trim().isEmpty())) {
                    questionCard.addView(txt(
                        "Suggested from your saved contact profile · review before use", 10, false));
                }
            }
            if (question.fields.size() > fieldLimit) {
                questionCard.addView(txt("Additional fields must be completed on the employer site.", 11, false));
            }
        }
    }

    private String publicAtsQuestionSnapshot(JSONObject job) {
        JSONArray questions = job == null ? null : job.optJSONArray("atsQuestions");
        return publicAtsQuestionSchemaFingerprint(questions);
    }

    private String publicAtsQuestionSchemaFingerprint(JSONArray questions) {
        return PublicAtsQuestionDraft.schemaFingerprint(parsePublicAtsQuestions(questions));
    }

    private void copyPublicAtsMetadata(JSONObject source, JSONObject target) {
        String[] keys = {"jobResolutionStatus", "jobResolutionProvider", "jobResolutionMessage",
            "jobResolutionUrl", "jobResolutionAt", "atsQuestionCount", "atsQuestions",
            "atsApplyUrlCandidate", "atsApplyUrlStatus"};
        for (String key : keys) {
            try {
                if (source.has(key)) {
                    Object value = source.opt(key);
                    if ("atsQuestions".equals(key) && value instanceof JSONArray) {
                        value = new JSONArray(value.toString());
                    }
                    target.put(key, value);
                } else target.remove(key);
            } catch (Exception ignored) { }
        }
    }

    private void syncJobResolutionMetadata(JSONObject source, String recordId) {
        if (source == null || recordId == null || recordId.isEmpty()) return;
        for (JSONObject existing : saved) {
            syncJobResolutionMetadataTo(source, existing, recordId);
        }
        for (JSONObject existing : results) {
            syncJobResolutionMetadataTo(source, existing, recordId);
        }
    }

    private void syncJobResolutionMetadataTo(JSONObject source, JSONObject existing, String recordId) {
        if (existing == null || existing == source || !JobRecordSyncPolicy.isSameRecord(recordId,ensureJobRecordId(existing))) return;
        String previousQuestions = publicAtsQuestionSnapshot(existing);
        copyPublicAtsMetadata(source, existing);
        if (!previousQuestions.equals(publicAtsQuestionSnapshot(existing))) {
            invalidateApplicationDraft(existing);
        }
    }

    private void openApplicationListing(JSONObject job) {
        String employerUrl = job.optString("applicationUrl", "").trim();
        String listingUrl = job.optString("url", "").trim();
        String target = ApplicationHandoffPolicy.target(
            employerUrl, listingUrl,
            "USER_VERIFIED_EMPLOYER_URL".equals(job.optString("applicationRouteSource")));
        if (!validHttpsUrl(target)) {
            updateApplicationStatus(job, "OPEN_FAILED", "No valid HTTPS application route is saved.");
            toast("No valid HTTPS application route is saved. Review the listing URL.");
            return;
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(target)));
            updateApplicationStatus(job, ApplicationHandoffPolicy.ROUTE_OPENED, "");
            toast("Application route opened. CareerPilot has not submitted an application.");
        } catch (Exception error) {
            updateApplicationStatus(job, ApplicationHandoffPolicy.OPEN_FAILED, "No browser or app could open the saved HTTPS route.");
            toast("Could not open the application route. You can retry from the job card.");
        }
    }

    private void openUnverifiedApplicationCandidate(String candidateUrl) {
        if (!SharedApplicationLinkParser.isSafeExternalHttpsUrl(candidateUrl)) {
            toast("This shared link is not a safe HTTPS application candidate.");
            return;
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(candidateUrl)));
            toast("Opened an unverified link for inspection. Check the employer domain before using it. No application was submitted.");
        } catch (Exception error) {
            toast("Could not open the candidate link. You can inspect the URL manually.");
        }
    }

    private void updateApplicationStatus(JSONObject job, String status, String error) {
        String key = ensureJobRecordId(job);
        try {
            job.put("applicationStatus", status);
            job.put("applicationError", error == null ? "" : error);
            for (JSONObject existing : saved) {
                if (existing != job && JobRecordSyncPolicy.isSameRecord(key,ensureJobRecordId(existing))) {
                    existing.put("applicationStatus", status);
                    existing.put("applicationError", error == null ? "" : error);
                }
            }
            for (JSONObject existing : results) {
                if (existing != job && JobRecordSyncPolicy.isSameRecord(key,ensureJobRecordId(existing))) {
                    existing.put("applicationStatus", status);
                    existing.put("applicationError", error == null ? "" : error);
                }
            }
        } catch (Exception ignored) { }
        persist();
        persistImportedJobs();
    }

    private void invalidateApplicationDraft(JSONObject job) {
        if (job == null || job.optJSONObject("applicationDraft") == null) return;
        try {
            job.put("applicationStatus", "REVIEW_REQUIRED");
            job.remove("applicationFingerprint");
        } catch (Exception ignored) { }
    }

    private void invalidateAllApplicationDrafts() {
        for (JSONObject job : saved) invalidateApplicationDraft(job);
        for (JSONObject job : results) invalidateApplicationDraft(job);
        persist();
        persistImportedJobs();
    }

    private void invalidateAiMatch(JSONObject job) {
        if (job == null) return;
        job.remove("aiScore");
        job.remove("aiRecommended");
        job.remove("aiSummary");
        job.remove("aiMatchedSkills");
        job.remove("aiMissingSkills");
        job.remove("aiReasons");
        job.remove("aiResumeImprovements");
    }

    private void invalidateAllAiMatches() {
        for (JSONObject job : saved) invalidateAiMatch(job);
        for (JSONObject job : results) invalidateAiMatch(job);
        persist();
        persistImportedJobs();
    }

    private void applyAiMatchFields(JSONObject target, JSONObject response,
                                    int score, boolean recommended) throws JSONException {
        target.put("aiScore", score);
        target.put("aiRecommended", recommended);
        target.put("aiSummary", response.optString("summary", ""));
        target.put("aiMatchedSkills", response.optJSONArray("matchedSkills") == null
            ? "[]" : response.optJSONArray("matchedSkills").toString());
        target.put("aiMissingSkills", response.optJSONArray("missingSkills") == null
            ? "[]" : response.optJSONArray("missingSkills").toString());
        target.put("aiReasons", response.optJSONArray("reasons") == null
            ? "[]" : response.optJSONArray("reasons").toString());
        target.put("aiResumeImprovements", response.optJSONArray("resumeImprovements") == null
            ? "[]" : response.optJSONArray("resumeImprovements").toString());
    }

    private void syncAiMatchResultCopies(JSONObject source, JSONObject response,
                                         int score, boolean recommended) {
        String key = ensureJobRecordId(source);
        if (key.isEmpty()) return;
        syncAiMatchResultCopiesIn(saved, source, key, response, score, recommended);
        syncAiMatchResultCopiesIn(results, source, key, response, score, recommended);
    }

    private void syncAiMatchResultCopiesIn(List<JSONObject> collection, JSONObject source,
                                           String key, JSONObject response,
                                           int score, boolean recommended) {
        for (JSONObject existing : collection) {
            if (existing == source || !JobRecordSyncPolicy.isSameRecord(key,ensureJobRecordId(existing))) continue;
            try {
                applyAiMatchFields(existing, response, score, recommended);
            } catch (Exception ignored) { }
        }
    }

    private void removeNonRecommendedImportedCopies(JSONObject source) {
        String key = ensureJobRecordId(source);
        Iterator<JSONObject> iterator = results.iterator();
        while (iterator.hasNext()) {
            JSONObject existing = iterator.next();
            if (existing == source || JobRecordSyncPolicy.isSameRecord(key,ensureJobRecordId(existing))) {
                iterator.remove();
            }
        }
    }

    void requestAiMatch(JSONObject job){
        if(busy){toast("An AI match is already running.");return;}
        if(!ensureTargetProfileForJob(job,false,()->requestAiMatch(job)))return;
        String base=ApplicationRoutePolicy.normalizeBackendBaseUrl(prefs.getString("aiBackendUrl",""));
        if(base.isEmpty()){toast("Set your deployed matching backend URL in Profile first.");show("Profile");return;}
        if(!ApplicationRoutePolicy.isSafeBackendBaseUrl(base)){
            toast("Enter a public HTTPS backend URL without credentials, query parameters or a fragment in Profile.");
            show("Profile");return;
        }
        if(resumeText.trim().isEmpty()){toast("Import a text-based PDF resume before AI matching.");show("Resume");return;}
        String availableDescription=job.optString("description","").trim();
        if(availableDescription.isEmpty())availableDescription=job.optString("skills","").trim();
        if(!MatchEligibility.hasSufficientJobDescription(availableDescription)){toast("Only a short job preview is available. Paste the full responsibilities and requirements before AI matching.");editImportedJob(job);return;}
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
                boolean tokenChanged=!entered.equals(aiToken);
                aiToken=entered;securePrefs.edit().putString("backendAccessToken",entered).apply();
                if(tokenChanged)invalidateAllAiMatches();
                confirmAiSend(job);
            }).show();
        }else confirmAiSend(job);
    }
    void confirmAiSend(JSONObject job){
        new AlertDialog.Builder(this).setTitle("Send resume for matching?")
            .setMessage("CareerPilot will send your extracted resume text, selected job preferences and available job details to your configured backend. The backend uses a locally hosted MiniLM model; this data is not sent to OpenAI. The original listing URL stays on this phone. Verify the job description before continuing.")
            .setNegativeButton("Cancel",null).setPositiveButton("Send and match",(d,w)->runAiMatch(job)).show();
    }
    private JSONObject buildAiMatchRequestPayload(JSONObject job) throws JSONException {
        JSONObject payload=new JSONObject();
        String resumeSnapshot=resumeText;
        payload.put("resumeText",resumeSnapshot.substring(0,Math.min(12000,resumeSnapshot.length())));
        TargetProfilePolicy.Profile selected=profileForJob(job);
        String targetRole=selected==null?"":selected.role;
        String targetSkills=selected==null?"":selected.skills;
        if(targetRole.isEmpty())targetRole=prefs.getString("role","").trim();
        if(targetRole.isEmpty())
            targetRole=CandidateSearchProfile.inferredRole(
                selected==null?prefs.getString("skills",""):selected.skills,resumeSnapshot);
        payload.put("targetRole",bounded(targetRole,300));
        payload.put("targetSkills",bounded(targetSkills,3000));
        payload.put("preferredLocation",bounded(prefs.getString("location",""),120));
        payload.put("experience",bounded(prefs.getString("experience",""),80));
        payload.put("expectedSalary",bounded(prefs.getString("expectedCtc",""),80));
        payload.put("jobTitle",bounded(job.optString("title","Job opening"),250));
        payload.put("company",bounded(job.optString("company",""),250));
        payload.put("jobLocation",bounded(job.optString("location",""),120));
        String description=job.optString("description","").trim();
        if(description.isEmpty())description=job.optString("skills","").trim();
        description=description.replaceAll("https?://[^\\s<>]+"," ").trim();
        payload.put("jobDescription",description.substring(0,Math.min(16000,description.length())));
        return payload;
    }

    private String aiMatchRequestFingerprint(JSONObject payload, String backendUrl) {
        LinkedHashMap<String,String> inputs=new LinkedHashMap<>();
        inputs.put("backendUrl",backendUrl==null?"":backendUrl.trim());
        inputs.put("payload",payload.toString());
        return ApplicationDraftBuilder.fingerprint("ai-match-request",inputs,"");
    }

    void runAiMatch(JSONObject job){
        if(busy)return;
        final String returnTab=currentTab;

        // Freeze the exact, user-approved request before leaving the UI thread. Changes
        // to the resume or profile while the network call runs cannot alter the payload.
        final String base=ApplicationRoutePolicy.normalizeBackendBaseUrl(prefs.getString("aiBackendUrl",""));
        if(!ApplicationRoutePolicy.isSafeBackendBaseUrl(base)){
            toast("Matching backend URL is invalid. Review the public HTTPS URL in Profile.");
            show("Profile");
            return;
        }
        final String accessToken=aiToken;
        if(accessToken==null||accessToken.length()<32){
            toast("Set a valid backend access token in Profile before matching.");
            show("Profile");
            return;
        }
        final JSONObject requestPayload;
        final String approvedFingerprint;
        try{
            requestPayload=buildAiMatchRequestPayload(job);
            approvedFingerprint=aiMatchRequestFingerprint(requestPayload,base);
        }catch(Exception error){
            toast("Could not prepare the approved matching request. Review the resume and job details, then try again.");
            return;
        }

        busy=true;
        matchingJob=job;
        setStatus("Matching in progress…",BRAND);
        show(returnTab);
        worker.execute(()->{
            HttpURLConnection conn=null;
            try{
                URL endpoint=new URL(base+"/api/v1/match");
                conn=(HttpURLConnection)endpoint.openConnection();
                conn.setInstanceFollowRedirects(false);
                conn.setRequestMethod("POST");
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(60000);
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type","application/json; charset=utf-8");
                conn.setRequestProperty("Authorization","Bearer "+accessToken);
                byte[] payload=requestPayload.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
                try(OutputStream out=conn.getOutputStream()){out.write(payload);}
                int code=conn.getResponseCode();
                InputStream stream=code>=200&&code<300?conn.getInputStream():conn.getErrorStream();
                String responseBody="";
                if(stream!=null)try(InputStream input=stream){
                    responseBody=BoundedHttpResponseReader.readUtf8(input,
                        code>=200&&code<300?262144:65536);
                }
                if(code<200||code>=300)throw new IOException(friendlyAiError(code,responseBody));
                JSONObject response=new JSONObject(responseBody);
                int aiScore=response.optInt("score",-1);
                if(aiScore<0||aiScore>100)throw new IOException("AI service returned an invalid score.");
                final boolean recommended=MatchEligibility.isRecommended(aiScore,response.optBoolean("recommended",false));
                runOnUiThread(()->{
                    busy=false;
                    matchingJob=null;
                    try{
                        JSONObject currentPayload=buildAiMatchRequestPayload(job);
                        String currentBase=ApplicationRoutePolicy.normalizeBackendBaseUrl(prefs.getString("aiBackendUrl",""));
                        if(!accessToken.equals(aiToken)
                            ||!approvedFingerprint.equals(aiMatchRequestFingerprint(currentPayload,currentBase))){
                            setStatus("Your resume, profile or job details changed during matching. Run the match again.",0xffb45309);
                            toast("The result was not saved because the approved matching inputs changed.");
                            show(currentTab);
                            return;
                        }
                    }catch(Exception verificationError){
                        setStatus("Could not verify the matching inputs. The result was not saved.",0xffb42318);
                        toast("Please run AI Match again.");
                        show(currentTab);
                        return;
                    }
                    if(!saved.contains(job)&&!results.contains(job)){
                        setStatus("This job was removed before matching finished. The result was not saved.",MUTED);
                        toast("The job is no longer in CareerPilot.");
                        show(currentTab);
                        return;
                    }
                    try{
                        applyAiMatchFields(job,response,aiScore,recommended);
                        syncAiMatchResultCopies(job,response,aiScore,recommended);
                    }catch(Exception saveError){
                        setStatus("Match completed, but the result could not be saved.",0xffb42318);
                        toast("Could not save the match result.");
                        show(currentTab);
                        return;
                    }
                    setStatus("AI match complete · "+aiScore+"%",recommended?0xff18794e:MUTED);
                    if(!recommended)removeNonRecommendedImportedCopies(job);
                    persist();
                    persistImportedJobs();
                    show(currentTab);
                    showAiMatchResult(job,aiScore);
                });
            }catch(Exception error){
                runOnUiThread(()->{
                    busy=false;
                    matchingJob=null;
                    String message=error.getMessage()==null||error.getMessage().trim().isEmpty()
                        ?"AI matching failed. Check your backend settings and try again."
                        :error.getMessage();
                    setStatus(message,0xffb42318);
                    toast(message);
                    show(currentTab);
                });
            }finally{
                if(conn!=null)conn.disconnect();
            }
        });
    }

    void showAiMatchResult(JSONObject job, int score) {
        boolean recommended = MatchEligibility.isRecommended(score, job.optBoolean("aiRecommended", false));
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
        TextView verdict = txt(recommended ? "Good match for this role" : score >= 70 ? "Not recommended by the matching model" : "Below 70% recommendation threshold", 15, true);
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

    void loadImportedJobs(){try{JSONArray a=new JSONArray(prefs.getString("importedJobs","[]"));boolean changed=false;for(int i=0;i<a.length();i++){JSONObject j=a.getJSONObject(i);if(j.optString("jobId","").isEmpty()){ensureJobRecordId(j);changed=true;}results.add(j);}if(changed)persistImportedJobs();}catch(Exception ignored){}}
    @Override protected void onNewIntent(Intent intent){
        super.onNewIntent(intent);
        setIntent(intent);
        consumeIncomingShare(intent);
    }

    /**
     * Consume external share intents once. Keeping the original ACTION_SEND intent on the
     * Activity after processing can replay the same import when Android recreates it.
     */
    private void consumeIncomingShare(Intent intent){
        if(intent==null||!SharedPayloadAssembler.supportsAction(intent.getAction()))return;
        try{
            handleIncomingShare(intent);
        }catch(RuntimeException shareError){
            toast("Could not read the shared job content. Try sharing the job link or text again.");
        }finally{
            // Clear even malformed or partially readable external intents so they cannot replay.
            Intent neutral=new Intent(this,MainActivity.class);
            neutral.setAction(Intent.ACTION_MAIN);
            setIntent(neutral);
        }
    }

    void handleIncomingShare(Intent intent){
        if(intent==null||!SharedPayloadAssembler.supportsAction(intent.getAction()))return;
        String action=intent.getAction();
        CharSequence plainValue=intent.getCharSequenceExtra(Intent.EXTRA_TEXT);
        String plain=plainValue==null?"":plainValue.toString();
        String html=intent.getStringExtra(Intent.EXTRA_HTML_TEXT);
        String subject=intent.getStringExtra(Intent.EXTRA_SUBJECT);
        ArrayList<Uri> imageUris=collectImageUris(intent);
        if(!imageUris.isEmpty()){
            String imageContext=(plain+"\n"+(html==null?"":html)+"\n"+(subject==null?"":subject)).trim();
            processJobScreenshots(imageUris,imageContext);
            return;
        }
        String viewUrl=Intent.ACTION_VIEW.equals(action)&&intent.getData()!=null
            ?intent.getData().toString():"";
        CharSequence processValue=intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT);
        String processText=processValue==null?"":processValue.toString();

        ArrayList<String> additionalParts=new ArrayList<>();
        collectSharedContent(intent,additionalParts,plain.length()+(html==null?0:html.length()));
        String shared=SharedPayloadAssembler.assemble(
            action,plain,html,subject,viewUrl,processText,additionalParts);
        if(shared.trim().isEmpty())return;

        JobShareParser.ParsedJob parsed=JobShareParser.parse(shared,subject);
        if(parsed==null){toast("Share a direct HTTPS LinkedIn or Naukri job listing.");return;}
        SharedApplicationLinkParser.Result candidateLink =
            SharedApplicationLinkParser.findCandidate(shared, parsed.url);
        String sharedJobKey=JobShareParser.identityKey(parsed.url,parsed.identityUrl,parsed.title,parsed.company);
        for(JSONObject existing:results){
            if(!sharedJobKey.isEmpty()&&sharedJobKey.equals(jobIdentityKey(existing))){
                boolean changed=mergeSharedPreview(existing,parsed);
                changed=mergeCandidateApplicationLink(existing,candidateLink)||changed;
                for(JSONObject savedJob:saved){
                    if(sharedJobKey.equals(jobIdentityKey(savedJob))) {
                        changed=mergeSharedPreview(savedJob,parsed)||changed;
                        changed=mergeCandidateApplicationLink(savedJob,candidateLink)||changed;
                    }
                }
                persistImportedJobs();
                persist();
                toast(changed?"Updated the existing job with richer shared details.":"This job is already in CareerPilot.");
                show("Discover");return;
            }
        }
        for(JSONObject existing:saved){
            if(!sharedJobKey.isEmpty()&&sharedJobKey.equals(jobIdentityKey(existing))){
                boolean changed=mergeSharedPreview(existing,parsed);
                changed=mergeCandidateApplicationLink(existing,candidateLink)||changed;
                for(JSONObject importedJob:results){
                    if(sharedJobKey.equals(jobIdentityKey(importedJob))) {
                        changed=mergeSharedPreview(importedJob,parsed)||changed;
                        changed=mergeCandidateApplicationLink(importedJob,candidateLink)||changed;
                    }
                }
                persist();
                persistImportedJobs();
                toast(changed?"Updated the existing application job with richer shared details.":"This job is already in Applications.");
                show("Applications");return;
            }
        }
        try{
            JSONObject job=new JSONObject();
            job.put("jobId",UUID.randomUUID().toString());
            job.put("title",parsed.title);
            job.put("company",parsed.company);
            job.put("url",parsed.url);
            job.put("identityUrl",parsed.identityUrl);
            job.put("location",parsed.location.isEmpty()?prefs.getString("location",""):parsed.location);
            job.put("description",parsed.description);
            job.put("skills",parsed.description);
            job.put("source",parsed.source);
            job.put("status","New");
            mergeCandidateApplicationLink(job,candidateLink);
            results.add(0,job);
            persistImportedJobs();
            show("Discover");
            if(parsed.description.length()>80)toast("Shared preview imported. Review the listing before AI Match.");
            else promptForMissingJobDetails(job);
        }catch(Exception e){toast("Could not import this job.");}
    }


    /** Images are read only when the user explicitly shares or selects them. */
    private ArrayList<Uri> collectImageUris(Intent intent){
        ArrayList<Uri> images=new ArrayList<>();
        if(intent==null)return images;
        LinkedHashSet<String> seen=new LinkedHashSet<>();
        try{
            android.os.Parcelable single=intent.getParcelableExtra(Intent.EXTRA_STREAM);
            if(single instanceof Uri)addImageUri((Uri)single,images,seen);
        }catch(Exception ignored){}
        try{
            ArrayList<Uri> many=intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM);
            if(many!=null)for(Uri uri:many)addImageUri(uri,images,seen);
        }catch(Exception ignored){}
        try{
            ClipData clip=intent.getClipData();
            if(clip!=null)for(int i=0;i<clip.getItemCount();i++){
                Uri uri=clip.getItemAt(i).getUri();if(uri!=null)addImageUri(uri,images,seen);
            }
        }catch(Exception ignored){}
        return images;
    }

    private void addImageUri(Uri uri,ArrayList<Uri> images,Set<String> seen){
        if(uri==null||images.size()>=MAX_JOB_SCREENSHOTS)return;
        try{
            String mime=getContentResolver().getType(uri);
            if(mime!=null&&mime.toLowerCase(Locale.ROOT).startsWith("image/")
                &&seen.add(uri.toString()))images.add(uri);
        }catch(Exception ignored){}
    }

    private void processJobScreenshots(ArrayList<Uri> images,String sharedContext){
        processJobScreenshots(images,sharedContext,"",false);
    }
    private void processJobScreenshots(ArrayList<Uri> images,String sharedContext,String targetJobId,boolean replace){
        if(images==null||images.isEmpty())return;
        final String scopedJobId=targetJobId==null?"":targetJobId;
        if(images.size()>MAX_JOB_SCREENSHOTS){
            images=new ArrayList<>(images.subList(0,MAX_JOB_SCREENSHOTS));
            toast("For this import, only the first 12 screenshots will be processed.");
        }
        final ArrayList<Uri> selected=new ArrayList<>(images);
        final String requestBase=ApplicationRoutePolicy.normalizeBackendBaseUrl(prefs.getString("aiBackendUrl",""));
        final String requestToken=aiToken==null?"":aiToken;
        if(!ApplicationRoutePolicy.isSafeBackendBaseUrl(requestBase)
                ||requestToken.length()<32){
            // The picker grant is persisted, but no job owns these screenshots yet.
            // Release any newly selected URI that is not referenced by another job;
            // otherwise leaving this screen strands access after the user is sent
            // to Profile to configure the OCR backend.
            releaseUncommittedScreenshotGrants(selected,scopedJobId);
            setStatus("OCR is not configured · screenshots were not saved",0xffb42318);
            toast("Set a valid HTTPS backend URL and access token in Profile, then reselect screenshots. No job or profile data was changed.");
            show("Profile");return;
        }
        new AlertDialog.Builder(this)
            .setTitle("Upload screenshots for OCR?")
            .setMessage("CareerPilot will upload "+selected.size()+" selected PNG/JPEG screenshot(s) to your configured backend to extract the job text. Images are processed in temporary files and deleted after OCR. Only the text you review and save is kept. Continue?")
            .setNegativeButton("Cancel",(dialog,which)->{releaseUncommittedScreenshotGrants(selected,scopedJobId);setStatus("Screenshot import cancelled",MUTED);})
            .setPositiveButton("Upload & extract",(dialog,which)->{
                setStatus("Uploading selected screenshots securely for server OCR…",BRAND);
                worker.execute(()->{
                    try{
                        JSONObject response=uploadJobScreenshots(selected,requestBase,requestToken);
                        String extracted=response.optString("text","");
                        if(extracted.trim().length()<30)throw new IOException("OCR returned too little readable text.");
                        runOnUiThread(()->{
                            setStatus("Server OCR complete · "+extracted.length()+" characters from "
                                +selected.size()+" screenshot(s)",0xff18794e);
                            showScreenshotReview(extracted,sharedContext,selected.size(),scopedJobId,selected,replace);
                        });
                    }catch(Exception error){
                        runOnUiThread(()->{
                            setStatus("Screenshot upload or OCR failed · no job was saved",0xffb42318);
                            toast("CareerPilot could not process these screenshots. Check your connection and try clearer PNG/JPEG images.");
                            promptOcrFailure(selected,sharedContext,scopedJobId,replace);
                        });
                    }
                });
            }).show();
    }

    /** Streams selected image files to the authenticated OCR API without base64 expansion. */
    private JSONObject uploadJobScreenshots(ArrayList<Uri> images,String base,String token)throws Exception{
        String boundary="CareerPilotBoundary"+UUID.randomUUID().toString().replace("-","");
        HttpURLConnection connection=null;
        try{
            URL endpoint=new URL(base+"/api/v1/jobs/ocr");
            connection=(HttpURLConnection)endpoint.openConnection();
            connection.setInstanceFollowRedirects(false);
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(12000);
            connection.setReadTimeout(160000);
            connection.setDoOutput(true);
            connection.setChunkedStreamingMode(16384);
            connection.setRequestProperty("Content-Type","multipart/form-data; boundary="+boundary);
            connection.setRequestProperty("Accept","application/json");
            connection.setRequestProperty("Authorization","Bearer "+token);
            long total=0;
            byte[] buffer=new byte[16384];
            try(DataOutputStream output=new DataOutputStream(connection.getOutputStream())){
                for(int i=0;i<images.size();i++){
                    Uri uri=images.get(i);
                    String mime=getContentResolver().getType(uri);
                    if("image/jpg".equalsIgnoreCase(mime))mime="image/jpeg";
                    if(!"image/png".equalsIgnoreCase(mime)&&!"image/jpeg".equalsIgnoreCase(mime))
                        throw new IOException("Only PNG and JPEG screenshots are supported.");
                    String extension="image/png".equals(mime)?"png":"jpg";
                    output.write(("--"+boundary+"\r\n"
                        +"Content-Disposition: form-data; name=\"screenshots\"; filename=\"careerpilot-shot-"+(i+1)+"."+extension+"\"\r\n"
                        +"Content-Type: "+mime+"\r\n\r\n").getBytes(java.nio.charset.StandardCharsets.UTF_8));
                    long imageBytes=0;
                    try(InputStream input=getContentResolver().openInputStream(uri)){
                        if(input==null)throw new IOException("Could not open selected screenshot.");
                        int count;
                        while((count=input.read(buffer))!=-1){
                            imageBytes+=count;total+=count;
                            if(imageBytes>5L*1024*1024||total>24L*1024*1024)
                                throw new IOException("Screenshot upload size limit exceeded.");
                            output.write(buffer,0,count);
                        }
                    }
                    output.write("\r\n".getBytes(java.nio.charset.StandardCharsets.UTF_8));
                }
                output.write(("--"+boundary+"--\r\n").getBytes(java.nio.charset.StandardCharsets.UTF_8));
                output.flush();
            }
            int code=connection.getResponseCode();
            InputStream stream=code>=200&&code<300?connection.getInputStream():connection.getErrorStream();
            String responseBody="";
            if(stream!=null)try(InputStream input=stream){
                responseBody=BoundedHttpResponseReader.readUtf8(input,262144);
            }
            if(code<200||code>=300){
                String detail="";
                try{detail=new JSONObject(responseBody).optString("message","");}catch(Exception ignored){}
                throw new IOException(detail.isEmpty()?"Server OCR request failed (HTTP "+code+").":detail);
            }
            return new JSONObject(responseBody);
        }finally{
            if(connection!=null)connection.disconnect();
        }
    }

    private void showScreenshotReview(String extracted,String sharedContext,int imageCount,
                                      String targetJobId,ArrayList<Uri> selectedUris,boolean replaceScreenshots){
        JSONObject existing=targetJobId==null||targetJobId.isEmpty()?null:findJobById(targetJobId);
        if(!targetJobId.isEmpty()&&existing==null){toast("This job was removed before OCR finished. Nothing was saved.");return;}
        JobShareParser.ParsedJob parsed=JobShareParser.parse(sharedContext,"");
        String suggestedTitle=existing!=null?existing.optString("title","Job opening")
            :parsed==null||parsed.title==null||parsed.title.trim().isEmpty()?"Job from screenshots":parsed.title;
        String suggestedCompany=existing!=null?existing.optString("company",""):parsed==null?"":parsed.company;
        String suggestedUrl=existing!=null?existing.optString("url",""):parsed==null?"":parsed.url;
        LinearLayout form=new LinearLayout(this);form.setOrientation(1);form.setPadding(dp(8),dp(8),dp(8),0);
        EditText title=field("Job title");title.setText(suggestedTitle);
        EditText company=field("Company");company.setText(suggestedCompany);
        EditText url=field("Original job listing URL");url.setText(suggestedUrl);
        EditText description=multilineField("Review or manually enter the job description",12);
        String current=existing==null?"":existing.optString("description","");
        String initial=extracted==null?"":extracted.trim();
        if(existing!=null&&!replaceScreenshots&&!current.isEmpty()&&!initial.isEmpty())initial=current+"\n\n[Additional screenshot OCR]\n"+initial;
        else if(existing!=null&&initial.isEmpty())initial=current;
        description.setText(initial);description.setMaxLines(24);
        addDialogField(form,"Job title",title);addDialogField(form,"Company",company);addDialogField(form,"Original listing URL",url);
        form.addView(txt("Review OCR before saving. The original URL and screenshots belong only to this job; your master resume/profile is not changed.",12,false));
        addDialogLabel(form,"Job description · "+imageCount+" screenshot(s)",description);
        LinearLayout.LayoutParams descParams=new LinearLayout.LayoutParams(-1,dp(280));descParams.topMargin=dp(4);descParams.bottomMargin=dp(8);form.addView(description,descParams);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(false);scroll.addView(form);
        new AlertDialog.Builder(this).setTitle(existing==null?"Review imported job":"Review screenshots for this job").setView(scroll)
            .setNegativeButton("Discard",(d,w)->{releaseUncommittedScreenshotGrants(selectedUris,targetJobId);setStatus("Screenshot import discarded",MUTED);})
            .setPositiveButton("Save job details",(d,w)->{
                String desc=description.getText().toString().trim(),jobUrl=url.getText().toString().trim();
                if(!JobWorkspacePolicy.canCommitOcr(desc)){releaseUncommittedScreenshotGrants(selectedUris,targetJobId);toast("Add at least 30 characters of reviewed job text. Nothing was saved; reselect screenshots to retry.");return;}
                if(!jobUrl.isEmpty()&&!validHttpUrl(jobUrl)){releaseUncommittedScreenshotGrants(selectedUris,targetJobId);toast("Enter a valid listing URL. No screenshots were saved; reselect them to retry.");return;}
                try{
                    JSONObject job=existing==null?new JSONObject():existing;
                    if(existing==null)job.put("jobId",UUID.randomUUID().toString());
                    job.put("title",title.getText().toString().trim().isEmpty()?"Job from screenshots":title.getText().toString().trim());
                    job.put("company",company.getText().toString().trim());
                    if(!jobUrl.isEmpty()){
                        job.put("url",jobUrl);
                        job.put("identityUrl",JobShareParser.identityUrlFor(jobUrl));
                    }else if(!job.has("identityUrl")||job.optString("identityUrl","").isEmpty()){
                        job.put("identityUrl",JobShareParser.identityUrlFor(job.optString("url","")));
                    }
                    if(!job.has("location")||job.optString("location","").isEmpty())job.put("location",prefs.getString("location",""));
                    List<String> previousScreenshotUris=jobScreenshotUris(job);
                    JobWorkspacePolicy.JobRecord workspace=workspaceFromJson(job);
                    List<String> uris=new ArrayList<>();for(Uri uri:selectedUris)if(uri!=null)uris.add(uri.toString());
                    if(!JobWorkspacePolicy.commitReviewedOcr(workspace,desc,uris,replaceScreenshots)){releaseUncommittedScreenshotGrants(selectedUris,targetJobId);toast("Could not save OCR to this job. Reselect screenshots and try again.");return;}
                    job.put("jobId",workspace.id);job.put("description",workspace.ocrText);job.put("skills",workspace.ocrText);
                    JSONArray savedUris=new JSONArray();for(String uri:workspace.screenshotUris)savedUris.put(uri);job.put("screenshotUris",savedUris);
                    job.put("source","Screenshot OCR");if(!job.has("status"))job.put("status","New");
                    if(existing==null)results.add(0,job);
                    ensureTargetProfileForJob(job,false,null);
                    persistJobWorkspace(job);persistImportedJobs();persist();
                    releaseScreenshotGrantsNoLongerReferenced(previousScreenshotUris);
                    show(currentTab.equals("Applications")?"Applications":"Discover");
                    toast(existing==null?"Job saved with its own screenshots and profile selection.":"Screenshots and reviewed OCR saved to this job.");
                }catch(Exception error){toast("Could not save the reviewed job details.");}
            }).show();
    }
    private List<String> jobScreenshotUris(JSONObject job){
        List<String> values=new ArrayList<>();
        JSONArray array=job==null?null:job.optJSONArray("screenshotUris");
        if(array!=null)for(int i=0;i<array.length();i++){String value=array.optString(i,"").trim();if(!value.isEmpty())values.add(value);}
        return values;
    }

    /** Release only screenshot URI grants no longer referenced by a saved or imported job. */
    private void releaseScreenshotGrantsNoLongerReferenced(List<String> candidates){
        if(candidates==null||candidates.isEmpty())return;
        Set<String> retained=new HashSet<>();
        for(JSONObject job:saved)retained.addAll(jobScreenshotUris(job));
        for(JSONObject job:results)retained.addAll(jobScreenshotUris(job));
        for(String value:ScreenshotGrantCleanupPolicy.unreferencedUris(candidates,retained)){
            try{getContentResolver().releasePersistableUriPermission(Uri.parse(value),Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception ignored){}
        }
    }

    private void releaseUncommittedScreenshotGrants(List<Uri> selected,String targetJobId){
        List<String> candidates=new ArrayList<>();
        if(selected!=null)for(Uri uri:selected)if(uri!=null)candidates.add(uri.toString());
        releaseScreenshotGrantsNoLongerReferenced(candidates);
    }

    private JSONObject findJobById(String id){
        for(JSONObject j:results)if(id.equals(j.optString("jobId")))return j;
        for(JSONObject j:saved)if(id.equals(j.optString("jobId")))return j;
        return null;
    }

    private void promptForMissingJobDetails(JSONObject job){
        if(job==null)return;
        new AlertDialog.Builder(this)
            .setTitle("Job description was not shared")
            .setMessage("The listing share included only a link or a short preview. CareerPilot uses only job details you share and does not access private job-board pages. For an accurate match, copy the responsibilities and required skills from the listing, then add them here.")
            .setNegativeButton("Later",null)
            .setNeutralButton("Open listing",(dialog,which)->open(job.optString("url","")))
            .setPositiveButton("Add details",(dialog,which)->editImportedJob(job))
            .show();
    }

    /** Collect only explicitly shared text. Binary attachments are never opened. */
    private void collectSharedContent(Intent intent,List<String> parts,int alreadyUsedChars){
        if(intent==null||parts==null)return;
        String action=intent.getAction();
        if(!Intent.ACTION_SEND.equals(action)&&!Intent.ACTION_SEND_MULTIPLE.equals(action))return;

        int used=Math.max(0,Math.min(SharedPayloadAssembler.MAX_CHARS,alreadyUsedChars));
        int[] remainingChars={SharedPayloadAssembler.MAX_CHARS-used};
        int[] streamsRead={0};
        Set<String> seenUris=new HashSet<>();
        Set<String> seenParts=new HashSet<>();
        if(remainingChars[0]>0){
            try{
                android.os.Parcelable single=intent.getParcelableExtra(Intent.EXTRA_STREAM);
                if(single instanceof Uri)appendSharedUri((Uri)single,parts,seenUris,seenParts,streamsRead,remainingChars);
            }catch(Exception ignored){}
            try{
                ArrayList<Uri> streams=intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM);
                if(streams!=null)for(Uri uri:streams){
                    if(streamsRead[0]>=SharedPayloadAssembler.MAX_STREAMS||remainingChars[0]<=0)break;
                    appendSharedUri(uri,parts,seenUris,seenParts,streamsRead,remainingChars);
                }
            }catch(Exception ignored){}
        }

        try{
            ClipData clip=intent.getClipData();
            if(clip==null)return;
            int itemCount=Math.min(clip.getItemCount(),SharedPayloadAssembler.MAX_CLIP_ITEMS);
            for(int i=0;i<itemCount&&remainingChars[0]>0&&parts.size()<SharedPayloadAssembler.MAX_PARTS;i++){
                ClipData.Item item=clip.getItemAt(i);
                if(item==null)continue;
                CharSequence text=item.getText();
                if(text!=null)appendCollectedPart(parts,text.toString(),seenParts,remainingChars);
                String html=item.getHtmlText();
                if(html!=null)appendCollectedPart(parts,html,seenParts,remainingChars);
                Uri uri=item.getUri();
                if(uri!=null&&streamsRead[0]<SharedPayloadAssembler.MAX_STREAMS&&remainingChars[0]>0){
                    appendSharedUri(uri,parts,seenUris,seenParts,streamsRead,remainingChars);
                }
            }
        }catch(RuntimeException ignored){}
    }

    private void appendSharedUri(Uri uri,List<String> parts,Set<String> seenUris,
                                 Set<String> seenParts,int[] streamsRead,int[] remainingChars){
        if(uri==null||streamsRead[0]>=SharedPayloadAssembler.MAX_STREAMS||remainingChars[0]<=0)return;
        String uriKey=uri.toString();
        if(uriKey.isEmpty()||!seenUris.add(uriKey))return;
        String mime="";
        try{mime=normalizedMime(getContentResolver().getType(uri));}catch(Exception ignored){}
        // Never trust the intent's generic MIME type as a fallback for a content URI:
        // a binary attachment with an unknown provider type must not be opened as text.
        if(!SharedPayloadAssembler.isSupportedTextMime(mime))return;
        streamsRead[0]++;
        int limit=Math.min(SharedPayloadAssembler.MAX_STREAM_CHARS,remainingChars[0]);
        String value=readTextUri(uri,mime,limit);
        appendCollectedPart(parts,value,seenParts,remainingChars);
    }

    private void appendCollectedPart(List<String> parts,String value,Set<String> seenParts,int[] remainingChars){
        if(value==null||parts.size()>=SharedPayloadAssembler.MAX_PARTS||remainingChars[0]<=0)return;
        String clean=value.trim();
        if(clean.isEmpty()||seenParts.contains(clean))return;
        if(clean.length()>remainingChars[0]){
            int end=remainingChars[0];
            if(end>0&&Character.isHighSurrogate(clean.charAt(end-1)))end--;
            clean=clean.substring(0,end);
        }
        if(clean.isEmpty())return;
        seenParts.add(clean);
        parts.add(clean);
        remainingChars[0]-=clean.length();
    }

    private String normalizedMime(String value){
        if(value==null)return "";
        int separator=value.indexOf(';');
        return (separator<0?value:value.substring(0,separator)).trim().toLowerCase(Locale.ROOT);
    }

    private String readTextUri(Uri uri,String mime,int maxChars){
        if(uri==null||maxChars<=0||!SharedPayloadAssembler.isSupportedTextMime(mime))return "";
        try(InputStream input=getContentResolver().openInputStream(uri)){
            if(input==null)return "";
            try(InputStreamReader reader=new InputStreamReader(input,java.nio.charset.StandardCharsets.UTF_8)){
                StringBuilder output=new StringBuilder(Math.min(maxChars,4096));
                char[] buffer=new char[4096];
                while(output.length()<maxChars){
                    int count=reader.read(buffer,0,Math.min(buffer.length,maxChars-output.length()));
                    if(count<0)break;
                    if(count==0)continue;
                    output.append(buffer,0,count);
                }
                if(output.length()>0&&Character.isHighSurrogate(output.charAt(output.length()-1))){
                    output.setLength(output.length()-1);
                }
                return output.toString();
            }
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
    void load(){try{JSONArray a=new JSONArray(prefs.getString("jobs","[]"));boolean changed=false;for(int i=0;i<a.length();i++){JSONObject j=a.getJSONObject(i);if(j.optString("jobId","").isEmpty()){ensureJobRecordId(j);changed=true;}saved.add(j);}if(changed)persist();}catch(Exception e){}}
    void persist(){JSONArray a=new JSONArray();for(JSONObject j:saved)a.put(j);prefs.edit().putString("jobs",a.toString()).apply();}
    private void clearPendingScreenshotPick(){
        screenshotTargetJobId="";screenshotReplaceMode=false;screenshotPickIsJobScoped=false;
    }
    @Override protected void onSaveInstanceState(Bundle out){
        out.putString("pendingScreenshotJobId",screenshotTargetJobId);
        out.putBoolean("pendingScreenshotReplace",screenshotReplaceMode);
        out.putBoolean("pendingScreenshotJobScoped",screenshotPickIsJobScoped);
        super.onSaveInstanceState(out);
    }
    protected void onDestroy(){super.onDestroy();worker.shutdownNow();}
}
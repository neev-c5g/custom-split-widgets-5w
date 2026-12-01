package kr.blackr.split.hook;

import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.net.Uri;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import hmgapi.hook.LoadedApp;
import hmgapi.hook.ModContext;
import hmgapi.hook.ModEntry;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import kr.blackr.split.addons.AddonDiscovery;
import kr.blackr.split.addons.AddonPager;
import kr.blackr.split.addons.PageSwipeFrame;

/** Observes the stock panel; it never replaces the stock handle or opens the panel itself. */
public final class StockPanelEntry extends ModEntry {
    private static final Uri CONFIG = Uri.parse("content://kr.blackr.customsplit.config");
    private Handler ui;
    private android.os.ResultReceiver pickerHost;
    private android.app.Dialog appsDialog;

    private boolean canShowApps() {
        return parent!=null && cover.attached() && !cover.showingStock() && active && mod!=null && mod.enabled()
                && !warmerShowing && climateRequest==0 && callGuard!=null && !callGuard.stockRequired()
                && Boolean.TRUE.equals(navigationForeground)
                && phoneState.kind!=kr.blackr.split.core.PhoneState.Kind.INCOMING
                && phoneState.kind!=kr.blackr.split.core.PhoneState.Kind.ACTIVE;
    }
    private void dismissApps(){
        if(appsDialog!=null){appsDialog.dismiss();appsDialog=null;}
    }
    private void openApps(Bundle request){
        if(request==null)return;
        android.os.ResultReceiver reply=request.getParcelable("reply");
        if(reply==null)return;
        ArrayList<String> labels=request.getStringArrayList("labels"),keys=request.getStringArrayList("keys");
        if(warmerShowing || climateRequest!=0 || (callGuard!=null && callGuard.stockRequired())
                || phoneState.kind==kr.blackr.split.core.PhoneState.Kind.INCOMING
                || phoneState.kind==kr.blackr.split.core.PhoneState.Kind.ACTIVE){
            reply.send(2,null);return;
        }
        if(!canShowApps() || labels==null || keys==null || labels.isEmpty() || labels.size()!=keys.size()
                || SystemClock.elapsedRealtime()>=request.getLong("deadline",0)){
            reply.send(0,null);return;
        }
        dismissApps();
        try {
            final boolean[] rejected={false}, presented={false};
            final android.app.Dialog opened=dev.neev.ccnc_media.AppSlotSheet.show(context,parent,request.getBoolean("light"),
                    request.getString("heading"),labels,keys,index->{
                        if(!rejected[0]){
                            Bundle result=new Bundle();result.putInt("index",index);reply.send(2,result);
                        }
                    });
            appsDialog=opened;
            final android.view.Window window=opened.getWindow();
            final View decor=window.getDecorView();
            final android.util.DisplayMetrics screen=new android.util.DisplayMetrics();
            ((WindowManager)context.getSystemService(Context.WINDOW_SERVICE)).getDefaultDisplay().getRealMetrics(screen);
            decor.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener(){
                private boolean adjusted;
                public boolean onPreDraw(){
                    if(!opened.isShowing())return true;
                    int[] location=new int[2];decor.getLocationOnScreen(location);
                    int dx=(screen.widthPixels-decor.getWidth())/2-location[0];
                    int dy=(screen.heightPixels-decor.getHeight())/2-location[1];
                    boolean timely=SystemClock.elapsedRealtime()<request.getLong("deadline",0);
                    if(timely && !adjusted && (Math.abs(dx)>1 || Math.abs(dy)>1)){
                        adjusted=true;
                        android.view.WindowManager.LayoutParams lp=window.getAttributes();
                        lp.x+=dx;lp.y+=dy;window.setAttributes(lp);
                        return false;
                    }
                    decor.getViewTreeObserver().removeOnPreDrawListener(this);
                    if(!timely || decor.getWidth()!=Math.min(screen.widthPixels-48,920)
                            || Math.abs(dx)>1 || Math.abs(dy)>1){
                        rejected[0]=true;opened.dismiss();reply.send(0,null);return false;
                    }
                    presented[0]=true;reply.send(1,null);return true;
                }
            });
            ui.postAtTime(()->{
                if(appsDialog==opened && opened.isShowing() && !presented[0]){
                    rejected[0]=true;opened.dismiss();reply.send(0,null);
                }
            },SystemClock.uptimeMillis()+2000);
        }catch(RuntimeException unavailable){reply.send(0,null);}
    }
    private final StockPanelCover cover = new StockPanelCover();
    private HandlerThread workerThread;
    private Handler worker;
    private Context context;
    private ModContext mod;
    private boolean active, lightTheme, mediaBottom, mediaPage, climatePage, mediaPageVisible, showStockButton=true;
    private kr.blackr.split.climate.ClimateCard climateCard;
    private kr.blackr.split.climate.ClimateCard climatePopupCard;
    private kr.blackr.split.phone.PhonePanelOverlay climateOverlay;
    private volatile long climateSession;
    private volatile long climateEpoch;
    private volatile boolean climateHostReady;
    private volatile long climateShownRequest;
    private long climateRequest;
    private long lastClimateRequest, lastClimateSession;
    private boolean climateOpenedPanel;
    private void refreshMediaActions(){
        if(mediaCard!=null && mediaController!=null)
            mediaCard.setAvailable(mediaController.canOpen(),mediaController.canSkip(),mediaController.canToggle());
    }
    private kr.blackr.split.media.MediaCard mediaCard;
    private kr.blackr.split.media.BluetoothMediaController mediaController;
    private StockPhoneFeed phoneFeed;
    private boolean phoneFeedReady;
    private StockPhoneEndControl phoneEndControl;
    private StockPhoneUiProbe phoneUiProbe;
    private kr.blackr.split.phone.PhoneCard phoneCard;
    private kr.blackr.split.phone.PhoneReplyPanel phonePanel;
    private kr.blackr.split.phone.PhonePanelOverlay phoneOverlay;
    private kr.blackr.split.core.PhoneState phoneState=kr.blackr.split.core.PhoneState.fromStock(0,null,null,-1);
    private volatile boolean phonePanelReady;
    private volatile boolean phoneHostWilling;
    private volatile long phoneSession;
    private int phoneCapabilities;
    private String displayedCaller="";
    private int phonePrivacy=-1;
    private long phoneOpenAttempt;
    private StockCallGuard callGuard;
    private final kr.blackr.split.core.PanelAutoClosePolicy closePolicy=new kr.blackr.split.core.PanelAutoClosePolicy();
    private boolean bootStateReady, isNewBoot;
    private Boolean navigationForeground;
    private boolean warmerShowing;
    private PanelHeightLease heightLease;
    private View reservedRoot;
    private volatile boolean geometrySafe, geometryPreparing;
    private boolean themeEnabled, themeBarVisible;
    private long lastConfig, lastCloseRequest;
    private ArrayList<String> keys = new ArrayList<String>();
    private ViewGroup parent;
    private AddonPager pager;
    private TextView status, title;
    private android.widget.Button stockButton;
    private LinearLayout indicator;
    private final Runnable poll = new Runnable() { public void run() {
        Bundle snapshot = null;
        try { snapshot = context.getContentResolver().call(CONFIG, "snapshot", null, null); }
        catch (RuntimeException ignored) { }
        try {
            Bundle host=new Bundle();
            host.putParcelable("apps_host",pickerHost);
            context.getContentResolver().call(CONFIG,"apps_picker_register",null,host);
        } catch(RuntimeException ignored) { }
        final Bundle result = snapshot;
        Bundle climateSnapshot=null;
        try { climateSnapshot=context.getContentResolver().call(CONFIG,"climate_bridge_state",null,null); }
        catch(RuntimeException ignored) { }
        final Bundle receivedClimate=climateSnapshot;
        Bundle climateHost=null;
        try {Bundle beat=new Bundle();beat.putBoolean("available",climateHostReady);beat.putLong("shown",climateShownRequest);
            climateHost=context.getContentResolver().call(CONFIG,"climate_bridge_host",null,beat);}
        catch(RuntimeException ignored) { }
        final Bundle receivedClimateHost=climateHost;
        final boolean themePresent = splitbar.ThemeModStatusReader.read()==splitbar.ThemeModStatusReader.State.ENABLED;
        final android.content.ComponentName top = readForegroundActivity();
        final boolean warmer = top != null && "com.hkmc.telematics.service.apps.climate".equals(top.getPackageName())
                && "com.hkmc.telematics.service.apps.climate.activities.SeatHeatVentPopup".equals(top.getClassName());
        final Boolean navForeground = top == null || warmer || "com.android.systemui".equals(top.getPackageName())
                ? null : Boolean.valueOf("com.mnsoft.navi".equals(top.getPackageName()));
        final Boolean newBoot=readNewBoot();
        int currentPhoneCaps=0,currentPrivacy=-1;long currentPhoneSession=0;String currentCaller="";
        try{Bundle beat=new Bundle();beat.putBoolean("ready",phonePanelReady);beat.putBoolean("willing",phoneHostWilling);beat.putLong("session",phoneSession);Bundle phone=context.getContentResolver().call(CONFIG,"phone_bridge_panel",null,beat);if(phone!=null){currentPhoneCaps=phone.getInt("capabilities",0);currentCaller=phone.getString("caller","");currentPrivacy=phone.getInt("privacy",-1);currentPhoneSession=phone.getLong("session",0);}}catch(RuntimeException ignored){}
        final int receivedPhoneCaps=currentPhoneCaps;
        final String receivedCaller=currentCaller;
        final int receivedPrivacy=currentPrivacy;
        final long receivedSession=currentPhoneSession;
        boolean observedVisible=false;
        try { Bundle beat=new Bundle();beat.putBoolean("active",geometrySafe);beat.putBoolean("preparing",geometryPreparing);context.getContentResolver().call(CONFIG,"theme_bar_heartbeat",null,beat);Bundle state=context.getContentResolver().call(CONFIG,"theme_bar_state",null,null);observedVisible=state!=null&&state.getBoolean("active",false)&&state.getBoolean("visible",false); } catch(RuntimeException ignored) { }
        final boolean barVisible=observedVisible;
        ui.post(new Runnable() { public void run() {
            warmerShowing=warmer;themeEnabled=themePresent;themeBarVisible=barVisible;navigationForeground=navForeground;phoneCapabilities=receivedPhoneCaps;displayedCaller=receivedCaller;phonePrivacy=receivedPrivacy;phoneSession=receivedSession;renderPhone();
            climateSession=receivedClimate==null?0:receivedClimate.getLong("session",0);
            if(climateCard!=null)climateCard.render(receivedClimate==null?null:receivedClimate.getIntArray("state"));
            if(climatePopupCard!=null)climatePopupCard.render(receivedClimate==null?null:receivedClimate.getIntArray("state"));
            if(!bootStateReady && newBoot!=null){bootStateReady=true;isNewBoot=newBoot.booleanValue();}
            if (result == null) { active = false; keys.clear(); }
            else {
                active = result.getBoolean("active", false);
                boolean nextLight=(context.getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK)==android.content.res.Configuration.UI_MODE_NIGHT_NO;
                String mediaMode=result.getString("media_mode","off");boolean nextMedia=result.getBoolean("keep_bottom_bar","bottom".equals(mediaMode)), nextPage=result.getBoolean("media_page_enabled","page".equals(mediaMode));
                boolean nextClimate=result.getBoolean("climate_page_enabled",false);
                cover.setRounded(result.getBoolean("rounded_panel",true));
                boolean nextStockButton=result.getBoolean("show_stock_button",true);
                if(nextLight!=lightTheme || nextMedia!=mediaBottom || nextPage!=mediaPage || nextClimate!=climatePage || nextStockButton!=showStockButton){lightTheme=nextLight;mediaBottom=nextMedia;mediaPage=nextPage;climatePage=nextClimate;showStockButton=nextStockButton;detach();}
                ArrayList<String> next = result.getStringArrayList("selected");
                keys = next == null ? new ArrayList<String>() : next;
                long now=SystemClock.elapsedRealtime();lastConfig=now;
                long requested=result.getLong("close_at",0);
                if(active && requested>lastCloseRequest && requested<=now && now-requested<3000){
                    lastCloseRequest=requested;
                    if(Settings.System.getInt(context.getContentResolver(),"split_screen_status",-1)==1)stockClose();
                }
            }
            long requestedClimate=receivedClimateHost==null?0:receivedClimateHost.getLong("request",0);
            boolean wanted=receivedClimateHost!=null&&receivedClimateHost.getBoolean("wanted",false);
            int splitState=Settings.System.getInt(context.getContentResolver(),"split_screen_status",-1);
            if(wanted && climateHostReady && climateSession>0 && (splitState==0||splitState==1)
                    && requestedClimate>0 && (requestedClimate!=lastClimateRequest||climateSession!=lastClimateSession)){
                lastClimateSession=climateSession;
                lastClimateRequest=requestedClimate;
                climateRequest=requestedClimate;
                if(climatePopupCard!=null){climatePopupCard.animate().cancel();climatePopupCard.setTranslationX(0);}
                if(splitState==0 && stockClose())climateOpenedPanel=true;
            }else if(!wanted&&climateRequest!=0&&(requestedClimate==0||requestedClimate==climateRequest)){closeClimatePopup(true);}
        }});
        if (worker != null) worker.postDelayed(this, 1000);
    }};
    private final Runnable scan = new Runnable() { public void run() {
        try {
            if(appsDialog!=null && (!appsDialog.isShowing() || !canShowApps()))dismissApps();
            phoneHostWilling=mod!=null&&mod.enabled()&&active&&callGuard!=null&&phoneFeedReady&&SystemClock.elapsedRealtime()-lastConfig<=3500;
            boolean incoming=phoneState.kind==kr.blackr.split.core.PhoneState.Kind.INCOMING && (phoneCapabilities&3)==3;
            boolean activePhone=phoneState.kind==kr.blackr.split.core.PhoneState.Kind.ACTIVE&&phoneEndControl!=null&&phoneEndControl.canEnd();
            climateHostReady=mod!=null&&mod.enabled()&&active&&callGuard!=null&&!incoming&&!activePhone
                    &&!callGuard.stockRequired()&&climateSession>0&&SystemClock.elapsedRealtime()-lastConfig<=3500;
            if (mod == null || !mod.enabled() || !active || callGuard == null || (callGuard.stockRequired()&&!incoming&&!activePhone) || SystemClock.elapsedRealtime()-lastConfig > 3500) {
                detach();
            } else {
                View root = window("com.mobis.splitscreen.right", 2045);
                int state = Settings.System.getInt(context.getContentResolver(), "split_screen_status", -1);
                if(incoming&&state==0&&SystemClock.elapsedRealtime()-phoneOpenAttempt>2500){phoneOpenAttempt=SystemClock.elapsedRealtime();stockClose();}
                if(state>=0&&!incoming&&!activePhone&&climateRequest==0){boolean open=state==1;boolean close=(bootStateReady&&closePolicy.onBoot(isNewBoot,open,false)) || closePolicy.onForeground(navigationForeground,open,false);if(close){stockClose();detach();ui.postDelayed(this,250);return;}}
                int id = root == null ? 0 : root.getResources().getIdentifier("main_view", "id", "com.mobis.splitscreen.right");
                View candidate = id == 0 ? null : root.findViewById(id);
                if (state != 1 || root == null || !root.isShown() || !(candidate instanceof FrameLayout)
                        || !candidate.isShown() || candidate.getWidth() <= 0 || candidate.getHeight() <= 0) detach();
                else {
                    if (candidate != parent || !cover.attached()) { detach(); attach((FrameLayout) candidate); }
                    if((incoming||activePhone)&&climateRequest!=0)closeClimatePopup(false);
                    if(phoneOverlay!=null){if((incoming||activePhone)&&!cover.showingStock()){phoneOverlay.show();renderPhone();}else if(!incoming&&!activePhone)phoneOverlay.hide();}
                    boolean displayingPhone=phoneOverlay!=null&&phoneOverlay.isShowing();
                    if(!displayingPhone&&climateRequest!=0&&climateOverlay!=null&&!cover.showingStock()){
                        boolean alreadyShowing=climateOverlay.isShowing();
                        if(climateOverlay.show()){
                            climateShownRequest=climateRequest;
                            if(!alreadyShowing){climatePopupCard.setTranslationX(candidate.getWidth());climatePopupCard.animate().translationX(0).setDuration(280).start();}
                        }
                    }
                    boolean displayingClimate=climateOverlay!=null&&climateOverlay.isShowing();
                    if(indicator!=null)indicator.setVisibility(displayingPhone||displayingClimate?View.GONE:View.VISIBLE);if(stockButton!=null)stockButton.setVisibility(displayingPhone||displayingClimate?View.GONE:View.VISIBLE);if(displayingPhone||displayingClimate){if(title!=null)title.setVisibility(View.GONE);if(status!=null)status.setVisibility(View.GONE);}
                    boolean nextPhoneReady=incoming&&phoneOverlay!=null&&phoneOverlay.isShowing()&&candidate.isShown();if(phonePanelReady!=nextPhoneReady){phonePanelReady=nextPhoneReady;postPhoneHeartbeat();}
                    cover.setWarmerDimmed(warmerShowing);
                    updateReservation(root);
                    if (pager != null) { boolean showingPhone=phoneOverlay!=null&&phoneOverlay.isShowing();if(!showingPhone&&!displayingClimate)updatePages();pager.setVisible(!cover.showingStock()&&!showingPhone&&!displayingClimate); }
                    if(mediaController!=null){if(!cover.showingStock()&&mediaPageVisible&&!displayingClimate&&(phoneOverlay==null||!phoneOverlay.isShowing()))mediaController.start();else mediaController.stop();}
                }
            }
        } catch (RuntimeException ignored) { detach(); }
          catch (ReflectiveOperationException ignored) { detach(); }
          catch (LinkageError failure) { android.util.Log.e("CustomSplitMedia","Panel API unavailable",failure); detach(); }
        ui.postDelayed(this, 250);
    }};
    @Override public void appLoaded(ModContext m, LoadedApp app) {
        if(app==null)return;
        if("com.hkmc.bluetooth".equals(app.packageName)){
            try{if(phoneUiProbe==null)phoneUiProbe=new StockPhoneUiProbe(app.context,app.context.getClassLoader());if(m.enabled())phoneUiProbe.start();}catch(Exception ignored){}catch(LinkageError ignored){}
            return;
        }
        if (!"com.mobis.splitscreen.right".equals(app.packageName)) return;
        mod = m; context = app.context;
        if(heightLease==null)heightLease=new PanelHeightLease((WindowManager)context.getSystemService(Context.WINDOW_SERVICE));
        try { Class<?> home=Class.forName("com.mobis.splitscreen.right.SplitScreenHome",false,context.getClassLoader());callGuard=new StockCallGuard(home);phoneEndControl=new StockPhoneEndControl(home); }
        catch(Exception e){callGuard=null;} catch(LinkageError e){callGuard=null;}
        if (ui == null) ui = new Handler(Looper.getMainLooper());
        if(pickerHost==null)pickerHost=dev.neev.ccnc_media.AppSlotSheet.remoteReceiver(new android.os.ResultReceiver(ui){
            @Override protected void onReceiveResult(int code,Bundle request){if(code==1)openApps(request);}
        });
        if(phoneFeed==null)phoneFeed=new StockPhoneFeed(ui,new StockPhoneFeed.Listener(){public void onUpdate(int state,String name,String number,long duration){phoneState=kr.blackr.split.core.PhoneState.fromStock(state,name,number,duration);renderPhone();}});
        phoneFeedReady=phoneFeed.start(context.getClassLoader());
        if (mediaController == null) mediaController=new kr.blackr.split.media.BluetoothMediaController(context,ui,new kr.blackr.split.media.BluetoothMediaController.Listener(){
            public void onBluetoothArtwork(String title,android.graphics.Bitmap image){if(mediaCard!=null)mediaCard.setPanelArtwork(title,image);}
            public void onArtwork(String title,byte[] data){if(mediaCard!=null)mediaCard.setArtwork(title,data);}
            public void onMedia(splitmedia.MediaSnapshot value){if(mediaCard!=null){mediaCard.track(value.title);mediaCard.setTimes(value.positionMs,value.durationMs);}if(mediaCard!=null)mediaCard.render(value.title,value.artist,value.playback==splitmedia.MediaSnapshot.Playback.PLAYING ? kr.blackr.split.media.MediaCard.Playback.PLAYING : value.playback==splitmedia.MediaSnapshot.Playback.PAUSED ? kr.blackr.split.media.MediaCard.Playback.PAUSED : kr.blackr.split.media.MediaCard.Playback.UNKNOWN);refreshMediaActions();}
            public void onSourceMode(int mode,boolean avOff){if(mediaCard!=null)mediaCard.setSourceMode(mode,avOff);refreshMediaActions();}
            public void onUnavailable(){if(mediaCard!=null)mediaCard.clear();}
        });
        if (workerThread == null) {
            workerThread = new HandlerThread("custom-split-config"); workerThread.start();
            worker = new Handler(workerThread.getLooper()); worker.post(poll);
        }
        ui.removeCallbacks(scan); ui.post(scan);
    }
    @Override public void onEnabled(ModContext m, boolean enabled) {
        if(phoneUiProbe!=null){if(enabled)phoneUiProbe.start();else phoneUiProbe.stop();}
        if(!enabled && phoneFeed!=null){phoneFeed.stop();phoneFeedReady=false;phoneHostWilling=false;phoneState=kr.blackr.split.core.PhoneState.fromStock(0,null,null,-1);}
        else if(enabled && phoneFeed!=null && context!=null)phoneFeedReady=phoneFeed.start(context.getClassLoader());
        if (!enabled && ui != null) ui.post(new Runnable() { public void run() { detach(); }});
    }
    private void renderPhone(){
        if(phoneCard==null)return;
        kr.blackr.split.phone.PhoneCard.CallState viewState=phoneState.kind==kr.blackr.split.core.PhoneState.Kind.INCOMING?kr.blackr.split.phone.PhoneCard.CallState.INCOMING:phoneState.kind==kr.blackr.split.core.PhoneState.Kind.ACTIVE?kr.blackr.split.phone.PhoneCard.CallState.ACTIVE:kr.blackr.split.phone.PhoneCard.CallState.UNAVAILABLE;
        String elapsed=null;if(phoneState.elapsedMillis>=0){long seconds=phoneState.elapsedMillis/1000;elapsed=String.format(java.util.Locale.ROOT,"%02d:%02d",seconds/60,seconds%60);}
        Runnable reject=viewState==kr.blackr.split.phone.PhoneCard.CallState.ACTIVE?phoneEndAction():phoneAction(2);
        String caller=viewState==kr.blackr.split.phone.PhoneCard.CallState.INCOMING&&(phonePrivacy==1||!displayedCaller.isEmpty())?displayedCaller:phoneState.caller;
        phoneCard.render(viewState,caller,elapsed,phonePrivacy==1,phonePrivacy<0?null:phoneAction(4),phoneAction(1),reject,null,phoneAction(3));
    }
    private Runnable phoneEndAction(){final long targetCall=phoneFeed==null?0:phoneFeed.activeCallToken();if(targetCall==0||phoneEndControl==null||!phoneEndControl.canEnd())return null;return new Runnable(){public void run(){if(worker!=null)worker.post(new Runnable(){public void run(){if(phoneFeed!=null&&phoneFeed.activeCallToken()==targetCall&&phoneEndControl!=null)phoneEndControl.endActiveCall();}});}};}
    private Runnable phoneAction(final int action){final long targetSession=phoneSession;if(targetSession<=0||(phoneCapabilities&(1<<(action-1)))==0)return null;return new Runnable(){public void run(){if(worker==null)return;worker.post(new Runnable(){public void run(){try{Bundle request=new Bundle();request.putInt("action",action);request.putLong("session",targetSession);context.getContentResolver().call(CONFIG,"phone_bridge_command",null,request);}catch(RuntimeException ignored){}}});}};}
    private void postPhoneHeartbeat(){Handler target=worker;if(target==null)return;target.post(new Runnable(){public void run(){try{Bundle beat=new Bundle();beat.putBoolean("ready",phonePanelReady);beat.putBoolean("willing",phoneHostWilling);beat.putLong("session",phoneSession);context.getContentResolver().call(CONFIG,"phone_bridge_panel",null,beat);}catch(RuntimeException ignored){}}});}
    /** Read on the configuration worker, not on the system UI thread. */
    private android.content.ComponentName readForegroundActivity(){
        try{android.app.ActivityManager manager=(android.app.ActivityManager)context.getSystemService(Context.ACTIVITY_SERVICE);java.util.List<android.app.ActivityManager.RunningTaskInfo> tasks=manager==null?null:manager.getRunningTasks(1);if(tasks==null||tasks.isEmpty()||tasks.get(0).topActivity==null)return null;
            return tasks.get(0).topActivity;
        }catch(RuntimeException e){return null;}
    }
    private Boolean readNewBoot(){
        if(bootStateReady)return null;
        try{java.io.BufferedReader reader=new java.io.BufferedReader(new java.io.FileReader("/proc/sys/kernel/random/boot_id"));String id;try{id=reader.readLine();}finally{reader.close();}
            if(id==null||!id.matches("[0-9a-fA-F-]{36}"))return null;android.content.SharedPreferences prefs=context.getSharedPreferences("custom-split-lifecycle",Context.MODE_PRIVATE);String previous=prefs.getString("boot_id","");
            boolean newBoot=!id.equals(previous)&&(!previous.isEmpty()||SystemClock.elapsedRealtime()<120000);if(!prefs.edit().putString("boot_id",id).commit())return null;return Boolean.valueOf(newBoot);
        }catch(Exception e){return null;}
    }
    private void attach(FrameLayout target) {
        FrameLayout surface = new FrameLayout(context);
        LinearLayout layout = new LinearLayout(context); layout.setOrientation(LinearLayout.VERTICAL);
        surface.addView(layout,new FrameLayout.LayoutParams(-1,-1));
        layout.setBackgroundColor(lightTheme ? 0xff45545f : 0xff20242b);
        title = new TextView(context); title.setTextColor(lightTheme ? 0xfff5f6f4 : -1); title.setTextSize(22); title.setGravity(Gravity.CENTER); title.setVisibility(View.GONE);
        
        stockButton=StockPanelCover.switchButton(context,lightTheme,"순정 화면으로 전환");
        stockButton.setOnClickListener(new View.OnClickListener(){public void onClick(View v){if(cover.showStock() && pager!=null)pager.setVisible(false);}});
        if(showStockButton){
            FrameLayout.LayoutParams buttonAt=new FrameLayout.LayoutParams(60,56,Gravity.TOP|Gravity.RIGHT);
            buttonAt.setMargins(0,14,16,0);
            surface.addView(stockButton,buttonAt);
        }
        status = new TextView(context); status.setTextColor(0xffffca80); status.setTextSize(16); status.setGravity(Gravity.CENTER);
        status.setVisibility(View.GONE); layout.addView(status, new LinearLayout.LayoutParams(-1, 40));
        FrameLayout body = new FrameLayout(context);
        indicator = new LinearLayout(context); indicator.setOrientation(LinearLayout.VERTICAL); indicator.setGravity(Gravity.CENTER);
        PageSwipeFrame gesture = new PageSwipeFrame(context); FrameLayout host = new FrameLayout(context);
        gesture.addView(host, new FrameLayout.LayoutParams(-1, -1));body.addView(gesture,new FrameLayout.LayoutParams(-1,-1));
        FrameLayout.LayoutParams dots=new FrameLayout.LayoutParams(8,-2,Gravity.LEFT|Gravity.CENTER_VERTICAL);
        dots.leftMargin=4;body.addView(indicator,dots);
        layout.addView(body, new LinearLayout.LayoutParams(-1, 0, 1));
        surface.addView(title,new FrameLayout.LayoutParams(-1,48,Gravity.TOP));
        if(showStockButton)stockButton.bringToFront();
        if(mediaPage){
            mediaCard=new kr.blackr.split.media.MediaCard(context,lightTheme);
            mediaCard.bindActions(new kr.blackr.split.media.MediaCard.Actions(){
                public void openPlayer(){mediaController.openPlayer();}
                public void skip(boolean forward){mediaController.skip(forward);}
            });
            mediaCard.setToggle(new Runnable(){public void run(){mediaController.toggle();}},false);
            refreshMediaActions();
        }
        pager = new AddonPager(context, host, new AddonPager.Listener() {
            public void onPage(int current,int count,String name) {
                mediaPageVisible=mediaPage && current>0 && current==count-(climatePage?1:0);
                title.setText(name); title.setVisibility(name.isEmpty() ? View.GONE : View.VISIBLE);
                indicator.removeAllViews();
                for (int i=1;i<=count;i++) { View dot=new View(context);
                    android.graphics.drawable.GradientDrawable circle=new android.graphics.drawable.GradientDrawable();
                    circle.setShape(android.graphics.drawable.GradientDrawable.OVAL);
                    circle.setColor(i==current?(lightTheme?0xff007e70:0xff7fe4d0):(lightTheme?0xff93a4a6:0xff657680));
                    dot.setBackground(circle);
                    LinearLayout.LayoutParams size=new LinearLayout.LayoutParams(6,6);size.setMargins(0,7,0,7);
                    indicator.addView(dot,size); }
            }
            public void onStatus(String value) { status.setText(value); status.setVisibility(value.isEmpty() ? View.GONE : View.VISIBLE); }
        });
        phonePanel=new kr.blackr.split.phone.PhoneReplyPanel(context,lightTheme);phoneCard=phonePanel.phone();renderPhone();
        phoneOverlay=new kr.blackr.split.phone.PhonePanelOverlay(host,phonePanel,new kr.blackr.split.phone.PhonePanelOverlay.PageLifecycle(){public void setVisible(boolean visible){if(pager!=null)pager.setVisible(visible);}});
        climatePopupCard=createClimateCard();
        climateOverlay=new kr.blackr.split.phone.PhonePanelOverlay(host,climatePopupCard,new kr.blackr.split.phone.PhonePanelOverlay.PageLifecycle(){public void setVisible(boolean visible){if(pager!=null)pager.setVisible(visible);}});
        if(mediaPage){mediaCard.setTag("media");pager.setExtraPage(mediaCard,"");}
        if(climatePage){
            climateCard=createClimateCard();
            climateCard.setTag("climate");
            pager.addExtraPage(climateCard,"");
        }
        pager.setLightTheme(lightTheme);
        gesture.setOnPage(new PageSwipeFrame.OnPage() { public boolean onMove(int delta) { if(pager==null || climateRequest!=0 || (climateOverlay!=null&&climateOverlay.isShowing()) || !pager.move(delta))return false;
            String selected=pager.selectedKey();
            if(selected!=null)context.getSharedPreferences("custom_split_pages",0).edit().putString("last_page",selected).apply();
            return true; }});
        if (!cover.attach(target, surface, new StockPanelCover.Listener() { public void close() { stockClose(); }})) { pager.close(); pager = null; return; }
        parent = target; updatePages(); pager.restoreSelection(context.getSharedPreferences("custom_split_pages",0).getString("last_page",null)); pager.setVisible(true); if(mediaPageVisible && mediaController!=null)mediaController.start();
    }
    private kr.blackr.split.climate.ClimateCard createClimateCard(){
        return new kr.blackr.split.climate.ClimateCard(context,lightTheme,new kr.blackr.split.climate.ClimateCard.Actions(){
            public void request(final int action){
                final long session=climateSession,epoch=climateEpoch;
                if(session<=0||worker==null)return;
                worker.post(new Runnable(){public void run(){try{
                    if(epoch!=climateEpoch || session!=climateSession)return;
                    Bundle request=new Bundle();request.putLong("session",session);request.putInt("action",action);
                    Bundle result=context.getContentResolver().call(CONFIG,"climate_bridge_command",null,request);
                    if(result!=null && result.getLong("sequence",0)>0){
                        feedbackEpoch=epoch;feedbackSession=session;
                        climateFeedbackUntil=SystemClock.elapsedRealtime()+1500;
                        worker.removeCallbacks(climateFeedback);worker.post(climateFeedback);
                    }
                }catch(RuntimeException ignored){}}});
            }
        });
    }
    private long climateFeedbackUntil, feedbackEpoch, feedbackSession;
    private final Runnable climateFeedback=new Runnable(){public void run(){
        final long epoch=feedbackEpoch,session=feedbackSession;
        if(epoch!=climateEpoch || session!=climateSession || SystemClock.elapsedRealtime()>=climateFeedbackUntil)return;
        try{
            final Bundle response=context.getContentResolver().call(CONFIG,"climate_bridge_state",null,null);
            if(response!=null && response.getLong("session",0)==session){
                final int[] confirmed=response.getIntArray("state");
                ui.post(new Runnable(){public void run(){
                    if(epoch!=climateEpoch || session!=climateSession)return;
                    if(climateCard!=null)climateCard.render(confirmed);
                    if(climatePopupCard!=null)climatePopupCard.render(confirmed);
                }});
            }
        }catch(RuntimeException ignored){}
        worker.postDelayed(this,100);
    }};
    private void closeClimatePopup(boolean restorePanel){
        final boolean closePanel=restorePanel&&climateOpenedPanel;
        if(!restorePanel)climateOpenedPanel=false;
        climateRequest=0;
        final kr.blackr.split.climate.ClimateCard closingCard=climatePopupCard;
        Runnable finish=new Runnable(){public void run(){
            if(climateRequest!=0||closingCard!=climatePopupCard)return;
            climateOpenedPanel=false;
            climateShownRequest=0;
            if(climateOverlay!=null)climateOverlay.hide();
            if(closingCard!=null)closingCard.setTranslationX(0);
            if(closePanel&&phoneState.kind!=kr.blackr.split.core.PhoneState.Kind.INCOMING&&phoneState.kind!=kr.blackr.split.core.PhoneState.Kind.ACTIVE&&callGuard!=null&&!callGuard.stockRequired()&&Settings.System.getInt(context.getContentResolver(),"split_screen_status",-1)==1)stockClose();
        }};
        if(restorePanel&&closingCard!=null&&climateOverlay!=null&&climateOverlay.isShowing())
            closingCard.animate().translationX(closingCard.getWidth()).setDuration(250).withEndAction(finish).start();
        else finish.run();
    }
    private void updateReservation(View root){
        if(!themeEnabled||!mediaBottom||cover.showingStock()){releaseReservation();return;}
        if(!geometryPreparing){geometryPreparing=true;postHeartbeat();}
        if(reservedRoot!=null && reservedRoot!=root){releaseReservation();if(reservedRoot!=null)return;}
        if(reservedRoot==null){geometrySafe=false;if(heightLease.acquire(root,PanelHeightLease.BAR_TOP))reservedRoot=root;return;}
        int[] location=new int[2];root.getLocationOnScreen(location);
        boolean safe=root.isShown() && location[0]==1276 && location[1]==0 && root.getWidth()==644 && root.getHeight()==PanelHeightLease.BAR_TOP;
        if(safe!=geometrySafe){geometrySafe=safe;postHeartbeat();}
        if(!geometrySafe){ViewGroup.LayoutParams raw=root.getLayoutParams();
            if(!(raw instanceof WindowManager.LayoutParams) || ((WindowManager.LayoutParams)raw).height!=PanelHeightLease.BAR_TOP)releaseReservation();}
    }
    private void postHeartbeat(){
        if(worker==null)return;
        worker.post(new Runnable(){public void run(){try{Bundle beat=new Bundle();beat.putBoolean("active",geometrySafe);beat.putBoolean("preparing",geometryPreparing);context.getContentResolver().call(CONFIG,"theme_bar_heartbeat",null,beat);}catch(RuntimeException ignored){}}});
    }
    private void releaseReservation(){
        boolean hadState=geometrySafe||geometryPreparing; geometrySafe=false;geometryPreparing=false;
        if(hadState)postHeartbeat();
        if(reservedRoot!=null && heightLease.release())reservedRoot=null;
        else if(reservedRoot!=null && (!(reservedRoot.getLayoutParams() instanceof WindowManager.LayoutParams) || ((WindowManager.LayoutParams)reservedRoot.getLayoutParams()).height!=PanelHeightLease.BAR_TOP))reservedRoot=null;
    }
    private ArrayList<String> shownKeys = new ArrayList<String>();
    private void updatePages() {
        if (pager == null || shownKeys.equals(keys)) return;
        List<AddonDiscovery.Addon> found = AddonDiscovery.find(context), selected = new ArrayList<AddonDiscovery.Addon>();
        for (String key : keys) for (AddonDiscovery.Addon addon : found) if (key.equals(addon.key())) selected.add(addon);
        pager.setPages(selected); shownKeys = new ArrayList<String>(keys);
    }
    private void detach() {
        dismissApps();
        climateEpoch++;
        if(climateShownRequest!=0){climateShownRequest=0;climateRequest=0;}
        if(phonePanelReady){phonePanelReady=false;postPhoneHeartbeat();}
        releaseReservation();
        if(phoneOverlay!=null){phoneOverlay.close();phoneOverlay=null;}
        if(climateOverlay!=null){climateOverlay.close();climateOverlay=null;}
        climatePopupCard=null;
        if(phonePanel!=null){phonePanel.close();phonePanel=null;}
        if (mediaController!=null)mediaController.stop(); mediaCard=null;phoneCard=null;climateCard=null;mediaPageVisible=false;
        if (pager != null) { pager.close(); pager = null; }
        cover.release(); parent = null; indicator = null; title = null; status = null;stockButton=null;shownKeys.clear();
    }
    private boolean stockClose() {
        try {
            View root = window("SS_Button_Window", 2026);
            if (!(root instanceof ViewGroup)) return false;
            ViewGroup group = (ViewGroup) root;
            for (int i=0;i<Math.min(2,group.getChildCount());i++) {
                View target=group.getChildAt(i);
                if (!(target instanceof android.widget.ImageButton) || !target.isShown()) continue;
                long now=SystemClock.uptimeMillis();float x=target.getWidth()/2f,y=target.getHeight()/2f;
                MotionEvent down=MotionEvent.obtain(now,now,MotionEvent.ACTION_DOWN,x,y,0), up=MotionEvent.obtain(now,now+30,MotionEvent.ACTION_UP,x,y,0);
                try { boolean handled=target.dispatchTouchEvent(down);return target.dispatchTouchEvent(up)&&handled; } finally { down.recycle();up.recycle(); }
            }
        } catch (ReflectiveOperationException ignored) { } catch (RuntimeException ignored) { }
        return false;
    }
    private static View window(String title,int type) throws ReflectiveOperationException {
        Class<?> cls=Class.forName("android.view.WindowManagerGlobal");Object global=cls.getMethod("getInstance").invoke(null);
        Field field=cls.getDeclaredField("mViews");field.setAccessible(true);Object views=field.get(global);
        int count=views instanceof List ? ((List<?>)views).size() : Array.getLength(views);
        for(int i=0;i<count;i++) {
            Object item=views instanceof List ? ((List<?>)views).get(i) : Array.get(views,i);
            if (!(item instanceof View)) continue;
            View v=(View)item;ViewGroup.LayoutParams p=v.getLayoutParams();
            if (p instanceof WindowManager.LayoutParams) {
                WindowManager.LayoutParams w=(WindowManager.LayoutParams)p;
                if (title.contentEquals(w.getTitle()) || (type==2045 && w.type==type && v.getWidth()>0)) return v;
            }
        }
        return null;
    }
}

package kr.blackr.split;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.ComponentName;
import android.content.pm.PackageManager;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.Process;
import android.os.SystemClock;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

/** Configuration for the system panel, plus a close request from an enabled add-on. */
public final class PanelConfigProvider extends ContentProvider {
    public static final String AUTHORITY = "kr.blackr.customsplit.config";
    public static final Uri URI = Uri.parse("content://" + AUTHORITY);
    private static long closeAt, themeBarAt, themePreparingAt, themeVisibleAt;
    private static final kr.blackr.split.core.PhoneBridgeState phoneBridge=new kr.blackr.split.core.PhoneBridgeState();
    private static final kr.blackr.split.core.ClimateBridgeState climateBridge=new kr.blackr.split.core.ClimateBridgeState();
    private static android.os.ResultReceiver pickerHost;
    private static long pickerHostAt;
    @Override public boolean onCreate() { return true; }
    @Override public Bundle call(String method, String arg, Bundle extras) {
        int caller = Binder.getCallingUid();
        SharedPreferences prefs = getContext().getSharedPreferences("split-widgets", 0);
        if ("apps_picker_host".equals(method)) {
            int navUid;
            try { navUid=getContext().getPackageManager().getApplicationInfo("com.mnsoft.navi",0).uid; }
            catch(PackageManager.NameNotFoundException missing){return new Bundle();}
            if(caller!=navUid)throw new SecurityException("navigation only");
            Bundle response=new Bundle();
            synchronized(PanelConfigProvider.class){
                if(SystemClock.elapsedRealtime()-pickerHostAt<=2500)response.putParcelable("host",pickerHost);
            }
            return response;
        }
        if("climate_display".equals(method)) {
            boolean climate=false;
            try { climate=getContext().getPackageManager().getApplicationInfo("com.hkmc.telematics.service.apps.climate",0).uid==caller; }
            catch(PackageManager.NameNotFoundException ignored) { }
            if(!climate&&caller!=Process.SYSTEM_UID&&caller!=Process.myUid())throw new SecurityException("climate only");
            String mode=prefs.getString("climate-display","stock");
            if(!"stock".equals(mode)&&!"popup".equals(mode)&&!"split".equals(mode))mode="stock";
            Bundle out=new Bundle();out.putString("mode",mode);
            out.putBoolean("page",prefs.getBoolean("climate-page",false));
            return out;
        }
        if(method!=null&&method.startsWith("climate_bridge_")) {
            boolean climate=false;
            try { climate=getContext().getPackageManager().getApplicationInfo("com.hkmc.telematics.service.apps.climate",0).uid==caller; }
            catch(PackageManager.NameNotFoundException ignored) { }
            long now=SystemClock.elapsedRealtime();Bundle out=new Bundle();
            synchronized(climateBridge) {
                if("climate_bridge_publish".equals(method)) {
                    if(!climate)throw new SecurityException("climate only");
                    long session=extras==null?0:extras.getLong("session",0);
                    climateBridge.publish(now,session,extras==null?null:extras.getIntArray("state"));
                    out.putInt("command",climateBridge.take(now,session));
                    return out;
                }
                if("climate_bridge_retire".equals(method)) {
                    if(!climate)throw new SecurityException("climate only");
                    climateBridge.retire(extras==null?0:extras.getLong("session",0));
                    return out;
                }
                if("climate_bridge_open".equals(method)||"climate_bridge_close".equals(method)||"climate_bridge_panel_status".equals(method)) {
                    if(!climate)throw new SecurityException("climate only");
                    long request=extras==null?0:extras.getLong("request",0);
                    if("climate_bridge_open".equals(method)){
                        if("split".equals(prefs.getString("climate-display","stock"))&&prefs.getBoolean("panel-active",false))request=climateBridge.openPanel(now);
                        else request=0;
                        out.putLong("request",request);
                    }else if("climate_bridge_close".equals(method))climateBridge.closePanel(request);
                    out.putBoolean("shown",climateBridge.panelShown(now,request));
                    out.putBoolean("closed",climateBridge.panelClosed(request));
                    return out;
                }
                if(caller!=Process.SYSTEM_UID)throw new SecurityException("split only");
                if("climate_bridge_host".equals(method)) {
                    climateBridge.host(now,extras!=null&&extras.getBoolean("available",false),extras==null?0:extras.getLong("shown",0));
                    out.putLong("request",climateBridge.panelRequest(now));
                    out.putBoolean("wanted",climateBridge.panelWanted(now));
                    return out;
                }
                if("climate_bridge_state".equals(method)) {
                    out.putLong("session",climateBridge.session(now));
                    out.putIntArray("state",climateBridge.snapshot(now));
                    return out;
                }
                if("climate_bridge_command".equals(method)) {
                    out.putLong("sequence",climateBridge.enqueue(now,extras==null?0:extras.getLong("session",0),extras==null?0:extras.getInt("action",0)));
                    return out;
                }
            }
            throw new IllegalArgumentException("unknown climate bridge method");
        }
        if(method!=null&&method.startsWith("phone_bridge_")){
            boolean phone=false;try{phone=getContext().getPackageManager().getApplicationInfo("com.hkmc.bluetooth",0).uid==caller;}catch(PackageManager.NameNotFoundException ignored){}
            boolean split=caller==Process.SYSTEM_UID;long now=SystemClock.elapsedRealtime();Bundle out=new Bundle();
            synchronized(phoneBridge){
                if("phone_bridge_phone".equals(method)){if(!phone)throw new SecurityException("phone only");phoneBridge.phoneHeartbeat(now,extras==null?0:extras.getInt("capabilities",0),extras==null?null:extras.getString("caller"),extras==null?-1:extras.getInt("privacy",-1),extras==null?0:extras.getLong("session",0));out.putBoolean("panel_ready",phoneBridge.panelReady(now));out.putBoolean("host_available",phoneBridge.hostAvailable(now));out.putInt("command",phoneBridge.take(now));return out;}
                if("phone_bridge_panel".equals(method)){if(!split)throw new SecurityException("split only");phoneBridge.hostHeartbeat(now,extras!=null&&extras.getBoolean("willing",false));phoneBridge.panelHeartbeat(now,extras!=null&&extras.getBoolean("ready",false),extras==null?0:extras.getLong("session",0));out.putInt("capabilities",phoneBridge.capabilities(now));out.putString("caller",phoneBridge.caller(now));out.putInt("privacy",phoneBridge.privacy(now));out.putLong("session",phoneBridge.session(now));return out;}
                if("phone_bridge_command".equals(method)){if(!split)throw new SecurityException("split only");out.putLong("sequence",phoneBridge.enqueue(now,extras==null?0:extras.getInt("action",0),extras==null?0:extras.getLong("session",0)));return out;}
            }
            throw new IllegalArgumentException("unknown phone bridge method");
        }
        if ("theme_bar_heartbeat".equals(method)) {
            if(caller!=Process.SYSTEM_UID)throw new SecurityException("system only");
            boolean active=extras!=null&&extras.getBoolean("active",false);
            boolean preparing=extras!=null&&extras.getBoolean("preparing",false);
            synchronized(PanelConfigProvider.class){long now=SystemClock.elapsedRealtime();themeBarAt=active?now:0;themePreparingAt=preparing?now:0;}
            return new Bundle();
        }
        if ("theme_bar_visible".equals(method)) {
            boolean nav=false;try{nav=getContext().getPackageManager().getApplicationInfo("com.mnsoft.navi",0).uid==caller;}catch(PackageManager.NameNotFoundException ignored){}
            if(!nav)throw new SecurityException("navigation only");
            boolean visible=extras!=null&&extras.getBoolean("visible",false);
            synchronized(PanelConfigProvider.class){themeVisibleAt=visible?SystemClock.elapsedRealtime():0;}
            return new Bundle();
        }
        if ("theme_bar_state".equals(method)) {
            boolean allowed=caller==Process.SYSTEM_UID||caller==Process.myUid();
            if(!allowed)try{allowed=getContext().getPackageManager().getApplicationInfo("com.mnsoft.navi",0).uid==caller;}catch(PackageManager.NameNotFoundException ignored){}
            if(!allowed)throw new SecurityException("navigation only");
            Bundle out=new Bundle();long now=SystemClock.elapsedRealtime();
            synchronized(PanelConfigProvider.class){out.putBoolean("configured",prefs.getBoolean("panel-active",false)&&MediaOptions.keepBar(prefs)&&modEnabled());out.putBoolean("active",themeBarAt>0&&now>=themeBarAt&&now-themeBarAt<=2500);out.putBoolean("visible",themeVisibleAt>0&&now>=themeVisibleAt&&now-themeVisibleAt<=2500);out.putBoolean("preparing",themePreparingAt>0&&now>=themePreparingAt&&now-themePreparingAt<=2500);out.putBoolean("allow_other_apps",false);}
            return out;
        }
        if ("request_close".equals(method)) {
            if (!prefs.getBoolean("panel-active",false) || !allowedAddon(caller,prefs)) throw new SecurityException("not an enabled widget");
            synchronized (PanelConfigProvider.class) {long now=SystemClock.elapsedRealtime();if(now-closeAt>=1000)closeAt=now;}
            return new Bundle();
        }
        if (caller != Process.SYSTEM_UID && caller != Process.myUid()) throw new SecurityException("system only");
        if ("apps_picker_register".equals(method)) {
            if(caller!=Process.SYSTEM_UID)throw new SecurityException("system only");
            android.os.ResultReceiver host=extras==null?null:(android.os.ResultReceiver)extras.getParcelable("apps_host");
            synchronized(PanelConfigProvider.class){
                pickerHost=host;
                pickerHostAt=SystemClock.elapsedRealtime();
            }
            return new Bundle();
        }
        if (!"snapshot".equals(method)) throw new IllegalArgumentException("unknown method");
        BuiltinDefaults.ensure(prefs);
        Set<String> enabled = prefs.getStringSet("enabled", new HashSet<String>());
        ArrayList<String> selected = new ArrayList<String>();
        for (String key : prefs.getString("order", "").split(",")) {
            if (enabled.contains(key) && !selected.contains(key)) selected.add(key);
        }
        Bundle result = new Bundle();
        result.putBoolean("active", prefs.getBoolean("panel-active", false));
        result.putBoolean("rounded_panel",prefs.getBoolean("rounded-panel",true));
        result.putBoolean("show_stock_button",prefs.getBoolean("show-stock-button",true));
        result.putString("theme", prefs.getString("theme", "dark"));
        boolean page = MediaOptions.page(prefs), keepBar = MediaOptions.keepBar(prefs);
        result.putBoolean("media_page_enabled", page);
        result.putBoolean("climate_page_enabled", prefs.getBoolean("climate-page",false));
        result.putBoolean("keep_bottom_bar", keepBar);
        result.putString("media_mode", page ? "page" : keepBar ? "bottom" : "off");
        result.putStringArrayList("selected", selected);
        synchronized (PanelConfigProvider.class) { result.putLong("close_at",closeAt); }
        return result;
    }
    private boolean modEnabled(){
        try{java.io.FileInputStream in=new java.io.FileInputStream("/data/hmgapi/public/state.json");try{java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();byte[] buffer=new byte[4096];int n;while((n=in.read(buffer))!=-1){if(out.size()+n>131072)return false;out.write(buffer,0,n);}org.json.JSONObject root=new org.json.JSONObject(new String(out.toByteArray(),"UTF-8"));org.json.JSONObject mods=root.optJSONObject("mods");org.json.JSONObject mod=mods==null?null:mods.optJSONObject("custom-split-main");return mod!=null&&Boolean.TRUE.equals(mod.opt("enabled"));}finally{in.close();}}catch(Exception e){return false;}catch(LinkageError e){return false;}
    }
    private boolean allowedAddon(int uid,SharedPreferences prefs) {
        if(uid==Process.SYSTEM_UID||uid==Process.myUid())return true;
        Set<String> enabled=prefs.getStringSet("enabled",new HashSet<String>());
        for(String key:prefs.getString("order","").split(",")){
            if(!enabled.contains(key))continue;int delimiter=key.indexOf('#');if(delimiter<=0)continue;
            ComponentName component=ComponentName.unflattenFromString(key.substring(0,delimiter));if(component==null)continue;
            try { if(getContext().getPackageManager().getApplicationInfo(component.getPackageName(),0).uid==uid)return true; }
            catch(PackageManager.NameNotFoundException ignored) { }
        }
        return false;
    }
    @Override public Cursor query(Uri u,String[] p,String s,String[] a,String o){throw new UnsupportedOperationException();}
    @Override public String getType(Uri u){return null;}
    @Override public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
    @Override public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}
    @Override public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
}

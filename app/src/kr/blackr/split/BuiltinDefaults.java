package kr.blackr.split;

import android.content.ComponentName;
import android.content.SharedPreferences;
import java.util.HashSet;
import java.util.Set;

/** One-time addition of built-in pages without undoing later user choices. */
final class BuiltinDefaults {
 private static final String MARKER="builtin-clock-default-v1";
 private static final String CLOCK=new ComponentName("kr.blackr.customsplit","kr.blackr.split.clock.ClockWidgetService").flattenToString()+"#clock";
 private BuiltinDefaults(){}
 static synchronized void ensure(SharedPreferences prefs){
  if(prefs.getBoolean(MARKER,false))return;
  String order=prefs.getString("order","");boolean seen=false;
  for(String key:order.split(","))if(CLOCK.equals(key)){seen=true;break;}
  Set<String> enabled=new HashSet<String>(prefs.getStringSet("enabled",new HashSet<String>()));
  if(!seen){enabled.add(CLOCK);order=order.isEmpty()?CLOCK:order+","+CLOCK;}
  prefs.edit().putString("order",order).putStringSet("enabled",enabled).putBoolean(MARKER,true).commit();
 }
}

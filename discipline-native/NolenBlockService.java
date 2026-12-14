package io.github.meowwei2008.nolen;
import android.accessibilityservice.AccessibilityService;
import android.content.*;
import android.content.pm.ResolveInfo;
import android.os.*;
import android.provider.Settings;
import android.telecom.TelecomManager;
import android.view.accessibility.AccessibilityEvent;
import org.json.*;
import java.text.SimpleDateFormat;
import java.util.*;
public class NolenBlockService extends AccessibilityService {
 private final Handler h=new Handler(Looper.getMainLooper()); private String foreground=""; private long lastAction=-2000;
 static volatile long heartbeat=0; static volatile boolean connected=false; static volatile int blocks=0; static volatile String lastError="";
 private final Runnable tick=new Runnable(){public void run(){heartbeat=SystemClock.elapsedRealtime();enforce();h.postDelayed(this,500);}};
 @Override protected void onServiceConnected(){connected=true;heartbeat=SystemClock.elapsedRealtime();foreground="";lastAction=-2000;h.removeCallbacks(tick);h.post(tick);}
 @Override public void onAccessibilityEvent(AccessibilityEvent e){if(e.getEventType()==AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED&&e.getPackageName()!=null){String p=e.getPackageName().toString(); if(!p.equals(foreground)){foreground=p;lastAction=-2000;} enforce();}}
 @Override public void onInterrupt(){}
 @Override public void onDestroy(){connected=false;heartbeat=0;h.removeCallbacks(tick);super.onDestroy();}
 private boolean exempt(String p){
  if(p.equals(getPackageName())||p.equals("android")||p.equals("com.android.systemui")||p.equals("com.android.settings")||p.contains("permissioncontroller")||p.equals("com.android.phone")||p.equals("com.android.server.telecom"))return true;
  ResolveInfo home=getPackageManager().resolveActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),0);if(home!=null&&home.activityInfo!=null&&p.equals(home.activityInfo.packageName))return true;
  String ime=Settings.Secure.getString(getContentResolver(),Settings.Secure.DEFAULT_INPUT_METHOD);if(ime!=null&&ime.startsWith(p+"/"))return true;
  TelecomManager t=(TelecomManager)getSystemService(TELECOM_SERVICE);return t!=null&&(p.equals(t.getDefaultDialerPackage())||p.equals(t.getSystemDialerPackage()));
 }
 private boolean matches(JSONObject r,String p){JSONArray a=r.optJSONArray("apps");boolean present=false;if(a!=null)for(int j=0;j<a.length();j++)if(p.equals(a.optString(j)))present=true;return "white".equals(r.optString("policy"))?!present:"black".equals(r.optString("policy"))&&present;}
 private boolean blocked(String p)throws JSONException{
  JSONObject d=new JSONObject(getSharedPreferences("discipline",0).getString("snapshot","{}"));JSONArray runs=d.optJSONArray("runs"),rules=d.optJSONArray("schedules"); Set<String> known=new HashSet<>();
  if(runs!=null)for(int j=0;j<runs.length();j++){JSONObject run=runs.getJSONObject(j);known.add(run.optString("key"));if("pending".equals(run.optString("status"))&&matches(run.getJSONObject("rule"),p))return true;}
  Calendar now=Calendar.getInstance();String day=new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(now.getTime()),time=new SimpleDateFormat("HH:mm",Locale.US).format(now.getTime());int weekday=now.get(Calendar.DAY_OF_WEEK)-1;
  if(rules!=null)for(int i=0;i<rules.length();i++){JSONObject r=rules.getJSONObject(i);if(!r.optBoolean("enabled")||!r.optBoolean("eligible")||known.contains(r.optString("id")+":"+day)||time.compareTo(r.optString("time","99:99"))<0)continue;JSONArray days=r.optJSONArray("days");if(days!=null)for(int j=0;j<days.length();j++)if(days.optInt(j,-1)==weekday&&matches(r,p))return true;}
  return false;
 }
 private void enforce(){try{String p=foreground;if(p.isEmpty()||exempt(p)||!blocked(p))return;long now=SystemClock.elapsedRealtime();if(now-lastAction<750)return;lastAction=now;if(performGlobalAction(GLOBAL_ACTION_HOME)){blocks++;lastError="";}else lastError="HOME action rejected";}catch(Exception e){lastError=e.getClass().getSimpleName();/* Fail open if snapshot/system is unavailable. */}}
}
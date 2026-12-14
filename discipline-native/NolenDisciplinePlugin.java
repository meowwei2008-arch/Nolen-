package io.github.meowwei2008.nolen;
import android.content.*;
import android.content.pm.*;
import android.provider.Settings;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.view.accessibility.AccessibilityManager;
import com.getcapacitor.*;
import com.getcapacitor.annotation.CapacitorPlugin;
import org.json.JSONObject;
import java.util.*;
@CapacitorPlugin(name="NolenDiscipline")
public class NolenDisciplinePlugin extends Plugin {
 @PluginMethod public void sync(PluginCall call) {
  String raw=call.getString("payload");
  try { if(raw==null) throw new IllegalArgumentException(); JSONObject x=new JSONObject(raw); x.getJSONArray("schedules"); x.getJSONArray("runs");
   if(!getContext().getSharedPreferences("discipline",0).edit().putString("snapshot",raw).commit())throw new IllegalStateException("storage");
   AccessibilityManager m=(AccessibilityManager)getContext().getSystemService(Context.ACCESSIBILITY_SERVICE);
   boolean enabled=false; for(AccessibilityServiceInfo i:m.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK))if(i.getResolveInfo().serviceInfo.packageName.equals(getContext().getPackageName())&&i.getResolveInfo().serviceInfo.name.endsWith("NolenBlockService"))enabled=true;
   JSObject r=new JSObject();r.put("enabled",enabled);r.put("alive",NolenBlockService.connected && android.os.SystemClock.elapsedRealtime()-NolenBlockService.heartbeat<5000);r.put("blocks",NolenBlockService.blocks);r.put("lastError",NolenBlockService.lastError);call.resolve(r);
  }catch(Exception e){call.reject("Invalid discipline snapshot",e);}
 }
 @PluginMethod public void openSettings(PluginCall c){try{getActivity().startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));c.resolve();}catch(Exception e){c.reject("無法開啟設定",e);}}
 @PluginMethod public void apps(PluginCall c){try{PackageManager pm=getContext().getPackageManager(); Intent i=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER); JSArray a=new JSArray();Set<String> seen=new HashSet<>();
  for(ResolveInfo r:pm.queryIntentActivities(i,0)){String pkg=r.activityInfo.packageName;if(!seen.add(pkg))continue;JSObject j=new JSObject();j.put("pkg",pkg);j.put("label",r.loadLabel(pm).toString());a.put(j);}JSObject result=new JSObject();result.put("apps",a);c.resolve(result);
 }catch(Exception e){c.reject("無法取得 App",e);}}
}
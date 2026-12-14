package com.mocktoggle;
import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.graphics.Rect;
import java.util.Locale;
import android.view.accessibility.*;
import android.os.*;
import android.content.*;
import android.provider.Settings;
import android.widget.Toast;
public class MockService extends AccessibilityService {
 static MockService instance;
 final Handler h=new Handler(Looper.getMainLooper());
 int phase=0, attempts=0, desired=-1; String diagnostic=""; boolean toggle; boolean jumpTried;
 public void onServiceConnected(){instance=this;}
 public void onDestroy(){instance=null;h.removeCallbacksAndMessages(null);super.onDestroy();}
 public void onInterrupt(){phase=0;h.removeCallbacksAndMessages(null);}
 void begin(boolean change){h.removeCallbacksAndMessages(null);phase=1;attempts=0;jumpTried=false;diagnostic="Opening Developer options";toggle=change;desired=-1;Intent i=new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);try{startActivity(i);h.postDelayed(this::step,700);}catch(Exception e){fail("Developer options unavailable");}}
 public void onAccessibilityEvent(AccessibilityEvent e){}
 AccessibilityNodeInfo find(AccessibilityNodeInfo n,String text){if(n==null)return null;CharSequence t=n.getText();if(t!=null&&t.toString().trim().toLowerCase(Locale.ROOT).contains(text.toLowerCase(Locale.ROOT)))return n;for(int i=0;i<n.getChildCount();i++){AccessibilityNodeInfo x=find(n.getChild(i),text);if(x!=null)return x;}return null;}
 AccessibilityNodeInfo exact(AccessibilityNodeInfo n,String text){
 if(n==null)return null;
 CharSequence t=n.getText();
 if(t!=null&&text.equalsIgnoreCase(t.toString().trim())&&n.isVisibleToUser())return n;
 for(int i=0;i<n.getChildCount();i++){AccessibilityNodeInfo x=exact(n.getChild(i),text);if(x!=null)return x;}
 return null;
 }
 boolean click(AccessibilityNodeInfo n){if(n==null)return false;Rect b=new Rect();n.getBoundsInScreen(b);for(;n!=null;n=n.getParent())if(n.isClickable()&&n.performAction(AccessibilityNodeInfo.ACTION_CLICK))return true;if(b.isEmpty())return false;Path p=new Path();p.moveTo(b.centerX(),b.centerY());return dispatchGesture(new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(p,0,80)).build(),null,null);}
 void swipe(){int w=getResources().getDisplayMetrics().widthPixels, height=getResources().getDisplayMetrics().heightPixels;Path p=new Path();p.moveTo(w/2f,height*.86f);p.lineTo(w/2f,height*.20f);dispatchGesture(new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(p,0,180)).build(),null,null);}
 AccessibilityNodeInfo scroll(AccessibilityNodeInfo n){if(n==null)return null;if(n.isScrollable())return n;for(int i=0;i<n.getChildCount();i++){AccessibilityNodeInfo x=scroll(n.getChild(i));if(x!=null)return x;}return null;}
 boolean jumpBottom(AccessibilityNodeInfo n){
 if(n==null)return false;
 AccessibilityNodeInfo.CollectionInfo info=n.getCollectionInfo();
 if(info!=null&&info.getRowCount()>0&&n.getActionList().contains(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_TO_POSITION)){
 Bundle args=new Bundle();args.putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_ROW_INT,info.getRowCount()-1);args.putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_COLUMN_INT,0);
 if(n.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_TO_POSITION.getId(),args))return true;
 }
 for(int i=0;i<n.getChildCount();i++)if(jumpBottom(n.getChild(i)))return true;
 return false;
 }
 int summary(AccessibilityNodeInfo row){
 for(AccessibilityNodeInfo n=row;n!=null;n=n.getParent()){
  if(n.isScrollable()||n.getChildCount()>8)break;
  if(find(n,"Mock Locations")!=null||find(n,"ru.gavrikov.mocklocations")!=null)return 1;
  if(find(n,"Nothing")!=null||find(n,"None")!=null||find(n,"No mock location app set")!=null||find(n,"No mock location app selected")!=null)return 0;
  if(n.isClickable())break;
 }
 return -1;
 }
 void step(){
 if(phase==0)return;
 if(++attempts>90){fail("Timeout: "+diagnostic);return;}
 AccessibilityNodeInfo r=getRootInActiveWindow();
 if(r==null||!"com.android.settings".contentEquals(r.getPackageName())){diagnostic="Waiting for Settings window";h.postDelayed(this::step,350);return;}
 if(phase==1||phase==3){
 diagnostic="Searching for mock location preference";
 AccessibilityNodeInfo row=find(r,"Select mock location app");
 if(row==null){if(!jumpTried){jumpTried=true;if(jumpBottom(r)){h.postDelayed(this::step,500);return;}}swipe();h.postDelayed(this::step,400);return;}
 int current=summary(row);
 if(current<0){fail("Preference found but current selection summary unreadable");return;}
 if(phase==3){if(current==desired)finish(current);else fail("Selection not verified");return;}
 if(!toggle){finish(current);return;}
 desired=1-current;
 if(click(row)){phase=2;attempts=0;}
 }else if(phase==2){
 diagnostic="Waiting for Select application screen";
 AccessibilityNodeInfo off=exact(r,"Nothing");
 AccessibilityNodeInfo mock=exact(r,"Mock Locations");
 if(mock==null)mock=exact(r,"ru.gavrikov.mocklocations");
 // Some Settings builds omit the picker heading. Require both choices instead.
 if(off!=null&&mock!=null){
 AccessibilityNodeInfo target=desired==1?mock:off;
 if(click(target)){phase=3;attempts=0;jumpTried=false;}
 }
 }
 h.postDelayed(this::step,phase==3?650:400);
 }
 void finish(int state){phase=0;getSharedPreferences("state",0).edit().putString("diagnostic","Selection verified").putInt("value",state).apply();ToggleWidget.render(this);performGlobalAction(GLOBAL_ACTION_HOME);}
 void fail(String message){phase=0;getSharedPreferences("state",0).edit().putInt("value",-1).apply();ToggleWidget.render(this);getSharedPreferences("state",0).edit().putString("diagnostic",message).apply();Toast.makeText(this,message,Toast.LENGTH_LONG).show();}
}
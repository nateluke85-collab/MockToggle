package com.mocktoggle;
import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.*;
import android.os.*;
import android.content.*;
import android.provider.Settings;
import android.widget.Toast;
public class MockService extends AccessibilityService {
 static MockService instance;
 final Handler h=new Handler(Looper.getMainLooper());
 int phase=0, attempts=0, desired=-1; boolean toggle;
 public void onServiceConnected(){instance=this;}
 public void onDestroy(){instance=null;h.removeCallbacksAndMessages(null);super.onDestroy();}
 public void onInterrupt(){phase=0;h.removeCallbacksAndMessages(null);}
 void begin(boolean change){h.removeCallbacksAndMessages(null);phase=1;attempts=0;toggle=change;desired=-1;Intent i=new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);try{startActivity(i);h.postDelayed(this::step,700);}catch(Exception e){fail("Developer options unavailable");}}
 public void onAccessibilityEvent(AccessibilityEvent e){}
 AccessibilityNodeInfo find(AccessibilityNodeInfo n,String text){if(n==null)return null;CharSequence t=n.getText();if(t!=null&&t.toString().trim().equalsIgnoreCase(text))return n;for(int i=0;i<n.getChildCount();i++){AccessibilityNodeInfo x=find(n.getChild(i),text);if(x!=null)return x;}return null;}
 boolean click(AccessibilityNodeInfo n){for(;n!=null;n=n.getParent())if(n.isClickable()&&n.performAction(AccessibilityNodeInfo.ACTION_CLICK))return true;return false;}
 AccessibilityNodeInfo scroll(AccessibilityNodeInfo n){if(n==null)return null;if(n.isScrollable())return n;for(int i=0;i<n.getChildCount();i++){AccessibilityNodeInfo x=scroll(n.getChild(i));if(x!=null)return x;}return null;}
 int checked(AccessibilityNodeInfo n){if(n==null)return -1;if(n.isCheckable())return n.isChecked()?1:0;for(int i=0;i<n.getChildCount();i++){int x=checked(n.getChild(i));if(x>=0)return x;}return -1;}
 int selected(AccessibilityNodeInfo n){for(int i=0;n!=null&&i<3;i++,n=n.getParent()){int x=checked(n);if(x>=0)return x;}return -1;}
 void step(){if(phase==0)return;if(++attempts>35){fail("Could not verify mock location setting");return;}AccessibilityNodeInfo r=getRootInActiveWindow();if(r==null||!"com.android.settings".contentEquals(r.getPackageName())){h.postDelayed(this::step,500);return;}
 if(phase==1||phase==3){AccessibilityNodeInfo row=find(r,"Select mock location app");if(row!=null&&click(row)){phase=phase==1?2:4;}else{AccessibilityNodeInfo s=scroll(r);if(s!=null)s.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD);}}
 else {AccessibilityNodeInfo app=find(r,"Mock Locations"),none=find(r,"Nothing");if(none==null)none=find(r,"None");if(app!=null&&none!=null){int a=selected(app),b=selected(none);int current=a==1&&b!=1?1:b==1&&a!=1?0:-1;if(current<0){fail("Cannot read selected mock location app");return;}if(phase==4){if(current==desired){finish(current);return;}fail("Selection not verified");return;}if(!toggle){finish(current);return;}desired=1-current;if(click(desired==1?app:none))phase=3;}}
 h.postDelayed(this::step,650);}
 void finish(int state){phase=0;getSharedPreferences("state",0).edit().putInt("value",state).apply();ToggleWidget.render(this);performGlobalAction(GLOBAL_ACTION_HOME);}
 void fail(String message){phase=0;getSharedPreferences("state",0).edit().putInt("value",-1).apply();ToggleWidget.render(this);Toast.makeText(this,message,Toast.LENGTH_LONG).show();}
}
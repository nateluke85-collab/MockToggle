package com.mocktoggle;
import android.app.*; import android.appwidget.*; import android.content.*; import android.widget.*;
public class ToggleWidget extends AppWidgetProvider {
 public void onUpdate(Context c, AppWidgetManager m,int[] ids){render(c);}
 static void render(Context c){int state=c.getSharedPreferences("state",0).getInt("value",-1); RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget); v.setTextViewText(R.id.status,state==1?"MOCK ON":state==0?"MOCK OFF":"MOCK ?");v.setInt(R.id.status,"setBackgroundColor",state==1?0xff218345:0xff444444);Intent i=new Intent(c,MainActivity.class).putExtra("toggle",true);v.setOnClickPendingIntent(R.id.status,PendingIntent.getActivity(c,1,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));AppWidgetManager.getInstance(c).updateAppWidget(new ComponentName(c,ToggleWidget.class),v);}
}
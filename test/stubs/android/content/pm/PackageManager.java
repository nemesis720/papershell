package android.content.pm;
import java.util.*;
import android.content.*;
public class PackageManager{ public static class NameNotFoundException extends Exception{}
  public List<ResolveInfo> queryIntentActivities(Intent i,int f){List<ResolveInfo> l=new ArrayList<>(); for(String p:i.category.equals("home")?fake.Phone.home:fake.Phone.launcher) if(i.pkg==null||i.pkg.equals(p)){ResolveInfo r=new ResolveInfo();r.activityInfo.packageName=p;l.add(r);} return l;}
  public ActivityInfo getActivityInfo(ComponentName c,int f)throws NameNotFoundException{if(!fake.Phone.screens.contains(c.s))throw new NameNotFoundException();return new ActivityInfo();} }

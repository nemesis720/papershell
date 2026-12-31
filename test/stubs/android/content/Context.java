package android.content;
import java.util.*;
public class Context { public static final int MODE_PRIVATE=0;
  public String getPackageName(){return "io.github.nemesis720.latch";}
  public android.content.pm.PackageManager getPackageManager(){return new android.content.pm.PackageManager();}
  public <T> T getSystemService(Class<T> c){try{return c.getDeclaredConstructor().newInstance();}catch(Exception e){throw new RuntimeException(e);}}
  public SharedPreferences getSharedPreferences(String n,int m){return new SharedPreferences();}
  public ContentResolver getContentResolver(){return null;}
  public Intent registerReceiver(BroadcastReceiver r,IntentFilter f){return null;} public void unregisterReceiver(BroadcastReceiver r){}
  public void startActivity(Intent i){fake.Phone.locks.add(i.getStringExtra("pkg"));} }

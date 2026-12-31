package android.content;
import java.util.*;
public class Intent{ public static final String ACTION_MAIN="main",CATEGORY_LAUNCHER="launcher",CATEGORY_HOME="home",ACTION_SCREEN_OFF="off",ACTION_SCREEN_ON="on",ACTION_USER_PRESENT="present";
  public static final int FLAG_ACTIVITY_NEW_TASK=1,FLAG_ACTIVITY_NO_ANIMATION=2; public String action,category,pkg; String extra;
  public Intent(String a){action=a;} public Intent(Context c,Class<?> k){} public Intent addCategory(String c){category=c;return this;} public Intent setPackage(String p){pkg=p;return this;}
  public Intent putExtra(String k,String v){extra=v;return this;} public String getStringExtra(String k){return extra;} public Intent addFlags(int f){return this;} public String getAction(){return action;} }

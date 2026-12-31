package android.view.accessibility;
import java.util.*;
public class AccessibilityEvent{public static final int TYPE_WINDOW_STATE_CHANGED=32; String p,c; public AccessibilityEvent(String p,String c){this.p=p;this.c=c;}
  public int getEventType(){return 32;} public CharSequence getPackageName(){return p;} public CharSequence getClassName(){return c;}}

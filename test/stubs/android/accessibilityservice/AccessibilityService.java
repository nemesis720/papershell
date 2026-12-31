package android.accessibilityservice;
import java.util.*;
public abstract class AccessibilityService extends android.content.Context{ protected void onServiceConnected(){} public void onDestroy(){} public abstract void onInterrupt(); public abstract void onAccessibilityEvent(android.view.accessibility.AccessibilityEvent e);}

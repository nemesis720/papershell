package android.view.inputmethod;
import java.util.*;
public class InputMethodManager{public List<InputMethodInfo> getEnabledInputMethodList(){List<InputMethodInfo> l=new ArrayList<>();for(String k:fake.Phone.keyboards)l.add(new InputMethodInfo(k));return l;}}

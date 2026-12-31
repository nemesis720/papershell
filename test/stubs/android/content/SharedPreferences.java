package android.content;
import java.util.*;
public class SharedPreferences{ Map<String,Object> m=fake.Phone.prefs;
  Object g(String k,Object d){return m.getOrDefault(k,d);} public boolean contains(String k){return m.containsKey(k);} public int getInt(String k,int d){return (int)g(k,d);} public long getLong(String k,long d){return (long)g(k,d);}
  public String getString(String k,String d){return (String)g(k,d);} @SuppressWarnings("unchecked") public Set<String> getStringSet(String k,Set<String> d){return (Set<String>)g(k,d);} public Editor edit(){return new Editor();}
  public class Editor{ Editor p(String k,Object v){m.put(k,v);return this;} public Editor putInt(String k,int v){return p(k,v);} public Editor putLong(String k,long v){return p(k,v);} public Editor putString(String k,String v){return p(k,v);}
   public Editor putStringSet(String k,Set<String> v){return p(k,v);} public Editor remove(String k){m.remove(k);return this;} public void apply(){} public boolean commit(){return true;} } }

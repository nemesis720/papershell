package fake;
import java.util.*;
/** A pretend phone for WatchTest. */
public class Phone {
  public static Set<String> launcher=new HashSet<>(),home=new HashSet<>(),keyboards=new HashSet<>(),screens=new HashSet<>();
  public static List<String> locks=new ArrayList<>(); public static Map<String,Object> prefs=new HashMap<>(); public static long now=1000;
}

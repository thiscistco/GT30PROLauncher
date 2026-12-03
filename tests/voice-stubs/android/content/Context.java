package android.content;
import java.util.HashMap;
public class Context {
    public static final int MODE_PRIVATE=0;
    private final HashMap<String,SharedPreferences> prefs=new HashMap<>();
    public SharedPreferences getSharedPreferences(String name,int mode) {
        if(!prefs.containsKey(name))prefs.put(name,new SharedPreferences());
        return prefs.get(name);
    }
}

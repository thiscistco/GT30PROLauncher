package com.gt30pro.launcher;
import java.util.Arrays;
public class ModuleOrderTest {
    public static void main(String[] args) {
        if(!ModuleOrder.parse(null).equals(ModuleOrder.DEFAULT)) throw new AssertionError("defaults");
        if(!ModuleOrder.parse("weather,clock,weather,unknown").equals(Arrays.asList("weather","clock","calendar","timetable","settings","notes"))) throw new AssertionError("dedupe/unknown");
        if(!ModuleOrder.parse("settings,timetable,weather,calendar,clock").equals(Arrays.asList("settings","timetable","weather","calendar","clock","notes"))) throw new AssertionError("persisted");
        if(!ModuleOrder.parse("notes,clock,notes").equals(Arrays.asList("notes","clock","calendar","weather","timetable","settings"))) throw new AssertionError("notes reorder");
        java.util.List<String> apps=Arrays.asList("app:com.example/.Main","app:com.camera/.Camera");
        if(!ModuleOrder.parse("app:com.camera/.Camera,clock,app:com.example/.Main,app:com.camera/.Camera,unknown",apps).equals(Arrays.asList("app:com.camera/.Camera","clock","app:com.example/.Main","calendar","weather","timetable","settings","notes"))) throw new AssertionError("mixed app reorder");
        if(!ModuleOrder.parse("app:com.camera/.Camera,clock,app:com.example/.Main",Arrays.asList("app:com.example/.Main")).equals(Arrays.asList("clock","app:com.example/.Main","calendar","weather","timetable","settings","notes"))) throw new AssertionError("removed shortcut");
        if(!ModuleOrder.parse("",Arrays.asList("app:com.example/.Main","app:com.example/.Main","app:","clock","app:bad,comma")).equals(Arrays.asList("clock","calendar","weather","timetable","settings","notes","app:com.example/.Main"))) throw new AssertionError("validation");
        System.out.println("Module order: defaults, persistence, deduplication and new modules OK");
    }
}

package com.gt30pro.launcher;

import android.content.Intent;

/** Built-in Super App modules, shared by the native module grid and search. */
final class SuperModules {
    static final class Module {
        final String id, label;
        final int icon;
        final Class<?> activity;
        Module(String id,int icon,String label,Class<?> activity) {
            this.id=id; this.icon=icon; this.label=label; this.activity=activity;
        }
    }

    static final java.util.List<Module> ALL;
    static {
        java.util.List<Module> modules=new java.util.ArrayList<>();
        modules.add(new Module("clock",R.drawable.ic_module_clock,"Jam Dunia",ClockActivity.class));
        modules.add(new Module("calendar",R.drawable.ic_module_calendar,"Kalender",CalendarActivity.class));
        modules.add(new Module("weather",R.drawable.ic_weather_sun,"Cuaca",WeatherActivity.class));
        modules.add(new Module("timetable",R.drawable.ic_module_timetable,"Jadwal Mengajar",TimeTableActivity.class));
        modules.add(new Module("notes",R.drawable.ic_module_notes,"Catatan",NotesActivity.class));
        modules.add(new Module("farm",R.drawable.ic_module_farm,"Game",FarmEditorActivity.class));
        ALL=java.util.Collections.unmodifiableList(modules);
    }

    static boolean open(android.content.Context context,Module module) {
        try {
            context.startActivity(new Intent(context,module.activity));
            return true;
        } catch(android.content.ActivityNotFoundException | SecurityException e) {
            return false;
        }
    }

    static java.util.List<String> ids() {
        java.util.List<String> ids=new java.util.ArrayList<>();
        for(Module module : ALL) ids.add(module.id);
        return ids;
    }

    private SuperModules() { }
}

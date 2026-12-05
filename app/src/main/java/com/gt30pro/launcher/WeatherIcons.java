package com.gt30pro.launcher;

/** Weather condition mapping shared by native and preview. */
final class WeatherIcons {
    static int drawableFor(int code, boolean day) {
        switch (kindFor(code,day)) {
            case "sun": return R.drawable.ic_weather_sun;
            case "moon": return R.drawable.ic_weather_moon;
            case "cloud": return R.drawable.ic_weather_cloud;
            case "fog": return R.drawable.ic_weather_fog;
            case "storm": return R.drawable.ic_weather_storm;
            case "snow": return R.drawable.ic_weather_snow;
            case "rain": return R.drawable.ic_weather_rain;
            default: return R.drawable.ic_weather_unknown;
        }
    }
    /** Stable condition key shared with preview/weather-line-icons.js. */
    static String kindFor(int code, boolean day) {
        if (code < 0) return "unknown";
        if (code == 0) return day ? "sun" : "moon";
        if (code == 1 && !day) return "moon";
        if (code <= 3) return "cloud";
        if (code == 45 || code == 48) return "fog";
        if (code >= 95) return "storm";
        if ((code >= 71 && code <= 77) || code == 85 || code == 86) return "snow";
        return "rain";
    }
    static String description(int code, boolean day) {
        if (code < 0) return "Cuaca belum tersedia";
        if (code == 0 || (code == 1 && !day)) return day ? "Cerah" : "Cerah malam";
        if (code <= 3) return "Berawan";
        if (code == 45 || code == 48) return "Berkabut";
        if (code >= 95) return "Badai petir";
        if ((code >= 71 && code <= 77) || code == 85 || code == 86) return "Bersalju";
        return "Hujan";
    }
    private WeatherIcons() { }
}

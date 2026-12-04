package com.ivankruchkov.flipclock;

import android.content.SharedPreferences;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;

import javax.net.ssl.HttpsURLConnection;

/**
 * Погода. Сначала Open-Meteo по HTTPS; если на старом Android не получилось
 * (устаревшие сертификаты и т.п.) — запасной вариант wttr.in по обычному HTTP.
 * Вызывать только из фонового потока.
 */
final class WeatherClient {

    private WeatherClient() {}

    /**
     * Возвращает строку вроде «Иркутск   -5°C   Облачно» или строку с пояснением
     * («Погода: город не найден»). При полной неудаче возвращает «!» + причину.
     */
    static String fetch(SharedPreferences sp, String city) {
        String firstError;
        try {
            return fetchOpenMeteo(sp, city);
        } catch (Exception e) {
            firstError = describeError(e);
        }
        try {
            return fetchWttr(city);
        } catch (Exception e) {
            return "!" + firstError + " / " + describeError(e);
        }
    }

    // ------------------------------------------------------------ Open-Meteo

    private static String fetchOpenMeteo(SharedPreferences sp, String city) throws Exception {
        String lat = sp.getString("geo_lat", null);
        String lon = sp.getString("geo_lon", null);
        if (lat == null || lon == null || !city.equals(sp.getString("geo_city", ""))) {
            String geo = get("https://geocoding-api.open-meteo.com/v1/search?count=1&language=ru&name="
                    + URLEncoder.encode(city, "UTF-8"));
            JSONArray results = new JSONObject(geo).optJSONArray("results");
            if (results == null || results.length() == 0) {
                return "Погода: город не найден";
            }
            JSONObject o = results.getJSONObject(0);
            lat = String.valueOf(o.getDouble("latitude"));
            lon = String.valueOf(o.getDouble("longitude"));
            sp.edit().putString("geo_city", city)
                    .putString("geo_lat", lat)
                    .putString("geo_lon", lon)
                    .apply();
        }

        String json = get("https://api.open-meteo.com/v1/forecast?current_weather=true&latitude="
                + lat + "&longitude=" + lon);
        JSONObject cw = new JSONObject(json).getJSONObject("current_weather");
        double t = cw.getDouble("temperature");
        int code = cw.getInt("weathercode");

        long r = Math.round(t);
        String temp = (r > 0 ? "+" : "") + r + "°C";
        String desc = describe(code);
        return city + "   " + temp + (desc.length() > 0 ? "   " + desc : "");
    }

    // ------------------------------------------------------------ wttr.in (HTTP)

    private static String fetchWttr(String city) throws Exception {
        String name = URLEncoder.encode(city, "UTF-8").replace("+", "%20");
        // format=%t|%C  →  «+3°C|Облачно»
        String text = get("http://wttr.in/" + name + "?format=%25t%7C%25C&lang=ru&m").trim();
        int bar = text.indexOf('|');
        if (bar <= 0 || text.length() > 120 || text.toLowerCase().contains("unknown")) {
            throw new IOException("bad answer");
        }
        String temp = text.substring(0, bar).trim();
        String desc = text.substring(bar + 1).trim();
        return city + "   " + temp + (desc.length() > 0 ? "   " + desc : "");
    }

    // ------------------------------------------------------------ сеть

    private static String get(String urlStr) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(urlStr).openConnection();
        try {
            if (c instanceof HttpsURLConnection && Build.VERSION.SDK_INT < 21) {
                ((HttpsURLConnection) c).setSSLSocketFactory(new Tls12SocketFactory());
            }
            c.setConnectTimeout(10000);
            c.setReadTimeout(10000);
            int code = c.getResponseCode();
            if (code != 200) {
                throw new IOException("HTTP " + code);
            }
            InputStream in = c.getInputStream();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
            }
            in.close();
            return out.toString("UTF-8");
        } finally {
            c.disconnect();
        }
    }

    /** Короткое описание ошибки для экрана: тип исключения или HTTP-код. */
    private static String describeError(Exception e) {
        String name = e.getClass().getSimpleName();
        if (e instanceof IOException && e.getMessage() != null && e.getMessage().startsWith("HTTP ")) {
            return e.getMessage();
        }
        return name.length() > 0 ? name : "ошибка";
    }

    private static String describe(int c) {
        if (c == 0) return "Ясно";
        if (c == 1) return "Преимущественно ясно";
        if (c == 2) return "Переменная облачность";
        if (c == 3) return "Пасмурно";
        if (c == 45 || c == 48) return "Туман";
        if (c >= 51 && c <= 57) return "Морось";
        if (c >= 61 && c <= 67) return "Дождь";
        if (c >= 71 && c <= 77) return "Снег";
        if (c >= 80 && c <= 82) return "Ливень";
        if (c == 85 || c == 86) return "Снегопад";
        if (c >= 95) return "Гроза";
        return "";
    }
}

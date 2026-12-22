package com.giongnoi.tizentube;

import android.content.Context;
import android.content.SharedPreferences;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Cài đặt và lịch sử, dùng chung cho màn hình chính và dịch vụ trợ năng. */
final class Store {
    static SharedPreferences get(Context c) {
        return c.getSharedPreferences("tizenvoice", Context.MODE_PRIVATE);
    }

    static boolean paused(Context c) { return get(c).getBoolean("paused", false); }
    static boolean expanded(Context c) { return get(c).getBoolean("expanded", true); }
    static boolean intercept(Context c) { return get(c).getBoolean("intercept", true); }
    static boolean resend(Context c) { return get(c).getBoolean("resend", true); }
    static boolean toast(Context c) { return get(c).getBoolean("toast", true); }
    static int debounce(Context c) { return get(c).getInt("debounce", 1500); }
    static int resendDelay(Context c) { return get(c).getInt("resendDelay", 2500); }

    static String extra(Context c) { return get(c).getString("extra", ""); }
    static String keep(Context c) { return get(c).getString("keep", ""); }
    static String shortcuts(Context c) { return get(c).getString("shortcuts", ""); }

    static String route(Context c, String heard) {
        return Command.route(heard, expanded(c), extra(c), keep(c), shortcuts(c));
    }

    /** query = null nghĩa là câu này được để mặc định. */
    static void addHistory(Context c, String heard, String query) {
        String result = query == null ? "Giữ mặc định"
                : query.isEmpty() ? "Mở TizenTube" : "Tìm: " + query;
        String time = new SimpleDateFormat("HH:mm", Locale.ROOT).format(new Date());
        String line = time + "\t" + heard.replaceAll("[\\t\\n]", " ") + "\t" + result
                + (query == null ? "" : "\t" + query + " ");
        String[] old = get(c).getString("history", "").split("\n");
        StringBuilder all = new StringBuilder(line);
        for (int i = 0; i < old.length && i < 29; i++) {
            if (!old[i].isEmpty()) all.append('\n').append(old[i]);
        }
        get(c).edit().putString("history", all.toString()).apply();
    }
}

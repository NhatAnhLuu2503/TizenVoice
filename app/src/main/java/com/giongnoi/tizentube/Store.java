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

    static boolean paused(Context c) {
        if (get(c).getBoolean("paused", false)
                || System.currentTimeMillis() < get(c).getLong("pauseUntil", 0)) return true;
        return inQuietHours(c);
    }

    /** Giờ yên tĩnh: tự tạm dừng trong khoảng giờ đã chọn (có thể qua nửa đêm). */
    static boolean inQuietHours(Context c) {
        int idx = get(c).getInt("quiet", 0);
        if (idx == 0) return false;
        int[][] ranges = {{-1, 0}, {22, 6}, {23, 7}, {0, 6}};
        int from = ranges[idx][0];
        int to = ranges[idx][1];
        int hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY);
        return from < to ? hour >= from && hour < to : hour >= from || hour < to;
    }
    static String blocked(Context c) { return get(c).getString("blocked", ""); }
    static String quick(Context c) {
        return get(c).getString("quick", "Nhạc trẻ, Hoạt hình, Tin tức, Bóng đá, Karaoke");
    }
    static int number(Context c, String key) { return get(c).getInt(key, 0); }
    static boolean expanded(Context c) { return get(c).getBoolean("expanded", true); }
    static boolean intercept(Context c) { return get(c).getBoolean("intercept", true); }
    static boolean resend(Context c) { return get(c).getBoolean("resend", true); }
    static boolean toast(Context c) { return get(c).getBoolean("toast", true); }
    static int debounce(Context c) { return get(c).getInt("wait", 700); }
    static int resendDelay(Context c) { return get(c).getInt("resendDelay", 2500); }

    static boolean beep(Context c) { return get(c).getBoolean("beep", false); }
    static boolean close(Context c) { return get(c).getBoolean("close", true); }

    static String[] favorites(Context c) {
        String raw = get(c).getString("favorites", "");
        return raw.isEmpty() ? new String[0] : raw.split("\n");
    }

    static void addFavorite(Context c, String query) {
        String q = query.replaceAll("[\\t\\n]", " ").trim();
        if (q.isEmpty()) return;
        StringBuilder all = new StringBuilder(q);
        for (String old : favorites(c)) {
            if (!old.equals(q)) all.append('\n').append(old);
        }
        get(c).edit().putString("favorites", all.toString()).apply();
    }

    static void removeFavorite(Context c, String query) {
        StringBuilder all = new StringBuilder();
        for (String old : favorites(c)) {
            if (old.equals(query)) continue;
            if (all.length() > 0) all.append('\n');
            all.append(old);
        }
        get(c).edit().putString("favorites", all.toString()).apply();
    }

    static String extra(Context c) { return get(c).getString("extra", ""); }
    static String keep(Context c) { return get(c).getString("keep", ""); }
    static String shortcuts(Context c) { return get(c).getString("shortcuts", ""); }

    static String route(Context c, String heard) {
        return Command.route(applyFixes(c, heard), expanded(c), extra(c), keep(c), shortcuts(c));
    }

    static String fixes(Context c) { return get(c).getString("fixes", ""); }

    /** Sửa từ Assistant hay nghe sai, ví dụ "nhạc chẻ = nhạc trẻ". */
    static String applyFixes(Context c, String heard) {
        String text = Command.clean(heard);
        for (String item : fixes(c).split(";")) {
            String[] pair = item.split("=", 2);
            if (pair.length == 2 && !Command.clean(pair[0]).isEmpty()) {
                text = text.replace(Command.clean(pair[0]), Command.clean(pair[1]));
            }
        }
        return text;
    }

    static int todayCount(Context c) {
        String today = new SimpleDateFormat("yyyyMMdd", Locale.ROOT).format(new Date());
        return today.equals(get(c).getString("dayKey", "")) ? get(c).getInt("dayCount", 0) : 0;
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
        SharedPreferences.Editor editor = get(c).edit().putString("history", all.toString());
        if (query != null) {
            String today = new SimpleDateFormat("yyyyMMdd", Locale.ROOT).format(new Date());
            int day = today.equals(get(c).getString("dayKey", "")) ? get(c).getInt("dayCount", 0) : 0;
            editor.putInt("count", get(c).getInt("count", 0) + 1)
                    .putString("dayKey", today)
                    .putInt("dayCount", day + 1)
                    .putString("lastQuery", query.isEmpty() ? get(c).getString("lastQuery", "") : query);
        }
        editor.apply();
    }
}

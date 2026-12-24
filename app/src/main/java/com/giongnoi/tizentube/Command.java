package com.giongnoi.tizentube;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/** Quyết định một câu nói có phải lệnh cho YouTube không. */
public final class Command {
    private Command() {}

    // Nhắc đến YouTube thì luôn chuyển sang TizenTube.
    private static final String YOUTUBE = "youtube|you tube|yt|du túp|iu túp";
    // Câu hỏi và lệnh điều khiển: để Assistant tự xử lý.
    private static final String SYSTEM = "mấy giờ|bây giờ|xem giờ|thời tiết|nhiệt độ|trời mưa|"
            + "hôm nay là|ngày mấy|thứ mấy|âm lượng|tắt|dừng|tạm dừng|hẹn giờ|báo thức|"
            + "what time|weather|volume|pause|stop|turn off";
    // Không nhắc YouTube nhưng rõ là muốn xem hoặc nghe.
    private static final String MEDIA = "video|clip|nhạc|bài hát|bài|phim|mv|karaoke|trailer|"
            + "review|vlog|hoạt hình|nghe|xem|music|song|play";
    // Từ ra lệnh ở đầu câu, bỏ đi trước khi tìm.
    private static final String VERBS = "hãy|làm ơn|giúp tôi|cho tôi|cho mình|mở|bật|phát|"
            + "tìm kiếm|tìm|xem|nghe|search for|search|play|open";

    private static Pattern word(String alternatives) {
        return Pattern.compile("(?<![\\p{L}\\p{N}])(?:" + alternatives + ")(?![\\p{L}\\p{N}])");
    }

    /**
     * Áp dụng tuỳ chỉnh của người dùng trước quy tắc chung.
     * extra, keep: các từ cách nhau bằng dấu phẩy. shortcuts: "câu nói = từ tìm; ...".
     */
    public static String route(String heard, boolean expanded, String extra, String keep,
            String shortcuts) {
        String s = clean(heard);
        for (String item : shortcuts.split(";")) {
            String[] pair = item.split("=", 2);
            if (pair.length == 2 && !clean(pair[0]).isEmpty() && clean(pair[0]).equals(s)) {
                return clean(pair[1]);
            }
        }
        boolean named = word(YOUTUBE).matcher(s).find();
        if (!named && containsAny(s, keep)) return null;
        String query = youtubeQuery(heard, expanded);
        if (query == null && containsAny(s, extra)) query = youtubeQuery(heard + " youtube", expanded);
        return query;
    }

    /**
     * Đồng hồ, nhãn và câu gợi ý của Assistant, không phải câu người dùng nói.
     * Nhãn thì ngắn, nên các mẫu nhãn chỉ áp dụng cho dòng ngắn; câu nói dài không bị loại.
     */
    static boolean isNoise(String text) {
        String lower = clean(text);
        if (!lower.matches(".*\\p{L}.*") || text.length() > 400) return true;
        if (text.startsWith("\"") || text.startsWith("“")) return true;
        if (lower.length() > 40) return false;
        return lower.startsWith("thử ") || lower.startsWith("try ") || lower.startsWith("nói ")
                || lower.startsWith("hãy nói") || lower.startsWith("đang nghe")
                || lower.startsWith("listening") || lower.equals("google")
                || lower.equals("google assistant") || lower.equals("trợ lý google")
                || lower.contains("lắng nghe") || lower.contains("nói bây giờ")
                || lower.contains("nói gì") || lower.equals("nói đi")
                || lower.contains("liên quan") || lower.startsWith("các video")
                || lower.contains("kết quả") || lower.contains("xem thêm");
    }

    /** Thẻ báo lỗi của Assistant. */
    static boolean isError(String text) {
        String lower = clean(text);
        if (lower.contains("gặp sự cố") || lower.contains("vui lòng thử lại")) return true;
        return lower.length() <= 40
                && (lower.contains("sự cố") || lower.contains("thử lại") || lower.startsWith("bạn nói"));
    }

    /** Câu càng dài thì chờ thêm, để không gửi khi Assistant còn đang ghi chữ. */
    static int extraWait(String text) {
        return text.length() > 60 ? 900 : text.length() > 30 ? 400 : 0;
    }

    /** Hai lần đọc là cùng một câu đang nói dở: trùng phần đầu. */
    static boolean sameSentence(String a, String b) {
        String x = clean(a);
        String y = clean(b);
        int need = Math.min(8, Math.min(x.length(), y.length()));
        return need > 0 && x.regionMatches(0, y, 0, need);
    }

    static boolean containsAny(String text, String list) {
        for (String item : list.split(",")) {
            String w = clean(item);
            if (!w.isEmpty() && word(Pattern.quote(w)).matcher(text).find()) return true;
        }
        return false;
    }

    static String clean(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFC).toLowerCase(Locale.ROOT)
                .replaceAll("[\"“”.?!,]", " ").replaceAll("\\s+", " ").trim();
    }

    /**
     * @return null nếu để mặc định; "" nếu chỉ mở TizenTube; còn lại là từ cần tìm.
     */
    public static String youtubeQuery(String heard) {
        return youtubeQuery(heard, true);
    }

    /** expanded = false: chỉ chuyển khi câu nói có nhắc đến YouTube. */
    public static String youtubeQuery(String heard, boolean expanded) {
        String s = clean(heard);
        boolean named = word(YOUTUBE).matcher(s).find();
        if (!named && (!expanded || word(SYSTEM).matcher(s).find() || !word(MEDIA).matcher(s).find())) {
            return null;
        }
        s = word("(?:(?:ở |trên |trong |bằng |on )?(?:" + YOUTUBE + "))").matcher(s).replaceAll(" ");
        s = s.replaceAll("\\s+", " ").trim();
        Pattern lead = Pattern.compile("^(?:" + VERBS + ")(?![\\p{L}\\p{N}])\\s*");
        String before;
        do {
            before = s;
            s = lead.matcher(s).replaceFirst("");
        } while (!s.equals(before));
        return s;
    }
}

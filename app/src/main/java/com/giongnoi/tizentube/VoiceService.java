package com.giongnoi.tizentube;

import android.accessibilityservice.AccessibilityService;
import android.content.SharedPreferences;
import android.graphics.Rect;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Handler;
import android.os.Looper;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Đọc chữ trên màn hình Google Assistant rồi chuyển lệnh YouTube sang TizenTube. */
public class VoiceService extends AccessibilityService {
    private static final String ASSISTANT = "com.google.android.katniss";
    private static final String OFFICIAL_YOUTUBE = "com.google.android.youtube.tv";
    /** Sau khoảng này không dùng TizenTube thì coi như nó phải khởi động lại. */
    private static final long COLD_AFTER_MS = 10 * 60 * 1000;
    private long tubeSeenAt;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private String pending;       // câu đang chờ xử lý
    private String pendingQuery;
    private String lastDone = "";
    private long lastDoneAt;
    private String lastSeen = "";
    private String lastKept = "";
    private int pendingTop;

    private final Runnable act = () -> {
        if (pendingQuery == null) return;
        String query = pendingQuery;
        lastDone = pending;
        lastDoneAt = System.currentTimeMillis();
        pendingQuery = null;
        if (Store.paused(this)) return;
        if (Store.toast(this)) {
            Toast.makeText(this, "Bạn nói: " + lastDone, Toast.LENGTH_LONG).show();
        }
        Store.addHistory(this, lastDone, query);
        if (Store.beep(this)) beep();
        boolean cold = System.currentTimeMillis() - tubeSeenAt > COLD_AFTER_MS;
        Runnable open = () -> {
            TizenTube.open(this, query);
            tubeSeenAt = System.currentTimeMillis();
            if (cold && !query.isEmpty() && Store.resend(this)) {
                handler.postDelayed(() -> TizenTube.open(this, query), Store.resendDelay(this));
            }
        };
        if (Store.close(this)) closeAssistant(0, open);
        else open.run();
    };

    /**
     * Bấm Back đến khi bảng Assistant tắt (tối đa 2 lần), còn nữa thì về Home, rồi mới chạy then.
     * Chỉ bấm khi còn thấy bảng, để không Back nhầm trong ứng dụng khác.
     */
    private void closeAssistant(int tries, Runnable then) {
        if (!assistantVisible()) {
            then.run();
            return;
        }
        if (tries >= 2) {
            performGlobalAction(GLOBAL_ACTION_HOME);
            handler.postDelayed(then, 300);
            return;
        }
        performGlobalAction(GLOBAL_ACTION_BACK);
        handler.postDelayed(() -> closeAssistant(tries + 1, then), 250);
    }

    private boolean assistantVisible() {
        for (AccessibilityWindowInfo window : getWindows()) {
            if (isAssistant(window.getRoot())) return true;
        }
        return isAssistant(getRootInActiveWindow());
    }

    private boolean isAssistant(AccessibilityNodeInfo node) {
        return node != null && ASSISTANT.contentEquals(String.valueOf(node.getPackageName()));
    }

    private void beep() {
        try {
            ToneGenerator tone = new ToneGenerator(AudioManager.STREAM_MUSIC, 60);
            tone.startTone(ToneGenerator.TONE_PROP_ACK, 150);
            handler.postDelayed(tone::release, 400);
        } catch (RuntimeException ignored) {
            // Một số TV không tạo được âm báo.
        }
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        String source = String.valueOf(event.getPackageName());

        if (TizenTube.PACKAGE.equals(source)) tubeSeenAt = System.currentTimeMillis();
        if (Store.paused(this)) {
            handler.removeCallbacks(act);
            pendingQuery = null;
            return;
        }

        // Assistant tự mở YouTube chính thức ngay sau lệnh: đưa TizenTube lên lại.
        if (OFFICIAL_YOUTUBE.equals(source)) {
            if (pendingQuery != null && Store.intercept(this)) {
                handler.removeCallbacks(act);
                act.run();
            }
            return;
        }
        if (!ASSISTANT.equals(source)) return;
        // Vừa nhận lệnh xong: bỏ qua kết quả đang hiện ra trên bảng Assistant.
        if (System.currentTimeMillis() - lastDoneAt < 4000) return;

        List<String[]> texts = new ArrayList<>();
        for (AccessibilityWindowInfo window : getWindows()) {
            collect(window.getRoot(), texts);
        }
        if (texts.isEmpty()) collect(getRootInActiveWindow(), texts);
        remember(texts);

        handle(texts);
    }

    /**
     * Chỉ xét MỘT dòng: ô câu nói (theo tên view) hoặc dòng chữ cao nhất trên bảng Assistant.
     * Kết quả liên quan nằm bên dưới nên bị bỏ qua.
     */
    private void handle(List<String[]> texts) {
        Collections.sort(texts, (x, y) -> Integer.compare(Integer.parseInt(x[2]), Integer.parseInt(y[2])));
        String[] line = null;
        boolean queryView = false;
        for (String[] item : texts) {
            if (isNoise(item[1])) continue;
            if (item[0].matches("(?i).*(query|transcri|utterance|speech|recogni).*")) {
                line = item;
                queryView = true;
                break;
            }
            if (line == null) line = item;
        }
        if (line == null) return;

        int top = Integer.parseInt(line[2]);
        int tolerance = Math.round(40 * getResources().getDisplayMetrics().density);
        // Đang chờ một câu: chữ nằm thấp hơn dòng đó không được thay thế nó.
        if (!queryView && pendingQuery != null && top > pendingTop + tolerance) return;

        String text = line[1];
        String query = Store.route(this, text);
        if (query == null) {
            handler.removeCallbacks(act);
            pendingQuery = null;
            if (!text.equals(lastKept)) {
                lastKept = text;
                Store.addHistory(this, text, null);
            }
            return;
        }
        if (text.equals(lastDone) && System.currentTimeMillis() - lastDoneAt < 8000) return;
        if (!text.equals(pending) || pendingQuery == null) {
            pending = text;
            pendingQuery = query;
            pendingTop = top;
            handler.removeCallbacks(act);
            handler.postDelayed(act, Store.debounce(this));
        }
    }

    /** Đồng hồ, nhãn và câu gợi ý của Assistant, không phải câu người dùng nói. */
    private boolean isNoise(String text) {
        String lower = Command.clean(text);
        return !lower.matches(".*\\p{L}.*") || text.length() > 100
                || text.startsWith("\"") || text.startsWith("“")
                || lower.startsWith("thử ") || lower.startsWith("try ") || lower.startsWith("nói ")
                || lower.startsWith("hãy nói") || lower.startsWith("đang nghe")
                || lower.startsWith("listening") || lower.equals("google")
                || lower.equals("google assistant") || lower.equals("trợ lý google");
    }

    private void collect(AccessibilityNodeInfo node, List<String[]> out) {
        if (!isAssistant(node)) return;
        CharSequence text = node.getText();
        if (node.isVisibleToUser() && text != null && text.toString().trim().length() > 1) {
            Rect bounds = new Rect();
            node.getBoundsInScreen(bounds);
            out.add(new String[] {String.valueOf(node.getViewIdResourceName()), text.toString().trim(),
                    String.valueOf(bounds.top)});
        }
        for (int i = 0; i < node.getChildCount(); i++) collect(node.getChild(i), out);
    }

    /** Lưu những chữ đọc được để xem lại trong app khi cần chỉnh. */
    private void remember(List<String[]> texts) {
        StringBuilder b = new StringBuilder();
        for (String[] t : texts) b.append(t[1]).append("   [").append(t[0]).append(", y=").append(t[2]).append("]\n");
        String seen = b.toString();
        if (seen.isEmpty() || seen.equals(lastSeen)) return;
        lastSeen = seen;
        SharedPreferences prefs = Store.get(this);
        String all = seen + "---\n" + prefs.getString("seen", "");
        prefs.edit().putString("seen", all.substring(0, Math.min(all.length(), 4000))).apply();
    }

    @Override
    public void onInterrupt() {}
}

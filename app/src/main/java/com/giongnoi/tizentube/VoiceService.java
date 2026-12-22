package com.giongnoi.tizentube;

import android.accessibilityservice.AccessibilityService;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Handler;
import android.os.Looper;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import android.widget.Toast;

import java.util.ArrayList;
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

        List<String[]> texts = new ArrayList<>();
        for (AccessibilityWindowInfo window : getWindows()) {
            collect(window.getRoot(), texts);
        }
        if (texts.isEmpty()) collect(getRootInActiveWindow(), texts);
        remember(texts);

        // Ưu tiên ô chứa câu vừa nói (theo tên view), sau đó mới đến chữ khác.
        if (!pick(texts, true)) pick(texts, false);
    }

    private boolean pick(List<String[]> texts, boolean onlyQueryViews) {
        for (String[] item : texts) {
            String id = item[0], text = item[1];
            if (onlyQueryViews && !id.matches("(?i).*(query|transcri|utterance|speech|recogni).*")) continue;
            String lower = Command.clean(text);
            // Bỏ câu gợi ý của Assistant.
            if (lower.startsWith("thử ") || lower.startsWith("try ") || lower.startsWith("nói ")
                    || text.startsWith("\"") || text.startsWith("“") || text.length() > 100) continue;
            String query = Store.route(this, text);
            if (query == null) {
                // Ô câu nói đổi thành lệnh khác (giờ, thời tiết...): huỷ, để mặc định.
                if (onlyQueryViews) {
                    handler.removeCallbacks(act);
                    pendingQuery = null;
                    if (!text.equals(lastKept)) {
                        lastKept = text;
                        Store.addHistory(this, text, null);
                    }
                    return true;
                }
                continue;
            }
            if (text.equals(lastDone) && System.currentTimeMillis() - lastDoneAt < 8000) return true;
            if (!text.equals(pending) || pendingQuery == null) {
                pending = text;
                pendingQuery = query;
                handler.removeCallbacks(act);
                handler.postDelayed(act, Store.debounce(this));
            }
            return true;
        }
        return false;
    }

    private void collect(AccessibilityNodeInfo node, List<String[]> out) {
        if (node == null || !ASSISTANT.contentEquals(String.valueOf(node.getPackageName()))) return;
        CharSequence text = node.getText();
        if (text != null && text.toString().trim().length() > 1) {
            out.add(new String[] {String.valueOf(node.getViewIdResourceName()), text.toString().trim()});
        }
        for (int i = 0; i < node.getChildCount(); i++) collect(node.getChild(i), out);
    }

    /** Lưu những chữ đọc được để xem lại trong app khi cần chỉnh. */
    private void remember(List<String[]> texts) {
        StringBuilder b = new StringBuilder();
        for (String[] t : texts) b.append(t[1]).append("   [").append(t[0]).append("]\n");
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

package com.giongnoi.tizentube;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private static final int BG = 0xFF343E4D;
    private static final int CARD = 0xFF465264;
    private static final int LINE = 0xFF627086;
    private static final int CORAL = 0xFFE07466;
    private static final int MUTED = 0xFFC3CCDA;
    private static final int GREEN = 0xFF6EE7A8;
    private static final int BLUE = 0xFF8CC8FF;
    private static final int RED = 0xFFFFB0A8;

    private ScrollView scroll;
    private boolean showRaw;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        setContentView(scroll);
    }

    @Override
    protected void onResume() {
        super.onResume();
        render(null);
    }

    /** Vẽ lại toàn bộ màn hình; focusTag giữ con trỏ remote ở nút vừa bấm. */
    private void render(String focusTag) {
        int y = scroll.getScrollY();
        scroll.removeAllViews();
        LinearLayout page = column();
        page.setPadding(dp(32), dp(24), dp(32), dp(24));
        page.addView(header());

        LinearLayout actions = row();
        actions.addView(action("a11y", "Mở cài đặt trợ năng",
                "Bật quyền để đọc màn hình Google Assistant", CORAL, this::openAccessibility), weight(1, 0));
        boolean paused = Store.paused(this);
        actions.addView(action("pause", paused ? "Tiếp tục điều hướng" : "Tạm dừng điều hướng",
                paused ? "Đang tạm dừng" : "Đang chuyển lệnh YouTube sang TizenTube", CARD,
                () -> flip("paused", paused, "pause")), weight(1, 12));
        actions.addView(action("test", "Thử tìm trên TizenTube",
                "Tìm \"nhạc trẻ\" để kiểm tra", CARD, () -> TizenTube.open(this, "nhạc trẻ")), weight(1, 12));
        page.addView(actions, top(20));

        LinearLayout body = row();
        body.setBaselineAligned(false);
        body.addView(leftColumn(), weight(1, 0));
        body.addView(rightColumn(), weight(1, 14));
        page.addView(body, top(16));
        scroll.addView(page);

        View target = page.findViewWithTag(focusTag == null ? "a11y" : focusTag);
        if (target != null) target.requestFocus();
        scroll.post(() -> scroll.scrollTo(0, y));
    }

    private View header() {
        LinearLayout bar = row();
        bar.setGravity(Gravity.CENTER_VERTICAL);
        ImageView icon = new ImageView(this);
        icon.setImageResource(R.drawable.ic_launcher);
        bar.addView(icon, new LinearLayout.LayoutParams(dp(48), dp(48)));

        LinearLayout titles = column();
        titles.addView(text("Tizen Voice", 24, Color.WHITE, true));
        titles.addView(text("Điều hướng giọng nói Google Assistant → TizenTube", 13, MUTED, false));
        bar.addView(titles, weight(1, 14));

        boolean on = serviceEnabled();
        bar.addView(pill(on ? "Trợ năng: Đang bật" : "Trợ năng: Đang tắt", on ? GREEN : RED));
        boolean installed = tubeInstalled();
        bar.addView(pill(installed ? "TizenTube: Đã cài" : "TizenTube: Chưa cài",
                installed ? GREEN : RED), left(8));
        return bar;
    }

    private View leftColumn() {
        LinearLayout col = column();
        String raw = Store.get(this).getString("history", "");
        String[] items = raw.isEmpty() ? new String[0] : raw.split("\n");

        LinearLayout latest = card();
        latest.addView(text("Nhận diện gần nhất", 13, MUTED, true));
        if (items.length == 0) {
            latest.addView(text("Chưa có dữ liệu từ Google Assistant", 18, Color.WHITE, true), top(8));
            latest.addView(text("\"bây giờ là mấy giờ\" giữ mặc định • \"tìm nhạc lofi trên youtube\" → TizenTube",
                    12, MUTED, false), top(6));
        } else {
            String[] p = items[0].split("\t");
            latest.addView(text(p[1], 18, Color.WHITE, true), top(8));
            latest.addView(text(p.length > 2 ? p[2] : "", 13, GREEN, false), top(6));
        }
        col.addView(latest);

        LinearLayout history = card();
        history.addView(text("Lịch sử giọng nói", 13, MUTED, true));
        if (items.length == 0) {
            history.addView(text("Chưa có lệnh nào. Bật trợ năng rồi nhấn nút micro trên remote.",
                    13, MUTED, false), top(10));
        }
        for (String item : items) {
            String[] p = item.split("\t");
            history.addView(text(p[0] + "  " + p[1] + (p.length > 2 ? "  →  " + p[2] : ""),
                    13, Color.WHITE, false), top(6));
        }
        TextView clear = pill("Xóa lịch sử", Color.WHITE);
        button(clear, "clear", CARD, () -> {
            Store.get(this).edit().remove("history").remove("seen").apply();
            render("clear");
        });
        history.addView(clear, wrapTop(10));
        col.addView(history, top(12));

        LinearLayout adb = card();
        adb.addView(text("Bật qua ADB (nếu TV ẩn menu trợ năng)", 12, Color.WHITE, true));
        TextView cmd = text("adb shell settings put secure enabled_accessibility_services "
                + getPackageName() + "/" + getPackageName() + ".VoiceService\n"
                + "adb shell settings put secure accessibility_enabled 1", 11, BLUE, false);
        cmd.setTypeface(Typeface.MONOSPACE);
        adb.addView(cmd, top(6));
        col.addView(adb, top(12));
        return col;
    }

    private View rightColumn() {
        LinearLayout col = column();
        col.addView(text("Cài đặt nhận diện", 13, MUTED, true));

        boolean expanded = Store.expanded(this);
        col.addView(setting("mode", "Chế độ nhận diện",
                expanded ? "Cả câu có \"video\", \"nhạc\", \"xem\", \"nghe\"" : "Chỉ khi nói \"YouTube\"",
                expanded ? "Mở rộng" : "Chính xác", GREEN, () -> flip("expanded", expanded, "mode")), top(8));

        int wait = Store.debounce(this);
        col.addView(setting("debounce", "Chờ chữ ổn định", "Đợi Assistant hiện xong câu nói",
                wait + " ms", BLUE, () -> cycle("debounce", wait, "debounce", 950, 1500, 2000, 2500)), top(10));

        boolean intercept = Store.intercept(this);
        col.addView(toggle("intercept", "Chặn khi mở YouTube gốc",
                "Assistant tự mở YouTube thì chuyển sang TizenTube", intercept), top(10));
        boolean resend = Store.resend(this);
        col.addView(toggle("resend", "Gửi lại khi mở nguội",
                "Gửi lại lệnh tìm nếu TizenTube vừa khởi động", resend), top(10));

        int delay = Store.resendDelay(this);
        col.addView(setting("resendDelay", "Độ trễ gửi lại", "Thời gian chờ TizenTube nạp trang",
                (delay / 1000.0) + "s", BLUE,
                () -> cycle("resendDelay", delay, "resendDelay", 2500, 4000, 6000)), top(10));

        col.addView(toggle("toast", "Hiện chữ đã nghe", "Hiện \"Bạn nói: …\" trên màn hình",
                Store.toast(this)), top(10));

        col.addView(setting("raw", "Chữ đọc được (sửa lỗi)", "Nội dung Tizen Voice thấy trên Assistant",
                showRaw ? "Ẩn" : "Xem", BLUE, () -> {
                    showRaw = !showRaw;
                    render("raw");
                }), top(10));
        if (showRaw) {
            col.addView(text(Store.get(this).getString("seen", "Chưa đọc được chữ nào."),
                    12, MUTED, false), top(8));
        }
        return col;
    }

    private View action(String tag, String title, String sub, int color, Runnable run) {
        LinearLayout box = column();
        box.setPadding(dp(16), dp(14), dp(16), dp(14));
        box.setMinimumHeight(dp(84));
        box.addView(text(title, 15, Color.WHITE, true));
        box.addView(text(sub, 12, color == CORAL ? Color.WHITE : MUTED, false), top(4));
        button(box, tag, color, run);
        return box;
    }

    private View toggle(String key, String title, String sub, boolean on) {
        return setting(key, title, sub, on ? "BẬT" : "TẮT", on ? GREEN : RED, () -> flip(key, on, key));
    }

    private View setting(String tag, String title, String sub, String value, int color, Runnable run) {
        LinearLayout box = row();
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setPadding(dp(14), dp(10), dp(14), dp(10));
        LinearLayout titles = column();
        titles.addView(text(title, 14, Color.WHITE, true));
        titles.addView(text(sub, 12, MUTED, false), top(2));
        box.addView(titles, weight(1, 0));
        box.addView(pill(value, color), left(10));
        button(box, tag, CARD, run);
        return box;
    }

    private void button(View v, String tag, int color, Runnable run) {
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[] {android.R.attr.state_focused}, shape(color, Color.WHITE, 3));
        states.addState(new int[] {android.R.attr.state_pressed}, shape(color, Color.WHITE, 3));
        states.addState(new int[0], shape(color, LINE, 1));
        // setBackground xoá padding của view nên phải đặt lại.
        int l = v.getPaddingLeft(), t = v.getPaddingTop(), r = v.getPaddingRight(), b = v.getPaddingBottom();
        v.setBackground(states);
        v.setPadding(l, t, r, b);
        v.setTag(tag);
        v.setFocusable(true);
        v.setClickable(true);
        v.setOnClickListener(x -> run.run());
    }

    private LinearLayout card() {
        LinearLayout box = column();
        box.setBackground(shape(CARD, LINE, 1));
        box.setPadding(dp(16), dp(14), dp(16), dp(14));
        return box;
    }

    private GradientDrawable shape(int fill, int stroke, int width) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(14));
        d.setStroke(dp(width), stroke);
        return d;
    }

    private TextView text(String value, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private TextView pill(String value, int color) {
        TextView t = text(value, 12, color, true);
        t.setPadding(dp(12), dp(6), dp(12), dp(6));
        t.setBackground(shape(0x33000000 | (color & 0x00FFFFFF), 0, 0));
        return t;
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private LinearLayout row() {
        return new LinearLayout(this);
    }

    private LinearLayout.LayoutParams weight(float w, int marginLeft) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, w);
        p.leftMargin = dp(marginLeft);
        return p;
    }

    private LinearLayout.LayoutParams top(int margin) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(margin);
        return p;
    }

    private LinearLayout.LayoutParams wrapTop(int margin) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.topMargin = dp(margin);
        return p;
    }

    private LinearLayout.LayoutParams left(int margin) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.leftMargin = dp(margin);
        return p;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void flip(String key, boolean current, String focus) {
        Store.get(this).edit().putBoolean(key, !current).apply();
        render(focus);
    }

    private void cycle(String key, int current, String focus, int... values) {
        int next = values[0];
        for (int i = 0; i < values.length; i++) {
            if (values[i] == current) next = values[(i + 1) % values.length];
        }
        Store.get(this).edit().putInt(key, next).apply();
        render(focus);
    }

    private void openAccessibility() {
        try {
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
        } catch (RuntimeException e) {
            Toast.makeText(this, "TV không mở được menu này, hãy dùng lệnh ADB", Toast.LENGTH_LONG).show();
        }
    }

    private boolean serviceEnabled() {
        String list = Settings.Secure.getString(getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (list == null) return false;
        ComponentName mine = new ComponentName(this, VoiceService.class);
        for (String name : list.split(":")) {
            if (mine.equals(ComponentName.unflattenFromString(name))) return true;
        }
        return false;
    }

    private boolean tubeInstalled() {
        try {
            getPackageManager().getPackageInfo(TizenTube.PACKAGE, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }
}

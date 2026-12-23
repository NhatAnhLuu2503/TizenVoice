package com.giongnoi.tizentube;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Environment;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import org.json.JSONArray;
import org.json.JSONObject;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.StateListDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.provider.Settings;
import android.util.Base64;
import android.text.InputType;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextClock;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public class MainActivity extends Activity {
    private static final int SIDE = 0xFF1D2331;
    private static final int CARD = 0xFF262E3F;
    private static final int MUTED = 0xFFD0D6E6;
    private static final int GREEN = 0xFF6EE7A8;
    private static final int RED = 0xFFFF9E96;
    private static final int[] ACCENTS = {0xFFE86A60, 0xFF4C8DF6, 0xFF9B6CF0, 0xFF1FA971,
            0xFFE5539A, 0xFFE89A2C, 0xFF14AFC4};
    private static final String[] ACCENT_NAMES = {"San hô", "Xanh dương", "Tím", "Xanh lá", "Hồng", "Cam", "Ngọc"};
    private static final String[] TABS = {"Trang chủ", "Yêu thích", "Lịch sử", "Từ khoá", "Giao diện",
            "Cài đặt", "Trợ giúp"};
    private static final int[] ICONS = {R.drawable.ic_home, R.drawable.ic_star, R.drawable.ic_history,
            R.drawable.ic_words, R.drawable.ic_palette, R.drawable.ic_settings, R.drawable.ic_help};
    private static final String[] STYLES = {"Liquid glass", "Phẳng", "Viền mảnh"};
    private static final String[] WALLS = {"Loang màu", "Hoàng hôn", "Đại dương", "Đen OLED"};
    private static final String[] CORNERS = {"Tròn", "Bo vừa", "Vuông"};
    private static final float[] CORNER_SCALE = {1f, 0.55f, 0.15f};
    private static final String[] FONTS = {"Vừa", "Lớn", "Nhỏ"};
    private static final float[] FONT_SCALE = {1f, 1.15f, 0.9f};
    private static final String[] NAVS = {"Bên trái", "Bên dưới"};

    private int tab;
    private int accent;
    private ScrollView scroll;
    private LinearLayout bar;
    private String testResult = "";
    private String backupCode = "";
    private static final String[] QUIET = {"Tắt", "22h–6h", "23h–7h", "0h–6h"};

    // ----- Cập nhật OTA -----
    private static final String RELEASES =
            "https://api.github.com/repos/NhatAnhLuu2503/TizenVoice/releases/latest";
    private String updateText = "";
    private String updateUrl = "";
    private String updateName = "";
    private long downloadId = -1;
    private boolean updateReady;

    private final BroadcastReceiver downloaded = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1) != downloadId) return;
            updateReady = true;
            updateText = "Đã tải xong " + updateName + ". Bấm Cài bản mới.";
            if (tab == 5) render("install");
        }
    };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        IntentFilter done = new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE);
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(downloaded, done, Context.RECEIVER_EXPORTED);
        else registerReceiver(downloaded, done);
        if (state != null) tab = state.getInt("tab");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try {
            unregisterReceiver(downloaded);
        } catch (IllegalArgumentException ignored) {
            // Đã gỡ trước đó.
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putInt("tab", tab);
    }

    @Override
    protected void onResume() {
        super.onResume();
        render("tab" + tab);
    }

    /** Nút Back: nhảy về thanh tab, rồi về Trang chủ, rồi mới thoát. */
    @Override
    public boolean onKeyUp(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK && bar != null) {
            if (!bar.hasFocus()) {
                View current = bar.findViewWithTag("tab" + tab);
                if (current != null && current.requestFocus()) return true;
            }
            if (tab != 0) {
                tab = 0;
                render("tab0");
                return true;
            }
        }
        return super.onKeyUp(keyCode, event);
    }

    /** Vẽ lại màn hình; focusTag giữ con trỏ remote ở đúng nút vừa bấm. */
    private void render(String focusTag) {
        int y = scroll == null || focusTag.startsWith("tab") ? 0 : scroll.getScrollY();
        accent = ACCENTS[Store.get(this).getInt("accent", 0)];

        boolean below = Store.number(this, "navside") == 1;
        LinearLayout root = below ? column() : row();
        root.setBackground(wallpaper());

        scroll = new ScrollView(this);
        scroll.setVerticalFadingEdgeEnabled(true);
        scroll.setFadingEdgeLength(dp(28));
        LinearLayout page = column();
        page.setPadding(dp(below ? 48 : 24), dp(24), dp(below ? 48 : 36), dp(24));
        page.setClipChildren(false);
        page.setClipToPadding(false);
        page.addView(header());
        if (tab == 0) home(page);
        else if (tab == 1) favorites(page);
        else if (tab == 2) history(page);
        else if (tab == 3) words(page);
        else if (tab == 4) look(page);
        else if (tab == 5) settings(page);
        else help(page);
        scroll.addView(page);

        bar = tabBar(below);
        LinearLayout.LayoutParams dock = new LinearLayout.LayoutParams(-2, -2);
        if (below) {
            root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
            dock.gravity = Gravity.CENTER_HORIZONTAL;
            dock.setMargins(0, dp(6), 0, dp(16));
            root.addView(bar, dock);
        } else {
            dock.gravity = Gravity.CENTER_VERTICAL;
            dock.setMargins(dp(20), dp(12), 0, dp(12));
            root.addView(bar, dock);
            root.addView(scroll, new LinearLayout.LayoutParams(0, -1, 1));
        }
        setContentView(root);

        View target = root.findViewWithTag(focusTag);
        if (target == null) target = root.findViewWithTag("tab" + tab);
        if (target != null) target.requestFocus();
        ScrollView current = scroll;
        current.post(() -> current.scrollTo(0, y));
    }

    private View header() {
        LinearLayout line = row();
        line.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.ic_launcher);
        line.addView(logo, new LinearLayout.LayoutParams(dp(34), dp(34)));
        TextView title = text(tab == 0 ? "Tizen Voice" : TABS[tab], 24, Color.WHITE, true);
        title.setPadding(dp(12), 0, 0, 0);
        line.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        if (!Store.get(this).getBoolean("noclock", false)) {
            TextClock clock = new TextClock(this);
            clock.setFormat12Hour("HH:mm");
            clock.setFormat24Hour("HH:mm");
            clock.setTextSize(20);
            clock.setTextColor(Color.WHITE);
            clock.setPadding(0, 0, dp(14), 0);
            line.addView(clock);
        }
        TextView chip = text("v" + version(), 12, Color.WHITE, false);
        chip.setPadding(dp(12), dp(5), dp(12), dp(5));
        chip.setBackground(shape(0x1FFFFFFF, 0x40FFFFFF, 1));
        line.addView(chip);
        return line;
    }

    /** Thanh tab nổi: dọc ở bên trái hoặc ngang ở dưới. */
    private LinearLayout tabBar(boolean below) {
        boolean labels = !Store.get(this).getBoolean("nolabels", false);
        LinearLayout nav = below ? row() : column();
        nav.setPadding(dp(8), dp(8), dp(8), dp(8));
        nav.setBackground(glass(0x24FFFFFF, 0x59FFFFFF, 1, 32));
        nav.setElevation(dp(8));
        nav.setClipChildren(false);
        nav.setClipToPadding(false);
        for (int i = 0; i < TABS.length; i++) {
            int index = i;
            TextView item = text(labels ? TABS[i] : "", below ? 11 : 14, Color.WHITE, i == tab);
            item.setContentDescription(TABS[i]);
            if (below) {
                item.setGravity(Gravity.CENTER);
                item.setPadding(dp(6), dp(7), dp(6), dp(6));
                icon(item, ICONS[i], 22, 1);
            } else {
                item.setGravity(Gravity.CENTER_VERTICAL);
                item.setPadding(dp(14), dp(10), dp(14), dp(10));
                icon(item, ICONS[i], 20, 0);
                if (!labels) item.setCompoundDrawablePadding(0);
            }
            button(item, "tab" + i, i == tab ? accent : SIDE, () -> {
                tab = index;
                render("tab" + index);
            });
            int width = below ? dp(labels ? 84 : 60) : dp(labels ? 156 : 48);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(width, -2);
            if (below) p.leftMargin = dp(i == 0 ? 0 : 3);
            else p.topMargin = dp(i == 0 ? 0 : 4);
            nav.addView(item, p);
        }
        return nav;
    }

    /** Nền tối có các mảng màu loang để lớp kính nổi lên. */
    private Drawable wallpaper() {
        int width = getResources().getDisplayMetrics().widthPixels;
        int wall = Store.number(this, "wall");
        int hourNow = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY);
        if (Store.get(this).getBoolean("autoNight", false) && (hourNow >= 21 || hourNow < 6)) wall = 3;
        if (wall == 3) return new ColorDrawable(Color.BLACK);
        int[] base = wall == 1 ? new int[] {0xFF2B1530, 0xFF3A1C1C}
                : wall == 2 ? new int[] {0xFF06202E, 0xFF0B1440} : new int[] {0xFF0F1420, 0xFF1A1630};
        int second = wall == 1 ? 0xFFFF7A3D : wall == 2 ? 0xFF00B8C8 : 0xFF3D7BFF;
        int third = wall == 1 ? 0xFFE0407A : wall == 2 ? 0xFF2455D6 : 0xFFB04CE0;
        return new LayerDrawable(new Drawable[] {
                new GradientDrawable(GradientDrawable.Orientation.TL_BR, base),
                blob(accent, 0.12f, 0.05f, width * 0.50f),
                blob(second, 0.95f, 0.35f, width * 0.45f),
                blob(third, 0.45f, 1.05f, width * 0.45f)});
    }

    private GradientDrawable blob(int color, float x, float y, float radius) {
        GradientDrawable d = new GradientDrawable();
        d.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        d.setGradientCenter(x, y);
        d.setGradientRadius(radius);
        d.setColors(new int[] {alpha(color, 0x99), alpha(color, 0)});
        return d;
    }

    private int alpha(int color, int value) {
        return (color & 0x00FFFFFF) | (value << 24);
    }

    /** Giả hiệu ứng kính: nền trong, sáng ở mép trên, viền mảnh. */
    private GradientDrawable glass(int fill, int stroke, int width, int radius) {
        int style = Store.number(this, "style");
        if (style == 1) {
            // Phẳng: màu đặc, chỉ giữ viền khi đang được chọn.
            int solid = fill == 0x1CFFFFFF || fill == 0x24FFFFFF ? CARD : fill | 0xFF000000;
            if (fill == 0x45FFFFFF) solid = 0xFF45506A;
            return shape(solid, stroke == Color.WHITE ? stroke : 0, stroke == Color.WHITE ? width : 0, radius);
        }
        if (style == 2 && (fill == 0x1CFFFFFF || fill == 0x24FFFFFF)) {
            return shape(0, stroke == Color.WHITE ? stroke : 0x80FFFFFF, width, radius);
        }
        int a = Color.alpha(fill);
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[] {alpha(fill, Math.min(255, a + 0x1C)), fill, alpha(fill, a * 3 / 4)});
        d.setCornerRadius(corner(radius));
        d.setStroke(dp(width), stroke);
        return d;
    }

    private void home(LinearLayout page) {
        boolean on = serviceEnabled();
        boolean installed = tubeInstalled();
        boolean paused = Store.paused(this);
        if (!Store.get(this).getBoolean("nogreet", false)) {
            String who = Store.get(this).getString("name", "").trim();
            int hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY);
            String part = hour < 11 ? "buổi sáng" : hour < 18 ? "buổi chiều" : "buổi tối";
            page.addView(text("Chào " + (who.isEmpty() ? "bạn" : who) + ", chúc " + part + " vui vẻ",
                    15, MUTED, false), top(0));
        }
        long left = Store.get(this).getLong("pauseUntil", 0) - System.currentTimeMillis();
        if (paused && left > 0) {
            page.addView(text("Tạm dừng còn " + (left / 60000 + 1) + " phút", 13, MUTED, false), top(4));
        }
        String state = !on ? "Cần bật trợ năng" : !installed ? "Chưa cài TizenTube"
                : paused ? "Đang tạm dừng" : "Sẵn sàng. Nhấn nút mic và nói.";

        boolean ready = on && installed && !paused;
        LinearLayout hero = row();
        hero.setGravity(Gravity.CENTER_VERTICAL);
        hero.setPadding(dp(22), dp(20), dp(22), dp(20));
        GradientDrawable glow = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[] {alpha(accent, 0xD0), 0x1CFFFFFF});
        glow.setCornerRadius(corner(28));
        glow.setStroke(dp(1), 0x59FFFFFF);
        hero.setBackground(glow);
        ImageView mic = new ImageView(this);
        mic.setImageResource(ready ? R.drawable.ic_mic : R.drawable.ic_pause);
        mic.setPadding(dp(13), dp(13), dp(13), dp(13));
        mic.setBackground(shape(0x33FFFFFF, 0, 0));
        hero.addView(mic, new LinearLayout.LayoutParams(dp(56), dp(56)));
        LinearLayout words = column();
        words.setPadding(dp(16), 0, 0, 0);
        words.addView(text(state, 21, Color.WHITE, true));
        words.addView(text("Trợ năng: " + (on ? "Đang bật" : "Đang tắt") + "   •   TizenTube: "
                + (installed ? "Đã cài" : "Chưa cài"), 13, Color.WHITE, false), top(4));
        words.addView(text("Đã chuyển " + Store.get(this).getInt("count", 0) + " lệnh · hôm nay " + Store.todayCount(this),
                13, Color.WHITE, false), top(2));
        hero.addView(words);
        page.addView(hero, top(14));

        if (!on) {
            page.addView(nav("a11y", "Bật trợ năng cho Tizen Voice",
                    "Cần làm một lần để đọc được câu bạn nói", "Mở", this::openAccessibility), top(12));
        }
        LinearLayout tiles = row();
        tiles.setClipChildren(false);
        tiles.addView(tile("speak", R.drawable.ic_mic, "Nói để tìm", this::speak), share(0));
        tiles.addView(tile("open", R.drawable.ic_play, "Mở TizenTube",
                () -> TizenTube.open(this, "")), share(10));
        tiles.addView(tile("pause", paused ? R.drawable.ic_play : R.drawable.ic_pause,
                paused ? "Tiếp tục" : "Tạm dừng", () -> pause(paused ? 0 : -1)), share(10));
        page.addView(tiles, top(12));
        String last = Store.get(this).getString("lastQuery", "");
        if (!last.isEmpty()) {
            page.addView(nav("replay", "Lặp lại lần cuối", "Tìm lại: " + last, "Mở",
                    () -> TizenTube.open(this, last)), top(10));
        }

        if (!hidden("hideTimers")) {
        LinearLayout timers = row();
        timers.setClipChildren(false);
        timers.addView(tile("t30", R.drawable.ic_pause, "Dừng 30 phút", () -> pause(30)), share(0));
        timers.addView(tile("t60", R.drawable.ic_pause, "Dừng 1 giờ", () -> pause(60)), share(10));
        page.addView(timers, top(10));
        }

        if (!hidden("hideQuick")) {
        page.addView(section("Gợi ý nhanh"), top(18));
        LinearLayout chips = null;
        int count = 0;
        for (String raw : Store.quick(this).split(",")) {
            String word = raw.trim();
            if (word.isEmpty()) continue;
            if (count % 3 == 0) {
                chips = row();
                chips.setClipChildren(false);
                page.addView(chips, top(8));
            }
            chips.addView(tile("q" + count, R.drawable.ic_play, word, () -> TizenTube.open(this, word)),
                    share(count % 3 == 0 ? 0 : 10));
            count++;
        }

        }
        if (!hidden("hideSearch")) {
        page.addView(section("Tìm nhanh"), top(18));
        input(page, "search", "Nhập từ cần tìm trên TizenTube", "", "Tìm", value -> {
            if (!value.isEmpty()) TizenTube.open(this, value);
        });
        }
    }

    private void favorites(LinearLayout page) {
        page.addView(section("Thêm mục yêu thích"), top(14));
        input(page, "fav", "ví dụ: nhạc bolero", "", "Thêm", value -> {
            Store.addFavorite(this, value);
            render("fav");
        });
        String[] items = Store.favorites(this);
        if (items.length == 0) {
            page.addView(text("Chưa có mục nào.", 15, MUTED, false), top(14));
        }
        for (int i = 0; i < items.length; i++) {
            String query = items[i];
            LinearLayout line = row();
            line.setClipChildren(false);
            line.setGravity(Gravity.CENTER_VERTICAL);
            line.addView(nav("f" + i, query, "Mở trên TizenTube", "Mở",
                    () -> TizenTube.open(this, query)), new LinearLayout.LayoutParams(0, -2, 1));
            TextView remove = text("Xóa", 14, Color.WHITE, true);
            remove.setPadding(dp(18), dp(14), dp(18), dp(14));
            button(remove, "x" + i, CARD, () -> {
                Store.removeFavorite(this, query);
                render("tab1");
            });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
            p.leftMargin = dp(10);
            line.addView(remove, p);
            page.addView(line, top(8));
        }
    }

    private void history(LinearLayout page) {
        String raw = Store.get(this).getString("history", "");
        if (raw.isEmpty()) {
            page.addView(text("Chưa có lệnh nào.", 15, MUTED, false), top(14));
            return;
        }
        page.addView(text("Chọn một dòng để mở lại. Nhấn giữ OK để thêm vào Yêu thích.", 13, MUTED, false),
                top(6));
        String[] items = raw.split("\n");
        Map<String, Integer> counts = new HashMap<>();
        for (String item : items) {
            String[] p = item.split("\t");
            if (p.length > 3 && !p[3].trim().isEmpty()) counts.merge(p[3].trim(), 1, Integer::sum);
        }
        List<String> popular = new ArrayList<>(counts.keySet());
        popular.sort((x, z) -> counts.get(z) - counts.get(x));
        if (!popular.isEmpty()) {
            page.addView(section("Tìm nhiều nhất"), top(14));
            for (int i = 0; i < Math.min(3, popular.size()); i++) {
                String query = popular.get(i);
                page.addView(nav("p" + i, query, counts.get(query) + " lần", "Mở",
                        () -> TizenTube.open(this, query)), top(8));
            }
            page.addView(section("Gần đây"), top(16));
        }
        for (int i = 0; i < items.length; i++) {
            String[] p = items[i].split("\t");
            if (p.length < 3) continue;
            boolean canReplay = p.length > 3;
            String tag = "h" + i;
            View item = nav(tag, p[1], p[0] + "  •  " + p[2], canReplay ? "Mở lại" : "—", () -> {
                if (canReplay) TizenTube.open(this, p[3].trim());
            });
            if (canReplay && !p[3].trim().isEmpty()) {
                item.setOnLongClickListener(v -> {
                    Store.addFavorite(this, p[3]);
                    Toast.makeText(this, "Đã thêm vào Yêu thích", Toast.LENGTH_SHORT).show();
                    return true;
                });
            }
            page.addView(item, top(8));
        }
        page.addView(nav("clear", "Xóa toàn bộ lịch sử", "Không thể hoàn tác", "Xóa", () -> {
            Store.get(this).edit().remove("history").remove("seen").apply();
            render("tab2");
        }), top(16));
    }

    private void words(LinearLayout page) {
        page.addView(section("Luôn chuyển sang TizenTube (cách nhau bằng dấu phẩy)"), top(14));
        input(page, "extra", "ví dụ: thiếu nhi, bóng đá", Store.extra(this), "Lưu",
                value -> save("extra", value));
        page.addView(section("Luôn để Assistant xử lý (cách nhau bằng dấu phẩy)"), top(16));
        input(page, "keep", "ví dụ: đèn, spotify", Store.keep(this), "Lưu",
                value -> save("keep", value));
        page.addView(section("Lệnh tắt: câu nói = từ tìm (cách nhau bằng dấu ;)"), top(16));
        input(page, "shortcuts", "ví dụ: giờ ngủ = nhạc ru ngủ", Store.shortcuts(this), "Lưu",
                value -> save("shortcuts", value));
        page.addView(section("Sửa từ nhận sai (sai = đúng, cách nhau bằng dấu ;)"), top(16));
        input(page, "fixes", "ví dụ: nhạc chẻ = nhạc trẻ; sơn thùng = sơn tùng", Store.fixes(this), "Lưu",
                value -> save("fixes", value));
        page.addView(section("Chặn từ (không cho tìm, hợp cho trẻ em)"), top(16));
        input(page, "blocked", "ví dụ: kinh dị, ma", Store.blocked(this), "Lưu",
                value -> save("blocked", value));
        page.addView(section("Gợi ý nhanh ở Trang chủ (cách nhau bằng dấu phẩy)"), top(16));
        input(page, "quick", "ví dụ: Nhạc trẻ, Hoạt hình", Store.quick(this), "Lưu",
                value -> save("quick", value));
        page.addView(section("Thử một câu (không mở TizenTube)"), top(16));
        input(page, "try", "ví dụ: mở nhạc trẻ trên youtube", "", "Thử", value -> {
            String q = Store.route(this, value);
            testResult = value.isEmpty() ? "" : "\"" + value + "\" → " + (q == null
                    ? "Assistant xử lý" : q.isEmpty() ? "Mở TizenTube" : "Tìm: " + q);
            render("try");
        });
        if (!testResult.isEmpty()) page.addView(text(testResult, 15, GREEN, true), top(8));
    }

    private void settings(LinearLayout page) {
        boolean expanded = Store.expanded(this);
        page.addView(nav("mode", "Chế độ nhận diện",
                expanded ? "Câu có \"video\", \"nhạc\", \"xem\", \"nghe\"" : "Chỉ khi nói \"YouTube\"",
                expanded ? "Mở rộng" : "Chính xác", () -> flip("expanded", expanded, "mode")), top(14));
        int wait = Store.debounce(this);
        page.addView(nav("wait", "Tốc độ gửi lệnh", "Chọn chậm hơn nếu câu bị cắt giữa chừng",
                wait + " ms", () -> cycle("wait", wait, "wait", 300, 500, 700, 1000, 1500)), top(10));
        page.addView(toggle("close", "Đóng bảng Assistant", "Tắt để mở TizenTube ngay, nhanh hơn một chút",
                Store.close(this)), top(10));
        page.addView(toggle("beep", "Âm báo khi nhận lệnh", "Kêu một tiếng ngắn", Store.beep(this)), top(10));
        page.addView(toggle("intercept", "Chặn YouTube gốc",
                "Assistant tự mở YouTube thì chuyển sang TizenTube", Store.intercept(this)), top(10));
        boolean resend = Store.resend(this);
        page.addView(toggle("resend", "Gửi lại khi mở nguội",
                "Gửi lại lệnh tìm khi TizenTube vừa khởi động", resend), top(10));
        if (resend) {
            int delay = Store.resendDelay(this);
            page.addView(nav("resendDelay", "Độ trễ gửi lại", "Thời gian chờ TizenTube nạp trang",
                    (delay / 1000.0) + " giây",
                    () -> cycle("resendDelay", delay, "resendDelay", 2500, 4000, 6000)), top(10));
        }
        page.addView(toggle("toast", "Hiện chữ đã nghe", "Hiện \"Bạn nói: …\" trên màn hình",
                Store.toast(this)), top(10));
        page.addView(section("Cập nhật"), top(16));
        page.addView(text(updateText.isEmpty() ? "Đang dùng bản " + version() + ". Lấy bản mới từ GitHub Releases."
                : updateText, 13, MUTED, false), top(6));
        if (updateReady) {
            page.addView(nav("install", "Cài bản mới", updateName, "Cài", this::install), top(8));
        } else if (downloadId == -1 && !updateUrl.isEmpty()) {
            page.addView(nav("download", "Tải bản mới", updateName, "Tải", this::download), top(8));
        } else if (downloadId == -1) {
            page.addView(nav("check", "Kiểm tra cập nhật", "Tìm bản mới trên GitHub", "Kiểm tra",
                    this::checkUpdate), top(8));
        }
        page.addView(section("Tên và lời chào"), top(16));
        input(page, "name", "Tên của bạn", Store.get(this).getString("name", ""), "Lưu",
                value -> save("name", value));
        option(page, "nogreet", "Lời chào", "Hiện lời chào theo buổi ở Trang chủ");
        page.addView(section("Trang chủ"), top(16));
        option(page, "hideTimers", "Nút hẹn giờ", "Ẩn nút Dừng 30 phút và 1 giờ");
        option(page, "hideQuick", "Gợi ý nhanh", "Ẩn các nút gợi ý ở Trang chủ");
        option(page, "hideSearch", "Ô tìm nhanh", "Ẩn ô tìm nhanh ở Trang chủ");
        page.addView(section("Tự động"), top(16));
        choice(page, "quiet", "Giờ yên tĩnh", "Tự tạm dừng trong khoảng giờ này", QUIET);
        boolean night = Store.get(this).getBoolean("autoNight", false);
        page.addView(nav("autoNight", "Nền tối ban đêm", "Tự dùng nền đen OLED từ 21h đến 6h",
                night ? "BẬT" : "TẮT", () -> flip("autoNight", night, "autoNight")), top(10));
        page.addView(section("Sao lưu"), top(16));
        page.addView(nav("backup", "Sao lưu cài đặt", "Tạo mã để khôi phục sau hoặc trên máy khác", "Tạo", () -> {
            backupCode = makeBackup();
            render("backup");
        }), top(8));
        if (!backupCode.isEmpty()) page.addView(info("Mã sao lưu (chép lại)", backupCode), top(8));
        input(page, "restore", "Dán mã sao lưu để khôi phục", "", "Khôi phục", this::restore);
        page.addView(nav("reset", "Khôi phục cài đặt gốc", "Giữ lại Yêu thích, Lịch sử và Từ khoá", "Đặt lại",
                () -> {
                    SharedPreferences.Editor editor = Store.get(this).edit();
                    for (String key : new String[] {"expanded", "wait", "intercept", "resend",
                            "resendDelay", "toast", "close", "beep", "paused", "pauseUntil", "accent",
                            "style", "wall", "corner", "font", "navside", "nolabels", "nozoom", "noclock"}) {
                        editor.remove(key);
                    }
                    editor.apply();
                    render("reset");
                }), top(16));
    }

    private void checkUpdate() {
        updateText = "Đang kiểm tra...";
        render("check");
        new Thread(() -> {
            String text;
            String url = "";
            String name = "";
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL(RELEASES).openConnection();
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);
                conn.setRequestProperty("Accept", "application/vnd.github+json");
                try (InputStream in = conn.getInputStream()) {
                    JSONObject release = new JSONObject(readAll(in));
                    String tag = release.getString("tag_name");
                    JSONArray assets = release.getJSONArray("assets");
                    for (int i = 0; i < assets.length(); i++) {
                        JSONObject asset = assets.getJSONObject(i);
                        if (asset.getString("name").endsWith(".apk")) {
                            url = asset.getString("browser_download_url");
                            name = asset.getString("name");
                            break;
                        }
                    }
                    if (buildOf(tag) > buildOf(version()) && !url.isEmpty()) {
                        text = "Có bản mới " + tag.replaceFirst("^v", "") + ".";
                    } else {
                        url = "";
                        name = "";
                        text = "Bạn đang dùng bản mới nhất (" + version() + ").";
                    }
                }
            } catch (Exception e) {
                text = "Không kiểm tra được. Kiểm tra mạng rồi thử lại.";
            }
            String result = text;
            String found = url;
            String foundName = name;
            runOnUiThread(() -> {
                updateText = result;
                updateUrl = found;
                updateName = foundName;
                downloadId = -1;
                updateReady = false;
                render("check");
            });
        }).start();
    }

    private void download() {
        File old = new File(getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "update.apk");
        if (old.exists()) old.delete();
        DownloadManager.Request request = new DownloadManager.Request(Uri.parse(updateUrl))
                .setTitle("Tizen Voice " + updateName)
                .setMimeType("application/vnd.android.package-archive")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalFilesDir(this, Environment.DIRECTORY_DOWNLOADS, "update.apk");
        downloadId = getSystemService(DownloadManager.class).enqueue(request);
        updateText = "Đang tải " + updateName + "...";
        render("download");
    }

    private void install() {
        if (!getPackageManager().canRequestPackageInstalls()) {
            Toast.makeText(this, "Bật quyền cài ứng dụng cho Tizen Voice, rồi bấm Cài bản mới",
                    Toast.LENGTH_LONG).show();
            try {
                startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:" + getPackageName())));
            } catch (RuntimeException e) {
                Toast.makeText(this, "TV này không mở được mục đó", Toast.LENGTH_LONG).show();
            }
            return;
        }
        Uri uri = getSystemService(DownloadManager.class).getUriForDownloadedFile(downloadId);
        if (uri == null) {
            updateReady = false;
            downloadId = -1;
            updateText = "File tải bị lỗi. Bấm Tải lại.";
            render("check");
            return;
        }
        startActivity(new Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    /** Số hiệu bản build, lấy từ phần sau dấu chấm cuối, ví dụ "3.0.12" hoặc "v3.0.12" -> 12. */
    private static int buildOf(String version) {
        String last = version.substring(version.lastIndexOf('.') + 1).replaceAll("\\D", "");
        return Integer.parseInt(last);
    }

    private static String readAll(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }

    private void look(LinearLayout page) {
        choice(page, "style", "Kiểu giao diện", "Kính, phẳng hoặc chỉ viền", STYLES);
        choice(page, "accent", "Màu nhấn", "Màu của nút và tab đang chọn", ACCENT_NAMES);
        choice(page, "wall", "Hình nền", "Đen OLED giúp đỡ chói ban đêm", WALLS);
        choice(page, "corner", "Độ bo góc", "Hình dạng thẻ và nút", CORNERS);
        choice(page, "font", "Cỡ chữ", "Chọn Lớn nếu ngồi xa TV", FONTS);
        choice(page, "navside", "Vị trí thanh tab", "Bên trái hoặc bên dưới", NAVS);
        option(page, "nolabels", "Tên trên thanh tab", "Tắt để thanh tab gọn, chỉ còn biểu tượng");
        option(page, "nozoom", "Phóng to khi chọn", "Nút đang chọn nhô lên nhẹ");
        option(page, "noclock", "Đồng hồ", "Hiện giờ ở góc trên");
    }

    private void choice(LinearLayout page, String key, String title, String sub, String[] names) {
        int now = Store.number(this, key);
        page.addView(nav(key, title, sub, names[now], () -> {
            Store.get(this).edit().putInt(key, (now + 1) % names.length).apply();
            render(key);
        }), top(10));
    }

    /** Công tắc cho các tuỳ chọn mặc định bật, lưu dưới dạng "đã tắt". */
    private void option(LinearLayout page, String key, String title, String sub) {
        boolean off = Store.get(this).getBoolean(key, false);
        page.addView(nav(key, title, sub, off ? "TẮT" : "BẬT", () -> flip(key, off, key)), top(10));
    }

    /** minutes: 0 = chạy lại, -1 = dừng đến khi bật lại, khác = dừng trong số phút đó. */
    private void pause(int minutes) {
        long until = minutes > 0 ? System.currentTimeMillis() + minutes * 60_000L : 0;
        Store.get(this).edit().putBoolean("paused", minutes < 0).putLong("pauseUntil", until).apply();
        if (minutes > 0) {
            Toast.makeText(this, "Tạm dừng " + minutes + " phút", Toast.LENGTH_SHORT).show();
        }
        render(minutes > 0 ? "t" + minutes : "pause");
    }

    private void help(LinearLayout page) {
        page.addView(info("Cách dùng", "Nhấn nút mic trên remote và nói, ví dụ \"mở nhạc Sơn Tùng "
                + "trên YouTube\". Hỏi giờ hoặc thời tiết thì Assistant trả lời như thường."), top(14));
        page.addView(info("Bật qua ADB nếu TV ẩn menu trợ năng",
                "adb shell settings put secure enabled_accessibility_services "
                + getPackageName() + "/" + getPackageName() + ".VoiceService\n"
                + "adb shell settings put secure accessibility_enabled 1\n\n"
                + "Lệnh đầu thay thế danh sách dịch vụ trợ năng đang bật."), top(10));
        page.addView(nav("a11y", "Cài đặt trợ năng", "Mở menu của TV", "Mở",
                this::openAccessibility), top(10));
        page.addView(info("Lần mở TizenTube gần nhất", Store.get(this).getString("lastOpen", "Chưa có")), top(10));
        page.addView(info("Chữ đọc được từ Assistant (dùng để sửa lỗi)",
                Store.get(this).getString("seen", "Chưa đọc được chữ nào.")), top(10));
    }

    // ----- Thành phần giao diện -----

    private View tile(String tag, int image, String label, Runnable run) {
        TextView t = text(label, 14, Color.WHITE, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(10), dp(16), dp(10), dp(14));
        icon(t, image, 30, 1);
        button(t, tag, CARD, run);
        return t;
    }

    /** Gắn biểu tượng vào chữ: side 0 = bên trái, 1 = phía trên. */
    private void icon(TextView t, int image, int size, int side) {
        Drawable d = getDrawable(image).mutate();
        d.setBounds(0, 0, dp(size), dp(size));
        t.setCompoundDrawables(side == 0 ? d : null, side == 1 ? d : null, null, null);
        t.setCompoundDrawablePadding(dp(side == 0 ? 12 : 8));
    }

    private LinearLayout.LayoutParams share(int marginLeft) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
        p.leftMargin = dp(marginLeft);
        return p;
    }

    private int blend(int a, int b, float amount) {
        return Color.rgb(
                Math.round(Color.red(a) + (Color.red(b) - Color.red(a)) * amount),
                Math.round(Color.green(a) + (Color.green(b) - Color.green(a)) * amount),
                Math.round(Color.blue(a) + (Color.blue(b) - Color.blue(a)) * amount));
    }

    private String version() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException e) {
            return "?";
        }
    }

    private void input(LinearLayout page, String tag, String hint, String value, String action,
            Consumer<String> done) {
        LinearLayout line = row();
        line.setGravity(Gravity.CENTER_VERTICAL);
        line.setClipChildren(false);
        EditText field = new EditText(this);
        field.setSingleLine(true);
        field.setInputType(InputType.TYPE_CLASS_TEXT);
        field.setImeOptions(EditorInfo.IME_ACTION_DONE);
        field.setHint(hint);
        field.setText(value);
        field.setTextSize(15);
        field.setTextColor(Color.WHITE);
        field.setHintTextColor(MUTED);
        field.setPadding(dp(16), dp(12), dp(16), dp(12));
        field.setBackground(states(CARD));
        field.setOnEditorActionListener((v, id, event) -> {
            if (id != EditorInfo.IME_ACTION_DONE) return false;
            done.accept(field.getText().toString().trim());
            return true;
        });
        line.addView(field, new LinearLayout.LayoutParams(0, -2, 1));
        TextView ok = text(action, 15, Color.WHITE, true);
        ok.setPadding(dp(22), dp(12), dp(22), dp(12));
        button(ok, tag, accent, () -> done.accept(field.getText().toString().trim()));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.leftMargin = dp(12);
        line.addView(ok, p);
        page.addView(line, top(8));
    }

    private View toggle(String key, String title, String sub, boolean on) {
        return nav(key, title, sub, on ? "BẬT" : "TẮT", () -> flip(key, on, key));
    }

    private void speak() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "vi-VN");
        try {
            startActivityForResult(intent, 1);
        } catch (RuntimeException e) {
            Toast.makeText(this, "TV này không hỗ trợ nói trong app", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != 1 || result != RESULT_OK || data == null) return;
        ArrayList<String> heard = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
        if (heard == null || heard.isEmpty()) return;
        // Đang ở trong app nên mọi câu đều là từ cần tìm.
        String query = Store.route(this, heard.get(0));
        TizenTube.open(this, query == null ? heard.get(0) : query);
    }

    private View nav(String tag, String title, String sub, String value, Runnable run) {
        LinearLayout box = row();
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setPadding(dp(18), dp(13), dp(18), dp(13));
        LinearLayout titles = column();
        titles.addView(text(title, 16, Color.WHITE, true));
        titles.addView(text(sub, 12, MUTED, false), top(3));
        box.addView(titles, new LinearLayout.LayoutParams(0, -2, 1));
        TextView pill = text(value, 13, Color.WHITE, true);
        pill.setPadding(dp(14), dp(6), dp(14), dp(6));
        pill.setBackground(shape(value.equals("TẮT") ? 0x26FFFFFF : alpha(accent, 0xD0), 0x40FFFFFF, 1));
        box.addView(pill);
        button(box, tag, CARD, run);
        return box;
    }

    private View info(String title, String body) {
        LinearLayout box = column();
        box.setPadding(dp(18), dp(14), dp(18), dp(14));
        box.addView(text(title, 15, Color.WHITE, true));
        box.addView(text(body, 13, MUTED, false), top(6));
        // Cho phép remote dừng ở đây để cuộn được đoạn chữ dài.
        box.setFocusable(true);
        box.setBackground(states(CARD));
        return box;
    }

    private TextView section(String title) {
        return text(title, 13, MUTED, true);
    }

    private void button(View v, String tag, int color, Runnable run) {
        // setBackground xoá padding của view nên phải đặt lại.
        int l = v.getPaddingLeft(), t = v.getPaddingTop(), r = v.getPaddingRight(), b = v.getPaddingBottom();
        v.setBackground(states(color));
        v.setPadding(l, t, r, b);
        v.setTag(tag);
        v.setFocusable(true);
        v.setClickable(true);
        v.setOnClickListener(x -> run.run());
        v.setOnFocusChangeListener((x, focused) -> {
            float scale = focused && !Store.get(this).getBoolean("nozoom", false) ? 1.03f : 1f;
            x.animate().scaleX(scale).scaleY(scale).setDuration(120).start();
        });
    }

    private StateListDrawable states(int color) {
        boolean plain = color == CARD;
        boolean idleTab = color == SIDE;
        int fill = plain ? 0x1CFFFFFF : idleTab ? 0x00FFFFFF : alpha(color, 0xC0);
        int lit = plain || idleTab ? 0x45FFFFFF : color;
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[] {android.R.attr.state_focused}, glass(lit, Color.WHITE, 2, 24));
        s.addState(new int[] {android.R.attr.state_pressed}, glass(lit, Color.WHITE, 2, 24));
        s.addState(new int[0], idleTab ? shape(fill, 0, 0) : glass(fill, 0x3DFFFFFF, 1, 24));
        return s;
    }

    private float corner(int radius) {
        return dp(radius) * CORNER_SCALE[Store.number(this, "corner")];
    }

    private GradientDrawable shape(int fill, int stroke, int width) {
        return shape(fill, stroke, width, 24);
    }

    private GradientDrawable shape(int fill, int stroke, int width, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(corner(radius));
        d.setStroke(dp(width), stroke);
        return d;
    }

    private TextView text(String value, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(sp * FONT_SCALE[Store.number(this, "font")]);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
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

    private LinearLayout.LayoutParams top(int margin) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, -2);
        p.topMargin = dp(margin);
        return p;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    // ----- Hành động -----

    private void save(String key, String value) {
        Store.get(this).edit().putString(key, value).apply();
        Toast.makeText(this, "Đã lưu", Toast.LENGTH_SHORT).show();
        render(key);
    }

    private boolean hidden(String key) {
        return Store.get(this).getBoolean(key, false);
    }

    /** Gói mọi cài đặt (trừ lịch sử) thành một chuỗi để sao lưu. */
    private String makeBackup() {
        StringBuilder b = new StringBuilder();
        for (java.util.Map.Entry<String, ?> e : Store.get(this).getAll().entrySet()) {
            String k = e.getKey();
            if (k.equals("history") || k.equals("seen") || k.equals("lastOpen") || k.equals("count")) continue;
            Object v = e.getValue();
            String type = v instanceof Boolean ? "b" : v instanceof Integer ? "i" : v instanceof Long ? "l" : "s";
            b.append(type).append('|').append(k).append('|')
                    .append(Base64.encodeToString(String.valueOf(v).getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP))
                    .append('\n');
        }
        return Base64.encodeToString(b.toString().getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP);
    }

    private void restore(String code) {
        try {
            String text = new String(Base64.decode(code, Base64.DEFAULT), StandardCharsets.UTF_8);
            SharedPreferences.Editor editor = Store.get(this).edit();
            int count = 0;
            for (String line : text.split("\n")) {
                String[] p = line.split("\\|", 3);
                if (p.length < 3) continue;
                String key = p[1];
                String raw = new String(Base64.decode(p[2], Base64.DEFAULT), StandardCharsets.UTF_8);
                switch (p[0]) {
                    case "b": editor.putBoolean(key, Boolean.parseBoolean(raw)); break;
                    case "i": editor.putInt(key, Integer.parseInt(raw)); break;
                    case "l": editor.putLong(key, Long.parseLong(raw)); break;
                    default: editor.putString(key, raw);
                }
                count++;
            }
            editor.apply();
            Toast.makeText(this, "Đã khôi phục " + count + " mục", Toast.LENGTH_SHORT).show();
            render("restore");
        } catch (RuntimeException e) {
            Toast.makeText(this, "Mã không đúng", Toast.LENGTH_LONG).show();
        }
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

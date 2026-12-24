package com.giongnoi.tizentube;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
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
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
import android.speech.RecognizerIntent;
import android.text.InputType;
import android.util.Base64;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextClock;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/** Màn hình chính của Tizen Voice: bố cục thẻ kính, thanh điều hướng và các mục cài đặt. */
public class MainActivity extends Activity {
    private static final String[] TABS = {"Trang chủ", "Yêu thích", "Lịch sử", "Từ khoá", "Giao diện",
            "Cài đặt", "Trợ giúp"};
    private static final int[] ICONS = {R.drawable.ic_home, R.drawable.ic_star, R.drawable.ic_history,
            R.drawable.ic_words, R.drawable.ic_palette, R.drawable.ic_settings, R.drawable.ic_help};
    private static final int[] ACCENTS = {0xFFE86A60, 0xFF4C8DF6, 0xFF9B6CF0, 0xFF1FA971,
            0xFFE5539A, 0xFFE89A2C, 0xFF14AFC4};
    private static final String[] ACCENT_NAMES = {"San hô", "Xanh dương", "Tím", "Xanh lá", "Hồng", "Cam", "Ngọc"};
    private static final String[] STYLES = {"Kính mờ", "Phẳng", "Viền mảnh"};
    private static final String[] WALLS = {"Loang màu", "Hoàng hôn", "Đại dương", "Đen OLED"};
    private static final String[] CORNERS = {"Tròn", "Bo vừa", "Vuông"};
    private static final float[] CORNER_SCALE = {1f, 0.55f, 0.15f};
    private static final String[] FONTS = {"Vừa", "Lớn", "Nhỏ"};
    private static final float[] FONT_SCALE = {1f, 1.15f, 0.9f};
    private static final String[] NAVS = {"Bên trái", "Bên dưới"};
    private static final String[] DENSITY = {"Vừa", "Gọn", "Thoáng"};
    private static final float[] SCALE = {1f, 0.85f, 1.15f};
    private static final String[] GLASS = {"Vừa", "Đậm", "Nhạt"};
    private static final int[][] GLASS_ALPHA = {{0x3D, 0x14}, {0x66, 0x33}, {0x24, 0x0A}};
    private static final String[] FOCUS = {"Viền trắng", "Viền màu nhấn", "Tô màu nhấn"};
    private static final String[] ZOOM = {"Vừa", "Mạnh", "Nhẹ"};
    private static final float[] ZOOM_SCALE = {1.04f, 1.09f, 1.02f};
    private static final String[] COLUMNS = {"3 ô", "4 ô", "2 ô"};
    private static final int[] COLUMN_COUNT = {3, 4, 2};
    private static final String[] ORDER = {"Nút chính trước", "Gợi ý trước", "Tìm kiếm trước"};
    private static final String[] MARGIN = {"Vừa", "Rộng", "Sát mép"};
    private static final int[] MARGIN_DP = {0, 28, -16};
    /** Chủ đề có sẵn: tên, màu nhấn, hình nền, kiểu thẻ, bo góc. */
    private static final String[] THEMES = {"Rạp phim", "Đại dương", "Kẹo ngọt", "Tối giản"};
    private static final int[][] THEME_VALUES = {{0, 1, 0, 0}, {6, 2, 0, 0}, {4, 0, 0, 0}, {1, 3, 2, 1}};
    private static final String[] LOOK_KEYS = {"accent", "style", "wall", "corner", "font", "navside",
            "scale", "nolabels", "nozoom", "noclock", "hideHero", "glass", "focus", "zoom", "cols",
            "order", "margin", "contrast", "showDate", "clock12", "noanim", "title"};
    private static final String[] QUIET = {"Tắt", "22h–6h", "23h–7h", "0h–6h"};
    private static final String RELEASES =
            "https://api.github.com/repos/NhatAnhLuu2503/TizenVoice/releases/latest";
    private static final int MUTED = 0xFFC9D1E0;
    private static final int RED = 0xFFFF9E96;

    private int tab;
    private int accent;
    private boolean unlocked;
    private ScrollView scroll;
    private LinearLayout nav;
    private String testResult = "";
    private String backupCode = "";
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

    // ===================== Vòng đời =====================

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        if (state != null) tab = state.getInt("tab");
        IntentFilter done = new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE);
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(downloaded, done, Context.RECEIVER_EXPORTED);
        else registerReceiver(downloaded, done);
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

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try {
            unregisterReceiver(downloaded);
        } catch (IllegalArgumentException ignored) {
            // Đã gỡ trước đó.
        }
    }

    /** Back: về thanh điều hướng, rồi về Trang chủ, rồi mới thoát. */
    @Override
    public boolean onKeyUp(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK && nav != null) {
            if (!nav.hasFocus()) {
                View current = nav.findViewWithTag("tab" + tab);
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

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != 1 || result != RESULT_OK || data == null) return;
        ArrayList<String> heard = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
        if (heard == null || heard.isEmpty()) return;
        String query = Store.route(this, heard.get(0));
        TizenTube.open(this, query == null ? heard.get(0) : query);
    }

    // ===================== Khung màn hình =====================

    /** Vẽ lại toàn bộ; focusTag giữ con trỏ remote ở đúng nút vừa bấm. */
    private void render(String focusTag) {
        if (tab != 3 && tab != 5) unlocked = false;
        int y = scroll == null || focusTag.startsWith("tab") ? 0 : scroll.getScrollY();
        accent = ACCENTS[Store.number(this, "accent")];
        boolean below = Store.number(this, "navside") == 1;

        LinearLayout root = below ? column() : row();
        root.setBackground(wallpaper());

        scroll = new ScrollView(this);
        scroll.setVerticalFadingEdgeEnabled(true);
        scroll.setFadingEdgeLength(dp(24));
        LinearLayout page = column();
        int extraMargin = MARGIN_DP[Store.number(this, "margin")];
        page.setPadding(dp((below ? 40 : 32) + extraMargin), dp(28 + extraMargin / 2),
                dp(48 + extraMargin), dp(40 + extraMargin / 2));
        page.setClipChildren(false);
        page.setClipToPadding(false);
        page.addView(header());
        if (locked()) pinPrompt(page);
        else if (tab == 0) home(page);
        else if (tab == 1) favorites(page);
        else if (tab == 2) history(page);
        else if (tab == 3) words(page);
        else if (tab == 4) look(page);
        else if (tab == 5) settings(page);
        else help(page);
        scroll.addView(page);

        nav = tabBar(below);
        if (below) {
            root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
            LinearLayout.LayoutParams dock = new LinearLayout.LayoutParams(-2, -2);
            dock.gravity = Gravity.CENTER_HORIZONTAL;
            dock.setMargins(0, dp(6), 0, dp(18));
            root.addView(nav, dock);
        } else {
            LinearLayout.LayoutParams dock = new LinearLayout.LayoutParams(-2, -2);
            dock.gravity = Gravity.CENTER_VERTICAL;
            dock.setMargins(dp(20), dp(16), 0, dp(16));
            root.addView(nav, dock);
            root.addView(scroll, new LinearLayout.LayoutParams(0, -1, 1));
        }
        setContentView(root);
        if (focusTag.startsWith("tab") && !hidden("noanim")) {
            page.setAlpha(0f);
            page.setTranslationY(dp(18));
            page.animate().alpha(1f).translationY(0).setDuration(220).start();
        }

        View target = root.findViewWithTag(focusTag);
        if (target == null) target = root.findViewWithTag("tab" + tab);
        if (target != null) target.requestFocus();
        ScrollView current = scroll;
        current.post(() -> current.scrollTo(0, y));
    }

    private View header() {
        LinearLayout line = row();
        line.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout titles = column();
        if (!Store.get(this).getBoolean("nogreet", false)) {
            titles.addView(text(greeting(Store.get(this).getString("name", "").trim()), 13, muted(), false));
        }
        titles.addView(text(tab == 0 ? appTitle() : TABS[tab], 30, Color.WHITE, true), top(2));
        line.addView(titles, new LinearLayout.LayoutParams(0, -2, 1));

        if (!Store.get(this).getBoolean("noclock", false)) {
            TextClock clock = new TextClock(this);
            String format = hidden("clock12") ? "h:mm a" : "HH:mm";
            if (hidden("showDate")) format = "dd/MM  " + format;
            clock.setFormat12Hour(format);
            clock.setFormat24Hour(format);
            clock.setTextSize(24);
            clock.setTextColor(Color.WHITE);
            clock.setTypeface(Typeface.DEFAULT_BOLD);
            line.addView(clock);
        }
        TextView chip = text("v" + version(), 12, Color.WHITE, false);
        chip.setPadding(dp(12), dp(5), dp(12), dp(5));
        chip.setBackground(rounded(0x26FFFFFF, 0x59FFFFFF, 1, 20));
        line.addView(chip, wrap(16));
        return line;
    }

    private String appTitle() {
        String title = Store.get(this).getString("title", "").trim();
        return title.isEmpty() ? "Tizen Voice" : title;
    }

    /** Màu chữ phụ; bật tương phản cao thì dùng trắng. */
    private int muted() {
        return hidden("contrast") ? Color.WHITE : MUTED;
    }

    private String greeting(String who) {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        String part = hour < 11 ? "Chào buổi sáng" : hour < 18 ? "Chào buổi chiều" : "Chào buổi tối";
        return who.isEmpty() ? part : part + ", " + who;
    }

    private LinearLayout tabBar(boolean below) {
        boolean labels = !Store.get(this).getBoolean("nolabels", false);
        LinearLayout bar = below ? row() : column();
        bar.setPadding(dp(8), dp(8), dp(8), dp(8));
        bar.setBackground(surface(30));
        bar.setElevation(dp(10));
        bar.setClipChildren(false);
        bar.setClipToPadding(false);
        for (int i = 0; i < TABS.length; i++) {
            int index = i;
            boolean active = i == tab;
            TextView item = text(labels ? TABS[i] : "", below ? 11 : 15, Color.WHITE, active);
            item.setContentDescription(TABS[i]);
            item.setGravity(below ? Gravity.CENTER : Gravity.CENTER_VERTICAL);
            item.setPadding(dp(below ? 6 : 16), dp(below ? 8 : 12), dp(below ? 6 : 20), dp(below ? 8 : 12));
            icon(item, ICONS[i], 22, below ? 1 : 0);
            Drawable normal = active ? rounded(alpha(accent, 0xE0), 0, 0, 18) : rounded(0, 0, 0, 18);
            button(item, "tab" + i, normal, 18, () -> {
                tab = index;
                render("tab" + index);
            });
            LinearLayout.LayoutParams p = below
                    ? new LinearLayout.LayoutParams(dp(labels ? 88 : 64), -2)
                    : new LinearLayout.LayoutParams(dp(labels ? 184 : 60), -2);
            if (below) p.leftMargin = dp(i == 0 ? 0 : 4);
            else p.topMargin = dp(i == 0 ? 0 : 6);
            bar.addView(item, p);
        }
        return bar;
    }

    /** Nền có các mảng màu loang, hoặc nền đen OLED theo lựa chọn. */
    private Drawable wallpaper() {
        int width = getResources().getDisplayMetrics().widthPixels;
        int wall = Store.number(this, "wall");
        int hourNow = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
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

    // ===================== Trang chủ =====================

    private void home(LinearLayout page) {
        boolean on = serviceEnabled();
        boolean installed = tubeInstalled();
        boolean paused = Store.paused(this);
        long left = Store.get(this).getLong("pauseUntil", 0) - System.currentTimeMillis();
        boolean ready = on && installed && !paused;
        String state = !on ? "Cần bật trợ năng"
                : !installed ? "Chưa cài TizenTube"
                : paused ? (left > 0 ? "Tạm dừng, còn " + (left / 60000 + 1) + " phút" : "Đang tạm dừng")
                : "Sẵn sàng. Nhấn nút mic và nói.";

        if (!hidden("hideHero")) {
            LinearLayout hero = column();
            hero.setPadding(dp(26), dp(24), dp(26), dp(24));
            GradientDrawable glow = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                    new int[] {alpha(accent, ready ? 0xD0 : 0x80), 0x33FFFFFF});
            glow.setCornerRadius(corner(28));
            glow.setStroke(dp(1), 0x59FFFFFF);
            hero.setBackground(glow);
            hero.addView(text(state, 24, Color.WHITE, true));
            hero.addView(text("Đã chuyển " + Store.get(this).getInt("count", 0) + " lệnh · hôm nay "
                    + Store.todayCount(this), 14, Color.WHITE, false), top(8));
            hero.addView(text("Trợ năng " + (on ? "đang bật" : "đang tắt") + "  •  TizenTube "
                    + (installed ? "đã cài" : "chưa cài"), 13, 0xCCFFFFFF, false), top(4));
            page.addView(hero, top(4));
        }

        if (!on) {
            page.addView(item("a11y", "Bật trợ năng cho Tizen Voice",
                    "Cần làm một lần để đọc được câu bạn nói", pill("Mở", accent), this::openAccessibility), top(14));
        }

        int order = Store.number(this, "order");
        if (order == 1) homeQuick(page);
        if (order == 2) homeSearch(page);
        homeActions(page, paused);
        if (order != 1) homeQuick(page);
        if (order != 2) homeSearch(page);
    }

    private void homeActions(LinearLayout page, boolean paused) {
        LinearLayout tiles = row();
        tiles.setClipChildren(false);
        tiles.addView(tile("speak", R.drawable.ic_mic, "Nói để tìm", "Dùng micro của TV", this::speak), share(0));
        tiles.addView(tile("open", R.drawable.ic_play, "Mở TizenTube", "Vào trang chính",
                () -> TizenTube.open(this, "")), share(14));
        tiles.addView(tile("pause", paused ? R.drawable.ic_play : R.drawable.ic_pause,
                paused ? "Tiếp tục" : "Tạm dừng", paused ? "Bật lại điều hướng" : "Tắt điều hướng",
                () -> pause(paused ? 0 : -1)), share(14));
        page.addView(tiles, top(18));

        String last = Store.get(this).getString("lastQuery", "");
        if (!last.isEmpty()) {
            page.addView(item("replay", "Lặp lại lần cuối", "Tìm lại: " + last, pill("Mở", accent),
                    () -> TizenTube.open(this, last)), top(12));
        }

        if (!hidden("hideTimers")) {
            page.addView(section("Tạm dừng nhanh"), top(26));
            LinearLayout timers = row();
            timers.setClipChildren(false);
            timers.addView(tile("t30", R.drawable.ic_pause, "30 phút", "Tạm dừng ngắn", () -> pause(30)), share(0));
            timers.addView(tile("t60", R.drawable.ic_pause, "1 giờ", "Tạm dừng dài hơn", () -> pause(60)), share(14));
            page.addView(timers, top(12));
        }
        input(page, "minutes", "Tạm dừng bao nhiêu phút, ví dụ 45", "", "Dừng", value -> {
            try {
                int n = Integer.parseInt(value);
                if (n > 0) pause(n);
                else Toast.makeText(this, "Nhập số phút lớn hơn 0", Toast.LENGTH_SHORT).show();
            } catch (NumberFormatException e) {
                Toast.makeText(this, "Nhập số phút, ví dụ 45", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void homeQuick(LinearLayout page) {
        if (!hidden("hideQuick")) {
            page.addView(section("Gợi ý nhanh"), top(26));
            LinearLayout chips = null;
            int count = 0;
            int columns = COLUMN_COUNT[Store.number(this, "cols")];
            for (String raw : Store.quick(this).split(",")) {
                String word = raw.trim();
                if (word.isEmpty()) continue;
                if (count % columns == 0) {
                    chips = row();
                    chips.setClipChildren(false);
                    page.addView(chips, top(12));
                }
                chips.addView(tile("q" + count, R.drawable.ic_play, word, "Tìm trên TizenTube",
                        () -> TizenTube.open(this, word)), share(count % columns == 0 ? 0 : 14));
                count++;
            }
            // Ô trống để hàng cuối không bị kéo giãn.
            for (int i = count; chips != null && i % columns != 0; i++) {
                chips.addView(new View(this), share(14));
            }
        }
    }

    private void homeSearch(LinearLayout page) {
        if (!hidden("hideSearch")) {
            page.addView(section("Tìm nhanh"), top(26));
            input(page, "search", "Nhập từ cần tìm trên TizenTube", "", "Tìm", value -> {
                if (!value.isEmpty()) TizenTube.open(this, value);
            });
        }
    }

    // ===================== Yêu thích, lịch sử =====================

    private void favorites(LinearLayout page) {
        page.addView(section("Thêm yêu thích"), top(6));
        input(page, "fav", "Ví dụ: nhạc bolero", "", "Thêm", value -> {
            Store.addFavorite(this, value);
            render("fav");
        });
        String[] items = Store.favorites(this);
        if (items.length == 0) {
            page.addView(emptyState("Chưa có mục nào. Thêm từ khoá ở trên, hoặc nhấn giữ một dòng trong Lịch sử."),
                    top(24));
        }
        for (int i = 0; i < items.length; i++) {
            String query = items[i];
            LinearLayout line = row();
            line.setGravity(Gravity.CENTER_VERTICAL);
            line.addView(item("f" + i, query, "Mở trên TizenTube", null, () -> TizenTube.open(this, query)),
                    new LinearLayout.LayoutParams(0, -2, 1));
            TextView remove = text("Xoá", 14, Color.WHITE, true);
            remove.setPadding(dp(18), dp(12), dp(18), dp(12));
            button(remove, "x" + i, rounded(0x40FF9E96, 0, 0, 16), 16, () -> {
                Store.removeFavorite(this, query);
                render("tab1");
            });
            line.addView(remove, wrap(12));
            page.addView(line, top(12));
        }
    }

    private void history(LinearLayout page) {
        String raw = Store.get(this).getString("history", "");
        if (raw.isEmpty()) {
            page.addView(emptyState("Chưa có lệnh nào. Bật trợ năng rồi nhấn nút micro trên remote."), top(24));
            return;
        }
        String[] items = raw.split("\n");
        Map<String, Integer> counts = new HashMap<>();
        for (String item : items) {
            String[] p = item.split("\t");
            if (p.length > 3 && !p[3].trim().isEmpty()) counts.merge(p[3].trim(), 1, Integer::sum);
        }
        List<String> popular = new ArrayList<>(counts.keySet());
        popular.sort((x, z) -> counts.get(z) - counts.get(x));
        if (!popular.isEmpty()) {
            page.addView(section("Tìm nhiều nhất"), top(6));
            for (int i = 0; i < Math.min(3, popular.size()); i++) {
                String query = popular.get(i);
                page.addView(item("p" + i, query, counts.get(query) + " lần", pill("Mở", accent),
                        () -> TizenTube.open(this, query)), top(10));
            }
        }
        page.addView(section("Gần đây"), top(22));
        page.addView(text("Chọn một dòng để mở lại. Nhấn giữ để thêm vào Yêu thích.", 13, muted(), false), top(6));
        for (int i = 0; i < items.length; i++) {
            String[] p = items[i].split("\t");
            if (p.length < 3) continue;
            boolean canReplay = p.length > 3 && !p[3].trim().isEmpty();
            String query = canReplay ? p[3].trim() : "";
            View row = item("h" + i, p[1], p[0] + "  •  " + p[2],
                    canReplay ? pill("Mở lại", accent) : null,
                    () -> {
                        if (canReplay) TizenTube.open(this, query);
                    });
            if (canReplay) {
                row.setOnLongClickListener(v -> {
                    Store.addFavorite(this, query);
                    Toast.makeText(this, "Đã thêm vào Yêu thích", Toast.LENGTH_SHORT).show();
                    return true;
                });
            }
            page.addView(row, top(10));
        }
        page.addView(item("clear", "Xoá toàn bộ lịch sử", "Không thể hoàn tác", pill("Xoá", RED), () -> {
            Store.get(this).edit().remove("history").remove("seen").apply();
            render("tab2");
        }), top(24));
    }

    // ===================== Từ khoá =====================

    private void words(LinearLayout page) {
        page.addView(section("Luôn chuyển sang TizenTube (cách nhau bằng dấu phẩy)"), top(6));
        input(page, "extra", "ví dụ: thiếu nhi, bóng đá", Store.extra(this), "Lưu", value -> save("extra", value));

        page.addView(section("Luôn để Assistant xử lý (cách nhau bằng dấu phẩy)"), top(22));
        input(page, "keep", "ví dụ: đèn, spotify", Store.keep(this), "Lưu", value -> save("keep", value));

        page.addView(section("Lệnh tắt: câu nói = từ tìm (cách nhau bằng dấu ;)"), top(22));
        input(page, "shortcuts", "ví dụ: giờ ngủ = nhạc ru ngủ", Store.shortcuts(this), "Lưu",
                value -> save("shortcuts", value));

        page.addView(section("Sửa từ nhận sai (sai = đúng, cách nhau bằng dấu ;)"), top(22));
        input(page, "fixes", "ví dụ: nhạc chẻ = nhạc trẻ; sơn thùng = sơn tùng", Store.fixes(this), "Lưu",
                value -> save("fixes", value));

        page.addView(section("Chặn từ (không cho tìm, hợp cho trẻ em)"), top(22));
        input(page, "blocked", "ví dụ: kinh dị, ma", Store.blocked(this), "Lưu", value -> save("blocked", value));

        page.addView(section("Gợi ý nhanh ở Trang chủ (cách nhau bằng dấu phẩy)"), top(22));
        input(page, "quick", "ví dụ: Nhạc trẻ, Hoạt hình", Store.quick(this), "Lưu", value -> save("quick", value));

        page.addView(section("Thử một câu (không mở TizenTube)"), top(22));
        input(page, "try", "ví dụ: mở nhạc trẻ trên youtube", "", "Thử", value -> {
            String q = Store.route(this, value);
            testResult = value.isEmpty() ? "" : "\"" + value + "\"  →  "
                    + (q == null ? "Assistant xử lý" : q.isEmpty() ? "Mở TizenTube" : "Tìm: " + q);
            render("try");
        });
        if (!testResult.isEmpty()) {
            page.addView(card(null, testResult), top(12));
        }
    }

    // ===================== Giao diện =====================

    private void look(LinearLayout page) {
        page.addView(preview(), top(4));

        page.addView(section("Chủ đề có sẵn"), top(24));
        LinearLayout themes = row();
        themes.setClipChildren(false);
        for (int i = 0; i < THEMES.length; i++) {
            int index = i;
            TextView theme = text(THEMES[i], 14, Color.WHITE, true);
            theme.setGravity(Gravity.CENTER);
            theme.setPadding(dp(10), dp(18), dp(10), dp(18));
            GradientDrawable look = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                    new int[] {alpha(ACCENTS[THEME_VALUES[i][0]], 0xD0), 0x22FFFFFF});
            look.setCornerRadius(corner(20));
            button(theme, "theme" + i, look, 20, () -> applyTheme(index));
            themes.addView(theme, share(i == 0 ? 0 : 12));
        }
        page.addView(themes, top(12));

        page.addView(section("Màu nhấn"), top(24));
        LinearLayout swatches = row();
        swatches.setClipChildren(false);
        int current = Store.number(this, "accent");
        for (int i = 0; i < ACCENTS.length; i++) {
            int index = i;
            View dot = new View(this);
            GradientDrawable circle = new GradientDrawable();
            circle.setShape(GradientDrawable.OVAL);
            circle.setColor(ACCENTS[i]);
            dot.setBackground(circle);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(44), dp(44));
            p.rightMargin = dp(14);
            swatches.addView(dot, p);
            dot.setFocusable(true);
            dot.setClickable(true);
            dot.setTag("sw" + i);
            dot.setContentDescription(ACCENT_NAMES[i]);
            dot.setOnClickListener(v -> {
                Store.get(this).edit().putInt("accent", index).apply();
                render("sw" + index);
            });
            dot.setOnFocusChangeListener((v, focused) -> {
                v.animate().scaleX(focused ? 1.2f : 1f).scaleY(focused ? 1.2f : 1f).setDuration(120).start();
            });
            if (i == current) dot.setAlpha(1f); else dot.setAlpha(0.7f);
        }
        page.addView(swatches, top(12));

        page.addView(section("Kiểu và hình"), top(24));
        choice(page, "style", "Kiểu thẻ", "Kính mờ, phẳng hoặc chỉ có viền", STYLES);
        choice(page, "corner", "Độ bo góc", "Hình dạng thẻ và nút", CORNERS);
        choice(page, "wall", "Hình nền", "Đen OLED dễ chịu ban đêm", WALLS);
        choice(page, "navside", "Thanh điều hướng", "Bên trái hoặc bên dưới", NAVS);
        choice(page, "glass", "Độ đậm của thẻ", "Áp dụng cho kiểu Kính mờ", GLASS);

        page.addView(section("Khi chọn bằng remote"), top(24));
        choice(page, "focus", "Kiểu đánh dấu", "Cách nút đang chọn nổi lên", FOCUS);
        choice(page, "zoom", "Độ phóng to", "Nút đang chọn to lên bao nhiêu", ZOOM);
        page.addView(toggleRow("noanim", "Tắt hiệu ứng chuyển trang", "Đổi mục hiện ngay, không trượt",
                hidden("noanim")), top(10));

        page.addView(section("Chữ và khoảng cách"), top(24));
        choice(page, "font", "Cỡ chữ", "Chọn Lớn nếu ngồi xa TV", FONTS);
        choice(page, "scale", "Mật độ", "Khoảng cách và kích thước các nút", DENSITY);
        choice(page, "margin", "Lề màn hình", "Chọn Rộng nếu TV bị cắt mất mép", MARGIN);
        page.addView(toggleRow("contrast", "Chữ tương phản cao", "Dòng mô tả hiện màu trắng",
                hidden("contrast")), top(10));
        page.addView(toggleRow("nolabels", "Ẩn tên trên thanh điều hướng", "Chỉ còn biểu tượng",
                Store.get(this).getBoolean("nolabels", false)), top(10));
        page.addView(toggleRow("nozoom", "Tắt hiệu ứng phóng to", "Nút đang chọn không nhô lên",
                Store.get(this).getBoolean("nozoom", false)), top(10));

        page.addView(section("Trang chủ"), top(24));
        input(page, "title", "Tiêu đề riêng, để trống là Tizen Voice",
                Store.get(this).getString("title", ""), "Lưu", value -> save("title", value));
        choice(page, "order", "Thứ tự nội dung", "Phần nào hiện lên trước", ORDER);
        choice(page, "cols", "Gợi ý mỗi hàng", "Số ô gợi ý trên một hàng", COLUMNS);
        page.addView(toggleRow("showDate", "Hiện ngày cạnh đồng hồ", "Dạng ngày/tháng",
                hidden("showDate")), top(10));
        page.addView(toggleRow("clock12", "Đồng hồ 12 giờ", "Hiện thêm sáng, chiều", hidden("clock12")),
                top(10));
        page.addView(toggleRow("noclock", "Ẩn đồng hồ", "Không hiện giờ ở góc trên",
                Store.get(this).getBoolean("noclock", false)), top(10));
        page.addView(toggleRow("hideHero", "Ẩn thẻ trạng thái", "Bỏ thẻ lớn ở đầu Trang chủ",
                Store.get(this).getBoolean("hideHero", false)), top(10));
        page.addView(nav("reset", "Khôi phục giao diện gốc", "Đặt lại màu, hình nền, kiểu và cỡ chữ", "Đặt lại",
                () -> {
                    SharedPreferences.Editor editor = Store.get(this).edit();
                    for (String key : LOOK_KEYS) editor.remove(key);
                    editor.apply();
                    render("reset");
                }), top(24));
    }

    private void applyTheme(int index) {
        int[] v = THEME_VALUES[index];
        Store.get(this).edit().putInt("accent", v[0]).putInt("wall", v[1]).putInt("style", v[2])
                .putInt("corner", v[3]).apply();
        render("theme" + index);
    }

    /** Xem trước kiểu thẻ, màu nhấn và hình nền hiện tại. */
    private View preview() {
        LinearLayout box = column();
        box.setPadding(dp(24), dp(22), dp(24), dp(22));
        box.setBackground(surface(24));
        box.addView(text("Xem trước", 13, muted(), true));
        LinearLayout sample = row();
        sample.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout texts = column();
        texts.addView(text("Tìm nhạc trẻ", 18, Color.WHITE, true));
        texts.addView(text("Mở trên TizenTube", 13, muted(), false), top(2));
        sample.addView(texts, new LinearLayout.LayoutParams(0, -2, 1));
        sample.addView(pill("Mở", accent), wrap(12));
        box.addView(sample, top(12));
        return box;
    }

    private void choice(LinearLayout page, String key, String title, String sub, String[] names) {
        int now = Store.number(this, key);
        page.addView(item(key, title, sub, pill(names[now], accent), () -> {
            Store.get(this).edit().putInt(key, (now + 1) % names.length).apply();
            render(key);
        }), top(10));
    }

    // ===================== Cài đặt =====================

    private void settings(LinearLayout page) {
        page.addView(section("Tên và lời chào"), top(6));
        input(page, "name", "Tên của bạn", Store.get(this).getString("name", ""), "Lưu",
                value -> save("name", value));
        page.addView(toggleRow("nogreet", "Ẩn lời chào", "Không hiện lời chào theo buổi",
                Store.get(this).getBoolean("nogreet", false)), top(10));

        page.addView(section("Trang chủ"), top(22));
        page.addView(toggleRow("hideTimers", "Ẩn nút tạm dừng", "Bỏ các nút 30 phút và 1 giờ",
                Store.get(this).getBoolean("hideTimers", false)), top(10));
        page.addView(toggleRow("hideQuick", "Ẩn gợi ý nhanh", "Bỏ các nút gợi ý",
                Store.get(this).getBoolean("hideQuick", false)), top(10));
        page.addView(toggleRow("hideSearch", "Ẩn ô tìm nhanh", "Bỏ ô nhập từ khoá",
                Store.get(this).getBoolean("hideSearch", false)), top(10));

        page.addView(section("Nhận diện giọng nói"), top(22));
        page.addView(toggleRow("expanded", "Nhận diện rộng", "Câu có video, nhạc, xem, nghe cũng chuyển",
                Store.get(this).getBoolean("expanded", true)), top(10));
        page.addView(toggleRow("intercept", "Chặn YouTube gốc", "Assistant tự mở YouTube thì chuyển sang TizenTube",
                Store.get(this).getBoolean("intercept", true)), top(10));
        page.addView(toggleRow("close", "Đóng bảng Assistant", "Tắt để mở TizenTube nhanh hơn",
                Store.get(this).getBoolean("close", true)), top(10));
        int wait = Store.debounce(this);
        page.addView(nav("wait", "Tốc độ gửi lệnh", "Chọn chậm hơn nếu câu bị cắt giữa chừng",
                wait + " ms", () -> cycle("wait", wait, "wait", 300, 500, 700, 1000, 1500)), top(10));
        page.addView(toggleRow("beep", "Âm báo khi nhận lệnh", "Kêu một tiếng ngắn",
                Store.get(this).getBoolean("beep", false)), top(10));
        page.addView(toggleRow("toast", "Hiện chữ đã nghe", "Hiện \"Bạn nói: …\" trên màn hình",
                Store.get(this).getBoolean("toast", true)), top(10));
        boolean resend = Store.resend(this);
        page.addView(toggleRow("resend", "Gửi lại khi mở nguội", "Gửi lại lệnh tìm khi TizenTube vừa khởi động",
                resend), top(10));
        if (resend) {
            int delay = Store.resendDelay(this);
            page.addView(nav("resendDelay", "Độ trễ gửi lại", "Thời gian chờ TizenTube nạp trang",
                    String.format(Locale.ROOT, "%.1f giây", delay / 1000.0),
                    () -> cycle("resendDelay", delay, "resendDelay", 2500, 4000, 6000)), top(10));
        }

        page.addView(section("Tự động"), top(22));
        choice(page, "quiet", "Giờ yên tĩnh", "Tự tạm dừng trong khoảng giờ này", QUIET);
        page.addView(toggleRow("autoNight", "Nền tối ban đêm", "Dùng nền đen OLED từ 21h đến 6h",
                Store.get(this).getBoolean("autoNight", false)), top(10));

        page.addView(section("Khoá bằng mã PIN"), top(22));
        boolean hasPin = !Store.get(this).getString("pin", "").isEmpty();
        input(page, "pinset", hasPin ? "Đổi hoặc để trống để tắt mã PIN" : "Đặt mã PIN (để trống để tắt)",
                "", "Lưu", value -> {
                    Store.get(this).edit().putString("pin", value).apply();
                    unlocked = false;
                    Toast.makeText(this, value.isEmpty() ? "Đã tắt mã PIN" : "Đã đặt mã PIN",
                            Toast.LENGTH_SHORT).show();
                    render("pinset");
                });

        page.addView(section("Sao lưu"), top(22));
        page.addView(nav("backup", "Sao lưu cài đặt", "Tạo mã để khôi phục sau hoặc trên máy khác", "Tạo", () -> {
            backupCode = makeBackup();
            render("backup");
        }), top(10));
        if (!backupCode.isEmpty()) page.addView(codeCard("Mã sao lưu", backupCode), top(10));
        input(page, "restore", "Dán mã sao lưu để khôi phục", "", "Khôi phục", this::restore);

        page.addView(section("Cập nhật"), top(22));
        page.addView(card(null, updateText.isEmpty()
                ? "Đang dùng bản " + version() + ". Lấy bản mới từ GitHub Releases."
                : updateText), top(6));
        if (updateReady) {
            page.addView(nav("install", "Cài bản mới", updateName, "Cài", this::install), top(10));
        } else if (downloadId == -1 && !updateUrl.isEmpty()) {
            page.addView(nav("download", "Tải bản mới", updateName, "Tải", this::download), top(10));
        } else if (downloadId == -1) {
            page.addView(nav("check", "Kiểm tra cập nhật", "Tìm bản mới trên GitHub", "Kiểm tra",
                    this::checkUpdate), top(10));
        }

        page.addView(section("Khác"), top(22));
        page.addView(nav("reset", "Khôi phục cài đặt gốc", "Giữ lại Yêu thích, Lịch sử và Từ khoá", "Đặt lại",
                () -> {
                    SharedPreferences.Editor editor = Store.get(this).edit();
                    for (String key : new String[] {"expanded", "wait", "intercept", "resend", "resendDelay",
                            "toast", "close", "beep", "paused", "pauseUntil", "accent", "style", "wall", "corner",
                            "font", "navside", "nolabels", "nozoom", "noclock", "scale", "quiet", "autoNight",
                            "hideHero", "hideTimers", "hideQuick", "hideSearch", "nogreet", "glass",
                            "focus", "zoom", "cols", "order", "margin", "contrast", "showDate",
                            "clock12", "noanim", "title"}) {
                        editor.remove(key);
                    }
                    editor.apply();
                    render("reset");
                }), top(10));
    }

    // ===================== Trợ giúp =====================

    private void help(LinearLayout page) {
        page.addView(card("Cách dùng", "Nhấn nút mic trên remote và nói, ví dụ \"mở nhạc Sơn Tùng trên YouTube\". "
                + "Hỏi giờ hoặc thời tiết thì Assistant trả lời như thường."), top(6));
        page.addView(nav("a11y", "Cài đặt trợ năng", "Mở menu trợ năng của TV", "Mở", this::openAccessibility),
                top(12));
        page.addView(codeCard("Bật bằng ADB (nếu TV ẩn menu trợ năng)",
                "adb shell settings put secure enabled_accessibility_services "
                        + getPackageName() + "/" + getPackageName() + ".VoiceService\n"
                        + "adb shell settings put secure accessibility_enabled 1"), top(12));
        page.addView(card("Bản đang cài", version() + " (số build " + installedBuild() + ")"), top(12));
        page.addView(card("Lần mở TizenTube gần nhất", Store.get(this).getString("lastOpen", "Chưa có")), top(12));
        page.addView(codeCard("Chữ đọc được từ Assistant (dùng để sửa lỗi)",
                Store.get(this).getString("seen", "Chưa đọc được chữ nào.")), top(12));
    }

    // ===================== Mã PIN =====================

    private boolean locked() {
        String pin = Store.get(this).getString("pin", "");
        return !pin.isEmpty() && !unlocked && (tab == 3 || tab == 5);
    }

    private void pinPrompt(LinearLayout page) {
        page.addView(card("Trang đã khoá", "Nhập mã PIN để mở trang này."), top(6));
        input(page, "pin", "Nhập mã PIN", "", "Mở khoá", value -> {
            if (value.equals(Store.get(this).getString("pin", ""))) {
                unlocked = true;
                render("tab" + tab);
            } else {
                Toast.makeText(this, "Mã PIN không đúng", Toast.LENGTH_SHORT).show();
            }
        });
    }

    // ===================== Thành phần giao diện =====================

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
        field.setTextSize(15 * FONT_SCALE[Store.number(this, "font")]);
        field.setTextColor(Color.WHITE);
        field.setHintTextColor(0x99FFFFFF);
        field.setPadding(dp(20), dp(14), dp(20), dp(14));
        field.setBackground(surface(18));
        field.setOnEditorActionListener((v, id, event) -> {
            if (id != EditorInfo.IME_ACTION_DONE) return false;
            done.accept(field.getText().toString().trim());
            return true;
        });
        line.addView(field, new LinearLayout.LayoutParams(0, -2, 1));
        TextView ok = text(action, 15, Color.WHITE, true);
        ok.setPadding(dp(24), dp(14), dp(24), dp(14));
        button(ok, tag, rounded(alpha(accent, 0xE0), 0, 0, 18), 18,
                () -> done.accept(field.getText().toString().trim()));
        line.addView(ok, wrap(14));
        page.addView(line, top(10));
    }

    /** Một hàng có tiêu đề, dòng mô tả và phần bên phải (công tắc, nhãn hoặc nút). */
    private LinearLayout item(String tag, String title, String sub, View trailing, Runnable run) {
        LinearLayout box = row();
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setMinimumHeight(dp(68));
        box.setPadding(dp(22), dp(16), dp(22), dp(16));
        LinearLayout texts = column();
        texts.addView(text(title, 16, Color.WHITE, true));
        if (sub != null && !sub.isEmpty()) texts.addView(text(sub, 13, muted(), false), top(3));
        box.addView(texts, new LinearLayout.LayoutParams(0, -2, 1));
        if (trailing != null) {
            // Giữ kích thước riêng của công tắc, nếu không nền sẽ co sát vào núm tròn.
            ViewGroup.LayoutParams own = trailing.getLayoutParams();
            LinearLayout.LayoutParams p = own == null ? wrap(16) : (LinearLayout.LayoutParams) own;
            p.leftMargin = dp(16);
            box.addView(trailing, p);
        }
        button(box, tag, surface(22), 22, run);
        return box;
    }

    /** Nút nhìn như thẻ, có tiêu đề và mô tả, dùng ở các hàng lưới. */
    private View tile(String tag, int image, String label, String sub, Runnable run) {
        LinearLayout box = column();
        box.setGravity(Gravity.START);
        box.setPadding(dp(20), dp(20), dp(20), dp(20));
        ImageView icon = new ImageView(this);
        icon.setImageResource(image);
        icon.setColorFilter(Color.WHITE);
        icon.setBackground(rounded(alpha(accent, 0xB0), 0, 0, 14));
        icon.setPadding(dp(11), dp(11), dp(11), dp(11));
        box.addView(icon, new LinearLayout.LayoutParams(dp(50), dp(50)));
        box.addView(text(label, 15, Color.WHITE, true), top(16));
        box.addView(text(sub, 12, muted(), false), top(4));
        button(box, tag, surface(24), 24, run);
        return box;
    }

    private View toggleRow(String key, String title, String sub, boolean on) {
        return item(key, title, sub, toggle(on), () -> flip(key, on, key));
    }

    /** Công tắc vẽ bằng hai khung: nền và núm tròn. */
    private View toggle(boolean on) {
        FrameLayout track = new FrameLayout(this);
        GradientDrawable base = new GradientDrawable();
        base.setCornerRadius(dp(16));
        base.setColor(on ? accent : 0x80000000);
        base.setStroke(dp(2), on ? Color.WHITE : 0x99FFFFFF);
        track.setBackground(base);
        View knob = new View(this);
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(on ? Color.WHITE : 0xFFB8C0D0);
        knob.setBackground(circle);
        FrameLayout.LayoutParams kp = new FrameLayout.LayoutParams(dp(22), dp(22));
        kp.gravity = (on ? Gravity.END : Gravity.START) | Gravity.CENTER_VERTICAL;
        kp.setMargins(dp(4), 0, dp(4), 0);
        track.addView(knob, kp);
        track.setLayoutParams(new LinearLayout.LayoutParams(dp(60), dp(32)));
        return track;
    }

    private TextView pill(String value, int color) {
        TextView t = text(value, 13, Color.WHITE, true);
        t.setPadding(dp(16), dp(7), dp(16), dp(7));
        t.setBackground(rounded(alpha(color, 0xD0), 0x40FFFFFF, 1, 16));
        return t;
    }

    private TextView section(String title) {
        TextView t = text(title.toUpperCase(Locale.ROOT), 12, muted(), true);
        t.setLetterSpacing(0.08f);
        return t;
    }

    private View emptyState(String message) {
        TextView t = text(message, 15, muted(), false);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(24), dp(48), dp(24), dp(48));
        return t;
    }

    /** Thẻ có tiêu đề tuỳ chọn và nội dung chữ. */
    private LinearLayout card(String title, String body) {
        LinearLayout box = column();
        box.setPadding(dp(22), dp(18), dp(22), dp(18));
        box.setBackground(surface(22));
        if (title != null) box.addView(text(title, 15, Color.WHITE, true));
        box.addView(text(body, 14, title == null ? Color.WHITE : muted(), false), title == null ? top(0) : top(6));
        return box;
    }

    /** Thẻ hiển thị một đoạn mã, có thể chọn để chép. */
    private LinearLayout codeCard(String title, String code) {
        LinearLayout box = card(title, code);
        TextView body = (TextView) box.getChildAt(box.getChildCount() - 1);
        body.setTypeface(Typeface.MONOSPACE);
        body.setTextIsSelectable(true);
        body.setTextColor(0xFFBFE3FF);
        return box;
    }

    private void icon(TextView t, int image, int size, int side) {
        Drawable d = getDrawable(image).mutate();
        d.setBounds(0, 0, dp(size), dp(size));
        t.setCompoundDrawables(side == 0 ? d : null, side == 1 ? d : null, null, null);
        t.setCompoundDrawablePadding(dp(side == 0 ? 14 : 8));
    }

    private TextView text(String value, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(sp * FONT_SCALE[Store.number(this, "font")]);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    /** Nút: có trạng thái chọn (viền trắng), nhấn để chạy hành động. */
    private void button(View v, String tag, Drawable normal, int radius, Runnable run) {
        int l = v.getPaddingLeft();
        int t = v.getPaddingTop();
        int r = v.getPaddingRight();
        int b = v.getPaddingBottom();
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[] {android.R.attr.state_focused}, focusDrawable(radius));
        states.addState(new int[] {android.R.attr.state_pressed}, focusDrawable(radius));
        states.addState(new int[0], normal);
        v.setBackground(states);
        v.setPadding(l, t, r, b);
        v.setTag(tag);
        v.setFocusable(true);
        v.setClickable(true);
        v.setOnClickListener(x -> run.run());
        v.setOnFocusChangeListener((x, focused) -> {
            boolean zoom = focused && !Store.get(this).getBoolean("nozoom", false);
            float scale = zoom ? ZOOM_SCALE[Store.number(this, "zoom")] : 1f;
            x.animate().scaleX(scale).scaleY(scale).setDuration(120).start();
        });
    }

    private Drawable focusDrawable(int radius) {
        int focus = Store.number(this, "focus");
        if (focus == 1) return rounded(0x33FFFFFF, accent, 3, radius);
        if (focus == 2) return rounded(alpha(accent, 0xF2), 0xFFFFFFFF, 1, radius);
        return rounded(0x33FFFFFF, 0xFFFFFFFF, 2, radius);
    }

    /** Mặt thẻ theo kiểu đã chọn: kính mờ, phẳng hoặc chỉ viền. */
    private Drawable surface(int radius) {
        int style = Store.number(this, "style");
        if (style == 1) return rounded(0xFF2A3346, 0, 0, radius);
        if (style == 2) return rounded(0x00000000, 0x66FFFFFF, 1, radius);
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[] {alpha(Color.WHITE, GLASS_ALPHA[Store.number(this, "glass")][0]),
                        alpha(Color.WHITE, GLASS_ALPHA[Store.number(this, "glass")][1])});
        d.setCornerRadius(corner(radius));
        d.setStroke(dp(1), 0x40FFFFFF);
        return d;
    }

    private GradientDrawable rounded(int fill, int stroke, int strokeWidth, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(corner(radius));
        if (strokeWidth > 0) d.setStroke(dp(strokeWidth), stroke);
        return d;
    }

    private float corner(int radius) {
        return dp(radius) * CORNER_SCALE[Store.number(this, "corner")];
    }

    private int alpha(int color, int value) {
        return (color & 0x00FFFFFF) | (value << 24);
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

    private LinearLayout.LayoutParams share(int marginLeft) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
        p.leftMargin = dp(marginLeft);
        return p;
    }

    private LinearLayout.LayoutParams wrap(int marginLeft) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.leftMargin = dp(marginLeft);
        return p;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density * SCALE[Store.number(this, "scale")]);
    }

    // ===================== Hành động =====================

    private LinearLayout nav(String tag, String title, String sub, String value, Runnable run) {
        return item(tag, title, sub, pill(value, accent), run);
    }

    private boolean hidden(String key) {
        return Store.get(this).getBoolean(key, false);
    }

    private void save(String key, String value) {
        Store.get(this).edit().putString(key, value).apply();
        Toast.makeText(this, "Đã lưu", Toast.LENGTH_SHORT).show();
        render(key);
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

    /** minutes: 0 chạy lại, -1 tạm dừng đến khi bật lại, khác 0 tạm dừng trong số phút đó. */
    private void pause(int minutes) {
        long until = minutes > 0 ? System.currentTimeMillis() + minutes * 60_000L : 0;
        Store.get(this).edit().putBoolean("paused", minutes < 0).putLong("pauseUntil", until).apply();
        if (minutes > 0) {
            Toast.makeText(this, "Tạm dừng " + minutes + " phút", Toast.LENGTH_SHORT).show();
        }
        render(minutes > 0 ? "t" + minutes : "pause");
    }

    private void openAccessibility() {
        try {
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
        } catch (RuntimeException e) {
            Toast.makeText(this, "TV không mở được menu này, hãy dùng lệnh ADB", Toast.LENGTH_LONG).show();
        }
    }

    private void speak() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "vi-VN");
        intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2500L);
        try {
            startActivityForResult(intent, 1);
        } catch (RuntimeException e) {
            Toast.makeText(this, "TV này không hỗ trợ nói trong app", Toast.LENGTH_LONG).show();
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

    private String version() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException e) {
            return "?";
        }
    }

    // ===================== Cập nhật OTA =====================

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
                    if (buildOf(tag) > installedBuild() && !url.isEmpty()) {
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

    /** Mã phiên bản đang cài, không phụ thuộc tên hiển thị. */
    private int installedBuild() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionCode;
        } catch (PackageManager.NameNotFoundException e) {
            return 0;
        }
    }

    /** Số build của một tag, lấy từ phần sau dấu chấm cuối: "v3.1.1.25" cho 25. */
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

    // ===================== Sao lưu =====================

    /** Gói mọi cài đặt (trừ lịch sử) thành một chuỗi để sao lưu. */
    private String makeBackup() {
        StringBuilder b = new StringBuilder();
        for (Map.Entry<String, ?> e : Store.get(this).getAll().entrySet()) {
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
}

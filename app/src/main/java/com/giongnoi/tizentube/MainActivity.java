package com.giongnoi.tizentube;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.provider.Settings;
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
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.function.Consumer;

public class MainActivity extends Activity {
    private static final int SIDE = 0xFF1D2331;
    private static final int CARD = 0xFF262E3F;
    private static final int MUTED = 0xFFD0D6E6;
    private static final int GREEN = 0xFF6EE7A8;
    private static final int RED = 0xFFFF9E96;
    private static final int[] ACCENTS = {0xFFE86A60, 0xFF4C8DF6, 0xFF9B6CF0, 0xFF1FA971};
    private static final String[] ACCENT_NAMES = {"San hô", "Xanh dương", "Tím", "Xanh lá"};
    private static final String[] TABS = {"Trang chủ", "Yêu thích", "Lịch sử", "Từ khoá", "Cài đặt", "Trợ giúp"};
    private static final int[] ICONS = {R.drawable.ic_home, R.drawable.ic_star, R.drawable.ic_history,
            R.drawable.ic_words, R.drawable.ic_settings, R.drawable.ic_help};

    private int tab;
    private int accent;
    private ScrollView scroll;
    private LinearLayout bar;
    private String testResult = "";

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        if (state != null) tab = state.getInt("tab");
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

        LinearLayout root = column();
        root.setBackground(wallpaper());

        scroll = new ScrollView(this);
        scroll.setVerticalFadingEdgeEnabled(true);
        scroll.setFadingEdgeLength(dp(28));
        LinearLayout page = column();
        page.setPadding(dp(48), dp(24), dp(48), dp(24));
        page.setClipChildren(false);
        page.setClipToPadding(false);
        page.addView(header());
        if (tab == 0) home(page);
        else if (tab == 1) favorites(page);
        else if (tab == 2) history(page);
        else if (tab == 3) words(page);
        else if (tab == 4) settings(page);
        else help(page);
        scroll.addView(page);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        bar = tabBar();
        LinearLayout.LayoutParams dock = new LinearLayout.LayoutParams(-2, -2);
        dock.gravity = Gravity.CENTER_HORIZONTAL;
        dock.setMargins(0, dp(6), 0, dp(16));
        root.addView(bar, dock);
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
        TextView chip = text("v" + version(), 12, Color.WHITE, false);
        chip.setPadding(dp(12), dp(5), dp(12), dp(5));
        chip.setBackground(shape(0x1FFFFFFF, 0x40FFFFFF, 1));
        line.addView(chip);
        return line;
    }

    /** Thanh tab kiểu kính nổi ở cuối màn hình. */
    private LinearLayout tabBar() {
        LinearLayout glassBar = row();
        glassBar.setPadding(dp(8), dp(7), dp(8), dp(7));
        glassBar.setBackground(glass(0x24FFFFFF, 0x59FFFFFF, 1, 40));
        glassBar.setElevation(dp(8));
        glassBar.setClipChildren(false);
        glassBar.setClipToPadding(false);
        for (int i = 0; i < TABS.length; i++) {
            int index = i;
            TextView item = text(TABS[i], 11, Color.WHITE, i == tab);
            item.setGravity(Gravity.CENTER);
            item.setPadding(dp(8), dp(7), dp(8), dp(6));
            icon(item, ICONS[i], 22, 1);
            button(item, "tab" + i, i == tab ? accent : SIDE, () -> {
                tab = index;
                render("tab" + index);
            });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(92), -2);
            p.leftMargin = dp(i == 0 ? 0 : 4);
            glassBar.addView(item, p);
        }
        return glassBar;
    }

    /** Nền tối có các mảng màu loang để lớp kính nổi lên. */
    private Drawable wallpaper() {
        int width = getResources().getDisplayMetrics().widthPixels;
        return new LayerDrawable(new Drawable[] {
                new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[] {0xFF0F1420, 0xFF1A1630}),
                blob(accent, 0.12f, 0.05f, width * 0.50f),
                blob(0xFF3D7BFF, 0.95f, 0.35f, width * 0.45f),
                blob(0xFFB04CE0, 0.45f, 1.05f, width * 0.45f)});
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
        int a = Color.alpha(fill);
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[] {alpha(fill, Math.min(255, a + 0x1C)), fill, alpha(fill, a * 3 / 4)});
        d.setCornerRadius(dp(radius));
        d.setStroke(dp(width), stroke);
        return d;
    }

    private void home(LinearLayout page) {
        boolean on = serviceEnabled();
        boolean installed = tubeInstalled();
        boolean paused = Store.paused(this);
        String state = !on ? "Cần bật trợ năng" : !installed ? "Chưa cài TizenTube"
                : paused ? "Đang tạm dừng" : "Sẵn sàng. Nhấn nút mic và nói.";

        boolean ready = on && installed && !paused;
        LinearLayout hero = row();
        hero.setGravity(Gravity.CENTER_VERTICAL);
        hero.setPadding(dp(22), dp(20), dp(22), dp(20));
        GradientDrawable glow = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[] {alpha(accent, 0xD0), 0x1CFFFFFF});
        glow.setCornerRadius(dp(28));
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
        words.addView(text("Đã chuyển " + Store.get(this).getInt("count", 0) + " lệnh",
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
                paused ? "Tiếp tục" : "Tạm dừng", () -> flip("paused", paused, "pause")), share(10));
        page.addView(tiles, top(12));

        page.addView(section("Tìm nhanh"), top(18));
        input(page, "search", "Nhập từ cần tìm trên TizenTube", "", "Tìm", value -> {
            if (!value.isEmpty()) TizenTube.open(this, value);
        });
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
        int color = Store.get(this).getInt("accent", 0);
        page.addView(nav("accent", "Màu giao diện", "Bấm để đổi", ACCENT_NAMES[color],
                () -> cycle("accent", color, "accent", 0, 1, 2, 3)), top(10));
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
            float scale = focused ? 1.03f : 1f;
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

    private GradientDrawable shape(int fill, int stroke, int width) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(24));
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

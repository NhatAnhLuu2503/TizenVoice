package com.giongnoi.tizentube;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {
    private TextView log;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(96, 54, 96, 54);

        TextView help = new TextView(this);
        help.setText("Bật \"Giọng nói TizenTube\" trong Trợ năng, rồi bấm nút mic và nói.");
        help.setTextSize(22);
        column.addView(help);

        add(column, "Mở cài đặt Trợ năng",
                () -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        add(column, "Thử tìm \"nhạc trẻ\" trên TizenTube",
                () -> TizenTube.open(this, "nhạc trẻ"));
        add(column, "Tải lại chữ đã đọc được", this::refresh);

        log = new TextView(this);
        log.setTextSize(16);
        column.addView(log);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(column);
        setContentView(scroll);
    }

    private void add(LinearLayout parent, String label, Runnable action) {
        Button button = new Button(this);
        button.setText(label);
        button.setOnClickListener(v -> action.run());
        parent.addView(button);
    }

    private void refresh() {
        log.setText(getSharedPreferences("log", MODE_PRIVATE)
                .getString("seen", "Chưa đọc được chữ nào từ Assistant."));
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }
}

package com.giongnoi.tizentube;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

final class TizenTube {
    static final String PACKAGE = "io.gh.reisxd.tizentube.cobalt";

    static void open(Context context, String query) {
        if (Command.containsAny(Command.clean(query), Store.blocked(context))) {
            Toast.makeText(context, "Từ này đã bị chặn", Toast.LENGTH_LONG).show();
            return;
        }
        Intent intent = context.getPackageManager().getLeanbackLaunchIntentForPackage(PACKAGE);
        if (intent == null) intent = context.getPackageManager().getLaunchIntentForPackage(PACKAGE);
        if (intent == null) {
            Toast.makeText(context, "Chưa cài TizenTube Cobalt", Toast.LENGTH_LONG).show();
            return;
        }
        if (!query.isEmpty()) {
            intent.setAction(Intent.ACTION_VIEW);
            intent.setData(Uri.parse("https://www.youtube.com/results?search_query=" + Uri.encode(query)));
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        String time = new java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.ROOT)
                .format(new java.util.Date());
        Store.get(context).edit().putString("lastOpen",
                (query.isEmpty() ? "Trang chủ" : "Tìm: " + query) + " · " + time).apply();
        context.startActivity(intent);
    }
}

package ru.tihoryadom;

import android.graphics.Typeface;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class Outcomes {
    private Outcomes() {}

    private static final class Counts {
        int chosen, easier, same, worse, unsure, unanswered;

        void include(String change) {
            chosen++;
            switch (change) {
                case "Легче" -> easier++;
                case "Без изменений" -> same++;
                case "Хуже" -> worse++;
                case "Трудно сказать" -> unsure++;
                default -> unanswered++;
            }
        }
    }

    static void show(MainActivity a, List<JSONObject> all, Runnable back) {
        a.page("Что мне помогало", back);
        Map<String, Counts> practices = new LinkedHashMap<>();
        Map<String, Map<String, Counts>> actions = new LinkedHashMap<>();
        for (JSONObject entry : all) {
            if (entry == null || !"exercise".equals(entry.optString("type")) || entry.isNull("name")) continue;
            String name = entry.optString("name").trim();
            if (name.isEmpty()) continue;
            Map<String, Counts> group = practices;
            if (entry.optBoolean("everyday")) {
                String category = entry.isNull("category") ? "" : entry.optString("category").trim();
                group = actions.computeIfAbsent(category, k -> new LinkedHashMap<>());
            }
            group.computeIfAbsent(name, k -> new Counts()).include(entry.optString("change").trim());
        }
        if (practices.isEmpty() && actions.isEmpty()) {
            a.card("За выбранный период в дневнике пока нет практик или повседневных действий.");
            return;
        }

        a.text("В каждой карточке за выбранный период указано число выборов. Ниже — твои ответы о самочувствии после занятия.");
        a.text("«Без ответа» означает, что отметки о состоянии нет. Как изменились чувства, неизвестно.");
        if (!practices.isEmpty()) {
            a.heading("Практики");
            practices.forEach((name, counts) -> card(a, name, counts));
        }
        if (!actions.isEmpty()) {
            a.heading("Повседневные действия");
            actions.forEach((category, items) -> {
                if (!category.isEmpty()) a.label(category, 18).setTypeface(Typeface.DEFAULT_BOLD);
                items.forEach((name, counts) -> card(a, name, counts));
            });
        }
    }

    private static void card(MainActivity a, String name, Counts counts) {
        LinearLayout panel = new LinearLayout(a);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(a.dp(16), a.dp(14), a.dp(16), a.dp(14));
        panel.setBackground(a.shape(QuietActivity.PAPER, 20, 0xffffffff));
        a.add(panel, -2);
        TextView title = new TextView(a);
        title.setText(name);
        title.setTextSize(19);
        title.setTextColor(QuietActivity.INK);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setPadding(0, 0, 0, a.dp(8));
        panel.addView(title, -1, -2);
        line(a, panel, "Выбрано", counts.chosen, true);
        line(a, panel, "Легче", counts.easier, false);
        line(a, panel, "Без изменений", counts.same, false);
        line(a, panel, "Хуже", counts.worse, false);
        line(a, panel, "Трудно сказать", counts.unsure, false);
        line(a, panel, "Без ответа", counts.unanswered, false);
    }

    private static void line(MainActivity a, LinearLayout panel, String label, int count, boolean total) {
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(a.dp(10), a.dp(5), a.dp(10), a.dp(5));
        if (total) row.setBackground(a.shape(QuietActivity.PALE, 10, 0));
        row.setContentDescription(label + ": " + count);
        TextView key = new TextView(a);
        key.setText(label);
        key.setTextColor(QuietActivity.INK);
        key.setTextSize(16);
        row.addView(key, new LinearLayout.LayoutParams(0, -2, 1));
        TextView value = new TextView(a);
        value.setText(String.valueOf(count));
        value.setTextColor(QuietActivity.INK);
        value.setTextSize(17);
        value.setTypeface(Typeface.DEFAULT_BOLD);
        value.setPadding(a.dp(8), 0, 0, 0);
        row.addView(value, -2, -2);
        panel.addView(row, -1, -2);
    }
}

package ru.tihoryadom;

import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

final class Reflect {
    private static final String TITLE = "Опора · 5–4–3–2–1";
    private static final Locale RUSSIAN = new Locale("ru", "RU");
    private static final String[] SCENES = {"look", "fabric", "music", "smell", "tea"};
    private static final String[] TITLES = {
        "5 предметов", "4 прикосновения", "3 звука", "2 запаха", "1 вкус или ощущение"
    };
    private static final String[] GUIDES = {
        "Оглянись и найди пять предметов. Заметь цвет или форму каждого. Отмечай их по одному.",
        "Коснись четырёх безопасных поверхностей рядом. Почувствуй, какие они на ощупь. Можно начать с рукава.",
        "Прислушайся и отметь три звука. Какие из них совсем близко, а какие доносятся издалека?",
        "Заметь два запаха вокруг. Если запахов нет, можно вспомнить знакомые ароматы или пропустить шаг.",
        "Заметь один вкус во рту. Можно сделать глоток воды или выбрать одно ощущение, например тепло ладоней."
    };
    private static final String[] MARKERS = {
        "Вижу предмет", "Чувствую прикосновение", "Слышу звук", "Замечаю запах", "Замечаю ощущение"
    };

    private final MainActivity a;

    Reflect(MainActivity activity) {
        a = activity;
    }

    void open(String id) {
        if ("validate".equals(id)) new Feelings(a).open();
        else if ("ground".equals(id)) ground();
        else a.choose();
    }

    private void ground() {
        a.page(TITLE, a::choose);
        if (a.companions.current() != null) {
            Together buddy = new Together(a, "support");
            buddy.setTag("together-support");
            a.add(buddy, 125);
        }
        LocalDate today = LocalDate.now();
        String date = today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", RUSSIAN));
        String intro = "Почувствуй стопы на полу или опору под спиной. Назови про себя, где ты сейчас и какой сегодня день.";
        Guide.note(a, "Сначала найди опору", intro).setTextSize(21);
        calendar(today, date);
        controls(a.button("Начать", () -> step(0)), intro + " Сегодня " + date + ".");
    }

    private void calendar(LocalDate today, String date) {
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout sheet = new LinearLayout(a);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setBackground(a.shape(0xfffffaec, 15, 0x55836a45));
        sheet.setPadding(0, 0, 0, a.dp(7));
        sheet.setElevation(a.dp(2));
        sheet.setTag("ground-calendar");
        sheet.setContentDescription("Сегодня " + date);
        sheet.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        TextView month = line(sheet, today.format(DateTimeFormatter.ofPattern("LLLL", RUSSIAN)), 14);
        month.setBackground(a.shape(0xff8c4f39, 12, 0));
        month.setTextColor(0xfffffbef);
        month.setPadding(a.dp(18), a.dp(3), a.dp(18), a.dp(3));
        line(sheet, Integer.toString(today.getDayOfMonth()), 32).setTypeface(Typeface.DEFAULT_BOLD);
        line(sheet, today.format(DateTimeFormatter.ofPattern("EEEE", RUSSIAN)), 14);
        row.addView(sheet, -2, -2);
        a.add(row, -2);
    }

    private TextView line(LinearLayout sheet, String words, int size) {
        TextView text = new TextView(a);
        text.setGravity(Gravity.CENTER);
        text.setText(words);
        text.setTextColor(QuietActivity.INK);
        text.setTextSize(size);
        text.setMinWidth(a.dp(98));
        text.setPadding(a.dp(10), 0, a.dp(10), 0);
        text.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        sheet.addView(text, -1, -2);
        return text;
    }

    private void step(int index) {
        if (index >= GUIDES.length) {
            closeGrounding();
            return;
        }
        int target = GUIDES.length - index;
        a.practicePage(TITLE, a::choose, SCENES[index]);
        Guide.note(a, TITLES[index], GUIDES[index]).setTextSize(21);
        TextView progress = a.label("Отмечено 0 из " + target, 18);
        progress.setGravity(Gravity.CENTER);
        progress.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        int[] count = {0};
        a.button(MARKERS[index], () -> {
            if (++count[0] == target) step(index + 1);
            else progress.setText("Отмечено " + count[0] + " из " + target);
        });
        controls(a.soft("Пропустить шаг", () -> step(index + 1)), GUIDES[index]);
    }

    private void closeGrounding() {
        a.practicePage(TITLE, a::choose, "care");
        String outro = "Почувствуй опору ещё раз. Оглянись и назови про себя место и сегодняшний день. Как тебе сейчас?";
        Guide.note(a, "Снова здесь", outro).setTextSize(21);
        controls(null, outro);
    }

    private void controls(Button next, String prompt) {
        Button repeat = a.soft("Повтор", () -> a.say(prompt));
        Button pause = a.soft("Пауза", () -> a.say(""));
        Button finish = a.soft("Завершить", a::finishExercise);
        if (next == null) Guide.rail(a, repeat, pause, finish);
        else Guide.rail(a, next, repeat, pause, finish);
        repeat.setContentDescription("Повторить подсказку вслух");
        pause.setContentDescription("Пауза в озвучке");
        finish.setContentDescription("Завершить упражнение и отметить самочувствие");
        a.say(prompt);
    }
}

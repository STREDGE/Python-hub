package ru.tihoryadom;

import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

final class Reflect {
    private static final String[] PHRASES = {
        "Мне тяжело, потому что…",
        "Сейчас я чувствую…",
        "Эта реакция понятна, если вспомнить…",
        "Сейчас мне нужно…",
        "Я могу позаботиться о себе так…"
    };

    private static final String[] HINTS = {
        "Что случилось или накопилось?",
        "Какие чувства ты замечаешь?",
        "Что для тебя сейчас особенно важно?",
        "Например, передышка или поддержка",
        "Какой маленький шаг тебе по силам?"
    };

    private static final String[] TITLES = {
        "5 предметов", "4 прикосновения", "3 звука", "2 запаха", "1 вкус или ощущение"
    };

    private static final String[] GUIDES = {
        "Оглянись и выбери пять вещей, которые видишь. Одну за другой отмечай их цвет или форму.",
        "Коснись четырёх безопасных поверхностей рядом. Например, рукава, края стола или обивки кресла. Замечай их фактуру.",
        "Прислушайся. Попробуй различить три звука. Возможно, один совсем близко, а другой далеко.",
        "Какие два запаха ты замечаешь вокруг? Если ничего не чувствуешь, можно вспомнить знакомый запах или идти дальше.",
        "Заметь один вкус во рту. Можно сделать глоток воды или выбрать одно нейтральное ощущение, например тепло ладоней."
    };

    private final MainActivity a;

    Reflect(MainActivity activity) {
        a = activity;
    }

    void open(String id) {
        if ("validate".equals(id)) validate();
        else if ("ground".equals(id)) ground();
        else a.choose();
    }

    private void validate() {
        a.page("Слова поддержки себе", a::choose);
        a.heading("Когда хочется себя ругать");
        a.text("Попробуй обратиться к себе как к близкому человеку, которому сейчас трудно. Закончи те фразы, которые откликаются. Можно просто подумать над ними.");
        EditText[] fields = new EditText[PHRASES.length];
        for (int i = 0; i < fields.length; i++) {
            TextView label = a.text(PHRASES[i]);
            EditText field = a.input(HINTS[i]);
            field.setId(View.generateViewId());
            field.setSaveEnabled(false);
            field.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
            label.setLabelFor(field.getId());
            fields[i] = field;
        }
        a.card("Если захочешь обсудить ответы с психологом, можно сохранить их в заметках. Приложение само их никому не отправляет.");
        a.button("Завершить без записи", a::finishExercise);
        a.soft("Сохранить для психолога", () -> saveNote(fields));
    }

    private void saveNote(EditText[] fields) {
        StringBuilder note = new StringBuilder();
        for (int i = 0; i < fields.length; i++) {
            String answer = fields[i].getText().toString().trim();
            if (answer.isEmpty()) continue;
            if (note.length() > 0) note.append("\n\n");
            note.append(PHRASES[i]).append(' ').append(answer);
        }
        if (note.length() == 0) {
            fields[0].setError("Для записи заполни хотя бы одну фразу. Можно завершить и без записи.");
            fields[0].requestFocus();
            return;
        }
        try {
            JSONObject record = new JSONObject();
            record.put("type", "therapy");
            record.put("note", note.toString());
            a.record(record);
            a.finishExercise();
        } catch (JSONException ex) {
            fields[0].setError("Не удалось сохранить заметку. Ответы остались в полях.");
        }
    }

    private void ground() {
        a.page("Опора · 5–4–3–2–1", a::choose);
        a.heading("Сначала найди опору");
        String intro = "Почувствуй стопы на полу или опору под спиной. Оглянись и назови про себя, где ты сейчас. Вспомни, какой сегодня день.";
        a.text(intro);
        a.card("По часам устройства сегодня " + new SimpleDateFormat(
            "d MMMM yyyy 'года', EEEE", new Locale("ru", "RU")).format(new Date()) + ".");
        a.text("Пойдём от пяти ощущений к одному. Отмечай их в своём темпе. Любой шаг можно пропустить.");
        a.button("Начать", () -> step(0));
        voiceControls(intro);
        a.soft("Выйти из практики", a::choose);
    }

    private void step(int index) {
        if (index >= GUIDES.length) {
            closeGrounding();
            return;
        }
        int target = 5 - index;
        a.page("Опора · 5–4–3–2–1", a::choose);
        a.text("Шаг " + (index + 1) + " из 5");
        a.heading(TITLES[index]);
        a.text(GUIDES[index]);
        TextView progress = a.card("Отмечено 0 из " + target);
        progress.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        int[] count = {0};
        Button mark = a.button("Отметить ощущение", () -> {
            count[0]++;
            if (count[0] >= target) step(index + 1);
            else progress.setText("Отмечено " + count[0] + " из " + target);
        });
        String[] marker = {"Вижу предмет", "Чувствую прикосновение", "Слышу звук", "Замечаю запах", "Замечаю ощущение"};
        mark.setText(marker[index]);
        a.soft("Пропустить шаг", () -> step(index + 1));
        voiceControls(GUIDES[index]);
        a.soft("Выйти из практики", a::choose);
    }

    private void closeGrounding() {
        a.page("Опора · 5–4–3–2–1", a::choose);
        a.heading("Снова здесь");
        String outro = "Здорово, что ты даёшь себе время. Почувствуй опору ещё раз. Заметь комнату или пространство вокруг. Назови про себя место и сегодняшний день. Как тебе сейчас?";
        a.text(outro);
        a.button("Завершить", a::finishExercise);
        voiceControls(outro);
        a.soft("Выйти из практики", a::choose);
    }

    private void voiceControls(String prompt) {
        a.soft("Повторить подсказку", () -> a.say(prompt));
        a.soft("Пауза в озвучке", () -> a.say(""));
        a.say(prompt);
    }
}

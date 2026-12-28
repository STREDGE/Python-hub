package ru.tihoryadom;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

final class Journal {
    private static final Locale RU = new Locale("ru");
    private static final int INK = 0xff273d2d, GREEN = 0xff4c6848, PALE = 0xffe6eedb;
    private static final int BEFORE = 0xff985b38, AFTER = 0xff397064;
    private static final String[] MONTHS = {"Январь","Февраль","Март","Апрель","Май","Июнь",
        "Июль","Август","Сентябрь","Октябрь","Ноябрь","Декабрь"};
    private static final String[] KEYS = {"cause", "emotions", "thoughts", "body", "help", "note"};
    private static final String[] LABELS = {"Что произошло", "Эмоции", "Мысли", "Ощущения в теле",
        "Что помогло", "Заметка"};
    private static final String VISITS = "journalVisits";
    private static final String DYNAMICS = "Динамика тревоги и состояния";
    private final MainActivity a;
    private LocalDate focus = LocalDate.now();
    private int period = 1;

    Journal(MainActivity a) { this.a = a; }

    private static java.util.Set<String> visits(MainActivity a) {
        String saved = a.read(VISITS);
        java.util.Set<String> days = new java.util.LinkedHashSet<>();
        if (!saved.isEmpty()) java.util.Collections.addAll(days, saved.split(","));
        return days;
    }

    static void visit(MainActivity a) {
        java.util.Set<String> days = visits(a);
        if (days.add(LocalDate.now().toString()) && a.storageAvailable())
            a.save(VISITS, String.join(",", days));
    }

    static void clearVisits(MainActivity a) {
        a.save(VISITS, "");
    }

    private static void set(JSONObject entry, String key, Object value) {
        try { entry.put(key, value); }
        catch (JSONException e) { throw new IllegalArgumentException(e); }
    }

    private static LocalDate date(JSONObject entry) {
        return Instant.ofEpochMilli(entry.optLong("time")).atZone(ZoneId.systemDefault()).toLocalDate();
    }

    private static String stamp(JSONObject entry) {
        return Instant.ofEpochMilli(entry.optLong("time")).atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("d MMMM yyyy · HH:mm", RU));
    }

    private static String dayLabel(LocalDate d) {
        return d.format(DateTimeFormatter.ofPattern("d MMMM yyyy", RU));
    }

    private List<JSONObject> items(String... types) {
        JSONArray array = a.entries();
        List<JSONObject> out = new ArrayList<>();
        for (int i = 0; i < array.length(); i++) {
            JSONObject e = array.optJSONObject(i);
            if (e == null) continue;
            for (String type : types) {
                if (type.equals(e.optString("type"))) { out.add(e); break; }
            }
        }
        out.sort(Comparator.comparingLong(e -> e.optLong("time")));
        return out;
    }

    private void replace(JSONObject original, JSONObject replacement, Runnable back) {
        JSONArray all = a.entries();
        JSONArray next = new JSONArray();
        boolean found = false;
        for (int i = 0; i < all.length(); i++) {
            JSONObject e = all.optJSONObject(i);
            if (!found && e != null && e.toString().equals(original.toString())) {
                found = true;
                if (replacement != null) next.put(replacement);
            } else next.put(all.opt(i));
        }
        if (found) a.replaceEntries(next);
        back.run();
    }

    private void remove(JSONObject e, Runnable back) {
        a.soft("Удалить запись", () -> new AlertDialog.Builder(a)
            .setTitle("Удалить эту запись?")
            .setMessage("Восстановить её не получится.")
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Удалить", (dialog, which) -> replace(e, null, back)).show());
    }

    private LinearLayout row(int height) {
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        a.add(row, height);
        return row;
    }

    private TextView cell(LinearLayout row, String label, int size, int bg, boolean chosen, Runnable click) {
        TextView t = new TextView(a);
        t.setText(label);
        t.setTextSize(size);
        t.setGravity(Gravity.CENTER);
        t.setTextColor(INK);
        if (chosen) t.setTypeface(Typeface.DEFAULT_BOLD);
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(bg);
        shape.setCornerRadius(a.dp(12));
        if (chosen) shape.setStroke(a.dp(2), GREEN);
        t.setBackground(shape);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1f);
        lp.setMargins(a.dp(1), a.dp(2), a.dp(1), a.dp(2));
        row.addView(t, lp);
        if (click != null) {
            t.setFocusable(true);
            t.setOnClickListener(v -> click.run());
        }
        return t;
    }

    private LocalDate start() {
        if (period == 0) return focus.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        return period == 1 ? focus.withDayOfMonth(1) : focus.withDayOfYear(1);
    }

    private LocalDate shift(LocalDate d, int n) {
        if (period == 0) return d.plusWeeks(n);
        return period == 1 ? d.plusMonths(n) : d.plusYears(n);
    }

    private List<JSONObject> window() {
        LocalDate left = start(), right = shift(left, 1);
        List<JSONObject> entries = items("diary", "exercise");
        entries.removeIf(e -> date(e).isBefore(left) || !date(e).isBefore(right));
        return entries;
    }

    private String range() {
        if (period == 2) return String.valueOf(focus.getYear());
        if (period == 1) return MONTHS[focus.getMonthValue()-1] + " " + focus.getYear();
        return start().format(DateTimeFormatter.ofPattern("d MMM", RU)) + " – "
            + start().plusDays(6).format(DateTimeFormatter.ofPattern("d MMM yy", RU));
    }

    private void controls(Runnable refresh) {
        LinearLayout choices = row(52);
        String[] names = {"Неделя", "Месяц", "Год"};
        for (int i = 0; i < names.length; i++) {
            int p = i;
            cell(choices, names[p], 15, p == period ? PALE : 0, p == period,
                () -> { period = p; refresh.run(); });
        }
        LinearLayout arrows = row(56);
        cell(arrows, "‹", 25, PALE, false, () -> { focus = shift(focus, -1); refresh.run(); })
            .setContentDescription("Предыдущий период");
        TextView title = cell(arrows, range(), 15, 0, false, null);
        ((LinearLayout.LayoutParams) title.getLayoutParams()).weight = 4;
        boolean canNext = !shift(start(), 1).isAfter(LocalDate.now());
        cell(arrows, "›", 25, canNext ? PALE : 0, false, canNext ? () -> {
            focus = shift(focus, 1);
            if (focus.isAfter(LocalDate.now())) focus = LocalDate.now();
            refresh.run();
        } : null).setAlpha(canNext ? 1f : .3f);
        arrows.getChildAt(2).setContentDescription("Следующий период");
    }

    private static int score(JSONObject e) {
        int after = e.optInt("after", -1);
        return after >= 0 && after <= 10 ? after : e.optInt("before", -1);
    }

    // Aggregate the original marks, even when both marks of an entry are equal.
    // The displayed decimal and the palette index round the same unrounded mean.
    private static final class Summary {
        private long sum, count;
        private boolean practice, note;

        void add(JSONObject entry) {
            if ("exercise".equals(entry.optString("type"))) practice = true;
            else note = true;
            include(entry.optInt("before", -1));
            include(entry.optInt("after", -1));
        }

        private void include(int score) {
            if (score < 0 || score > 10) return;
            sum += score;
            count++;
        }

        int shade() {
            return count == 0 ? -1 : (int)((sum + count / 2) / count);
        }

        String mean() {
            if (count == 0) return "·";
            long tenths = (sum * 10 + count / 2) / count;
            return tenths % 10 == 0 ? Long.toString(tenths / 10) : tenths / 10 + "," + tenths % 10;
        }
    }

    private void calendar(List<JSONObject> list) {
        var summaries = new java.util.HashMap<LocalDate, Summary>();
        for (JSONObject entry : list) {
            LocalDate day = date(entry);
            LocalDate key = period == 2 ? day.withDayOfMonth(1) : day;
            summaries.computeIfAbsent(key, k -> new Summary()).add(entry);
        }
        if (period == 2) {
            for (int i = 0; i < 12; i += 3) {
                LinearLayout line = row(68);
                for (int j = i; j < i + 3; j++) {
                    LocalDate month = start().plusMonths(j);
                    Summary summary = summaries.getOrDefault(month, new Summary());
                    int rating = summary.shade();
                    boolean future = month.isAfter(LocalDate.now());
                    cell(line, MONTHS[j] + "\n" + summary.mean(), 14,
                        rating < 0 ? PALE : a.scoreColor(rating), focus.getMonth() == month.getMonth(),
                        future ? null : () -> { focus = month; period = 1; showCalendar(); })
                        .setAlpha(future ? .35f : 1f);
                }
            }
        } else {
            java.util.Set<String> opened = visits(a);
            LinearLayout labels = row(30);
            for (String name : new String[]{"Пн","Вт","Ср","Чт","Пт","Сб","Вс"})
                cell(labels, name, 13, 0, false, null);
            LocalDate first = start(), today = LocalDate.now();
            int pad = first.getDayOfWeek().getValue() - 1;
            int n = period == 0 ? 7 : first.lengthOfMonth();
            for (int i = -pad; i < n; i += 7) {
                LinearLayout line = row(54);
                ((LinearLayout.LayoutParams) line.getLayoutParams()).topMargin = 0;
                for (int j = i; j < i + 7; j++) {
                    if (j < 0 || j >= n) { cell(line, "", 12, 0, false, null); continue; }
                    LocalDate d = first.plusDays(j);
                    Summary summary = summaries.getOrDefault(d, new Summary());
                    int rating = summary.shade();
                    boolean future = d.isAfter(today), practice = summary.practice;
                    boolean seen = opened.contains(d.toString());
                    String mark = rating >= 0 ? summary.mean()
                        : seen ? "●" : summary.note ? "○" : "";
                    if (practice) mark += "✓";
                    String label = d.getDayOfMonth() + "\n" + mark;
                    TextView t = cell(line, label, 14, rating >= 0 ? a.scoreColor(rating)
                        : d.equals(today) ? PALE : 0xeafffdf6, d.equals(today),
                        future ? null : () -> { focus = d; day(); });
                    t.setTag("day-" + d);
                    t.setIncludeFontPadding(false);
                    t.setMaxLines(2);
                    t.setAutoSizeTextTypeUniformWithConfiguration(9, 15, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
                    t.setContentDescription(dayLabel(d) + (d.equals(today) ? ", сегодня" : "")
                        + (rating >= 0 ? ", средний балл за день " + summary.mean() : seen ? ", открытие без оценки" : "")
                        + (practice ? ", есть практика" : "") + (summary.note ? ", есть запись" : ""));
                    if (future) t.setAlpha(.45f);
                }
            }
        }
        LinearLayout colors = row(40);
        cell(colors,"0 · спокойно",13,a.scoreColor(0),false,null);
        cell(colors,"5",14,a.scoreColor(5),false,null);
        cell(colors,"10 · тяжело",13,a.scoreColor(10),false,null);
        if (period == 2) {
            a.text("Число под месяцем показывает среднее всех оценок за месяц. Если оценок нет, стоит точка.");
        } else {
            a.text("Число и цвет под датой показывают средний балл за день. Учитываются все оценки до и после практик и в дневнике. Нажми на дату, чтобы увидеть записи.");
            a.text("●  Открытие без оценки\n✓  Практика или выбранное действие\n○  Запись без оценки в день без отметки открытия");
        }
    }

    void allOutcomes() {
        Outcomes.show(a,items("exercise"),a::home);
    }

    void open() {
        focus = LocalDate.now();
        period = 1;
        showCalendar();
    }

    void checkIn() {
        a.page("Отметить состояние", this::open);
        a.text("Можно выбрать один балл и сохранить его в дневнике.");
        a.label("0 — спокойно, 10 — очень тяжело", 16);
        int[] score = {-1};
        a.scale("Насколько тебе сейчас тяжело?", -1, n -> score[0] = n);
        a.button("Сохранить оценку", () -> {
            if (score[0] < 0) { a.toast("Выбери число от 0 до 10."); return; }
            JSONObject entry = new JSONObject();
            set(entry, "type", "diary");
            set(entry, "before", -1);
            set(entry, "after", score[0]);
            set(entry, "time", System.currentTimeMillis());
            a.record(entry);
            if (a.storageAvailable()) {
                focus = date(entry);
                period = 1;
                day();
            }
        });
        a.soft("К календарю", this::open);
    }

    private void showCalendar() {
        a.page("Дневник состояния", a::home);
        controls(this::showCalendar);
        calendar(window());
        if (!focus.equals(LocalDate.now())) a.soft("Сегодня", this::open);
        if (period == 2) a.text("Выбери месяц, чтобы открыть его календарь.");
        a.button("Отметить состояние", this::checkIn);
        a.soft("Добавить запись", () -> editor(null, this::showCalendar));
        a.soft(DYNAMICS, this::analytics);
        a.soft("Что мне помогало", () -> Outcomes.show(a,items("exercise"),this::showCalendar));
        a.soft("Напоминания", () -> Reminder.open(a));
    }

    private void day() {
        a.page(dayLabel(focus), this::showCalendar);
        List<JSONObject> list = items("diary", "exercise");
        list.removeIf(entry -> !focus.equals(date(entry)));
        Summary summary = new Summary();
        for (JSONObject entry : list) summary.add(entry);
        int rating = summary.shade();
        TextView mean = a.card(rating < 0 ? "За этот день нет оценок" : "Средний балл за день · " + summary.mean());
        mean.setTag("day-mean");
        if (rating >= 0) {
            mean.setTextColor(INK);
            mean.setBackground(a.shape(a.scoreColor(rating), 20, 0));
        }
        a.button("Добавить запись", () -> editor(null, this::day));
        a.soft(DYNAMICS, this::analytics);
        for (int i = list.size()-1; i >= 0; i--) detail(list.get(i), this::day, false);
        if (list.isEmpty()) a.text(visits(a).contains(focus.toString())
            ? "В этот день приложение открывали. Записей пока нет." : "На этот день записей пока нет.");
        a.soft("К календарю", this::showCalendar);
    }

    private void editor(JSONObject old, Runnable back) {
        a.page(old == null ? "Новая запись" : "Изменить запись", back);
        JSONObject data = old == null ? new JSONObject() : old;
        LocalDate[] day = {old == null ? focus : date(old)};
        TextView pick = a.soft(dayLabel(day[0]), () -> {});
        pick.setOnClickListener(v -> {
            DatePickerDialog dialog = new DatePickerDialog(a, (picker, y, m, d) -> {
                day[0] = LocalDate.of(y,m+1,d);
                pick.setText(dayLabel(day[0]));
            }, day[0].getYear(), day[0].getMonthValue()-1, day[0].getDayOfMonth());
            dialog.getDatePicker().setMaxDate(System.currentTimeMillis());
            dialog.show();
        });
        int[] scores = {data.optInt("before",-1), data.optInt("after",-1)};
        a.text("Здесь есть место для любых переживаний. Это может быть грусть, злость, усталость, тревога или что-то другое.");
        a.label("0 — спокойно, 10 — очень тяжело",15);
        a.scale("Насколько тяжело было в начале?", scores[0], value -> scores[0] = value);
        EditText[] fields = new EditText[KEYS.length];
        for (int i=0; i<KEYS.length; i++) {
            fields[i] = a.input(LABELS[i]);
            fields[i].setText(data.optString(KEYS[i]));
        }
        a.scale("Насколько тяжело сейчас?", scores[1], value -> scores[1] = value);
        CheckBox meeting = new CheckBox(a);
        meeting.setText("На следующую встречу");
        meeting.setTextColor(INK);
        meeting.setChecked(data.optBoolean("meeting"));
        a.add(meeting, 56);
        a.button("Сохранить", () -> {
            JSONObject e = new JSONObject();
            set(e, "type", "diary");
            LocalTime time = old == null ? LocalTime.now() :
                Instant.ofEpochMilli(old.optLong("time")).atZone(ZoneId.systemDefault()).toLocalTime();
            long millis = day[0].atTime(time).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
            set(e, "time", Math.min(millis,System.currentTimeMillis()));
            set(e, "before", scores[0]);
            set(e, "after", scores[1]);
            set(e, "meeting", meeting.isChecked());
            boolean filled = scores[0] >= 0 || scores[1] >= 0;
            for (int i=0; i<KEYS.length; i++) {
                String s = fields[i].getText().toString().trim();
                if (!s.isEmpty()) { set(e, KEYS[i], s); filled = true; }
            }
            if (!filled) { fields[0].setError("Добавь оценку или несколько слов"); fields[0].requestFocus(); return; }
            focus = day[0];
            if (period == 2) period = 1;
            if (old == null) {
                a.record(e);
                if (a.storageAvailable()) day();
            } else replace(old, e, this::day);
        });
    }

    private static String values(JSONObject e) {
        int before = e.optInt("before",-1), after = e.optInt("after",-1);
        if (before >= 0 && after >= 0) return "До " + before + "   →   после " + after;
        if (before >= 0) return "В начале · " + before;
        if (after < 0) return "";
        return ("diary".equals(e.optString("type")) ? "Состояние · " : "После · ") + after;
    }

    private void detail(JSONObject e, Runnable back, boolean meeting) {
        boolean diary = "diary".equals(e.optString("type"));
        boolean everyday = e.optBoolean("everyday");
        String prefix = everyday ? e.optString("category")+" · " : "";
        a.text(stamp(e) + (diary ? "" : "\n" + prefix + e.optString("name", "Практика")));
        int rating = score(e);
        if (rating >= 0 && rating <= 10) {
            TextView mark = a.card(values(e));
            mark.setBackgroundColor(a.scoreColor(rating));
            mark.setTextColor(INK);
        }
        StringBuilder lines = new StringBuilder();
        if (!diary && e.optBoolean("started")) lines.append("Практика начата");
        String change = e.optString("change").trim();
        if (!change.isEmpty()) {
            if (lines.length() > 0) lines.append("\n");
            lines.append("После · ").append(change);
        }
        for (int i=0; i<KEYS.length; i++) {
            String s = e.optString(KEYS[i]);
            if (s.isEmpty()) continue;
            if (lines.length() > 0) lines.append("\n\n");
            lines.append(LABELS[i]).append("\n").append(s);
        }
        JSONObject reflections=e.optJSONObject("reflections");
        if(reflections!=null){
            java.util.Iterator<String> names=reflections.keys();
            while(names.hasNext()){
                String step=names.next();
                if(lines.length()>0)lines.append("\n\n");
                lines.append(step).append("\n").append(reflections.optString(step));
            }
        }
        if (lines.length() > 0) a.card(lines.toString());
        if (!diary && !meeting) {
            a.soft(change.isEmpty() ? "Отметить результат" : "Изменить результат", () -> outcome(e, back));
        }
        if (diary && !meeting) a.soft("Изменить", () -> editor(e, back));
        boolean marked = e.optBoolean("meeting");
        a.soft(marked ? "Убрать из плана встречи" : "На следующую встречу", () -> {
            JSONObject copy;
            try { copy = new JSONObject(e.toString()); }
            catch (JSONException error) { throw new IllegalStateException(error); }
            set(copy, "meeting", !marked);
            replace(e, copy, back);
        });
        if (!meeting) remove(e, back);
    }

    private void outcome(JSONObject original, Runnable back) {
        a.page("Как тебе было после?", back);
        a.heading(original.optString("name"));
        a.text("Можно выбрать ответ по памяти. Если трудно вспомнить, оставь без оценки.");
        String previous = original.optString("change");
        for (String value : new String[]{"Легче","Без изменений","Хуже","Трудно сказать",""}) {
            String title = value.isEmpty() ? "Оставить без ответа" : value;
            a.soft((previous.equals(value) ? "✓  " : "") + title, () -> {
                JSONObject copy;
                try { copy = new JSONObject(original.toString()); }
                catch (JSONException error) { throw new IllegalStateException(error); }
                set(copy, "change", value);
                if (!value.isEmpty()) set(copy, "started", false);
                replace(original, copy, back);
                if ("Хуже".equals(value)) {
                    new AlertDialog.Builder(a).setTitle("Если сейчас всё ещё тяжело")
                        .setMessage("Можно обратиться к человеку, рядом с которым тебе спокойно и безопасно, и попросить немного побыть на связи.")
                        .setPositiveButton("Найти поддержку", (dialog, id) -> a.help())
                        .setNegativeButton("К записям", null).show();
                }
            });
        }
    }

    private void analytics() {
        a.page(DYNAMICS, this::showCalendar);
        controls(this::analytics);
        List<JSONObject> all = window();
        a.soft("Что мне помогало за этот период", () -> Outcomes.show(a, all, this::analytics));
        List<JSONObject> pairs = new ArrayList<>();
        int sumBefore = 0, sumAfter = 0, lower = 0;
        for (JSONObject e : all) {
            int before = e.optInt("before",-1), after = e.optInt("after",-1);
            if (before < 0 || before > 10 || after < 0 || after > 10) continue;
            pairs.add(e);
            sumBefore += before;
            sumAfter += after;
            if (after < before) lower++;
        }
        int n = pairs.size();
        a.text("Всего записей и практик · " + all.size() + "\nС двумя оценками · " + n);
        int[] totals = new int[4], counts = new int[4];
        int peak = 0, total = 0, rated = 0;
        String[] parts = {"Ночь", "Утро", "День", "Вечер"};
        var causes = new java.util.LinkedHashMap<String,Integer>();
        var exercises = new java.util.LinkedHashMap<String,int[]>();
        for (JSONObject e : all) {
            int before = e.optInt("before",-1), after = e.optInt("after",-1);
            int slot = Instant.ofEpochMilli(e.optLong("time"))
                .atZone(ZoneId.systemDefault()).getHour()/6;
            for (int value : new int[]{before,after}) {
                if (value < 0 || value > 10) continue;
                peak = Math.max(peak,value);
                total += value;
                rated++;
                totals[slot] += value;
                counts[slot]++;
            }
            String cause = e.optString("cause").trim().replaceAll("\\s+"," ").toLowerCase(RU);
            if (!cause.isEmpty()) causes.merge(cause,1,Integer::sum);
            if ("exercise".equals(e.optString("type")) && before >= 0 && before <= 10 && after >= 0 && after <= 10) {
                int[] results = exercises.computeIfAbsent(e.optString("name"), k -> new int[2]);
                results[0]++;
                if (after < before) results[1]++;
            }
        }
        if (rated > 0) {
            a.heading("Все оценки за период");
            a.card(String.format(RU, "Средняя %.1f · максимум %d из 10", (double)total/rated,peak));
            for (int i=0; i<4; i++) if (counts[i] > 0)
                a.text(String.format(RU,"%s · %.1f в среднем · оценок %d",
                    parts[i],(double)totals[i]/counts[i],counts[i]));
        }
        StringBuilder repeats = new StringBuilder();
        causes.forEach((s,count) -> {
            if (count > 1) repeats.append("В записях · ").append(s).append(" × ").append(count).append('\n');
        });
        exercises.forEach((s,v) -> {
            repeats.append(s).append(" · оценка ниже после практики в ")
                .append(v[1]).append(" из ").append(v[0]).append(" случаев\n");
        });
        if (repeats.length() > 0) a.card(repeats + "Эти совпадения не объясняют причину изменений.");
        if (n == 0) {
            a.card("Здесь появится сравнение, когда в одной записи будут оценки до и после.");
            return;
        }
        a.heading("Средние оценки состояния");
        a.card(String.format(RU, "До %.1f   →   после %.1f\nОценка стала ниже в %d из %d случаев.",
            (double)sumBefore/n, (double)sumAfter/n, lower, n));
        int from = Math.max(0, n - 14);
        a.text("Последние пары оценок по времени, слева направо. Для каждой пары первая точка — до, вторая — после.");
        LinearLayout legend = row(40);
        cell(legend,"●  До",15,0,false,null).setTextColor(BEFORE);
        cell(legend,"●  После",15,0,false,null).setTextColor(AFTER);
        View chart = new View(a) {
            final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(Canvas canvas) {
                super.onDraw(canvas);
                float left = a.dp(26), top = a.dp(16), h = getHeight() - top*2;
                float width = (getWidth()-left-a.dp(4))/(n-from);
                paint.setTextSize(a.dp(12));
                for (int line = 0; line <= 10; line += 2) {
                    float y = top + h*(10-line)/10;
                    paint.setColor(INK);
                    canvas.drawText(String.valueOf(line), 0, y+a.dp(4), paint);
                    paint.setColor(0xffd5ddca);
                    paint.setStrokeWidth(a.dp(1));
                    canvas.drawLine(left, y, getWidth(), y, paint);
                }
                for (int i = from; i<n; i++) {
                    JSONObject e = pairs.get(i);
                    float x = left + width*(i-from+.5f);
                    float offset = Math.min(width*.22f,a.dp(9));
                    float y1 = top+h*(10-e.optInt("before"))/10;
                    float y2 = top+h*(10-e.optInt("after"))/10;
                    paint.setColor(0xffa4aa91);
                    paint.setStrokeWidth(a.dp(2));
                    canvas.drawLine(x-offset,y1,x+offset,y2,paint);
                    float radius = Math.min(a.dp(5), offset);
                    paint.setColor(BEFORE);
                    canvas.drawCircle(x-offset,y1,radius,paint);
                    paint.setColor(AFTER);
                    canvas.drawCircle(x+offset,y2,radius,paint);
                }
            }
        };
        chart.setContentDescription("График оценок от 0 до 10. Значения приведены под графиком.");
        a.add(chart, 210);
        for (int i = from; i<n; i++) {
            JSONObject e = pairs.get(i);
            a.soft(stamp(e) + "\n" + values(e), () -> { focus = date(e); period = 1; day(); });
        }
    }

    private boolean required(EditText field) {
        if (!field.getText().toString().trim().isEmpty()) return true;
        field.setError("Напиши несколько слов");
        field.requestFocus();
        return false;
    }

    void words() {
        a.page("Мои слова поддержки", a::home);
        a.text("Какие слова поддержки хочется услышать сейчас?");
        EditText field = a.input("Слова для себя");
        a.button("Добавить фразу", () -> {
            if (!required(field)) return;
            JSONObject e = new JSONObject();
            set(e, "type", "word");
            set(e, "note", field.getText().toString().trim());
            a.record(e);
            words();
        });
        a.soft("Выбрать тёплые слова", this::collection);
        List<JSONObject> list = items("word");
        if (!list.isEmpty()) a.heading("Избранное");
        for (int i = list.size()-1; i>=0; i--) {
            JSONObject e = list.get(i);
            String line=e.optString("note");
            TextView word=a.card(line);
            word.setOnClickListener(v->a.wallpaper(line));
            word.setContentDescription(line+" Открыть как обои");
            word.setFocusable(true);
            a.soft("Сделать обои",()->a.wallpaper(line));
            remove(e, this::words);
        }
    }

    private void collection() {
        a.page("Тёплые слова", this::words);
        a.text("Коснись фразы, чтобы открыть обои. Сердечко сохранит её в избранное.");
        java.util.Set<String> kept = new java.util.HashSet<>();
        for (JSONObject e : items("word")) kept.add(e.optString("note"));
        for (String line : MainActivity.PHRASES) {
            LinearLayout row = row(-2);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(a.shape(QuietActivity.PAPER,21,0xffffffff));
            TextView t = new TextView(a);
            t.setText(line);
            t.setTypeface(Typeface.SERIF, Typeface.ITALIC);
            t.setTextSize(18);
            t.setTextColor(INK);
            t.setMinHeight(a.dp(60));
            t.setPadding(a.dp(14),a.dp(12),a.dp(4),a.dp(12));
            t.setFocusable(true);
            t.setContentDescription(line+" Открыть как обои");
            t.setOnClickListener(v->a.wallpaper(line));
            row.addView(t,new LinearLayout.LayoutParams(0,-2,1));
            boolean saved=kept.contains(line);
            TextView heart=new TextView(a);
            heart.setText(saved ? "♥" : "♡");
            heart.setTextSize(25);heart.setGravity(Gravity.CENTER);heart.setTextColor(GREEN);
            heart.setTag("favourite-"+line);
            heart.setContentDescription(line+(saved ? " В избранном" : " Сохранить в избранное"));
            row.addView(heart,a.dp(56),a.dp(56));
            if(saved) continue;
            heart.setFocusable(true);
            heart.setOnClickListener(v -> {
                JSONObject item = new JSONObject();
                set(item, "type", "word");
                set(item, "note", line);
                a.record(item);
                if (a.storageAvailable()) {
                    heart.setText("♥");
                    heart.setContentDescription(line + " В избранном");
                    heart.setOnClickListener(null);
                    heart.setClickable(false);
                    heart.announceForAccessibility("В избранном");
                }
            });
        }
        a.button("К избранному",this::words);
    }

    void joy() {
        a.page("Копилка радости", a::home);
        a.text("Можно сохранить даже небольшой приятный момент.");
        EditText action = a.input("Что порадовало?");
        int[] pleasure = {-1};
        a.scale("Удовольствие · по желанию", -1, n -> pleasure[0] = n);
        EditText note = a.input("Что хочется запомнить?");
        EditText next = a.input("Что хочется повторить?");
        a.button("Сохранить в копилку", () -> {
            if (!required(action)) return;
            JSONObject e = new JSONObject();
            set(e,"type","joy");
            set(e,"action",action.getText().toString().trim());
            set(e,"pleasure",pleasure[0]);
            set(e,"note",note.getText().toString().trim());
            set(e,"next",next.getText().toString().trim());
            a.record(e);
            joy();
        });
        List<JSONObject> list = items("joy");
        for (int i = list.size()-1; i>=0; i--) {
            JSONObject e = list.get(i);
            a.text(stamp(e));
            String s = e.optString("action");
            if (e.optInt("pleasure",-1) >= 0) s += "\nУдовольствие · " + e.optInt("pleasure") + "/10";
            if (!e.optString("note").isEmpty()) s += "\n" + e.optString("note");
            if (!e.optString("next").isEmpty()) s += "\nНа будущее · " + e.optString("next");
            a.card(s);
            remove(e, this::joy);
        }
    }

    void therapy() {
        a.page("На следующую встречу", a::home);
        a.text("Здесь можно собрать темы для разговора с психологом. Ничего не отправляется автоматически.");
        EditText note = a.input("Моя заметка");
        EditText question = a.input("Вопрос психологу");
        a.button("Добавить в план встречи", () -> {
            String q = question.getText().toString().trim();
            if (q.isEmpty() && !required(note)) return;
            JSONObject e = new JSONObject();
            set(e,"type","therapy");
            set(e,"note",note.getText().toString().trim());
            set(e,"question",q);
            a.record(e);
            therapy();
        });
        List<JSONObject> list = items("therapy");
        for (int i = list.size()-1; i>=0; i--) {
            JSONObject e = list.get(i);
            a.text(stamp(e));
            String s = e.optString("note"), q = e.optString("question");
            if (!q.isEmpty()) s += (s.isEmpty() ? "" : "\n\n") + "Вопрос\n" + q;
            a.card(s);
            remove(e, this::therapy);
        }
        a.heading("Из дневника");
        List<JSONObject> diary = items("diary","exercise");
        diary.removeIf(e -> !e.optBoolean("meeting"));
        if (diary.isEmpty()) a.text("У нужной записи в дневнике нажми «На следующую встречу».");
        for (int i = diary.size()-1; i>=0; i--) detail(diary.get(i), this::therapy, true);
        a.soft("Открыть дневник", this::open);
    }
}

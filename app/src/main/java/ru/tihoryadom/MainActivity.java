package ru.tihoryadom;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.view.*;
import android.widget.*;
import java.util.ArrayList;
import java.util.Random;
import org.json.*;

public final class MainActivity extends QuietActivity {
    static final String[] PHRASES = {
        "Мне не обязательно решать всю свою жизнь сегодня.",
        "Я могу нуждаться в помощи. Я могу просить о ней.",
        "Мне не обязательно любить себя, чтобы заботиться о себе.",
        "Моё сегодняшнее состояние не определяет всё моё будущее.",
        "Мои переживания заслуживают внимания и заботы.",
        "Даже у запутавшейся гирлянды горят огоньки. Мне тоже можно светить по-своему.",
        "Я могу сделать паузу, даже если ещё не всё готово.",
        "Сегодня можно двигаться в своём темпе.",
        "Не обязательно подбирать точные слова, чтобы попросить кого-то побыть рядом.",
        "Даже несколько минут для себя имеют значение.",
        "Мне можно передумать и выбрать другой путь.",
        "Я могу быть на своей стороне и в трудный день.",
        "Можно начать с одного тёплого жеста по отношению к себе.",
        "Мне не нужно заслуживать отдых."
    };
    static final String[] IDS={"breath","ground","senses","body","move","flowers","find","dog","garden","validate","joy","match3","needs","improve"};
    static final String[] NAMES={"Подыши со мной","Заземление 5–4–3–2–1","Почувствовать опору",
        "Отпустить напряжение","Немного движения","Цветы под звёздами","Найди меня","Щенок рядом",
        "Сад спокойствия","Признать свои чувства","Маленькие шаги","Три в ряд","От эмоции к потребности","IMPROVE"};
    static final String[] DETAILS={"Ровный счёт и раскрывающийся цветок","От пяти вещей вокруг до одного вкуса",
        "Тепло, свежесть, звуки и прикосновения","Мягкое расслабление мышц","Пять движений с показом",
        "Найти цветы на картине","Рассмотреть уютную комнату","Погладить, покормить или поиграть",
        "Полить цветы и увидеть бутоны","Отнестись к себе с пониманием","Сделать что-то для себя за 1–5 минут","Три группы фигурок без спешки","Понять, чего хочется и что может помочь","Сделать этот момент чуть легче"};
    private final Random random=new Random();
    private int current, initial=-1;
    private String previous="";

    @Override public void onRequestPermissionsResult(int code,String[] p,int[] result) {
        super.onRequestPermissionsResult(code,p,result);
        if(code==Reminder.REQUEST_CODE)Reminder.permission(this);
    }

    private JSONObject entry(String type,String note) {
        JSONObject item=new JSONObject();
        try {item.put("type",type);item.put("note",note);}
        catch(JSONException e){throw new IllegalStateException(e);}
        return item;
    }

    @Override void home(){
        page("",null);
        TextView title=label("Как ты сейчас?",34);title.setTypeface(Typeface.SERIF);
        TextView sub=label("Можно на минуту остановиться",19);
        sub.setTypeface(Typeface.SERIF,Typeface.ITALIC);sub.setTextColor(0xff596046);
        add(new Meadow(this,true),145);
        Button main=button("Мне не очень хорошо",this::choose);
        main.setTextSize(19);main.setMinHeight(dp(62));
        soft("Дневник состояния",()->new Journal(this).open());
        reminder();
        heading("Моё пространство");
        row("Слова поддержки","Сохранённые и свои фразы",()->new Journal(this).words());
        row("Копилка радости","Небольшие приятные моменты",()->new Journal(this).joy());
        row("На следующую встречу","Заметки для разговора с психологом",()->new Journal(this).therapy());
        row("Напоминания","Выбрать время или отключить",()->Reminder.open(this));
        card("Это поддержка между встречами с психологом. Приложение не заменяет психотерапию или экстренную помощь.");
        soft("О приложении и личных данных",this::about);
    }

    private void about(){
        page("Тихо рядом",this::home);
        heading("Между встречами");
        text("Здесь собраны упражнения на внимание и заботу о себе, в том числе навыки ДБТ. Ты можешь остановиться в любой момент. Если состояние ухудшается, свяжись с близким человеком или специалистом.");
        card("Здесь нет дежурного психолога. Помощник следует готовым подсказкам, не отслеживает самочувствие в фоне и не вызывает помощь.");
        heading("Только на этом устройстве");
        text("Записи зашифрованы с помощью Android Keystore. У приложения нет разрешения на интернет. Человек с доступом к разблокированному телефону сможет открыть дневник. Удаление приложения или его данных удалит записи.");
        text("В уведомлениях появляются только общие фразы. Для голосовых подсказок нужен установленный русский голос Android с поддержкой работы без интернета.");
        soft("Удалить все записи и личные фразы",()->new AlertDialog.Builder(this)
            .setTitle("Очистить дневник?")
            .setMessage("Записи, копилка, заметки и твои слова поддержки удалятся без возможности восстановления.")
            .setNegativeButton("Отмена",null).setPositiveButton("Удалить",(dialog,id)->{replaceEntries(new JSONArray());home();}).show());
    }

    private void row(String name,String hint,Runnable action){
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16),dp(13),dp(14),dp(13));
        row.setBackground(new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x33748152),shape(PAPER,21,0xffffffff),null));
        LinearLayout labels=new LinearLayout(this);labels.setOrientation(LinearLayout.VERTICAL);
        TextView title=new TextView(this);title.setText(name);title.setTextColor(INK);title.setTextSize(19);
        title.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        TextView subtitle=new TextView(this);subtitle.setText(hint);subtitle.setTextColor(0xff58634f);subtitle.setTextSize(15);
        labels.addView(title);labels.addView(subtitle);row.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
        TextView arrow=new TextView(this);arrow.setText("›");arrow.setTextSize(26);arrow.setGravity(Gravity.CENTER);arrow.setTextColor(MOSS);
        row.addView(arrow,dp(28),dp(40));row.setOnClickListener(v->action.run());
        row.setContentDescription(name+". "+hint);add(row,-2);
    }

    private void reminder(){
        ArrayList<String> pool=new ArrayList<>(java.util.Arrays.asList(PHRASES));
        JSONArray data=entries();
        ArrayList<String> saved=new ArrayList<>();
        for(int i=0;i<data.length();i++){
            JSONObject item=data.optJSONObject(i);
            if(item!=null&&"word".equals(item.optString("type"))){
                String line=item.optString("note").trim();
                saved.add(line);if(!line.isEmpty()&&!pool.contains(line))pool.add(line);
            }
        }
        pool.remove(previous);
        String line=pool.get(random.nextInt(pool.size()));previous=line;
        LinearLayout wrap=new LinearLayout(this);wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setBackground(shape(0xffe6e9ce,22,0xfffcf8ed));wrap.setPadding(dp(17),dp(14),dp(17),dp(4));add(wrap,-2);
        TextView quote=new TextView(this);quote.setText(line);quote.setTextSize(20);quote.setTextColor(0xff3f492e);
        quote.setTypeface(Typeface.SERIF,Typeface.ITALIC);wrap.addView(quote);
        Button keep=new Button(this);keep.setAllCaps(false);keep.setTextColor(MOSS);keep.setTextSize(15);
        keep.setBackgroundColor(Color.TRANSPARENT);keep.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        keep.setPadding(0,0,0,0);keep.setText(saved.contains(line)?"♥  В моих словах":"♡  Сохранить фразу");
        keep.setOnClickListener(v->{
            if(!saved.contains(line)){record(entry("word",line));if(!storageAvailable())return;saved.add(line);keep.setText("♥  В моих словах");}
            else new Journal(this).words();
        });
        wrap.addView(keep,-1,-2);
        Button hide=new Button(this);
        hide.setText("Скрыть");hide.setTextSize(14);hide.setAllCaps(false);hide.setTextColor(MOSS);
        hide.setBackgroundColor(Color.TRANSPARENT);hide.setOnClickListener(v->wrap.setVisibility(View.GONE));
        wrap.removeView(keep);
        LinearLayout actions=new LinearLayout(this);
        actions.addView(keep,new LinearLayout.LayoutParams(0,-2,1));actions.addView(hide);wrap.addView(actions);
    }

    void choose(){
        page("Что сейчас ближе?",this::home);
        text("Попробуй то, на что есть силы. Любую практику можно прервать.");
        int best=recommendation();
        if(best>=0){
            heading("Раньше становилось легче");
            button(NAMES[best],()->before(best));
        }
        for(int n:new int[]{0,1,2,3,4,5,6,7,8,11,9,12,13,10}){
            if(n==0)heading("Дыхание и тело");
            if(n==5)heading("Переключить внимание");
            if(n==9)heading("Время для себя");
            row(NAMES[n],DETAILS[n],()->before(n));
        }
        heading("Если ничего не подошло");
        button("Не хочу делать упражнения",()->new Everyday(this).open());
    }

    private int recommendation(){
        int[] votes=new int[IDS.length];
        JSONArray data=entries();
        for(int i=0;i<data.length();i++){
            JSONObject o=data.optJSONObject(i);
            if(o==null||!"exercise".equals(o.optString("type")))continue;
            for(int j=0;j<NAMES.length;j++)if(NAMES[j].equals(o.optString("name"))){
                if("Легче".equals(o.optString("change")))votes[j]++;
                if("Хуже".equals(o.optString("change")))votes[j]--;
            }
        }
        int best=-1;
        for(int i=0;i<votes.length;i++)if(votes[i]>0&&(best<0||votes[i]>votes[best]))best=i;
        return best;
    }

    void before(int n){
        current=n; initial=-1;
        page(NAMES[n],this::choose);
        heading("Перед началом");
        text("Можно сразу начать. Если хочется, отметь, насколько сейчас тревожно.");
        Button go=button("Начать без оценки",()->start(n));
        scale("0 — спокойно, 10 — очень тяжело",-1,value->{initial=value;go.setText("Начать");});
        text("Оценка нужна только тебе. Сохранить её в дневнике можно в конце.");
    }
    void start(int n){
        current=n;
        if(n==12||n==13)new Moments(this,n==12).step(0);
        else if(n==11)new Triples(this).open();
        else if(n==1||n==9)new Reflect(this).open(IDS[n]);
        else if(n>=5&&n<=8)new Scenes(this).open(IDS[n]);
        else new Practice(this).open(IDS[n]);

    }

    void finishExercise(){
        page("Как ты сейчас?",this::choose);
        String[] questions={"Стало ли тебе хоть немного легче? Можно ответить как есть.",
            "Что сейчас в теле и в мыслях? Дай себе немного времени.",
            "Удалось ли хоть немного выдохнуть? Любой ответ здесь уместен."};
        String question=questions[random.nextInt(questions.length)];
        text(question);say("Как ты сейчас? "+question);
        int[] end={-1};
        scale("Тревога сейчас · по желанию",-1,n->end[0]=n);
        if(initial>=0)text("Перед практикой было "+initial+" из 10.");
        for(String choice:new String[]{"Легче","Без изменений","Хуже","Трудно сказать"})
            soft(choice,()->result(choice,end[0]));
        soft("Пропустить и вернуться",this::home);
    }

    void result(String change,int after){
        page("Минута заботы",this::home);
        boolean worse=change.equals("Хуже")||(initial>=0&&after>initial);
        boolean better=change.equals("Легче")&&!worse;
        String line=worse?"Вижу, что тебе сейчас непросто. Давай остановимся. Вспомни человека, с которым тебе спокойно и безопасно. Если можешь, позвони или напиши ему.":
            better?"Можно немного отдохнуть. Заметь, что оказалось полезным именно тебе.":
            "Изменения могут быть едва заметны. Ты можешь отдохнуть или выбрать что-то другое.";
        card(line);say(line);
        if(worse){
            heading("Можно сказать так");
            card("«"+REQUEST+"»");
            button("Связаться с кем-то",this::contact);
            text("Если захочется ещё немного поддержки, сюда всегда можно вернуться. Можно и просто побыть рядом с близким человеком.");
        }
        if(!better)button("Попробовать другую практику",this::choose);
        soft("Отдохнуть и вернуться на главную",this::home);
        if(better)soft("Выбрать ещё одну практику",this::choose);
        if(initial>=0||after>=0)text("Тревога   "+(initial<0?"—":initial)+"  →  "+(after<0?"—":after)+"   из 10");
        if(!better||random.nextInt(3)==0)text("Если захочется, эту ситуацию можно обсудить на ближайшей встрече с психологом.");
        EditText note=input("Что хочется запомнить?");
        CheckBox mark=new CheckBox(this);mark.setText("Взять на встречу с психологом");mark.setTextColor(INK);add(mark,-2);
        Button save=button("Сохранить в дневник",()->{});
        save.setOnClickListener(v->{
            JSONObject data=entry("exercise",note.getText().toString().trim());
            try{
                data.put("before",initial).put("after",after).put("name",NAMES[current])
                    .put("change",change).put("meeting",mark.isChecked());
            }catch(JSONException e){throw new IllegalStateException(e);}
            record(data);if(!storageAvailable())return;mark.setEnabled(false);note.setEnabled(false);
            save.setEnabled(false);save.setText("Запись добавлена");
        });
        reminder();
    }

    private static final String REQUEST="Мне сейчас тяжело, и мне нужна поддержка. Можешь позвонить мне или немного побыть со мной?";
    private void contact(){
        new AlertDialog.Builder(this).setTitle("Кому ты доверяешь?")
            .setMessage("Выбери того, с кем тебе безопасно. Ты сможешь изменить текст и выбрать получателя. Приложение само ничего не отправит.")
            .setPositiveButton("Написать",(d,id)->{
                try{
                    startActivity(new Intent(Intent.ACTION_SENDTO,Uri.parse("smsto:")).putExtra("sms_body",REQUEST));
                }catch(ActivityNotFoundException e){toast("На этом устройстве нет приложения для SMS.");}
            })
            .setNeutralButton("Позвонить",(d,id)->dial(""))
            .setNegativeButton("Назад",null).show();
    }

    @Override void help(){
        page("Срочная помощь",this::home);
        card("Если сейчас есть опасность для тебя или другого человека, обратись в местную экстренную службу. По возможности перейди туда, где есть люди, и попроси кого-нибудь остаться рядом.");
        button("Открыть набор номера · 112",()->dial("112"));
        text("112 действует в России и ЕС. В других странах проверь местный номер экстренной помощи. Нажатие только откроет набор номера.");
        heading("Позвать близкого");
        text("Вспомни человека, с которым тебе спокойно и безопасно. Можно сказать так: «"+REQUEST+"»");
        soft("Написать или позвонить",this::contact);
        soft("К практикам",this::choose);
    }

    private void dial(String number){
        try{startActivity(new Intent(Intent.ACTION_DIAL,Uri.parse("tel:"+number)));}
        catch(ActivityNotFoundException e){toast("На этом устройстве нет приложения для звонков.");}
    }
}

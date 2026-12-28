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
        "Как хорошо, что ты есть.",
        "Ты молодец, что продолжаешь пробовать.",
        "Здорово, что в этом мире есть именно ты.",
        "Ты заслуживаешь добрых слов просто так.",
        "В тебе столько всего интересного. Даже то, что кажется тебе обычным, может кого-то восхищать.",
        "Пусть сегодня найдётся минутка для любимой песни.",
        "Мне нравится, что у меня есть свои маленькие странности.",
        "Тебе можно гордиться собой и за маленькие шаги.",
        "Пусть сегодня кто-нибудь улыбнётся тебе просто так.",
        "Хорошо, что у тебя свой взгляд на мир.",
        "Сегодня можно оставить время для того, что просто нравится.",
        "Иногда лучший план на вечер — тёплые носки и любимый фильм.",
        "Ты можешь быть собой. Этого уже достаточно.",
        "Пусть сегодня будет повод посмеяться от души.",
        "За твоими маленькими победами бывает столько труда. Спасибо тебе за него.",
        "Тебе идёт быть собой.",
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
    static final String[] IDS={"breath","ground","senses","body","move","colors","find","dog","garden","validate","joy","match3","needs","moment","digits"};
    static final String[] NAMES={"Подыши со мной","Заземление 5–4–3–2–1","Почувствовать опору",
        "Отпустить напряжение","Немного движения","Цвета на картинке","Найди меня","Щенок рядом",
        "Зимний сад","Мои чувства","Маленькие шаги","Три в ряд","От эмоции к потребности","Сделать момент чуть легче","Найди цифру"};
    static final String[] DETAILS={"Ровный счёт и раскрывающийся цветок","От пяти вещей вокруг до одного вкуса",
        "Тепло, свежесть, звуки и прикосновения","Мягкое расслабление мышц","Пять движений с показом",
        "Пять полей с фигурками. На каждом найди один цвет","Отыскать детали на пяти картинах","Погладить, покормить или поиграть",
        "Выбрать уход для каждого растения","Выбрать чувство и, если захочется, описать его своими словами","Сделать что-то для себя за 1–5 минут","Собрать девять рядов одинаковых персонажей","Понять, чего хочется и что может помочь","Выбрать посильное действие на сейчас","Пять раз найти цифру в сетке 9 × 9"};
    WallpaperSave pendingWallpaper;
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){
        if(WallpaperSave.result(this,requestCode,resultCode,data))return;
        super.onActivityResult(requestCode,resultCode,data);
    }

    void wallpaper(String phrase){
        Wallpaper.open(this,phrase,restorePoint());
    }

    final Praise praise = new Praise();
    final CompanionArt.Set art = new CompanionArt.Set(this);
    final Companions companions = new Companions(this);
    private final Random random=new Random();
    private int initial=-1;
    private String previous="";
    private String sessionId;

    @Override protected void onNewIntent(Intent intent){
        super.onNewIntent(intent);
        setIntent(intent);
    }

    @Override protected void onResume(){
        super.onResume();
        Journal.visit(this);
        Reminder.openIfRequested(this);
    }

    private void beginLog(int index){
        sessionId=java.util.UUID.randomUUID().toString();
        JSONObject item=entry("exercise","");
        try{
            item.put("session",sessionId).put("name",NAMES[index]).put("before",initial)
                .put("after",-1).put("change","").put("started",true);
            record(item);
        }catch(JSONException e){throw new IllegalStateException(e);}
    }

    // Save only a requested reflection. A note never ends the session or changes its score.
    boolean saveReflection(String step,String words){
        if(sessionId==null || words.trim().isEmpty() || !storageAvailable())return false;
        JSONArray all=entries();
        for(int i=all.length()-1;i>=0;i--){
            JSONObject item=all.optJSONObject(i);
            if(item==null || !sessionId.equals(item.optString("session")))continue;
            try{
                JSONObject notes=item.optJSONObject("reflections");
                if(notes==null)notes=new JSONObject();
                notes.put(step,words.trim());
                item.put("reflections",notes);
                replaceEntries(all);
                return storageAvailable();
            }catch(JSONException error){return false;}
        }
        return false;
    }

    // The automatic entry and an optional handwritten note belong to one practice.
    private void updateLog(int after,String change,String note,boolean meeting){
        JSONArray data=entries();
        for(int i=data.length()-1;i>=0;i--){
            JSONObject item=data.optJSONObject(i);
            if(item==null||sessionId==null||!sessionId.equals(item.optString("session")))continue;
            try{
                item.put("started",false).put("after",after).put("change",change);
                if(note!=null)item.put("note",note).put("meeting",meeting);
                replaceEntries(data);
            }catch(JSONException e){throw new IllegalStateException(e);}
            return;
        }
    }

    @Override public void onRequestPermissionsResult(int code,String[] p,int[] result) {
        super.onRequestPermissionsResult(code,p,result);
        if(Reminder.handles(code))Reminder.permission(this,code);
    }

    private JSONObject entry(String type,String note) {
        JSONObject item=new JSONObject();
        try {item.put("type",type);item.put("note",note);}
        catch(JSONException e){throw new IllegalStateException(e);}
        return item;
    }

    @Override void home(){
        if(companions.firstVisit()){
            companions.picker(true,null);
            return;
        }
        page("",null);
        companions.welcome();
        Button main=button("Мне сейчас плохо",this::choose);
        main.setTextSize(19);main.setMinHeight(dp(62));
        soft("Дневник состояния",()->new Journal(this).open());
        soft("Что мне помогало",()->new Journal(this).allOutcomes());
        reminder();
        companions.place(soft("Моё пространство   ›",this::space));
    }

    private void space(){
        page("Моё пространство",this::home);
        row("Кто рядом","Выбрать персонажа, его место и движения",()->companions.picker(false,this::space));
        row("Слова поддержки","Тёплые фразы, избранное и свои слова",()->new Journal(this).words());
        row("Копилка радости","Небольшие приятные моменты",()->new Journal(this).joy());
        row("На следующую встречу","Заметки для разговора с психологом",()->new Journal(this).therapy());
        row("Напоминания","Записи в дневнике и слова поддержки",()->Reminder.open(this));
        card("Это поддержка между встречами с психологом. Приложение не заменяет психотерапию или экстренную помощь.");
        soft("О приложении и личных данных",this::about);
    }

    private void about(){
        page(getString(R.string.app_name),this::home);
        heading("Между встречами");
        text("Здесь собраны упражнения на внимание и заботу о себе, в том числе навыки ДБТ. Ты можешь остановиться в любой момент. Если состояние ухудшается, свяжись с близким человеком или специалистом.");
        card("Здесь нет дежурного психолога. Помощник следует готовым подсказкам, не отслеживает самочувствие в фоне и не вызывает помощь.");
        heading("Только на этом устройстве");
        text("Дни посещений, названия начатых практик и выбранные оценки автоматически попадают в дневник. Ответы на вопросы внутри практик сохраняются только по твоему выбору. Записи зашифрованы с помощью Android Keystore. У приложения нет разрешения на интернет. Человек с доступом к разблокированному телефону сможет открыть дневник. Удаление приложения или его данных удалит записи.");
        text("Уведомления содержат только готовые фразы или приглашение сделать запись. Твои оценки и записи в них не показываются. Для голосовых подсказок нужен установленный русский голос Android с поддержкой работы без интернета.");
        soft("Удалить все записи и личные фразы",()->new AlertDialog.Builder(this)
            .setTitle("Очистить дневник?")
            .setMessage("История посещений и практик, записи, копилка, заметки и твои слова поддержки удалятся без возможности восстановления.")
            .setNegativeButton("Отмена",null).setPositiveButton("Удалить",(dialog,id)->{replaceEntries(new JSONArray());Journal.clearVisits(this);sessionId=null;home();}).show());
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
        wrap.setBackground(new OliveStroke());wrap.setPadding(dp(26),dp(22),dp(24),dp(13));add(wrap,-2);
        TextView quote=new TextView(this);quote.setText("«"+line+"»");quote.setTextSize(20);quote.setTextColor(0xfffffcf1);
        quote.setTypeface(Typeface.SERIF,Typeface.ITALIC);
        quote.setContentDescription(line+" Открыть как обои");
        quote.setFocusable(true);
        quote.setOnClickListener(v->wallpaper(line));
        wrap.addView(quote);
        Button keep=new Button(this);keep.setAllCaps(false);keep.setTextColor(Color.WHITE);keep.setTextSize(15);
        keep.setBackgroundColor(Color.TRANSPARENT);keep.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        keep.setPadding(0,0,0,0);keep.setText(saved.contains(line)?"♥  Мои слова":"♡  Сохранить");
        keep.setOnClickListener(v->{
            if(!saved.contains(line)){record(entry("word",line));if(!storageAvailable())return;saved.add(line);keep.setText("♥  Мои слова");}
            else new Journal(this).words();
        });
        keep.setMinHeight(dp(48));
        Button image=new Button(this);
        image.setBackgroundColor(Color.TRANSPARENT);image.setMinHeight(dp(48));image.setAllCaps(false);
        image.setText("Обои");image.setTextColor(Color.WHITE);image.setTextSize(15);
        image.setPadding(dp(4),0,dp(4),0);image.setMinWidth(dp(58));image.setMinimumWidth(dp(58));
        image.setOnClickListener(v->wallpaper(line));
        Button hide=new Button(this);
        hide.setText("Скрыть");hide.setTextSize(14);hide.setAllCaps(false);hide.setTextColor(Color.WHITE);
        hide.setBackgroundColor(Color.TRANSPARENT);hide.setOnClickListener(v->wrap.setVisibility(View.GONE));
        hide.setMinHeight(dp(48));hide.setPadding(0,0,0,0);hide.setMinWidth(dp(62));hide.setMinimumWidth(dp(62));
        LinearLayout actions=new LinearLayout(this);
        actions.addView(keep,new LinearLayout.LayoutParams(0,-2,1));actions.addView(image);actions.addView(hide);wrap.addView(actions);
    }

    void choose(){
        PracticeMenu.open(this,recommendation());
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

    // One header occupies one row whether the user chose a companion or not.
    void practicePage(String title,Runnable back,String scene){
        page(title,back);
        if(companions.current()==null)return;
        TextView heading=(TextView)box.getChildAt(0);
        box.removeViewAt(0);
        LinearLayout row=new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        heading.setTextSize(27);
        row.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
        Together buddy=new Together(this,scene);
        buddy.setTag("together-"+scene);
        row.addView(buddy,dp(88),dp(72));
        box.addView(row,0,new LinearLayout.LayoutParams(-1,-2));
    }

    private int companionOffset;
    int activityCompanion(){
        int chosen=companions.selected();
        return chosen<0 ? -1 : (chosen+companionOffset)%4;
    }

    void before(int n){
        companionOffset=n%4;
        initial=-1;
        if(n==0)page(NAMES[n],this::choose);
        else practicePage(NAMES[n],this::choose,"care");
        Guide.note(this,null,DETAILS[n]+". Можно остановиться в любой момент.");
        text("Насколько тебе сейчас тяжело? Если не хочется выбирать балл, можно сразу начать.");
        Button go=button("Начать без оценки",()->start(n));
        scale("0 — спокойно, 10 — очень тяжело",-1,value->{initial=value;go.setText("Начать");});
        text("Название практики и твои оценки сохранятся в дневнике на телефоне. Их можно удалить.");
    }
    void start(int n){
        companionOffset=n%4;
        beginLog(n);
        if(n==14)new Digits(this).open();
        else if(n==12||n==13)new Moments(this,n==12).step(0);
        else if(n==11)new Triples(this).open();
        else if(n==1||n==9)new Reflect(this).open(IDS[n]);
        else if(n==5)new Coloring(this).open();
        else if(n==6)new Gallery(this).open();
        else if(n==7||n==8)new Scenes(this).open(IDS[n]);
        else new Practice(this).open(IDS[n]);

    }

    // Let the last mark land. Navigating away (including a manual finish) cancels this outcome.
    void goalReached(String words, long delay){
        LinearLayout completed=box;
        completed.postDelayed(()->{
            if(box==completed && !isDestroyed() && !isFinishing() && completed.isAttachedToWindow())
                showFeedback(words,"Помогло ли упражнение? Как тебе сейчас?");
        },delay);
    }

    void finishExercise(){
        String[] questions={"Стало ли тебе хоть немного легче? Можно ответить как есть.",
            "Что сейчас в теле и в мыслях? Дай себе немного времени.",
            "Удалось ли хоть немного выдохнуть? Любой ответ здесь уместен."};
        showFeedback(praise.care(), questions[random.nextInt(questions.length)]);
    }

    void showFeedback(String kind,String question){
        showFeedback(kind,question,true);
    }

    void showFeedback(String kind,String question,boolean showCompanion){
        updateLog(-1,"",null,false);
        page("Как ты сейчас?",this::choose);
        companions.praise(kind,showCompanion);
        TextView ask=label(question,19);
        ask.setPadding(0,dp(6),0,dp(3));
        ask.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        say(kind+" Как ты сейчас? "+question);
        int[] end={-1};
        String[] choices={"Легче","Без изменений","Хуже","Трудно сказать"};
        android.content.res.Configuration config=getResources().getConfiguration();
        int columns=config.screenWidthDp>=360 && config.fontScale<=1.12f?2:1;
        LinearLayout row=null;
        for(int i=0;i<choices.length;i++){
            if(i%columns==0){
                row=new LinearLayout(this);
                row.setBaselineAligned(false);
                add(row,-2);
            }
            String choice=choices[i];
            Button answer=new Button(this);
            answer.setAllCaps(false);
            answer.setText(choice);
            answer.setTextColor(0xff233e29);
            answer.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
            answer.setTextSize(17);
            answer.setLetterSpacing(0);
            answer.setMinHeight(dp(56));
            answer.setPadding(dp(6),dp(10),dp(6),dp(10));
            answer.setBackground(new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(0x39446c44),
                shape(0xffe1f1d6,19,0xffafcba3),null));
            answer.setStateListAnimator(null);
            answer.setOnClickListener(v->result(choice,end[0]));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1);
            if(i%columns!=0)lp.leftMargin=dp(9);
            row.addView(answer,lp);
        }
        label("Если хочешь, перед ответом выбери балл.\n0 — спокойно, 10 — очень тяжело.",15);
        scale("Насколько тебе сейчас тяжело?",-1,n->{end[0]=n;updateLog(n,"",null,false);});
        if(initial>=0)text("Перед практикой было "+initial+" из 10.");
        soft("Пропустить и вернуться",this::home);
    }

    void result(String change,int after){
        updateLog(after,change,null,false);
        page("Минута заботы",this::home);
        boolean worse=change.equals("Хуже")||(initial>=0&&after>initial);
        boolean better=change.equals("Легче")&&!worse;
        String line=worse?"Вижу, что тебе сейчас непросто. Давай остановимся. Вспомни человека, с которым тебе спокойно и безопасно. Если можешь, позвони или напиши ему.":
            better?"Можно немного отдохнуть. Заметь, что оказалось полезным именно тебе.":
            "Изменения могут быть едва заметны. Ты можешь отдохнуть или выбрать что-то другое.";
        card(line).setBackground(shape(0xffe5f1d9,21,0xffb7d0ac));say(line);
        if(worse){
            heading("Можно сказать так");
            card("«"+REQUEST+"»");
            button("Связаться с кем-то",this::contact);
            text("Если захочется ещё немного поддержки, сюда всегда можно вернуться. Можно и просто побыть рядом с близким человеком.");
        }
        if(!better)button("Попробовать другую практику",this::choose);
        soft("Отдохнуть и вернуться на главную",this::home);
        if(better)soft("Выбрать ещё одну практику",this::choose);
        if(initial>=0||after>=0)text("Как тяжело было и стало   "+(initial<0?"—":initial)+"  →  "+(after<0?"—":after)+"   из 10");
        if(!better||random.nextInt(3)==0)text("Если захочется, эту ситуацию можно обсудить на ближайшей встрече с психологом.");
        if(storageAvailable())text("Практика и твой ответ уже в дневнике. Можно добавить пару слов для себя.");
        EditText note=input("Что хочется запомнить?");
        CheckBox mark=new CheckBox(this);mark.setText("Взять на встречу с психологом");mark.setTextColor(INK);add(mark,-2);
        Button save=button("Сохранить заметку",()->{});
        save.setOnClickListener(v->{
            updateLog(after,change,note.getText().toString().trim(),mark.isChecked());
            if(!storageAvailable())return;mark.setEnabled(false);note.setEnabled(false);
            save.setEnabled(false);save.setText("Заметка сохранена");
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

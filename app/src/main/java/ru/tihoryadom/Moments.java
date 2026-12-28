package ru.tihoryadom;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.widget.*;
import org.json.*;

final class Moments {
    private final MainActivity a;
    private final boolean needs;
    private final String[] answers={"","","",""};
    private final String[] prompts, tips;
    private final String title;
    private static final String[] THEMES={"Немного тишины","Тепло","Контакт с кем-то","Передышка"};
    private static final String[] THEME_CODES={"rest","tea","talk","rest"};
    private static final String CONTACT_QUESTION="Как хочется связаться с близким?";
    private static final String CONTACT_NOTE="Кнопки откроют черновик SMS или набор номера. Получателя выбираешь ты. Ничего не отправится автоматически, звонок тоже не начнётся.";
    private static final String REQUEST="Привет. Мне сейчас непросто. Можешь немного поговорить со мной?";

    private static final class Idea {
        final String label, code, tip;
        final String[] firstSteps;
        Idea(String label,String code,String tip,String... firstSteps){
            this.label=label;
            this.code=code;
            this.tip=tip;
            this.firstSteps=firstSteps;
        }
    }

    private static final Idea TALK=new Idea("Поговорить с близким","talk",
        "Вспомни человека, с которым тебе спокойно. Вот пример первых слов.\n\n«"+REQUEST+"»",
        "Подумать, к кому обратиться","Подобрать свои слова");
    private static final Idea TEA=new Idea("Приготовить чай","tea",
        "Можно начать с любимой чашки. Выбери чай, который тебе подходит.",
        "Взять чашку","Выбрать чай");
    private static final Idea REST=new Idea("Дать себе отдохнуть","rest",
        "Если удобно, присядь и дай спине опереться. Можно ненадолго отвести взгляд от экрана.",
        "Устроиться удобнее","Дать глазам отдохнуть");
    private static final Idea SONG=new Idea("Включить любимую песню","music",
        "Вспомни песню, которую приятно услышать. Если захочется, послушай хотя бы начало.",
        "Найти песню","Выбрать комфортную громкость");
    private static final Idea[][] BY_THEME={
        {
            new Idea("Убрать лишние звуки","rest",
                "Прислушайся. Какой один звук можно сделать тише?",
                "Убавить громкость","Ненадолго выключить звук уведомлений"),
            new Idea("Найти тихое место","rest",
                "Оглянись вокруг. Может быть, рядом есть свободная комната или тихий уголок?",
                "Выбрать место потише","Пересесть подальше от шума")
        },{
            TEA,
            new Idea("Укутаться в плед","hug",
                "Возьми плед или мягкую кофту. Попробуй укрыть плечи или согреть ноги.",
                "Взять плед","Накинуть кофту на плечи"),
            new Idea("Согреть руки","warm",
                "Можно слегка потереть ладони друг о друга или подержать их под тёплой водой.",
                "Потереть ладони","Включить тёплую воду")
        },{
            TALK,
            new Idea("Побыть рядом молча","care",
                "Если рядом есть кто-то близкий, можно спросить «Можно я просто посижу с тобой?»",
                "Подойти к близкому человеку","Предложить посидеть вместе")
        },{
            REST, SONG,
            new Idea("Отложить одно дело","write",
                "Подумай, что может немного подождать. Если хочется, запиши, когда к этому вернуться.",
                "Выбрать одно несрочное дело","Записать его на потом")
        }
    };
    private static final Idea[] ANY={TEA,SONG,REST,TALK};
    private static final String[][] SUPPORT={
        {"Мне можно побыть в тишине.","Я могу выбрать место, где мне спокойнее."},
        {"Я могу позаботиться о своём комфорте.","Маленькая забота о себе тоже важна."},
        {"Я могу попросить о поддержке.","Мне можно быть рядом и без долгих объяснений."},
        {"Мне можно сделать паузу.","Я могу отдохнуть, даже если остались дела."}
    };
    private static final String[] GENERAL={"Мне можно сделать паузу.","Одного шага достаточно.","Я могу попросить о помощи."};

    private static final String[] NEED={"Контакта","Отдыха","Ясности","Личного пространства"};
    private static final String CHECK_IN="Спасибо, что делишься этим. Можно остановиться здесь или прислушаться к себе.";
    private static final String CHECK_IN_SKIPPED="Можно оставить случившееся при себе. Здесь не нужно ничего объяснять.";
    private static final String TOGETHER="Если хочется, давай вместе подумаем, каким может быть следующий шаг.";
    private static final String REACH_OUT="Можешь немного побыть со мной на связи?";
    private static final String[] QUESTION={
        "С кем хочется побыть на связи?",
        "Какой отдых сейчас по силам?",
        "Что хочется прояснить?",
        "Как дать себе немного пространства?"
    };
    private static final String[] RESPONSE={
        "Можно написать человеку, с которым тебе спокойно. В черновике будет фраза «"+REACH_OUT+"»",
        "Можно дать себе передышку, даже если остались дела. Подойдёт и короткая пауза.",
        "Необязательно разбираться во всём сразу. Давай выберем один вопрос, ответ на который сейчас помог бы.",
        "Тебе можно побыть наедине с собой. Если хочется, обозначь, сколько времени тебе нужно."
    };
    private static final String[][] ACTIONS={
        {"Написать «"+REACH_OUT+"»","Предложить вместе выпить чаю","Спросить «Есть минутка созвониться? Мне хочется услышать твой голос»"},
        {"Прилечь на пять минут в тишине","Отложить одно несрочное дело","Устроиться поудобнее и дать глазам отдохнуть от экрана"},
        {"Разделить то, что точно известно, и мои предположения","Записать один вопрос, на который хочется получить ответ","Спросить «Помоги мне понять, что ты имеешь в виду»"},
        {"Сказать «Мне нужно немного времени для себя. Давай поговорим позже»","Перейти в тихое место, где можно побыть наедине","Отключить на время уведомления"}
    };
    private static final String[] OWN_ACTIONS={
        "Записать один маленький шаг, который мне по силам",
        "Попросить близкого помочь мне с одним делом",
        "Выделить пару минут на то, что мне сейчас важно"
    };
    private static final String[] PAUSE_ACTIONS={
        "Сделать пару глотков воды",
        "Устроиться удобнее и почувствовать опору под спиной",
        "Ненадолго отложить телефон и посмотреть в окно"
    };
    // Drafts stay in memory, separate for each need. Only the current answer can be saved.
    private final java.util.Map<String,String> drafts=new java.util.HashMap<>();
    private static String key(String answer){
        return answer.trim().toLowerCase(java.util.Locale.ROOT).replaceAll("\\s+"," ");
    }
    private static int match(String need){
        // Match only the whole phrase. Negation or several needs keep the open-ended route.
        String phrase=key(need).replace('ё','е').replaceAll("[.!?,…]+$","").trim()
            .replaceFirst("^(?:сейчас )?(?:мне )?(?:сейчас )?(?:не хватает|нужен|нужна|нужно|нужны|хочется|я хочу|хочу) (?:немного )?","");
        return switch(phrase){
            case "контакт","контакта","общения","общение","поддержки","поддержка","поговорить","пообщаться" -> 0;
            case "отдых","отдыха","передышки","передышка","отдохнуть","передохнуть","пауза","паузы" -> 1;
            case "ясность","ясности","понимания","понимание","определенности","определенность" -> 2;
            case "личное пространство","личного пространства","уединения","уединение",
                "побыть наедине","побыть наедине с собой","побыть одному","побыть одной" -> 3;
            default -> -1;
        };
    }

    Moments(MainActivity activity,boolean explore){
        a=activity;
        needs=explore;
        title=needs?"От эмоции к потребности":"Сделать момент чуть легче";
        prompts=needs?new String[]{
            "Что произошло?","Что ты чувствуешь?","Чего сейчас не хватает?","Что можно сделать для себя?"}
            :new String[]{"Что сделает эту минуту немного легче?","Что хочется попробовать?",
            "С какого маленького шага начнёшь?","Какие слова сейчас поддержат?"};
        tips=needs?new String[]{
            "Если хочется, опиши событие в нескольких словах. Можно пока не искать объяснений.",
            "Попробуй заметить чувство или ощущение в теле. Можно ответить мысленно или пропустить этот шаг.",
            "Выбери то, что сейчас ближе. Можно написать свой вариант или пропустить этот шаг.",
            "Можно пока не искать точного ответа. Если хочется, попробуй что-нибудь простое для своего комфорта."}
            :new String[]{
            "Вспомни, что обычно делает трудный момент чуть более переносимым. Подойдёт даже небольшая перемена.",
            "Выбери одно простое действие, которое доступно сейчас. Можешь предложить своё.",
            "Сосредоточься только на ближайшем безопасном действии. Можно сделать его прямо сейчас, а потом вернуться сюда.",
            "Попробуй сказать себе что-нибудь доброе. Можно произнести про себя одну из фраз ниже."};
    }

    private int theme(){
        return switch(key(answers[0])){
            case "тишина","тишины","немного тишины" -> 0;
            case "тепло","тепла" -> 1;
            case "контакт с кем-то","контакт","общение","общения" -> 2;
            case "передышка","передышки","отдых","отдыха" -> 3;
            default -> -1;
        };
    }

    private static Idea[] ideas(int theme){
        return theme<0 ? ANY : BY_THEME[theme];
    }

    private Idea chosenIdea(int theme){
        String choice=key(answers[1]);
        for(Idea idea:ideas(theme))if(key(idea.label).equals(choice))return idea;
        return null;
    }

    private String[] options(int n,int branch,int theme,Idea selected){
        if(needs){
            if(n==2)return NEED;
            if(n!=3)return new String[0];
            if(branch>=0)return ACTIONS[branch];
            return answers[2].isEmpty() ? PAUSE_ACTIONS : OWN_ACTIONS;
        }
        if(n==0)return THEMES;
        if(n==1){
            Idea[] choices=ideas(theme);
            String[] labels=new String[choices.length];
            for(int i=0;i<choices.length;i++)labels[i]=choices[i].label;
            return labels;
        }
        if(n==2)return selected==null ? new String[0] : selected.firstSteps;
        if(theme>=0)return SUPPORT[theme];
        if(selected==TALK)return SUPPORT[2];
        if(selected==TEA)return SUPPORT[1];
        if(selected==REST || selected==SONG)return SUPPORT[3];
        return GENERAL;
    }

    private String activityCode(int n,int branch,int theme,Idea selected){
        if(needs){
            if(n==3 && branch==0)return "talk";
            if(n==3 && branch==1)return "rest";
            return branch==3 ? "rest" : n==1 || n==2 ? "care" : "write";
        }
        if(selected!=null)return selected.code;
        return theme<0 ? "care" : THEME_CODES[theme];
    }

    // Keep the text for each route through the questions without putting drafts in the journal.
    private String draftKey(int n){
        if(needs)return n==3 ? key(answers[2]) : null;
        if(n==0)return null;
        StringBuilder route=new StringBuilder("step").append(n);
        for(int i=0;i<n;i++){
            String part=key(answers[i]);
            route.append('/').append(part.length()).append(':').append(part);
        }
        return route.toString();
    }

    static void contact(MainActivity a,boolean message,String request){
        Intent intent=message
            ? new Intent(Intent.ACTION_SENDTO,Uri.parse("smsto:")).putExtra("sms_body",request)
            : new Intent(Intent.ACTION_DIAL,Uri.parse("tel:"));
        try{
            a.startActivity(intent);
        }catch(ActivityNotFoundException | SecurityException unavailable){
            a.toast(message ? "Не удалось открыть приложение для SMS." : "Не удалось открыть набор номера.");
        }
    }

    void step(int n){
        int branch=needs && n==3 ? match(answers[2]) : -1;
        int theme=!needs && n>0 ? theme() : -1;
        Idea selected=!needs && n>=2 ? chosenIdea(theme) : null;
        String draft=draftKey(n);
        if(draft!=null)answers[n]=drafts.getOrDefault(draft,"");
        a.page(title,()->{if(n==0)a.choose();else step(n-1);});
        TextView tag=a.label("Шаг "+(n+1)+" из 4",15);
        tag.setTextColor(QuietActivity.MOSS);
        tag.setTypeface(Typeface.DEFAULT_BOLD);
        boolean talk=n==2 && selected==TALK;
        String question=talk ? CONTACT_QUESTION : branch<0 ? prompts[n] : QUESTION[branch];
        String tip=n==2 && selected!=null ? selected.tip : branch<0 ? tips[n] : RESPONSE[branch];
        String support=null;
        if(needs){
            if(n==1)support=answers[0].isEmpty() ? CHECK_IN_SKIPPED : CHECK_IN;
            if(n==2)support=TOGETHER;
            if(n==3 && branch<0 && !answers[2].isEmpty())
                tip="Можно опереться на свои слова. Какой небольшой шаг поможет тебе приблизиться к тому, чего хочется?";
        }
        String request=talk ? REQUEST : branch==0 ? REACH_OUT : null;
        String[] ideas=options(n,branch,theme,selected);
        String example=needs && n==3 && branch!=0
            ? " Например, можно "+ideas[0].toLowerCase(java.util.Locale.ROOT)+"." : "";
        String spoken=question+" "+(support==null ? "" : support+" ")+tip+example+(request!=null ? " "+CONTACT_NOTE : "");
        TextView guidance=support==null ? Guide.note(a,question,tip) : Guide.note(a,question,support,tip);
        guidance.setTag("guided-response");
        Together scene=new Together(a,activityCode(n,branch,theme,selected));
        if(a.companions.current()!=null){
            scene.guest(((needs?0:3)+n)%4);
            scene.setTag("moment-companion");
            a.add(scene,137);
        }
        if(n>0&&!answers[n-1].isEmpty())a.text("Твой ответ · "+answers[n-1]);
        if(request!=null){
            a.text(CONTACT_NOTE);
            Guide.rail(a,a.soft("Написать сообщение",()->contact(a,true,request)),
                a.soft("Позвонить",()->contact(a,false,request)));
        }
        EditText answer=a.input("Можно записать или ответить мысленно");
        answer.setTag("moment-draft");
        answer.setText(answers[n]);
        answer.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){
                answers[n]=s.toString().trim();
                if(draft!=null)drafts.put(draft,answers[n]);
            }
            public void afterTextChanged(android.text.Editable e){}
        });
        Button[] suggestions=new Button[ideas.length];
        for(int i=0;i<ideas.length;i++){
            String idea=ideas[i];
            suggestions[i]=a.soft(idea,()->{
            answer.setText(idea);answer.setSelection(idea.length());
            if(needs && n==2){step(3);return;}
            if(n==3)a.say(idea);
            });
        }
        Runnable paintChoice=()->{
            String pose=activityCode(n,branch,theme,selected);
            if(!needs && n==0 && theme()>=0)pose=THEME_CODES[theme()];
            if(!needs && n==1 && chosenIdea(theme)!=null)pose=chosenIdea(theme).code;
            if(needs && n==3){
                int pick=java.util.Arrays.asList(ideas).indexOf(answers[n]);
                if(branch==0 && pick==1)pose="tea";
                if(branch==2 && pick==2)pose="talk";
                if(branch==3 && pick==0)pose="talk";
            }
            scene.act(pose);
            for(int i=0;i<suggestions.length;i++){
                boolean chosen=ideas[i].equals(answers[n]);
                Button b=suggestions[i];
                b.setSelected(chosen);
                b.setBackground(new android.graphics.drawable.RippleDrawable(
                    android.content.res.ColorStateList.valueOf(0x35668344),
                    a.shape(chosen?0xffd5eacb:0xfff9f4e8,19,chosen?0xff69834c:0xffede5cc),null));
                b.setTextColor(chosen?0xff213e26:QuietActivity.INK);
            }
        };
        paintChoice.run();
        answer.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){ paintChoice.run(); }
            public void afterTextChanged(android.text.Editable e){}
        });
        if(needs && n==3)a.soft("Вернуться к выбору потребности",()->step(2));
        Button repeat=a.soft("Повторить подсказку",()->a.say(spoken));
        if(n<3){
            Button next=a.button("Дальше",()->step(n+1));
            Button skip=a.soft("Пропустить шаг",()->{answers[n]="";step(n+1);});
            Guide.rail(a,next,skip,repeat,a.soft("Закончить сейчас",a::finishExercise));
        }else{
            Button save=a.soft("Сохранить для встречи и завершить",this::keep);
            Guide.rail(a,a.button("Как я сейчас?",a::finishExercise),repeat,save);
            a.label("Сохранить — добавить ответы в заметки для психолога и завершить.",14);
        }
        a.say(spoken);
    }

    private void keep(){
        StringBuilder note=new StringBuilder(title);
        int branch=needs ? match(answers[2]) : -1;
        boolean talk=!needs && chosenIdea(theme())==TALK;
        for(int i=0;i<4;i++)if(!answers[i].isEmpty()){
            String question=i==3 && branch>=0 ? QUESTION[branch] : talk && i==2 ? CONTACT_QUESTION : prompts[i];
            note.append("\n\n").append(question).append("\n").append(answers[i]);
        }
        if(note.length()==title.length()){
            a.toast("Для записи нужно хотя бы одно слово. Можно закончить без записи.");return;
        }
        try{a.record(new JSONObject().put("type","therapy").put("note",note.toString()));}
        catch(JSONException e){throw new IllegalStateException(e);}
        if(a.storageAvailable())a.finishExercise();
    }
}

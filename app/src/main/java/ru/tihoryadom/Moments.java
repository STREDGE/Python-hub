package ru.tihoryadom;

import android.graphics.Typeface;
import android.widget.*;
import org.json.*;

final class Moments {
    private final MainActivity a;
    private final boolean needs;
    private final String[] answers={"","","",""};
    private final String[] prompts, tips;
    private final String title;
    private static final String[][] CHOICES={
        {"Немного тишины","Тепло","Контакт с кем-то","Передышка"},
        {"Приготовить чай","Включить любимую песню","Дать себе отдохнуть","Поговорить с близким"},
        {"Взять чашку","Найти песню","Устроиться удобнее","Написать пару слов"},
        {"Мне можно сделать паузу.","Одного шага достаточно.","Я могу попросить о помощи."}
    };

    private static final String[] NEED={"Контакта","Отдыха","Ясности","Личного пространства"};
    private static final String[] QUESTION={
        "С кем хочется побыть на связи?",
        "Какой отдых сейчас по силам?",
        "Что хочется прояснить?",
        "Как дать себе немного пространства?"
    };
    private static final String[] RESPONSE={
        "Иногда хочется, чтобы кто-то просто побыл рядом. Можно начать с пары слов человеку, с которым тебе спокойно.",
        "Бывает, что сил остаётся совсем мало. Ты можешь дать себе передышку, даже если на сегодня ещё остались дела.",
        "Когда многое непонятно, с этим правда бывает непросто. От неопределённости бывает грустно. Давай попробуем прояснить хотя бы одну вещь.",
        "Даже рядом с самыми близкими можно нуждаться в тишине и времени наедине с собой. Это нормально."
    };
    private static final String[][] ACTIONS={
        {"Написать «Можешь немного побыть со мной на связи?»","Предложить вместе выпить чаю","Спросить «Есть минутка созвониться? Мне хочется услышать твой голос»"},
        {"Прилечь на пять минут в тишине","Отложить одно несрочное дело","Устроиться поудобнее и дать глазам отдохнуть от экрана"},
        {"Разделить то, что точно известно, и мои предположения","Записать один вопрос, на который хочется получить ответ","Спросить «Помоги мне понять, что ты имеешь в виду»"},
        {"Сказать «Мне нужно немного времени для себя. Давай поговорим позже»","Перейти в тихое место, где можно побыть наедине","Отключить на время уведомления"}
    };
    // Drafts stay in memory, separate for each need. Only the current answer can be saved.
    private final java.util.Map<String,String> drafts=new java.util.HashMap<>();
    private static String key(String answer){
        return answer.trim().toLowerCase(java.util.Locale.ROOT).replaceAll("\\s+"," ");
    }
    private static int match(String need){
        return switch(key(need)){
            case "контакт","контакта","общения","общение","поддержки" -> 0;
            case "отдых","отдыха","передышки","передышка" -> 1;
            case "ясность","ясности","понимания","определённости","определенности" -> 2;
            case "личное пространство","личного пространства","уединения","уединение" -> 3;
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
            "Попробуй назвать эмоцию. Обрати внимание на тело. Может быть, сжались плечи или стало жарко?",
            "Выбери то, что сейчас ближе. Если пока трудно понять, можно ответить своими словами или пропустить этот шаг.",
            "Необязательно сразу находить ответ. Подумай, какое маленькое и безопасное действие могло бы сейчас помочь. Можно вернуться к этому позже."}
            :new String[]{
            "Вспомни, что обычно делает трудный момент чуть более переносимым. Подойдёт даже небольшая перемена.",
            "Выбери одно простое действие, которое доступно сейчас. Можешь предложить своё.",
            "Сосредоточься только на ближайшем безопасном действии. Можно сделать его прямо сейчас, а потом вернуться сюда.",
            "Попробуй сказать себе что-нибудь доброе. Можно произнести про себя одну из фраз ниже."};
    }

    void step(int n){
        a.page(title,()->{if(n==0)a.choose();else step(n-1);});
        TextView tag=a.label("Шаг "+(n+1)+" из 4",15);
        tag.setTextColor(QuietActivity.MOSS);
        tag.setTypeface(Typeface.DEFAULT_BOLD);
        int branch=needs && n==3 ? match(answers[2]) : -1;
        if(needs && n==3)answers[3]=drafts.getOrDefault(key(answers[2]),"");
        String question=branch<0 ? prompts[n] : QUESTION[branch];
        String tip=branch<0 ? tips[n] : RESPONSE[branch];
        String spoken=branch<0 ? question+" "+tip : tip+" "+question+" Например, можно "+ACTIONS[branch][0].toLowerCase(java.util.Locale.ROOT)+".";
        a.heading(question);
        a.card(tip).setTag("guided-response");
        if(n>0&&!answers[n-1].isEmpty())a.text("Твой ответ · "+answers[n-1]);
        EditText answer=a.input("Можно записать или ответить мысленно");
        answer.setText(answers[n]);
        answer.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){
                answers[n]=s.toString().trim();
                if(needs && n==3)drafts.put(key(answers[2]),answers[n]);
            }
            public void afterTextChanged(android.text.Editable e){}
        });
        String[] options=needs ? (n==2 ? NEED : branch>=0 ? ACTIONS[branch] : new String[0]) : CHOICES[n];
        for(String idea:options)a.soft(idea,()->{
            answer.setText(idea);answer.setSelection(idea.length());
            if(needs && n==2){step(3);return;}
            if(n==3)a.say(idea);
        });
        if(n<3){
            a.button("Дальше",()->step(n+1));
            a.soft("Пропустить шаг",()->{answers[n]="";step(n+1);});
        }else{
            a.button("Как я сейчас?",a::finishExercise);
            a.soft("Сохранить для встречи и завершить",this::keep);
        }
        a.soft("Повторить подсказку",()->a.say(spoken));
        a.soft("Закончить сейчас",a::finishExercise);
        a.say(spoken);
    }

    private void keep(){
        StringBuilder note=new StringBuilder(title);
        int branch=needs ? match(answers[2]) : -1;
        for(int i=0;i<4;i++)if(!answers[i].isEmpty())
            note.append("\n\n").append(i==3 && branch>=0 ? QUESTION[branch] : prompts[i]).append("\n").append(answers[i]);
        if(note.length()==title.length()){
            a.toast("Для записи нужно хотя бы одно слово. Можно закончить без записи.");return;
        }
        try{a.record(new JSONObject().put("type","therapy").put("note",note.toString()));}
        catch(JSONException e){throw new IllegalStateException(e);}
        if(a.storageAvailable())a.finishExercise();
    }
}

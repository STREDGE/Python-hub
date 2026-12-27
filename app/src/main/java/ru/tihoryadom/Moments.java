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

    Moments(MainActivity activity,boolean explore){
        a=activity;
        needs=explore;
        title=needs?"От эмоции к потребности":"IMPROVE";
        prompts=needs?new String[]{
            "Что произошло?","Что ты чувствуешь?","Чего сейчас не хватает?","Что можно сделать для себя?"}
            :new String[]{"Что сделает эту минуту немного легче?","Что хочется попробовать?",
            "С какого маленького шага начнёшь?","Какие слова сейчас поддержат?"};
        tips=needs?new String[]{
            "Если хочется, опиши событие в нескольких словах. Можно пока не искать объяснений.",
            "Попробуй назвать эмоцию. Обрати внимание на тело. Может быть, сжались плечи или стало жарко?",
            "За одиночеством иногда стоит желание быть рядом с кем-то, за злостью — желание обозначить границу. У тебя может быть иначе.",
            "Выбери посильный и безопасный шаг. Можно попросить о разговоре, сказать «мне нужна пауза» или просто немного отдохнуть."}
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
        if(n==0&&!needs)a.text("Как облегчить этот момент");
        a.heading(prompts[n]);
        a.card(tips[n]);
        if(n>0&&!answers[n-1].isEmpty())a.text("Твой ответ · "+answers[n-1]);
        EditText answer=a.input("Можно записать или ответить мысленно");
        answer.setText(answers[n]);
        answer.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){answers[n]=s.toString().trim();}
            public void afterTextChanged(android.text.Editable e){}
        });
        String[] options=needs?(n==2?new String[]{"Контакта","Отдыха","Ясности","Личного пространства"}:new String[0]):CHOICES[n];
        for(String idea:options)a.soft(idea,()->{
            answer.setText(idea);answer.setSelection(idea.length());
            if(!needs&&n==3)a.say(idea);
        });
        if(n<3){
            a.button("Дальше",()->step(n+1));
            a.soft("Пропустить шаг",()->{answers[n]="";step(n+1);});
        }else{
            a.button("Как я сейчас?",a::finishExercise);
            a.soft("Сохранить для встречи и завершить",this::keep);
        }
        a.soft("Повторить подсказку",()->a.say(prompts[n]+" "+tips[n]));
        a.soft("Закончить сейчас",a::finishExercise);
        a.say(prompts[n]+" "+tips[n]);
    }

    private void keep(){
        StringBuilder note=new StringBuilder(title);
        for(int i=0;i<4;i++)if(!answers[i].isEmpty())
            note.append("\n\n").append(prompts[i]).append("\n").append(answers[i]);
        if(note.length()==title.length()){
            a.toast("Для записи нужно хотя бы одно слово. Можно закончить без записи.");return;
        }
        try{a.record(new JSONObject().put("type","therapy").put("note",note.toString()));}
        catch(JSONException e){throw new IllegalStateException(e);}
        if(a.storageAvailable())a.finishExercise();
    }
}

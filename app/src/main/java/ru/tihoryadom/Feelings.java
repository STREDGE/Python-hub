package ru.tihoryadom;

import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.RippleDrawable;
import android.view.View;
import android.widget.*;
import org.json.JSONException;
import org.json.JSONObject;

/** A voluntary description. Only an explicit save writes these words to a therapy note. */
final class Feelings {
    private static final String[] NAMES={"Гнев","Стыд","Грусть","Страх","Радость","Вина"};
    private static final int[] TINT={0xffefd2cf,0xffefd6bd,0xffd0e3ef,0xffddd7eb,0xfff3e4a9};
    private static final int[] INK={0xff813c3d,0xff733e25,0xff275675,0xff58496c,0xff674f19};
    private static final String[][] QUESTIONS={
        {"Что именно вызвало гнев?","Что важное для тебя оказалось затронуто?","Как можно безопасно выразить гнев или обозначить свою границу?"},
        {"В какой момент тебе стало стыдно?","Как ты смотришь на себя в этот момент?","Какие слова поддержки хочется услышать без осуждения?"},
        {"С чем для тебя связана грусть?","По кому или по чему ты скучаешь, если это про тебя?","Что могло бы сейчас дать немного утешения?"},
        {"Что именно сейчас пугает?","Что могло бы дать тебе чуть больше чувства безопасности?","К кому можно обратиться, если понадобится поддержка?"},
        {"Что сейчас радует тебя?","Как ты ощущаешь радость в теле?","Что из этого момента хочется запомнить или с кем-то разделить?"},
        {"С чем связано чувство вины?","Что зависело от тебя, а что было вне твоей власти?","Если хочется что-то исправить, какой небольшой шаг возможен?"}
    };
    private final MainActivity a;
    private final String[] detail={"","","","","",""};
    private final String[][] drafts=new String[6][3];

    Feelings(MainActivity a){this.a=a;}

    void open(){
        a.practicePage("Мои чувства",a::choose,"care");
        Guide.note(a,"Что ты сейчас чувствуешь?","Можно выбрать то, что ближе всего, а потом уточнить своими словами.");
        for(int i=0;i<5;i++){
            int index=i;
            Button b=a.soft(NAMES[i],()->refine(index));
            b.setTag("feeling-"+i);
            b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x20503e30),a.shape(TINT[i],18,0x23594734),null));
            b.setTextColor(INK[i]);
            b.setTextSize(21);
            b.setTypeface(Typeface.SERIF);
        }
        a.soft("Пока не знаю",()->refine(-1));
        a.soft("Завершить без записи",a::finishExercise);
    }

    private EditText field(String label,String hint,String value,java.util.function.Consumer<String> update){
        TextView title=a.text(label);
        EditText edit=a.input(hint);
        edit.setId(View.generateViewId());
        edit.setSaveEnabled(false);
        edit.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        title.setLabelFor(edit.getId());
        edit.setText(value);
        edit.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){update.accept(s.toString());}
            public void afterTextChanged(android.text.Editable e){}
        });
        return edit;
    }

    private String other="";
    private void refine(int choice){
        a.practicePage(choice<0?"Пока не знаю":NAMES[choice],this::open,"write");
        Guide.note(a,null,choice<0?"Можно пока не называть чувство":"Хочешь описать точнее?");
        EditText words=field("Что замечаешь прямо сейчас?","Свои слова, если хочется",choice<0?other:detail[choice],
            value->{if(choice<0)other=value;else detail[choice]=value;});
        words.setTag("feeling-detail");
        if(choice==1)a.soft("Мне ближе чувство вины",()->refine(5));
        if(choice<0){
            a.text("Можно заметить одно ощущение в теле или просто сделать паузу.");
            a.soft("Сохранить для психолога",()->{
                if(other.trim().isEmpty()){words.setError("Напиши пару слов или заверши без записи");return;}
                save(other.trim());
            });
        }
        Button back=a.soft("Выбрать другое чувство",this::open);
        Button finish=a.soft("Завершить без записи",a::finishExercise);
        if(choice<0)Guide.rail(a,back,finish);
        else{
            Guide.rail(a,a.button("К вопросам",()->questions(choice)),back,finish);
            a.say("Если хочется, опиши чувство своими словами. Можно сразу перейти к вопросам.");
        }
    }

    private void questions(int choice){
        a.practicePage(NAMES[choice],()->refine(choice),"care");
        String extra=detail[choice].trim();
        if(!extra.isEmpty())a.card(extra);
        Guide.note(a,null,"Можно ответить мысленно или записать то, чем хочется поделиться.");
        for(int i=0;i<QUESTIONS[choice].length;i++){
            int row=i;
            field(QUESTIONS[choice][i],"По желанию",drafts[choice][i],s->drafts[choice][row]=s)
                .setTag("feeling-question-"+i);
        }
        Button finish=a.button("Завершить без записи",a::finishExercise);
        Button save=a.soft("Сохранить для психолога",()->{
            StringBuilder note=new StringBuilder(NAMES[choice]);
            if(!extra.isEmpty())note.append("\n").append(extra);
            for(int i=0;i<drafts[choice].length;i++){
                String answer=drafts[choice][i];
                if(answer!=null && !answer.trim().isEmpty())
                    note.append("\n\n").append(QUESTIONS[choice][i]).append("\n").append(answer.trim());
            }
            save(note.toString());
        });
        a.text("Заметка останется на телефоне. Приложение никому её не отправляет.");
        Guide.rail(a,a.soft("Выбрать другое чувство",this::open),save,finish);
        a.say(QUESTIONS[choice][0]);
    }

    private void save(String body){
        try{
            a.record(new JSONObject().put("type","therapy").put("note","Мои чувства\n\n"+body));
            if(a.storageAvailable())a.finishExercise();
        }catch(JSONException error){a.toast("Не удалось сохранить заметку.");}
    }
}

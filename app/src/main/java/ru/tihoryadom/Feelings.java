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
    private static final class Support {
        final String words, action, scene, start, next, message;
        Support(String words,String action,String scene,String start,String next,String message){
            this.words=words;this.action=action;this.scene=scene;
            this.start=start;this.next=next;this.message=message;
        }
    }

    private static final Support[] HELP={
        new Support("Злиться можно. У тебя есть время решить, как поступить.",
            "Взять паузу","rest","Если можешь, отложи ответ на несколько минут. Почувствуй, на что опираются руки.",
            "Что сейчас важно защитить? Можно обдумать ответ чуть позже.",
            "Мне нужно немного времени. Можешь выслушать меня без советов?"),
        new Support("Тебе можно относиться к себе бережно, даже когда стыдно.",
            "Подобрать добрые слова","care","Представь, что близкий человек рассказал тебе о похожей ситуации.",
            "Какие слова поддержки хочется сказать? Попробуй сказать их и себе.",
            "Мне непросто об этом говорить. Можешь просто выслушать меня?"),
        new Support("Можно погрустить столько, сколько тебе нужно. Необязательно сейчас себя подбадривать.",
            "Устроиться уютнее","hug","Найди удобную опору для спины. Если хочется тепла, накинь плед или обними себя.",
            "Побудь так немного. Можно ничего не менять.",
            "Мне грустно. Можешь немного побыть со мной, даже просто помолчать?"),
        new Support("Когда страшно, можно попросить кого-то побыть рядом. Тебе не нужно справляться со всем в одиночку.",
            "Почувствовать опору","support","Если здесь безопасно, почувствуй пол под ногами или опору под спиной.",
            "Оглянись и найди один знакомый предмет. Заметь его форму и цвет.",
            "Мне сейчас страшно. Побудешь немного со мной рядом или на связи?"),
        new Support("Как хорошо, что есть место для радости. Можно просто побыть в этом моменте.",
            "Запомнить этот момент","look","Заметь одну деталь, к которой захочется вернуться. Это может быть звук, цвет или чьи-то слова.",
            "Если хочется, придумай этому моменту короткое название.",
            "Хочется поделиться с тобой чем-то радостным. Есть минутка?"),
        new Support("С чувством вины бывает непросто. Можно бережно разобраться в том, что зависело от тебя.",
            "Разобраться в ситуации","write","Назови про себя одну вещь, на которую можно было повлиять, и одну, которая была вне твоей власти.",
            "Если хочется что-то исправить, какой маленький шаг тебе сейчас по силам?",
            "Мне важно обдумать одну ситуацию. Можешь выслушать меня?"),
        new Support("Необязательно сразу находить слова. Можно дать себе немного времени.",
            "Заметить одно ощущение","fabric","Почувствуй ткань одежды или поверхность под ладонью.",
            "Что ты замечаешь? Можно просто побыть с этим ощущением.",
            "Пока трудно объяснить, что со мной происходит. Побудешь со мной немного?")
    };
    private final MainActivity a;
    private final String[] detail={"","","","","",""};
    private final String[][] drafts=new String[6][3];
    private final java.util.Map<String,String> thoughts=new java.util.HashMap<>();
    private final java.util.Map<String,String> saved=new java.util.HashMap<>();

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
    private void expression(String scene,int choice){
        Together buddy=a.box.findViewWithTag("together-"+scene);
        if(buddy!=null)buddy.feeling(choice);
    }
    private void refine(int choice){
        a.practicePage(choice<0?"Пока не знаю":NAMES[choice],this::open,"write");
        expression("write",choice);
        Guide.note(a,null,choice<0?"Можно пока не называть чувство":"Хочешь описать точнее?");
        EditText words=field("Что замечаешь прямо сейчас?","Свои слова, если хочется",choice<0?other:detail[choice],
            value->{if(choice<0)other=value;else detail[choice]=value;});
        words.setTag("feeling-detail");
        if(choice==1)a.soft("Мне ближе чувство вины",()->refine(5));
        Guide.rail(a,a.button("Дальше",()->support(choice)),
                a.soft("Выбрать другое чувство",this::open),
                a.soft("Завершить без записи",a::finishExercise));
        a.say("Если хочется, опиши чувство своими словами. Нажми «Дальше», чтобы выбрать поддержку.");
    }

    private void support(int choice){
        Support help=HELP[choice<0?6:choice];
        String title=choice<0?"Пока не знаю":NAMES[choice];
        a.page(title,()->refine(choice));
        Guide.note(a,"Минутка для себя",help.words).setTag("feeling-support");
        if(a.companions.current()!=null){
            Together buddy=new Together(a,"care");
            buddy.guest((choice+5)%4);
            buddy.feeling(choice);
            a.add(buddy,126);
        }
        a.text("Что тебе сейчас ближе?");
        a.button(help.action,()->act(choice,help,false)).setTag("feeling-action");
        String talk=choice==4?"Поделиться радостью":choice==2 || choice==3 || choice<0
                ?"Попросить побыть рядом":"Поговорить с близким";
        a.soft(talk,()->act(choice,help,true)).setTag("feeling-contact");
        Button reflect;
        if(choice>=0)reflect=a.soft("К вопросам",()->questions(choice));
        else reflect=a.soft("К описанию",()->refine(choice));
        if(choice<0 && !other.trim().isEmpty())a.soft("Сохранить для психолога",()->save(other.trim()));
        Guide.rail(a,reflect,a.soft("Выбрать другое чувство",this::open),
                a.soft("Завершить без записи",a::finishExercise));
        a.say(help.words+" Что тебе сейчас ближе? "+help.action+" или "+talk.toLowerCase(java.util.Locale.ROOT)+"?");
    }

    private void act(int choice,Support help,boolean talk){
        a.practicePage(choice<0?"Пока не знаю":NAMES[choice],()->support(choice),talk?"talk":help.scene);
        Together buddy=a.box.findViewWithTag("together-"+(talk?"talk":help.scene));
        if(buddy!=null){buddy.guest(!talk && choice==3 ? 0 : (choice+6)%4);buddy.feeling(choice);}
        if(talk){
            String start="Выбери человека, с которым тебе спокойно. Можно начать с таких слов.";
            Guide.note(a,"Слова для разговора",start,"«"+help.message+"»");
            Guide.rail(a,a.soft("Написать сообщение",()->Moments.contact(a,true,help.message)),
                    a.soft("Позвонить",()->Moments.contact(a,false,help.message)));
            a.text("Откроется черновик SMS или набор номера. Получателя выбираешь ты. Ничего не отправится автоматически.");
            a.say(start+" "+help.message);
        }else{
            Guide.note(a,help.action,help.start,help.next);
            a.say(help.start+" "+help.next);
        }
        if(choice==0 && !talk)
            a.text("Пауза даёт время заметить, что для тебя важно, и выбрать, как об этом сказать.");
        String key=(choice<0?"Пока не знаю":NAMES[choice])+" · "+(talk?"Слова для разговора":help.action);
        reflection(key);
        Guide.rail(a,a.soft("К поддержке",()->support(choice)),a.button("Как я сейчас?",a::finishExercise));
    }

    private void reflection(String key){
        EditText edit=field("Что важно запомнить?","Моя заметка, если хочется",thoughts.getOrDefault(key,""),
                words->thoughts.put(key,words));
        edit.setTag("feeling-reflection");
        Button keep=a.soft("Сохранить в дневник",()->{});
        keep.setTag("keep-reflection");
        Runnable refresh=()->{
            String value=edit.getText().toString().trim();
            boolean current=value.equals(saved.get(key));
            keep.setText(current?"Сохранено в дневнике":saved.containsKey(key)?"Обновить заметку":"Сохранить в дневник");
            keep.setEnabled(!current && !value.isEmpty());
            keep.setAlpha(current || !value.isEmpty()?1f:.68f);
        };
        edit.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){refresh.run();}
            public void afterTextChanged(android.text.Editable e){}
        });
        keep.setOnClickListener(v->{
            String words=edit.getText().toString().trim();
            if(!a.saveReflection(key,words)){a.toast("Не удалось сохранить заметку.");return;}
            saved.put(key,words);
            refresh.run();
            a.toast("Заметка в дневнике");
        });
        refresh.run();
    }

    private void questions(int choice){
        a.practicePage(NAMES[choice],()->support(choice),"care");
        expression("care",choice);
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
        Guide.rail(a,a.soft("К поддержке",()->support(choice)),a.soft("Выбрать другое чувство",this::open),save,finish);
        a.say(QUESTIONS[choice][0]);
    }

    private void save(String body){
        try{
            a.record(new JSONObject().put("type","therapy").put("note","Мои чувства\n\n"+body));
            if(a.storageAvailable())a.finishExercise();
        }catch(JSONException error){a.toast("Не удалось сохранить заметку.");}
    }
}

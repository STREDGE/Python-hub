package ru.tihoryadom;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import org.json.JSONException;
import org.json.JSONObject;

/** Only an explicit choice goes into the journal. Browsing is private. */
final class Everyday {
    private final MainActivity a;
    // One entry per action during this visit, even after going back through the list.
    private final Set<String> chosen = new HashSet<>();
    private static final String[] CATEGORIES={
        "Когда почти нет сил","Вода и тепло","Чай и что-нибудь вкусное",
        "Уютный уголок","На улице или в дороге","Рядом с кем-то","Приятная мелочь"
    };
    private static final String[][] IDEAS={
        {
            "Устройся чуть удобнее там, где ты сейчас.",
            "Разреши одному необязательному делу подождать.",
            "Если рядом есть вода, сделай глоток.",
            "Подложи подушку под спину.",
            "Дай глазам отдохнуть от экрана.",
            "Можно ничего не делать. Просто побудь здесь."
        },{
            "Прими тёплый душ комфортной температуры.",
            "Умойся водой той температуры, которая тебе приятна.",
            "Согрей ладони под тёплой водой.",
            "Укутайся в любимый плед.",
            "Надень мягкие носки или удобную домашнюю одежду.",
            "Нанеси на руки немного привычного крема."
        },{
            "Завари чай с ромашкой, если он тебе подходит.",
            "Сделай мятный чай, если любишь его и хорошо переносишь.",
            "Выбери любимую кружку и приготовь привычный напиток.",
            "Нарежь любимый фрукт.",
            "Приготовь что-нибудь простое, если хочется поесть.",
            "Посиди у окна с чашкой чего-нибудь тёплого."
        },{
            "Включи мягкий свет настольной лампы.",
            "Если на улице приятно, приоткрой окно.",
            "Взбей подушку и немного полежи в тишине.",
            "Положи рядом с собой мягкую игрушку.",
            "Смени наволочку на свежую.",
            "Поставь любимую вещь туда, где она будет радовать глаз."
        },{
            "Сними тяжёлую сумку с плеч и поставь рядом с собой.",
            "Присядь на скамейку, если хочется отдохнуть.",
            "Найди место потише, если вокруг много шума.",
            "Согрей руки в карманах, если прохладно.",
            "Пройдись по знакомому спокойному маршруту.",
            "Остановись в безопасном месте и посмотри на небо."
        },{
            "Предложи кому-нибудь выпить вместе чаю.",
            "Попроси близкого человека немного посидеть рядом в тишине.",
            "Погладь питомца, если он сам тянется к тебе.",
            "Предложи обняться, если вам обоим этого хочется.",
            "Попроси близкого взять на себя маленькое бытовое дело.",
            "Спроси у кого-нибудь рядом, как прошёл день."
        },{
            "Полистай книгу с красивыми картинками.",
            "Нарисуй что-нибудь на клочке бумаги.",
            "Поставь в вазу веточку или цветок.",
            "Напой знакомую мелодию.",
            "Понаблюдай за облаками или листьями за окном.",
            "Достань вещь, которая напоминает о хорошем моменте."
        }
    };
    Everyday(MainActivity a){this.a=a;}
    void open(){
        a.page("Без упражнений",a::choose);
        a.heading("Можно просто позаботиться о себе");
        a.text("Можно просто посмотреть идеи. В дневник попадёт только то, что ты выберешь.");
        a.button("Предложи одну идею",()->idea(-1,new Random().nextInt(count()),false));
        for(int i=0;i<CATEGORIES.length;i++){
            int category=i;
            a.soft(CATEGORIES[i],()->list(category));
        }
        a.soft("На главную",a::home);
    }
    private int count(){int sum=0;for(String[] group:IDEAS)sum+=group.length;return sum;}

    private void list(int group){
        a.page(CATEGORIES[group],this::open);
        a.text("Нажми на подходящее действие, чтобы сохранить его в дневнике.");
        for(int i=0;i<IDEAS[group].length;i++){
            int item=i;
            a.soft(IDEAS[group][i],()->idea(group,item,true));
        }
        a.button("Выбрать другую тему",this::open);
    }

    private void recordChoice(int category,String line){
        if(chosen.contains(line) || !a.storageAvailable())return;
        try{
            JSONObject entry=new JSONObject()
                .put("type","exercise").put("everyday",true)
                .put("name",line).put("category",CATEGORIES[category])
                .put("before",-1).put("after",-1).put("change","").put("note","")
                .put("session",UUID.randomUUID().toString());
            a.record(entry);
            if(a.storageAvailable())chosen.add(line);
        }catch(JSONException ex){
            a.toast("Не удалось сохранить выбор в дневнике.");
        }
    }

    private void idea(int group,int item,boolean confirmed){
        int category=group<0?0:group, pos=item;
        while(pos>=IDEAS[category].length)pos-=IDEAS[category++].length;
        String line=IDEAS[category][pos];
        if(confirmed)recordChoice(category,line);
        a.page("Для себя",()->{if(group<0)open();else list(group);});
        a.add(new Meadow(a,true),130);
        a.heading(line);
        if(confirmed || chosen.contains(line)){
            if(chosen.contains(line)){
                a.card("Выбор сохранён в дневнике. Позже в календаре можно отметить, как тебе стало.");
            }else{
                a.card("Сохранить выбор не удалось. Можно всё равно позаботиться о себе.");
            }
            a.button("Отложить телефон",()->a.moveTaskToBack(true));
        }else{
            a.text("Если идея подходит, выбери её. Она сохранится в дневнике.");
            a.button("Выбрать",()->idea(group,item,true));
        }
        a.soft("Другая идея",()->idea(group,(item+1)%(group<0?count():IDEAS[group].length),false));
        a.soft("Все варианты",this::open);
        a.say(line);
    }
}

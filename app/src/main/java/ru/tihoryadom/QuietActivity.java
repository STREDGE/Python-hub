package ru.tihoryadom;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.speech.tts.*;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.util.*;
import java.util.function.IntConsumer;
import org.json.*;

abstract class QuietActivity extends Activity {
    static final int INK=0xff302f25, MOSS=0xff626638, PALE=0xffeeeddc, PAPER=0xd9fffaf3;
    private static final int[] TONES = {0xffb5dcc6,0xffc7e0b0,0xffd9e8a4,0xffe7e5a0,0xfff6df98,
        0xffffce89,0xffffb883,0xfffda486,0xfff49281,0xffed827a,0xffeb7583};
    LinearLayout box;
    private Runnable back, leave;
    private final Handler clock=new Handler(Looper.getMainLooper());
    private FrameLayout stage;
    private Vault vault;
    private boolean voice, ready, initialized, corrupt, hasChimes;
    private TextToSpeech speaker;
    private Button audio;
    Music music;
    abstract void help();
    abstract void home();

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        vault = new Vault(this);
        music = new Music(this);
        voice = !"off".equals(read("voice"));
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE,WindowManager.LayoutParams.FLAG_SECURE);
        stage = new FrameLayout(this);
        stage.setOnApplyWindowInsetsListener((v,insets)->{
            v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),
                insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());
            return insets;
        });
        setContentView(stage);
        stage.addView(new Meadow(this,false), -1,-1);
        home();
        try {
            speaker = new TextToSpeech(this, status -> runOnUiThread(()->{
                initialized=true;
                try {
                    if(isDestroyed() || status!=TextToSpeech.SUCCESS || speaker==null) return;
                    Locale ru=Locale.forLanguageTag("ru-RU");
                    if(speaker.setLanguage(ru)<0) return;
                    Voice candidate=speaker.getVoice();
                    if(candidate==null || candidate.isNetworkConnectionRequired()){
                        for(Voice option:speaker.getVoices()){
                            if("ru".equals(option.getLocale().getLanguage()) && !option.isNetworkConnectionRequired()){
                                candidate=option; break;
                            }
                        }
                    }
                    ready=candidate!=null && !candidate.isNetworkConnectionRequired() &&
                          speaker.setVoice(candidate)==TextToSpeech.SUCCESS;
                    speaker.setSpeechRate(.93f);
                } catch(Exception ignored) {ready=false;} finally {audioLabel();}
            }));
        } catch(Exception ignored) {initialized=true;audioLabel();}
    }
    void say(String words) {
        if(speaker==null)return;
        if(words==null||words.isEmpty()||!voice){speaker.stop();return;}
        if(ready){
            boolean count=words.endsWith(", раз");
            speaker.setSpeechRate(count?1.12f:.93f);
            speaker.speak(words,TextToSpeech.QUEUE_FLUSH,null,"guide");
        }
    }
    void enableChimes(){hasChimes=true;audioLabel();}
    boolean soundEnabled(){return voice;}
    private void audioLabel(){
        if(audio!=null){
            audio.setText(!voice?"Без звука":hasChimes?"Звук":initialized&&!ready?"Текст":"Голос");
            if(hasChimes)audio.setContentDescription(voice?"Выключить звук":"Включить звук");
            else audio.setContentDescription(!voice?"Включить голос":initialized&&!ready?"Как настроить русский голос":"Выключить голос");
        }
    }
    private void toggleAudio(){
        if(initialized&&!ready&&!hasChimes){
            new AlertDialog.Builder(this).setTitle("Озвучивание")
                .setMessage("Для подсказок нужен русский голос с работой без интернета. Установи его в настройках синтеза речи Android и открой приложение заново. Все шаги доступны текстом.")
                .setPositiveButton("Понятно",null).show();
            return;
        }
        voice=!voice; save("voice",voice?"on":"off");audioLabel();
        say(voice?"Голос включён":"");
    }

    private void freeze(){
        if(leave!=null)leave.run();
        clock.removeCallbacksAndMessages(null);say("");
    }
    void later(long ms,Runnable r){clock.postDelayed(r,ms);}
    void onLeave(Runnable r){leave=r;}
    @Override protected void onResume(){super.onResume();music.resume();}
    @Override protected void onPause(){music.suspend();super.onPause();}
    @Override protected void onStop(){freeze();super.onStop();}
    @Override protected void onDestroy(){
        clock.removeCallbacksAndMessages(null);if(speaker!=null){speaker.stop();speaker.shutdown();speaker=null;}
        music.close();
        super.onDestroy();
    }
    @Override public void onBackPressed(){if(back==null)finish();else back.run();}

    int dp(int d){return Math.round(getResources().getDisplayMetrics().density*d);}
    int scoreColor(int n){return n>=0 && n<=10?TONES[n]:0xffefebdf;}
    GradientDrawable shape(int color,int radius,int border){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));
        if(border!=0)d.setStroke(dp(1),border);return d;
    }
    // Returning from a preview restores the scroll position, the phrase and unsaved form text.
    Runnable restorePoint(){
        View shell=stage.getChildAt(1);
        LinearLayout content=box;
        Button voiceButton=audio;
        Runnable previousBack=back;
        return () -> {
            freeze();leave=null;
            stage.removeViewAt(1);
            stage.addView(shell);
            box=content;
            // A reattached ScrollView can retain exactly the same dimensions.
            // Request a full measurement from the restored content up to the window.
            content.requestLayout();
            audio=voiceButton;
            music.bind(shell.findViewWithTag("music"));
            back=previousBack;
            audioLabel();
        };
    }

    void page(String title,Runnable goBack){
        freeze();leave=null;hasChimes=false;back=goBack;
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(stage.getWindowToken(),0);
        if(stage.getChildCount()>1)stage.removeViewAt(1);
        LinearLayout shell=new LinearLayout(this){
            @Override protected void onMeasure(int ws,int hs){
                int width=Math.min(MeasureSpec.getSize(ws),dp(620));
                super.onMeasure(MeasureSpec.makeMeasureSpec(width,MeasureSpec.EXACTLY),hs);
            }
        };
        shell.setOrientation(LinearLayout.VERTICAL);
        stage.addView(shell,new FrameLayout.LayoutParams(-1,-1,Gravity.CENTER_HORIZONTAL));
        LinearLayout nav=new LinearLayout(this);nav.setGravity(Gravity.CENTER_VERTICAL);
        nav.setPadding(dp(12),dp(6),dp(12),dp(2));
        if(goBack!=null){
            Wordmark mark=new Wordmark(this);
            mark.setTag("inner-logo");mark.setAlpha(.82f);
            mark.setPadding(0,0,dp(4),0);
            nav.addView(mark,new LinearLayout.LayoutParams(0,dp(41),1.02f));
            Button backButton=chip("‹",goBack,INK);
            backButton.setTextSize(27);backButton.setContentDescription("Назад");
            backButton.setPadding(0,0,0,dp(3));
            nav.addView(backButton,new LinearLayout.LayoutParams(dp(48),dp(48)));
        }
        else {
            Wordmark mark=new Wordmark(this);
            mark.setPadding(dp(4),0,0,0);
            nav.addView(mark,new LinearLayout.LayoutParams(0,dp(48),1.24f));
        }
        nav.addView(music.button(),new LinearLayout.LayoutParams(dp(48),dp(48)));
        audio=chip("",this::toggleAudio,INK);audioLabel();

        nav.addView(audio,new LinearLayout.LayoutParams(0,-2,.94f));
        nav.addView(chip("Срочная помощь",this::help,0xff76422c),new LinearLayout.LayoutParams(0,-2,1.6f));
        shell.addView(nav,-1,-2);
        ScrollView scroll=new ScrollView(this);scroll.setVerticalScrollBarEnabled(false);
        shell.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20),dp(4),dp(20),dp(36));scroll.addView(box,-1,-2);
        if(!title.isEmpty()){
            TextView t=label(title,32);t.setTypeface(Typeface.SERIF);t.setPadding(0,dp(6),0,dp(4));
            t.setShadowLayer(dp(4),0,0,0xfffff8e9);
            if(Build.VERSION.SDK_INT>=28)t.setAccessibilityHeading(true);
        }
        scroll.scrollTo(0,0);
    }
    private Button chip(String s,Runnable action,int ink){
        Button b=new Button(this);b.setAllCaps(false);b.setTextSize(14);b.setText(s);
        b.setMinWidth(0);b.setMinimumWidth(0);b.setMinHeight(dp(48));b.setTextColor(ink);
        b.setPadding(dp(2),dp(4),dp(2),dp(4));b.setBackground(new RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x22667344),
            shape(ink==INK?0xd4eee7d2:0xf9f6e1d3,22,0),null));
        b.setStateListAnimator(null);b.setOnClickListener(v->action.run());return b;
    }
    void add(View v,int height){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,height<0?height:dp(height));
        lp.topMargin=dp(9);box.addView(v,lp);
    }
    TextView label(String t,int size){
        TextView v=new TextView(this);v.setText(t);v.setTextSize(size);v.setTextColor(INK);
        v.setLineSpacing(0,1.08f);add(v,-2);return v;
    }
    TextView text(String t){
        TextView v=label(t,17);
        v.setShadowLayer(dp(4),0,0,0xfffff6e9);
        return v;
    }
    TextView heading(String t){
        TextView v=label(t,23);v.setTypeface(Typeface.SERIF,Typeface.ITALIC);v.setShadowLayer(dp(3),0,0,0xfffcf6ec);return v;
    }
    TextView card(String t){
        TextView v=label(t,17);v.setPadding(dp(17),dp(15),dp(17),dp(15));
        v.setBackground(shape(PAPER,21,0xffffffff));return v;
    }
    Button button(String t,Runnable r){return action(t,r,true);}
    Button soft(String t,Runnable r){return action(t,r,false);}
    private Button action(String t,Runnable r,boolean strong){
        Button b=chip(t,r,strong?Color.WHITE:INK);b.setTextSize(17);b.setMinHeight(dp(54));
        b.setPadding(dp(14),dp(12),dp(14),dp(12));b.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        b.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x30889674),
            shape(strong?MOSS:0xebfaf7ed,19,strong?0:0xf3ffffff),null));add(b,-2);return b;
    }
    EditText input(String hint){
        EditText e=new EditText(this);e.setHint(hint);e.setHintTextColor(0xff656851);e.setTextColor(INK);
        e.setTextSize(17);e.setMinHeight(dp(56));e.setMaxLines(6);e.setPadding(dp(16),dp(12),dp(16),dp(12));
        e.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        e.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        e.setBackground(shape(0xfafffff9,16,0xffb9bea4));add(e,-2);return e;
    }
    void scale(String label,int initial,IntConsumer listener){
        TextView value=text(label);value.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        Button[] choices=new Button[11];
        IntConsumer select=n->{
            value.setText(label+(n<0?"":"  ·  "+n+"/10"));
            for(int i=0;i<11;i++){
                choices[i].setBackground(shape(scoreColor(i),16,i==n?INK:0));
                choices[i].setSelected(i==n);
                choices[i].setTypeface(i==n?Typeface.DEFAULT_BOLD:Typeface.DEFAULT);
            }
        };
        LinearLayout row=null;
        for(int i=0;i<=10;i++){
            int n=i;
            if(i==0||i==6){row=new LinearLayout(this);add(row,-2);}
            Button b=chip(""+i,()->{select.accept(n);listener.accept(n);},0xff231f18);
            b.setTextSize(17);choices[i]=b;
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(2),0,dp(2),0);
            row.addView(b,lp);
        }
        select.accept(initial);
    }

    void toast(String message){Toast.makeText(this,message,Toast.LENGTH_LONG).show();}
    private void failed(){corrupt=true;toast("Хранилище недоступно. Изменения не сохранены. Не удаляй приложение.");}
    void save(String key,String value){try{if(!corrupt)vault.save(key,value);else failed();}catch(Exception e){failed();}}
    String read(String key){try{return vault.read(key);}catch(Exception e){failed();return "";}}
    JSONArray entries(){
        String data=read("entries");
        try{return data.isEmpty()?new JSONArray():new JSONArray(data);}catch(JSONException e){failed();return new JSONArray();}
    }
    void replaceEntries(JSONArray all){save("entries",all.toString());}
    boolean storageAvailable(){return !corrupt;}
    void record(JSONObject obj){
        try {
            if(!obj.has("time"))obj.put("time",System.currentTimeMillis());
            replaceEntries(entries().put(obj));
        }catch(JSONException e){failed();}
    }
}

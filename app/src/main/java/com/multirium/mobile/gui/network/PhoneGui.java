package com.multirium.mobile.gui.network;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.text.InputFilter;
import android.text.InputType;
import android.util.TypedValue;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import com.multirium.mobile.core.Samp;
import org.json.JSONObject;
import java.util.*;
import java.text.SimpleDateFormat;

/** In-game phone, entirely on the Android UI thread. All numbers and messages are server-owned. */
final class PhoneGui implements ServerGuiManager.Screen {
 private final Samp a; private final FrameLayout root; private final ServerGuiManager manager;
 private FrameLayout overlay,panel,tray,screen; private Dialog keyboard;
 private float scale=1; private int page,number,money,lc,level,minutes,yesterday,week,xp,maxXp,state,peer; private boolean air,friends;
 private String digits="", notice=""; private TextView dialLabel,clock; private LinearLayout list;
 private final ArrayList<JSONObject> contacts=new ArrayList<>(),sms=new ArrayList<>();
 private final Handler h=new Handler(Looper.getMainLooper()); private long lastRequest;
 PhoneGui(Samp a,FrameLayout root,ServerGuiManager m){this.a=a;this.root=root;manager=m;}
 private final Runnable tick=new Runnable(){public void run(){if(overlay==null)return;if(clock!=null)clock.setText(time());send(1,0,"");h.postDelayed(this,15000);}};
 private void send(int action,int n,String text){try{JSONObject j=new JSONObject();j.put("action",action);if(n>0)j.put("number",n);if(!text.isEmpty())j.put("text",text);manager.send(ServerGuiManager.PHONE,j);}catch(Exception ignored){}}
 void request(){if(overlay!=null){back();return;}long now=SystemClock.uptimeMillis();if(now-lastRequest<400)return;lastRequest=now;send(0,0,"");}
 private final Runnable fallback=this::runFallback;
 private void runFallback(){if(overlay==null&&root.getWidth()>0&&root.getHeight()>0)open();}
 private String time(){return new SimpleDateFormat("HH:mm",Locale.ROOT).format(new Date());}
 private String fmt(int n){if(n==0)return "Нет SIM";String s=String.format(Locale.ROOT,"%06d",n);return s.substring(0,2)+"-"+s.substring(2,4)+"-"+s.substring(4);}
 private int dialNum(){try{return Integer.parseInt(digits);}catch(Exception e){return 0;}}
 private int px(float x){return Math.max(1,Math.round(scale*x));}
 private GradientDrawable bg(int c,int radius){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(px(radius));return d;}
 private TextView t(String s,int size,int c){TextView v=new TextView(a);v.setText(s);v.setTextSize(TypedValue.COMPLEX_UNIT_PX,px(size));v.setTextColor(c);v.setGravity(Gravity.CENTER);v.setIncludeFontPadding(false);return v;}
 private TextView t(String s,int size){return t(s,size,Color.WHITE);}
 private void pos(FrameLayout parent,View v,int x,int y,int w,int ht){FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(px(w),px(ht));lp.leftMargin=x==0?0:Math.round(x*scale);lp.topMargin=y==0?0:Math.round(y*scale);parent.addView(v,lp);}
 private ImageView image(String key){ImageView v=new ImageView(a);int id=a.getResources().getIdentifier("lr_phone_"+key,"drawable",a.getPackageName());if(id==0)id=a.getResources().getIdentifier("lr_phone_"+key,"drawable","com.multirium.mobile");if(id!=0)v.setImageResource(id);v.setScaleType(ImageView.ScaleType.FIT_CENTER);return v;}
 private void icon(FrameLayout p,String key,String desc,int x,int y,int w,int ht,Runnable run){ImageView v=image(key);v.setContentDescription(desc);pos(p,v,x,y,w,ht);if(run!=null)v.setOnClickListener(vv->run.run());}
 private void button(FrameLayout p,String s,int x,int y,int w,int ht,int color,Runnable r){TextView v=t(s,17);v.setBackground(bg(color,13));pos(p,v,x,y,w,ht);v.setOnClickListener(q->r.run());}
 private void toast(String s){if(s!=null&&!s.isEmpty())manager.notifyLocal(s,6);}
 public void show(JSONObject d){h.removeCallbacks(fallback);read(d);if(root.getWidth()<=0||root.getHeight()<=0){root.post(()->{if(root.getWidth()>0&&root.getHeight()>0)open();});return;}open();}
 private void read(JSONObject d){number=d.optInt("number");air=d.optInt("air")==1;money=d.optInt("money");lc=d.optInt("lc");level=d.optInt("level");minutes=d.optInt("minutes");yesterday=d.optInt("yesterday");week=d.optInt("week");xp=d.optInt("xp");maxXp=d.optInt("maxXp",100);state=d.optInt("state");peer=d.optInt("peer");}
 public void update(JSONObject d){String kind=d.optString("type");switch(kind){
  case "status":read(d);if(overlay!=null&&(page==2||page==3))render();updateTray();break;
  case "contacts_clear":contacts.clear();break;
  case "contact":contacts.add(d);break;
  case "contacts_end":if(overlay!=null&&page==1&&friends)render();break;
  case "sms_clear":sms.clear();break;
  case "sms":sms.add(d);break;
  case "sms_end":if(overlay!=null&&page==4)render();break;
  case "incoming":state=2;peer=d.optInt("number");updateTray();if(overlay!=null)render();break;
  case "dialing":state=1;peer=d.optInt("number");updateTray();if(overlay!=null)render();break;
  case "connected":state=3;peer=d.optInt("number");toast("Вызов принят. Разговор через игровой чат.");updateTray();if(overlay!=null)render();break;
  case "end":state=0;peer=0;updateTray();if(overlay!=null)render();break;
  case "new_sms":toast("SMS от "+fmt(d.optInt("number")));if(overlay!=null&&page==4)send(9,0,"");break;
  case "notice":manager.notifyLocal(d.optString("text"),3);break;case "error":manager.notifyLocal(d.optString("text"),2);break;
 }}
 private void open(){if(overlay!=null){render();return;}scale=Math.min(root.getWidth()/1536f,root.getHeight()/720f);page=2;overlay=new FrameLayout(a);overlay.setBackgroundColor(0xb0000000);overlay.setClickable(true);overlay.setFocusableInTouchMode(true);root.addView(overlay,new FrameLayout.LayoutParams(-1,-1));
  FrameLayout body=new FrameLayout(a);body.setClickable(true);GradientDrawable shell=bg(0xff0b0b0d,46);shell.setStroke(px(3),0xff4a4a52);body.setBackground(shell);overlay.addView(body,new FrameLayout.LayoutParams(px(1240),px(690),Gravity.CENTER));
  View camera=new View(a);camera.setBackground(bg(0xff26262c,10));pos(body,camera,13,336,12,12);
  screen=new FrameLayout(a);GradientDrawable wall=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff12040a,0xff3c0a1a,0xff8c1034});wall.setCornerRadius(px(22));screen.setBackground(wall);screen.setClipToOutline(true);pos(body,screen,38,24,1164,642);
  overlay.bringToFront();overlay.requestFocus();manager.setModalHud(true);render();updateTray();h.removeCallbacks(tick);h.postDelayed(tick,15000);overlay.setAlpha(0f);body.setScaleX(.85f);body.setScaleY(.85f);overlay.animate().alpha(1f).setDuration(180).start();body.animate().scaleX(1f).scaleY(1f).setDuration(220).start();}
 private void select(int p){page=p;render();if(p==1&&friends)send(2,0,"");if(p==4)send(9,0,"");}
 private void render(){if(screen==null)return;screen.removeAllViews();list=null;dialLabel=null;
  clock=t(time(),22);pos(screen,clock,22,10,90,30);TextView info=t("SIM "+fmt(number)+(air?"  •  Авиарежим":"")+"  •  Уровень "+level+"  •  В игре "+duration(minutes,false),17,0xffe8c9d1);pos(screen,info,140,10,880,30);icon(screen,"battery","Батарея",1110,16,32,19,null);
  String[] headers={"Телефон","Контакты","","Настройки","Сообщения"};
  if(page==2){panel=screen;apps();}else{
   button(screen,"‹  Домой",22,56,170,56,0x66000000,()->select(2));pos(screen,t(headers[page],30),332,56,500,56);
   panel=new FrameLayout(a);panel.setBackground(bg(0x66000000,26));pos(screen,panel,335,122,494,470);
   if(page==0)dial();else if(page==1)contactPage();else if(page==3)settings();else messages();}
  View bar=new View(a);bar.setBackground(bg(0xccffffff,5));bar.setOnClickListener(v->select(2));pos(screen,bar,482,620,200,8);
  button(screen,"✕",1090,52,52,52,0x66000000,this::hide);
  if(state!=0){String st=state==1?"Вызов…":state==2?"Входящий":"На связи";TextView v=t(st+"  "+fmt(peer),20);v.setBackground(bg(0xe02b5545,14));pos(screen,v,24,560,300,50);if(state==2)button(screen,"Принять",336,560,140,50,0xff28ac59,()->send(12,0,""));else if(state==3)button(screen,"Писать",336,560,140,50,0xff28ac59,()->input("Приватный разговор",140,false,msg->{if(!msg.trim().isEmpty()&&java.nio.charset.Charset.forName("windows-1251").newEncoder().canEncode(msg))send(15,0,msg.trim());}));button(screen,"Сброс",488,560,140,50,0xffce443d,()->send(8,0,""));}}
 private void app(int res,String label,int index,int color,Runnable r){int x=62+(index%6)*180,y=76+(index/6)*172;FrameLayout box=new FrameLayout(a);GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{color,(color&0x00ffffff)|0x99000000});g.setCornerRadius(px(30));g.setStroke(px(1),0x66ffffff);box.setBackground(g);pos(screen,box,x+18,y,104,104);ImageView v=new ImageView(a);v.setImageResource(res);v.setScaleType(ImageView.ScaleType.FIT_CENTER);pos(box,v,18,18,68,68);pos(screen,t(label,19),x-18,y+112,176,28);box.setContentDescription(label);box.setOnClickListener(q->r.run());}
 private int res(String name){return a.getResources().getIdentifier(name,"drawable",a.getPackageName());}
 private void openApp(int action){hide();send(action,0,"");}
 private void command(String cmd){hide();a.sendCommand(cmd.getBytes(java.nio.charset.StandardCharsets.US_ASCII));}
 private String duration(int m,boolean days){m=Math.max(0,m);return (days?(m/1440)+" д ":"")+(days?(m%1440)/60:m/60)+" ч "+m%60+" мин";}
 private void apps(){
  app(res("lr_phone_button_caller"),"Телефон",0,0xff2fa45a,()->select(0));
  app(res("lr_phone_button_contacts"),"Контакты",1,0xff3b7dd8,()->{select(1);});
  app(res("lr_phone_button_sms"),"Сообщения",2,0xff35b8a6,()->select(4));
  app(res("lr_phone_apps_button_gps"),"Навигатор",3,0xffe0672f,()->openApp(4));
  app(res("lr_phone_apps_button_transport"),"Транспорт",4,0xff7a5bd6,()->openApp(16));
  app(res("lr_phone_apps_button_garage"),"Гараж",5,0xff5a6b7d,()->openApp(6));
  app(res("lr_phone_apps_button_house"),"Дом",6,0xffb8862b,()->command("/home"));
  app(res("lr_phone_apps_button_business"),"Бизнес",7,0xff2c8f6b,()->command("/business"));
  app(res("lr_phone_apps_button_family"),"Семья",8,0xffb0436f,()->command("/fam"));
  app(res("lr_phone_apps_button_vacancery"),"Вакансии",9,0xff4a6fb5,()->command("/jobs"));
  app(res("lr_phone_apps_button_work_record"),"Задания",10,0xff8a6a48,()->command("/quests"));
  app(res("lr_game_menu_menu_icon_battlepass"),"Пропуск",11,0xffd0103a,()->command("/crmpass"));
  app(res("lr_phone_apps_button_shop"),"Донат",12,0xffe0a21f,()->openApp(5));
  app(res("lr_game_menu_menu_icon_inv"),"Инвентарь",13,0xff6b4fa0,()->openApp(7));
  app(res("lr_phone_apps_button_music"),"Музыка",14,0xffd23f6f,()->{hide();a.toggleMusicPlayer();});
  app(res("lr_game_menu_br_menu_ruble"),"Банк",15,0xff2f8f4e,()->command("/bankgps"));
  app(res("lr_game_menu_menu_report_icon"),"Репорт",16,0xff9b3340,()->command("/report"));
  app(res("lr_phone_button_setting"),"Настройки",17,0xff4d4d57,()->select(3));}
 private void dial(){TextView field=t(digits.isEmpty()?"Введите номер":digits,20,digits.isEmpty()?0xffb7b7b7:Color.WHITE);field.setBackground(bg(0x487c7c7c,32));pos(panel,field,24,70,445,68);dialLabel=field;icon(panel,"backspace","Удалить цифру",418,90,32,30,()->{if(!digits.isEmpty())digits=digits.substring(0,digits.length()-1);updateDial();});for(int i=0;i<10;i++){final int d=i;int x=i==0?210:134+((i-1)%3)*76;int y=i==0?384:159+((i-1)/3)*75;TextView v=t(""+i,20,Color.BLACK);v.setBackground(bg(Color.WHITE,50));pos(panel,v,x,y,73,73);v.setOnClickListener(q->{if(digits.length()<6){digits+=d;updateDial();}});}icon(panel,"numpad_button_add_contact","Добавить контакт",134,384,73,73,()->addContact(dialNum()));icon(panel,"numpad_button_start_call","Позвонить",286,384,73,73,()->call(dialNum()));}
 private void updateDial(){if(dialLabel!=null){dialLabel.setText(digits.isEmpty()?"Введите номер":digits);dialLabel.setTextColor(digits.isEmpty()?0xffb7b7b7:Color.WHITE);}}
 private void call(int n){if(n<100000||n>999999){toast("Введите шестизначный номер");return;}send(13,n,"");}
 private void addContact(int n){if(n<100000||n>999999){toast("Введите шестизначный номер");return;}input("Имя контакта",48,false,s->{if(!s.trim().isEmpty()&&java.nio.charset.Charset.forName("windows-1251").newEncoder().canEncode(s))send(10,n,s.trim());});}
 private void scroll(int y,int height){ScrollView sc=new ScrollView(a);list=new LinearLayout(a);list.setOrientation(LinearLayout.VERTICAL);sc.addView(list,new ScrollView.LayoutParams(-1,-2));pos(panel,sc,24,y,445,height);}
 private void row(String icon,String label,Runnable click,Runnable longClick){if(list==null)return;FrameLayout r=new FrameLayout(a);LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,px(76));rp.bottomMargin=px(7);list.addView(r,rp);r.setBackground(bg(0x387a7a7a,17));icon(r,icon,label,10,7,62,62,null);TextView v=t(label,17);v.setGravity(Gravity.CENTER_VERTICAL|Gravity.LEFT);v.setMaxLines(3);pos(r,v,84,2,350,72);if(click!=null)r.setOnClickListener(q->click.run());if(longClick!=null)r.setOnLongClickListener(q->{longClick.run();return true;});}
 private void contactPage(){button(panel,"Службы",24,70,218,49,friends?0x38777777:0xe0404040,()->{friends=false;render();});button(panel,"Друзья",249,70,220,49,friends?0xe0404040:0x38777777,()->{friends=true;render();send(2,0,"");});scroll(125,330);if(!friends){row("contact_item_my_balance","Мой баланс: "+money+" ₽ / "+lc+" LC",()->send(1,0,""),null);row("contact_item_my_number","Мой номер: "+fmt(number),()->send(1,0,""),null);}else{row("contact_item_user","Добавить контакт",()->input("Номер (6 цифр)",6,true,s->{try{addContact(Integer.parseInt(s));}catch(Exception e){toast("Неверный номер");}}),null);for(JSONObject c:contacts){int n=c.optInt("number");row("contact_item_user",c.optString("text")+"\n"+fmt(n),()->{digits=""+n;select(0);},()->send(11,n,""));}}}
 private void settings(){scroll(70,385);row("indicator_sim","SIM: "+fmt(number),()->openApp(7),null);row("button_power_on","Авиарежим: "+(air?"Вкл":"Выкл"),()->send(3,0,""),null);row("contact_item_my_balance","Баланс: "+money+" ₽",()->send(1,0,""),null);row("contact_item_my_number","Управление SIM через инвентарь",()->openApp(7),null);}
 private void messages(){button(panel,"Написать SMS",24,70,445,49,0x704c765e,()->input("Номер получателя",6,true,s->{try{compose(Integer.parseInt(s));}catch(Exception e){toast("Неверный номер");}}));scroll(126,329);for(JSONObject m:sms){int src=m.optInt("src"),dst=m.optInt("dst"),other=src==number?dst:src;row("sms_avatar_user",(src==number?"Вы → ":"От ")+fmt(other)+"\n"+m.optString("text"),()->compose(other),null);}if(sms.isEmpty())row("sms_avatar_user","Нет сообщений",null,null);}
 private void compose(int n){if(n<100000||n>999999){toast("Неверный номер");return;}input("SMS для "+fmt(n),140,false,s->{if(!s.trim().isEmpty()){if(!java.nio.charset.Charset.forName("windows-1251").newEncoder().canEncode(s)){toast("Используйте русский или латинский текст без эмодзи");return;}send(14,n,s.trim());}});}
 private interface Result{void done(String s);}
 private void input(String title,int max,boolean numeric,Result result){if(overlay==null||keyboard!=null)return;Dialog d=new Dialog(a);d.requestWindowFeature(Window.FEATURE_NO_TITLE);LinearLayout body=new LinearLayout(a);body.setOrientation(LinearLayout.VERTICAL);body.setPadding(px(16),px(12),px(16),px(12));body.setBackground(bg(0xf0262c30,15));TextView label=t(title,19);body.addView(label,new LinearLayout.LayoutParams(-1,px(36)));EditText e=new EditText(a);e.setSingleLine(true);e.setTextColor(Color.WHITE);e.setInputType(numeric?InputType.TYPE_CLASS_NUMBER:InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(max)});e.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE|android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI);body.addView(e,new LinearLayout.LayoutParams(-1,-2));TextView ok=t("Готово",18);ok.setBackground(bg(0xff32a663,10));body.addView(ok,new LinearLayout.LayoutParams(-1,px(42)));Runnable submit=()->{String value=e.getText().toString();d.dismiss();result.done(value);};ok.setOnClickListener(v->submit.run());e.setOnEditorActionListener((v,act,event)->{if(act==android.view.inputmethod.EditorInfo.IME_ACTION_DONE){submit.run();return true;}return false;});d.setContentView(body);keyboard=d;d.setOnDismissListener(v->{if(keyboard==d)keyboard=null;if(overlay!=null)overlay.requestFocus();});Window w=d.getWindow();if(w==null){keyboard=null;return;}w.setBackgroundDrawableResource(android.R.color.transparent);w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);w.setGravity(Gravity.TOP|Gravity.CENTER_HORIZONTAL);w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE|WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING);d.show();w.setLayout(Math.max(px(440),250),-2);e.requestFocus();e.post(()->{if(keyboard==d){InputMethodManager im=(InputMethodManager)a.getSystemService(Context.INPUT_METHOD_SERVICE);if(im!=null)im.showSoftInput(e,InputMethodManager.SHOW_IMPLICIT);}});}
 private void updateTray(){if(tray!=null){root.removeView(tray);tray=null;}if(state==0||overlay!=null||root.getWidth()<=0||root.getHeight()<=0)return;scale=Math.min(root.getWidth()/1536f,root.getHeight()/674f);tray=new FrameLayout(a);tray.setBackground(bg(0xc03c4544,24));FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(px(258),px(64),Gravity.LEFT|Gravity.CENTER_VERTICAL);lp.leftMargin=px(25);root.addView(tray,lp);pos(tray,t((state==2?"Входящий":state==1?"Вызов…":"На связи")+"\n"+fmt(peer),16),8,0,122,64);if(state==2)icon(tray,"tray_button_start_call","Принять",132,7,50,50,()->send(12,0,""));icon(tray,"tray_button_stop_call","Сбросить",195,7,50,50,()->send(8,0,""));}
 void hide(){h.removeCallbacks(fallback);if(keyboard!=null){keyboard.dismiss();keyboard=null;}h.removeCallbacks(tick);if(overlay!=null){root.removeView(overlay);manager.setModalHud(false);}overlay=panel=null;clock=dialLabel=null;list=null;updateTray();}
 boolean handleKey(KeyEvent event){if(overlay==null)return false;int c=event.getKeyCode();if(c==KeyEvent.KEYCODE_VOLUME_UP||c==KeyEvent.KEYCODE_VOLUME_DOWN||c==KeyEvent.KEYCODE_VOLUME_MUTE)return false;if(event.getAction()==KeyEvent.ACTION_DOWN&&c==KeyEvent.KEYCODE_BACK)back();return true;}
 boolean back(){if(overlay==null)return false;if(keyboard!=null){keyboard.dismiss();return true;}hide();return true;}
 public void close(JSONObject d){hide();}
 public void reset(){state=peer=number=0;air=false;digits="";contacts.clear();sms.clear();hide();}
}

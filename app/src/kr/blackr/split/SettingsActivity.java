package kr.blackr.split;

import android.app.Activity;
import android.content.SharedPreferences;
import android.content.Intent;
import android.content.ClipData;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.DragEvent;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import kr.blackr.split.addons.AddonDiscovery;
import kr.blackr.split.core.WidgetRegistry;

/** Settings for the independent split-panel host. */
public final class SettingsActivity extends Activity {
    private static final int BG=0xff121f28, CARD=0xff20323a, TEXT=0xffeff7f7, MUTED=0xffa9bec1, ACCENT=0xff77decc;
    private SharedPreferences preferences;private WidgetRegistry registry;private LinearLayout disabledItems,enabledItems;
    private int dp(float value){return Math.round(value*getResources().getDisplayMetrics().density);}
    private GradientDrawable card(int color){GradientDrawable shape=new GradientDrawable();shape.setColor(color);shape.setCornerRadius(dp(12));return shape;}
    private TextView text(String value,int sp,int color){TextView view=new TextView(this);view.setText(value);view.setTextSize(sp);view.setTextColor(color);return view;}
    private Button button(String label){Button b=new Button(this);b.setText(label);b.setTextSize(15);b.setAllCaps(false);return b;}
    private void binaryOption(LinearLayout parent, String label, String off, String on,
                              final String key, boolean enabled) {
        parent.addView(text(label, 14, MUTED));
        android.widget.Spinner spinner = new android.widget.Spinner(this);
        android.widget.ArrayAdapter<String> adapter = new android.widget.ArrayAdapter<String>(
                this, android.R.layout.simple_spinner_item, new String[]{off, on});
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        spinner.setSelection(enabled ? 1 : 0);
        spinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            public void onNothingSelected(android.widget.AdapterView<?> parent) {}
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int index, long id) {
                preferences.edit().putBoolean(key, index == 1).apply();
            }
        });
        parent.addView(spinner, new LinearLayout.LayoutParams(-1, dp(48)));
    }
    @Override public void onCreate(Bundle state){
        super.onCreate(state);preferences=getSharedPreferences("split-widgets",MODE_PRIVATE);BuiltinDefaults.ensure(preferences);
        List<WidgetRegistry.Widget> widgets=new ArrayList<WidgetRegistry.Widget>();
        for(AddonDiscovery.Addon addon:AddonDiscovery.find(this))widgets.add(new WidgetRegistry.Widget(addon.key(),addon.title));
        String saved=preferences.getString("order","");List<String> order=saved.isEmpty()?new ArrayList<String>():Arrays.asList(saved.split(","));
        Set<String> enabled=preferences.getStringSet("enabled",new HashSet<String>());registry=new WidgetRegistry(widgets,order,enabled);
        LinearLayout page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);page.setPadding(dp(24),dp(14),dp(24),dp(14));page.setBackgroundColor(BG);
        TextView heading=text("분할화면 커스텀",25,TEXT);heading.setTypeface(Typeface.DEFAULT,Typeface.BOLD);page.addView(heading);
        TextView subtitle=text("오른쪽 분할화면과 위젯을 설정합니다",13,MUTED);page.addView(subtitle);
        LinearLayout columns=new LinearLayout(this);columns.setOrientation(LinearLayout.HORIZONTAL);LinearLayout.LayoutParams body=new LinearLayout.LayoutParams(-1,0,1);body.topMargin=dp(12);page.addView(columns,body);
        LinearLayout options=new LinearLayout(this);options.setOrientation(LinearLayout.VERTICAL);options.setPadding(dp(16),dp(12),dp(16),dp(12));options.setBackground(card(CARD));LinearLayout.LayoutParams left=new LinearLayout.LayoutParams(0,-1,4);left.rightMargin=dp(14);ScrollView optionsScroll=new ScrollView(this);optionsScroll.addView(options);columns.addView(optionsScroll,left);
        TextView settingsTitle=text("화면 설정",18,TEXT);settingsTitle.setTypeface(Typeface.DEFAULT,Typeface.BOLD);options.addView(settingsTitle);
        CheckBox active=new CheckBox(this);active.setText("커스텀 분할화면 사용");active.setTextColor(TEXT);active.setTextSize(16);active.setChecked(preferences.getBoolean("panel-active",false));active.setOnClickListener(new View.OnClickListener(){public void onClick(View v){preferences.edit().putBoolean("panel-active",((CheckBox)v).isChecked()).apply();}});options.addView(active);
        binaryOption(options,"둥근 모서리","끄기","켜기","rounded-panel",preferences.getBoolean("rounded-panel",true));
        CheckBox stockToggle=new CheckBox(this);stockToggle.setText("순정 화면 전환 버튼 표시");stockToggle.setTextColor(TEXT);stockToggle.setTextSize(16);stockToggle.setChecked(preferences.getBoolean("show-stock-button",true));stockToggle.setOnClickListener(new View.OnClickListener(){public void onClick(View v){preferences.edit().putBoolean("show-stock-button",((CheckBox)v).isChecked()).apply();}});options.addView(stockToggle);
        TextView themeLabel=text("패널 테마: 차량 화면 모드에 따라 자동 변경",14,MUTED);options.addView(themeLabel);
        binaryOption(options, "미디어 표시", "사용 안 함", "사용", MediaOptions.PAGE, MediaOptions.page(preferences));
        binaryOption(options, "열선 / 통풍 위젯", "사용 안 함", "사용", "climate-page", preferences.getBoolean("climate-page",false));
        options.addView(text("열선 / 통풍 버튼 표시",14,MUTED));
        android.widget.Spinner climateMode=new android.widget.Spinner(this);
        android.widget.ArrayAdapter<String> climateModes=new android.widget.ArrayAdapter<String>(this,android.R.layout.simple_spinner_item,new String[]{"순정", "ccNC 스타일 팝업", "분할화면 위젯"});
        climateModes.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        climateMode.setAdapter(climateModes);
        String savedClimateMode=preferences.getString("climate-display","stock");
        climateMode.setSelection("popup".equals(savedClimateMode)?1:"split".equals(savedClimateMode)?2:0);
        climateMode.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
            public void onNothingSelected(android.widget.AdapterView<?> parent) { }
            public void onItemSelected(android.widget.AdapterView<?> parent,View view,int index,long id){
                preferences.edit().putString("climate-display",index==1?"popup":index==2?"split":"stock").apply();
            }
        });
        options.addView(climateMode,new LinearLayout.LayoutParams(-1,dp(48)));
        binaryOption(options, "하단바", "가리기", "가리지 않기", MediaOptions.KEEP_BAR, MediaOptions.keepBar(preferences));
        TextView clockLabel=text("시계 표시",14,MUTED);options.addView(clockLabel);final android.widget.Spinner clock=new android.widget.Spinner(this);android.widget.ArrayAdapter<String> clockAdapter=new android.widget.ArrayAdapter<String>(this,android.R.layout.simple_spinner_item,new String[]{"아날로그","디지털"});clockAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);clock.setAdapter(clockAdapter);clock.setSelection("digital".equals(preferences.getString("clock-style","analog"))?1:0);clock.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(android.widget.AdapterView<?> p){}public void onItemSelected(android.widget.AdapterView<?> p,View v,int i,long id){preferences.edit().putString("clock-style",i==1?"digital":"analog").apply();}});options.addView(clock,new LinearLayout.LayoutParams(-1,dp(48)));
        LinearLayout right=new LinearLayout(this);right.setOrientation(LinearLayout.VERTICAL);right.setPadding(dp(16),dp(12),dp(16),dp(10));right.setBackground(card(CARD));columns.addView(right,new LinearLayout.LayoutParams(0,-1,6));
        TextView listTitle=text("위젯 선택 및 순서",18,TEXT);listTitle.setTypeface(Typeface.DEFAULT,Typeface.BOLD);right.addView(listTitle);right.addView(text("길게 눌러 이동하거나 버튼으로 켜고 끄세요",13,MUTED));
        LinearLayout groups=new LinearLayout(this);groups.setOrientation(LinearLayout.HORIZONTAL);right.addView(groups,new LinearLayout.LayoutParams(-1,0,1));disabledItems=widgetColumn(groups,"사용 안 함",false);enabledItems=widgetColumn(groups,"사용 중",true);setContentView(page);render();
    }
    private LinearLayout widgetColumn(LinearLayout groups,String heading,final boolean enabled){LinearLayout column=new LinearLayout(this);column.setOrientation(LinearLayout.VERTICAL);column.setPadding(dp(8),dp(10),dp(8),dp(6));GradientDrawable box=card(enabled?0xff1c3739:0xff182930);box.setStroke(dp(1),enabled?0xff48706c:0xff40545b);column.setBackground(box);LinearLayout.LayoutParams columnParams=new LinearLayout.LayoutParams(0,-1,1);columnParams.setMargins(dp(4),dp(10),dp(4),0);groups.addView(column,columnParams);column.addView(text(heading,15,ACCENT));ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);LinearLayout rows=new LinearLayout(this);rows.setOrientation(LinearLayout.VERTICAL);rows.setMinimumHeight(dp(200));scroll.addView(rows);column.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));rows.setOnDragListener(new View.OnDragListener(){public boolean onDrag(View v,DragEvent event){switch(event.getAction()){case DragEvent.ACTION_DRAG_STARTED:return event.getLocalState() instanceof String;case DragEvent.ACTION_DROP:if(!(event.getLocalState() instanceof String))return false;String id=(String)event.getLocalState();LinearLayout target=(LinearLayout)v;int position=target.getChildCount();for(int i=0;i<target.getChildCount();i++){View child=target.getChildAt(i);if(event.getY()<child.getTop()+child.getHeight()/2f){position=i;break;}}try{int oldGroupIndex=0;boolean inSame=registry.isEnabled(id)==enabled;for(int i=0;inSame&&i<target.getChildCount();i++){Object tag=target.getChildAt(i).getTag();if(id.equals(tag)){oldGroupIndex=i;break;}}if(inSame&&oldGroupIndex<position)position--;registry.moveToGroup(id,enabled,Math.max(0,position));save();render();return true;}catch(IllegalArgumentException ignored){return false;}default:return true;}}});return rows;}
    private void render(){
        disabledItems.removeAllViews();enabledItems.removeAllViews();final List<WidgetRegistry.Widget> all=registry.all();
        if(all.isEmpty()){TextView empty=text("설치된 위젯이 없습니다",16,MUTED);empty.setGravity(Gravity.CENTER);disabledItems.addView(empty,new LinearLayout.LayoutParams(-1,dp(90)));return;}
        for(int i=0;i<all.size();i++){
            final WidgetRegistry.Widget widget=all.get(i);final boolean enabled=registry.isEnabled(widget.id);final LinearLayout row=new LinearLayout(this);row.setTag(widget.id);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(0,dp(3),0,dp(3));
            View grip=new View(this){
                private final android.graphics.Paint ink=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
                @Override protected void onDraw(android.graphics.Canvas canvas){
                    ink.setColor(MUTED);ink.setStrokeWidth(dp(2));ink.setStrokeCap(android.graphics.Paint.Cap.ROUND);
                    float x=getWidth()/2f,y=getHeight()/2f;
                    for(int line=-1;line<=1;line++)canvas.drawLine(x-dp(7),y+line*dp(5),x+dp(7),y+line*dp(5),ink);
                }
            };
            grip.setContentDescription(widget.title+" 순서 이동");row.addView(grip,new LinearLayout.LayoutParams(dp(36),dp(52)));
            TextView name=text(widget.title,16,TEXT);row.addView(name,new LinearLayout.LayoutParams(0,dp(52),1));name.setGravity(Gravity.CENTER_VERTICAL);View.OnLongClickListener drag=new View.OnLongClickListener(){public boolean onLongClick(View v){return v.startDrag(ClipData.newPlainText("widget",widget.id),new View.DragShadowBuilder(row),widget.id,0);}};
            grip.setOnLongClickListener(drag);name.setOnLongClickListener(drag);
            Button toggle=button(enabled?"끄기":"켜기");row.addView(toggle,new LinearLayout.LayoutParams(dp(58),dp(48)));toggle.setOnClickListener(new View.OnClickListener(){public void onClick(View v){registry.moveToGroup(widget.id,!enabled,Integer.MAX_VALUE);save();render();}});(enabled?enabledItems:disabledItems).addView(row);
        }
    }
    private void save(){StringBuilder order=new StringBuilder();for(String id:registry.savedOrder()){if(order.length()>0)order.append(',');order.append(id);}preferences.edit().putString("order",order.toString()).putStringSet("enabled",new HashSet<String>(registry.savedEnabled())).apply();}
}

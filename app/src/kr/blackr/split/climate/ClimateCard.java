package kr.blackr.split.climate;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Seat and steering controls. Values come from confirmed climate callbacks. */
public final class ClimateCard extends LinearLayout {
    public interface Actions { void request(int action); }
    private final Tile[] seats = new Tile[8];
    private final Tile wheel;
    private final LinearLayout rearCool;
    private final TextView status;

    public ClimateCard(Context context, boolean light, final Actions actions) {
        super(context);
        setOrientation(VERTICAL);
        setBackgroundColor(light ? 0xff45545f : 0xff20242b);
        TextView title = label(context, "열선 / 통풍", 34);
        title.setGravity(Gravity.CENTER);
        addView(title, new LayoutParams(-1, 102));
        View divider = new View(context);
        divider.setBackgroundColor(0x668899aa);
        LayoutParams line = new LayoutParams(-1, 1);
        line.setMargins(36, 0, 36, 0);
        addView(divider, line);
        LinearLayout body = new LinearLayout(context);
        body.setOrientation(VERTICAL);
        body.setGravity(Gravity.CENTER);body.setPadding(36,0,36,0);
        addView(body, new LayoutParams(-1, 0, 1));
        int background = light?0xff50616d:0xff354651;
        addNames(body, "운전석", "동승석");
        addRow(body, context, actions, background, 0, 2);
        LinearLayout wheelRow = row(context);
        wheel = new Tile(context, background, true, true);
        wheel.setContentDescription("핸들 열선");
        wheel.setOnClickListener(new OnClickListener(){public void onClick(View view){actions.request(9);}});
        addTile(wheelRow, wheel);
        body.addView(wheelRow,new LayoutParams(-1,-2));
        addRow(body, context, actions, background, 1, 3);
        addNames(body, "뒷좌석 왼쪽", "뒷좌석 오른쪽");
        addRow(body, context, actions, background, 4, 6);
        rearCool=addRow(body, context, actions, background, 5, 7);
        status = label(context, "연결 중", 15);
        status.setGravity(Gravity.CENTER);
        addView(status, new LayoutParams(-1, 32));
        render(null);
    }

    private static LinearLayout row(Context c) {
        LinearLayout row = new LinearLayout(c);
        row.setGravity(Gravity.CENTER);
        return row;
    }
    private static TextView label(Context c, String text, int size) {
        TextView view = new TextView(c);view.setText(text);view.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX,size);view.setTextColor(0xfff3f5f4);
        try {view.setTypeface(android.graphics.Typeface.createFromFile("/system/fonts/Mobis-Regular.ttf"));}
        catch(RuntimeException ignored) { }
        return view;
    }
    private static void addNames(LinearLayout body, String left, String right) {
        LinearLayout row=row(body.getContext());
        for(String value:new String[]{left,right}) {
            TextView text=label(body.getContext(),value,24);text.setGravity(Gravity.CENTER);
            row.addView(text,new LayoutParams(0,40,1));
        }
        body.addView(row,new LayoutParams(-1,-2));
    }
    private static void addTile(LinearLayout row, Tile tile) {
        LinearLayout cell=row(row.getContext());
        row.addView(cell,new LayoutParams(0,-2,1));
        float side=tile.wheel?.325f:.15f;
        cell.addView(new View(row.getContext()),new LayoutParams(0,1,side));
        LayoutParams p=new LayoutParams(0,76,1-2*side);p.setMargins(0,6,0,6);cell.addView(tile,p);
        cell.addView(new View(row.getContext()),new LayoutParams(0,1,side));
    }
    private LinearLayout addRow(LinearLayout body,Context c,final Actions actions,int color,int left,int right) {
        LinearLayout row=row(c);
        for(final int i:new int[]{left,right}) {
            final boolean heat=(i%2)==0;
            Tile tile=new Tile(c,color,heat,false);seats[i]=tile;
            String[] names={"운전석 열선","운전석 통풍","동승석 열선","동승석 통풍",
                    "뒷좌석 왼쪽 열선","뒷좌석 왼쪽 통풍","뒷좌석 오른쪽 열선","뒷좌석 오른쪽 통풍"};
            tile.setContentDescription(names[i]);
            tile.setOnClickListener(new OnClickListener(){public void onClick(View view){actions.request(i+1);}});
            addTile(row,tile);
        }
        body.addView(row,new LayoutParams(-1,-2));
        return row;
    }
    public void render(int[] state) {
        boolean valid=state!=null&&state.length==12;
        status.setVisibility(valid?GONE:VISIBLE);
        for(int i=0;i<seats.length;i++) {
            boolean rear=i>=4;
            int side=(i%4)/2;
            int option=valid?(rear?state[8+side]:state[side]):0;
            int current=valid?(rear?state[10+side]:state[2+side]):0;
            boolean heat=i%2==0;
            boolean supported=valid&&(!rear||state[7]==1)&&(heat?(option==1||option==2||option==5||option==6):(option==3||option==4||option==5||option==6));
            seats[i].setVisibility(!valid||supported?VISIBLE:INVISIBLE);
            seats[i].setEnabled(supported);
            seats[i].render(current,option);
        }
        rearCool.setVisibility(valid && (seats[5].isEnabled() || seats[7].isEnabled()) ? VISIBLE : GONE);
        wheel.setEnabled(valid&&state[4]==1);
        wheel.setVisibility(!valid||state[4]==1?VISIBLE:INVISIBLE);
        wheel.on=valid&&state[5]==1;
        wheel.invalidate();
    }

    private static final class Tile extends View {
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);final int background;final boolean heat,wheel;
        int level,steps=3;boolean on;
        Tile(Context c,int background,boolean heat,boolean wheel){super(c);this.background=background;this.heat=heat;this.wheel=wheel;setClickable(true);}
        @Override public void setPressed(boolean pressed) {
            if (isPressed() == pressed) return;
            super.setPressed(pressed);
            float scale = pressed ? 0.95f : 1f;
            animate().scaleX(scale).scaleY(scale).setDuration(pressed ? 80 : 130).start();
            invalidate();
        }
        void render(int state,int option){
            steps=option==1||option==3||option==5?2:3;
            int raw=heat?state-5:state-2;
            level=raw<1||raw>3?0:steps==2?(raw==1?1:raw==3?2:0):raw;
            invalidate();
        }
        // Paths use the simulator artwork's 24-unit seat and 32-unit wheel view boxes.
        private android.graphics.Path symbol;
        private void drawClimateSymbol(Canvas c,Paint pen,float x,float y,float size,boolean heat,boolean wheel){
            if(symbol==null)symbol=new android.graphics.Path();
            c.save();c.translate(x-size/2,y-size/2);
            float scale=size/(wheel?32:24);c.scale(scale,scale);symbol.reset();
            pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(wheel?2.4f:1.7f);
            if(wheel){
                symbol.moveTo(16,2.6f);symbol.cubicTo(23.8f,2.6f,29.1f,8.6f,29.1f,16.3f);
                symbol.cubicTo(29.1f,21.2f,27,25.4f,23.5f,27.5f);symbol.cubicTo(21.9f,28.5f,19.4f,28.9f,16,28.9f);
                symbol.cubicTo(12.6f,28.9f,10.1f,28.5f,8.5f,27.5f);symbol.cubicTo(5,25.4f,2.9f,21.2f,2.9f,16.3f);
                symbol.cubicTo(2.9f,8.6f,8.2f,2.6f,16,2.6f);c.drawPath(symbol,pen);
                symbol.reset();pen.setStyle(Paint.Style.FILL);
                symbol.moveTo(3.4f,14.2f);symbol.lineTo(10.9f,12.6f);symbol.lineTo(10.9f,17.7f);symbol.lineTo(3.4f,18.3f);symbol.close();
                symbol.moveTo(28.6f,14.2f);symbol.lineTo(21.1f,12.6f);symbol.lineTo(21.1f,17.7f);symbol.lineTo(28.6f,18.3f);symbol.close();c.drawPath(symbol,pen);
                symbol.reset();pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(1.7f);
                symbol.moveTo(16,11.6f);symbol.cubicTo(20.1f,11.6f,22,13.3f,22,16.8f);
                symbol.cubicTo(22,20.2f,20,21.8f,16,21.8f);symbol.cubicTo(12,21.8f,10,20.2f,10,16.8f);
                symbol.cubicTo(10,13.3f,11.9f,11.6f,16,11.6f);
            }else if(heat){
                for(int column=6;column<=18;column+=6){symbol.moveTo(column,17);symbol.cubicTo(column-4,13,column+4,11,column,6);}
                symbol.moveTo(4,21);symbol.lineTo(20,21);
            }else{
                symbol.moveTo(3,8);symbol.lineTo(14,8);symbol.arcTo(new RectF(11.4f,2.8f,16.6f,8),90,-270);
                symbol.moveTo(2,12);symbol.lineTo(19,12);symbol.arcTo(new RectF(16.5f,7,21.5f,12),90,-270);
                symbol.moveTo(4,16);symbol.lineTo(13,16);symbol.arcTo(new RectF(10.3f,16,15.7f,21.4f),270,270);
            }
            c.drawPath(symbol,pen);c.restore();
        }
        @Override protected void onDraw(Canvas canvas){
            super.onDraw(canvas);float w=getWidth(),h=getHeight();
            paint.setStyle(Paint.Style.FILL);paint.setColor(isPressed()?0xff283840:background);
            canvas.drawRoundRect(new RectF(0,0,w,h),h*.12f,h*.12f,paint);
            int ink=(wheel?on:level>0)?(heat?0xffffbc88:0xff8ee2fa):0xfff3f5f4;
            paint.setColor(ink);paint.setAlpha(isEnabled()?255:100);paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(2,h*.045f));paint.setStrokeCap(Paint.Cap.ROUND);
            float x=w*.40f,y=h*.5f,r=21;
            drawClimateSymbol(canvas,paint,x,y,r*2,heat,wheel);
            paint.setStyle(Paint.Style.FILL);
            if(wheel){paint.setTextAlign(Paint.Align.CENTER);paint.setTextSize(h*.22f);canvas.drawText(on?"ON":"OFF",w*.75f,y+h*.08f,paint);}
            else for(int i=0;i<steps;i++){paint.setColor(i<level?ink:0xff82919a);paint.setAlpha(isEnabled()?255:100);float p=y+(steps-1)*4-i*8;canvas.drawRoundRect(new RectF(x+r+15,p-2.5f,x+r+31,p+2.5f),h*.035f,h*.035f,paint);}
        }
    }
}

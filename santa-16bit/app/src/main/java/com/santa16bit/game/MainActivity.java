package com.santa16bit.game;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.*;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.view.*;
import java.util.*;
import java.util.Locale;

public class MainActivity extends Activity {
    private GameView game;
    private TextToSpeech voice;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().getDecorView().setSystemUiVisibility(5894 | 1024 | 512);
        voice = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) voice.setLanguage(Locale.US);
        });
        game = new GameView();
        setContentView(game);
    }
    @Override protected void onPause() { super.onPause(); if (game != null) game.stopLoop(); }
    @Override protected void onResume() { super.onResume(); if (game != null) game.startLoop(); }
    @Override protected void onDestroy() {
        if (voice != null) { voice.stop(); voice.shutdown(); }
        super.onDestroy();
    }

    private class GameView extends SurfaceView implements Runnable {
        private static final int MENU=0, FLIGHT=1, BOSS=2, OVER=3;
        private final SurfaceHolder surface = getHolder();
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Random random = new Random();
        private final ArrayList<Hazard> hazards = new ArrayList<>();
        private final SharedPreferences prefs = getSharedPreferences("santa", MODE_PRIVATE);
        private Thread loop;
        private volatile boolean running;
        private int state=MENU, hp=3, score=0, best, frame=0, krampusHp=8, laughTimer=0;
        private float sx=400, sy=300, targetX=400, targetY=300, krampusX=650;
        private boolean attackFlash=false, braOnHead=false;
        private int braTimer=0, messageTimer=0, invulnerable=0, dodgeTimer=0;
        private String message="";

        private class Hazard {
            float x,y,speed; int type; boolean big;
            Hazard(float x,float y,float speed,int type,boolean big){this.x=x;this.y=y;this.speed=speed;this.type=type;this.big=big;}
        }
        GameView(){ super(MainActivity.this); setFocusable(true); best=prefs.getInt("best",0); }
        void startLoop(){ if(loop==null || !loop.isAlive()){running=true;loop=new Thread(this,"SantaGameLoop");loop.start();} }
        void stopLoop(){running=false; if(loop!=null){try{loop.join(250);}catch(InterruptedException ignored){} loop=null;} }
        @Override public void run(){
            while(running){
                long start=System.currentTimeMillis();
                if(surface.getSurface().isValid()){
                    Canvas c=null;
                    try { c=surface.lockCanvas(); if(c!=null){ synchronized(surface){ update(); render(c); } } }
                    finally { if(c!=null) surface.unlockCanvasAndPost(c); }
                }
                long wait=33-(System.currentTimeMillis()-start);
                if(wait>0) try{Thread.sleep(wait);}catch(InterruptedException ignored){}
            }
        }
        private void update(){
            frame++;
            if(messageTimer>0)messageTimer--;
            if(braTimer>0){braTimer--; if(braTimer==0)braOnHead=false;}
            if(invulnerable>0)invulnerable--;
            if(state==FLIGHT){
                sx+=(targetX-sx)*.22f; sy+=(targetY-sy)*.22f;
                if(frame%48==0) hazards.add(new Hazard(850,95+random.nextInt(265),3.1f+random.nextFloat()*2.3f,random.nextInt(4),random.nextBoolean()));
                Iterator<Hazard> it=hazards.iterator();
                while(it.hasNext()){
                    Hazard h=it.next(); h.x-=h.speed;
                    if(Math.abs(h.x-sx)<(h.type==0?38:29) && Math.abs(h.y-sy)<(h.type==0?36:27) && invulnerable==0){
                        it.remove(); hit(h.type,h.big); continue;
                    }
                    if(h.x < -55){it.remove();score+=10;}
                }
                if(score>=500){state=BOSS;hazards.clear();krampusHp=8;message="КРАМПУС НА КРЫШЕ!";messageTimer=100;}
            } else if(state==BOSS){
                krampusX=650+(float)Math.sin(frame*.035)*35;
                if(dodgeTimer>0) dodgeTimer--;
                if(frame%55==0){
                    if(dodgeTimer==0 && invulnerable==0){
                        hp--; invulnerable=45; message="СНЕЖОК! WHAT THE FUCK?!";
                        messageTimer=65; speak("What the fuck"); if(hp<=0)endGame();
                    } else {
                        message="ПРОМАХ!"; messageTimer=28;
                    }
                }
                if(attackFlash){krampusHp--;attackFlash=false;if(krampusHp<=0){score+=500;state=FLIGHT;frame=0;message="КРАМПУС ПОВЕРЖЕН!";messageTimer=100;}}
            }
            if(state==OVER && frame%30==0) { /* idle game-over animation */ }
        }
        private void hit(int type, boolean big){
            hp--; invulnerable=55;
            if(type==0){
                braOnHead=true; braTimer=90;
                if(big){message="МАДАМ, КАК У ВАС СПИНА НЕ БОЛИТ?!";speak("Madam, how does your back not hurt?");}
                else {message="ХА-ХА-ХА! ВОТ ЭТО РАЗМЕРЧИК!";speak("Ha ha ha! Now that is a size!");}
            } else {message="WHAT THE FUCK?!";speak("What the fuck");}
            messageTimer=95;
            if(hp<=0)endGame();
        }
        private void speak(String words){ if(voice!=null)voice.speak(words,TextToSpeech.QUEUE_FLUSH,null,"santa-line"); }
        private void endGame(){state=OVER;best=Math.max(best,score);prefs.edit().putInt("best",best).apply();}

        private void rect(Canvas c,int color,float l,float t,float r,float b){
            paint.setColor(color);paint.setStyle(Paint.Style.FILL);c.drawRect(l,t,r,b,paint);
        }
        private void label(Canvas c,String s,float x,float y,int size,int color){
            paint.setColor(color);paint.setTextSize(size);paint.setTypeface(Typeface.create("monospace",Typeface.BOLD));c.drawText(s,x,y,paint);
        }
        private void render(Canvas raw){
            int w=raw.getWidth(),h=raw.getHeight();raw.save();raw.scale(w/800f,h/450f);
            rect(raw,0xff07172d,0,0,800,450);
            if(state==MENU){
                drawStars(raw); label(raw,"SANTA",300,125,52,0xffffe18a);
                label(raw,"WHAT THE FUCK?!",205,170,27,0xffff667b);
                drawSleigh(raw,400,255);
                label(raw,"TAP TO START",300,365,22,0xffffffff);
                label(raw,"BEST "+best,20, thirty(),16,0xffd9eaff);
            } else if(state==FLIGHT){
                drawTopDown(raw);
            } else if(state==BOSS){
                drawBoss(raw);
            } else {
                drawStars(raw);label(raw,"SANTA DOWN!",260,190,34,0xffff657a);
                label(raw,"SCORE "+score+"    BEST "+best,245,235,19,0xffffffff);
                label(raw,"TAP TO FLY AGAIN",270,310,20,0xffffe18a);
            }
            raw.restore();
        }
        private int thirty(){return 30;}
        private void drawStars(Canvas c){
            for(int i=0;i<55;i++){float x=(i*97)%800,y=(i*53+frame)%440;rect(c,0xffd7efff,x,y,x+2,y+2);}
        }
        private void drawTopDown(Canvas c){
            // Side-scrolling winter village: layered 16-bit scenery with painted-looking silhouettes.
            drawWinterSky(c);
            drawDistantVillage(c);
            drawSnowyRoad(c);
            drawNearHouses(c);
            drawSnowfall(c);
            for(Hazard o:hazards)drawHazard(c,o);
            drawFlyingSleigh(c,sx,sy);
            if(braOnHead)drawBra(c,sx+5,sy-40,.58f,frame*.12f);
            hud(c);
            if(messageTimer>0){rect(c,0xaa061326,90,55,710,105);label(c,message,105,86,message.length()>34?13:17,0xffffe18a);}
            label(c,"DRAG TO STEER",315,435,13,0xffd9eaff);
        }
        private void drawWinterSky(Canvas c){
            rect(c,0xff102b4b,0,0,800,450);
            rect(c,0xff173958,0,0,800,190);
            rect(c,0xff234b69,0,190,800,310);
            // Moon glow and moon.
            paint.setColor(0x334fe4ff);c.drawCircle(675,75,54,paint);
            paint.setColor(0xfffff0c9);c.drawCircle(675,75,25,paint);
            paint.setColor(0xff173958);c.drawCircle(686,66,22,paint);
            for(int i=0;i<34;i++){
                float x=(i*137+frame*.35f)%800, y=(i*67)%205;
                rect(c,0xffd7ecff,x,y,x+2,y+2);
            }
        }
        private void drawDistantVillage(Canvas c){
            float scroll=(frame*1.0f)%260;
            for(int i=-1;i<5;i++){
                float x=i*260-scroll;
                int wall=(i%2==0)?0xff365775:0xff405d78;
                rect(c,wall,x,172,x+205,330);
                // Roof silhouette with snow cap.
                Path roof=new Path();roof.moveTo(x-15,178);roof.lineTo(x+85,105);roof.lineTo(x+220,178);roof.close();
                paint.setColor(0xff203e5a);c.drawPath(roof,paint);
                Path snow=new Path();snow.moveTo(x-15,174);snow.lineTo(x+85,101);snow.lineTo(x+220,174);
                paint.setColor(0xffe8f5ff);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(7);c.drawPath(snow,paint);paint.setStyle(Paint.Style.FILL);
                for(int w=0;w<3;w++)for(int h=0;h<2;h++){
                    float wx=x+28+w*54, wy=205+h*54;
                    rect(c,0xff182f49,wx,wy,wx+25,wy+34);
                    rect(c,0xffffd98a,wx+3,wy+3,wx+22,wy+30);
                    rect(c,0xfffff0bd,wx+10,wy+3,wx+13,wy+30);
                }
            }
        }
        private void drawSnowyRoad(Canvas c){
            // Broad snowy street gives the scene depth beneath the flying sleigh.
            rect(c,0xffa9c9dc,0,338,800,450);
            Path road=new Path();road.moveTo(0,355);road.quadTo(380,322,800,356);road.lineTo(800,450);road.lineTo(0,450);road.close();
            paint.setColor(0xffeaf5fc);c.drawPath(road,paint);
            rect(c,0xffc4dbe8,0,395,800,450);
            for(int i=0;i<13;i++){
                float x=(i*83-frame*2.5f)%850;if(x<0)x+=850;
                rect(c,0xffc1d8e8,x,370+(i%3)*19,x+25,372+(i%3)*19);
            }
        }
        private void drawNearHouses(Canvas c){
            float scroll=(frame*2.2f)%310;
            for(int i=-1;i<4;i++){
                float x=i*310-scroll;
                int wall=(i%2==0)?0xff6c5264:0xff4d6579;
                rect(c,wall,x,253,x+240,405);
                rect(c,0xff263e59,x+12,278,x+228,405);
                // Steep snow-loaded roof.
                Path roof=new Path();roof.moveTo(x-18,265);roof.lineTo(x+104,194);roof.lineTo(x+258,265);roof.close();
                paint.setColor(0xff314d68);c.drawPath(roof,paint);
                Path cap=new Path();cap.moveTo(x-20,259);cap.lineTo(x+104,188);cap.lineTo(x+258,259);
                paint.setColor(0xfff2f8ff);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(10);c.drawPath(cap,paint);paint.setStyle(Paint.Style.FILL);
                // Warm windows.
                for(int w=0;w<3;w++){
                    float wx=x+32+w*65;
                    rect(c,0xff172c43,wx,296,wx+37,355);
                    rect(c,0xffffcf78,wx+4,300,wx+33,351);
                    rect(c,0xfffff0b5,wx+17,300,wx+20,351);
                    rect(c,0xfffff0b5,wx+4,324,wx+33,327);
                }
                // Colorful festive garland with glowing bulbs.
                paint.setColor(0xffd5b56a);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(3);
                Path garland=new Path();garland.moveTo(x+5,270);garland.quadTo(x+120,307,x+235,270);c.drawPath(garland,paint);
                paint.setStyle(Paint.Style.FILL);
                int[] bulbs={0xffff5364,0xffffd45c,0xff6ce5c1,0xff7ac8ff,0xffd88cff};
                for(int b=0;b<9;b++){
                    float bx=x+12+b*27, by=279+(float)Math.sin(b*.55f)*10;
                    paint.setColor(bulbs[b%bulbs.length]);c.drawCircle(bx,by,4.2f,paint);
                    paint.setColor(0x66ffffff);c.drawCircle(bx-1,by-1,1.4f,paint);
                }
                // Chimney and a curling smoke puff.
                rect(c,0xff8a5660,x+185,205,x+210,246);rect(c,0xfff2f8ff,x+181,201,x+214,208);
                paint.setColor(0x99e8f5ff);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(3);
                Path smoke=new Path();smoke.moveTo(x+198,198);smoke.cubicTo(x+175,183,x+221,174,x+196,158);c.drawPath(smoke,paint);paint.setStyle(Paint.Style.FILL);
            }
        }
        private void drawSnowfall(Canvas c){
            for(int i=0;i<70;i++){
                float x=(i*113+frame*(.7f+(i%3)*.25f))%800;
                float y=(i*59+frame*(1.1f+(i%4)*.22f))%450;
                paint.setColor(i%4==0?0xffe9f7ff:0xbbe4f3ff);
                c.drawCircle(x,y,i%5==0?2.3f:1.3f,paint);
            }
        }
        private void drawFlyingSleigh(Canvas c,float x,float y){
            // Side view: all nine reindeer lead the sleigh, Santa is clearly visible.
            float bob=(float)Math.sin(frame*.12f)*3f;
            paint.setColor(0xffd7b77d);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(2.4f);
            c.drawLine(x+5,y+8,x+20,y-5,paint);c.drawLine(x+20,y-5,x+70,y-5,paint);
            c.drawLine(x+70,y-5,x+95,y+15,paint);paint.setStyle(Paint.Style.FILL);
            for(int i=0;i<9;i++){
                float rx=x+78+i*13, ry=y-10+(i%3)*5+bob;
                float phase=frame*.24f+i*.7f;
                float leg=(float)Math.sin(phase)*5;
                // Side-on pixel deer body, head, antlers and four galloping legs.
                rect(c,0xff8e542f,rx-8,ry-5,rx+9,ry+7);
                rect(c,0xffc58a50,rx+4,ry-12,rx+13,ry-3);
                rect(c,0xffffd69a,rx+10,ry-9,rx+14,ry-5);
                rect(c,0xffe4c18c,rx+5,ry-20,rx+7,ry-11);
                rect(c,0xffe4c18c,rx+7,ry-19,rx+13,ry-17);
                rect(c,0xffe4c18c,rx+4,ry-16,rx+9,ry-14);
                rect(c,0xff8e542f,rx-5,ry+5+leg,rx-2,ry+16+leg);
                rect(c,0xff8e542f,rx+4,ry+5-leg,rx+7,ry+16-leg);
                rect(c,0xff382b30,rx-5,ry+14+leg,rx-1,ry+17+leg);
                rect(c,0xff382b30,rx+4,ry+14-leg,rx+8,ry+17-leg);
                if(i==0){paint.setColor(0xffff354e);c.drawCircle(rx+14,ry-7,3.5f,paint);paint.setColor(0xffd7b77d);}
            }
            // Sleigh runners and curved golden body.
            paint.setColor(0xffe5b84d);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(4);
            Path runner=new Path();runner.moveTo(x-38,y+35+bob);runner.quadTo(x+10,y+47+bob,x+53,y+30+bob);c.drawPath(runner,paint);
            paint.setStyle(Paint.Style.FILL);
            rect(c,0xff9c273d,x-34,y-5+bob,x+37,y+29+bob);
            rect(c,0xffffd05e,x-36,y+24+bob,x+48,y+29+bob);
            rect(c,0xfff0c15a,x-29,y-10+bob,x+32,y-5+bob);
            // Santa's face, white beard, red coat and wind-blown cap.
            rect(c,0xffe0a16f,x-4,y-34+bob,x+24,y-12+bob);
            rect(c,0xffffd4ad,x+8,y-34+bob,x+26,y-18+bob);
            rect(c,0xfff5f2e9,x-2,y-21+bob,x+25,y-7+bob);
            rect(c,0xffd51e38,x-13,y-15+bob,x+15,y+12+bob);
            rect(c,0xfff5f2e9,x-16,y+7+bob,x+18,y+13+bob);
            drawSantaHat(c,x+8,y-33+bob,frame*.19f);
            // A gold harness line visually connects the team to the sleigh.
            paint.setColor(0xffffd36b);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(2);
            c.drawLine(x+32,y+3+bob,x+75,y-7+bob,paint);paint.setStyle(Paint.Style.FILL);
        }
        private void drawHazard(Canvas c,Hazard o){
            if(o.type==0){
                drawBra(c,o.x,o.y,1.0f,frame*.08f);
            } else if(o.type==1){
                rect(c,0xfff4fbff,o.x-9,o.y-9,o.x+9,o.y+9);rect(c,0xff83caff,o.x-12,o.y-3,o.x+12,o.y+3);
            } else if(o.type==2){
                rect(c,0xff9c3445,o.x-15,o.y-13,o.x+15,o.y+14);rect(c,0xffe4b39a,o.x-8,o.y-22,o.x+8,o.y-10);
            } else {
                rect(c,0xff1b1b28,o.x-13,o.y-9,o.x+13,o.y+9);rect(c,0xffeeeeee,o.x-3,o.y-16,o.x+3,o.y-7);
            }
        }
        private void drawReindeer(Canvas c,float x,float y,float phase,boolean rudolph){
            // Compact pixel-art reindeer facing forward; legs gallop in a travelling wave.
            float bob=(float)Math.sin(phase)*2.2f;
            float yy=y+bob;
            int brown=0xff9c5d2f, light=0xffffd28a, cream=0xfff1d7a0;
            // Antlers and ears.
            rect(c,0xffd8b27a,x-8,yy-15,x-5,yy-7);
            rect(c,0xffd8b27a,x+5,yy-15,x+8,yy-7);
            rect(c,0xffd8b27a,x-11,yy-17,x-6,yy-14);
            rect(c,0xffd8b27a,x+6,yy-17,x+11,yy-14);
            rect(c,0xffd8b27a,x-9,yy-20,x-6,yy-16);
            rect(c,0xffd8b27a,x+6,yy-20,x+9,yy-16);
            rect(c,brown,x-8,yy-9,x+8,yy+12);
            rect(c,light,x-6,yy-13,x+6,yy-7);
            rect(c,cream,x-5,yy+2,x+5,yy+9);
            rect(c,rudolph?0xffd51e38:0xff6d3927,x-3,yy-16,x+3,yy-12);
            if(rudolph) rect(c,0xffff394e,x-3,yy-17,x+3,yy-13);
            // Four alternating legs create a soft swimming/flying gallop.
            float swing=(float)Math.sin(phase)*4.0f;
            rect(c,brown,x-9,yy+2+swing,x-5,yy+10+swing);
            rect(c,brown,x+5,yy+2-swing,x+9,yy+10-swing);
            rect(c,brown,x-8,yy+8-swing,x-5,yy+15-swing);
            rect(c,brown,x+5,yy+8+swing,x+8,yy+15+swing);
            rect(c,0xff332638,x-9,yy+14+swing,x-4,yy+17+swing);
            rect(c,0xff332638,x+4,yy+14-swing,x+9,yy+17-swing);
        }
        private void drawSleigh(Canvas c,float x,float y){
            // Nine reindeer: eight in four pairs plus Rudolph leading the team.
            // Their staggered phases make the whole team gallop like it is floating.
            paint.setColor(0xffd8b27a);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(2.2f);
            c.drawLine(x-8,y-8,x-24,y-37,paint);c.drawLine(x+8,y-8,x+24,y-37,paint);
            c.drawLine(x-24,y-37,x-24,y-94,paint);c.drawLine(x+24,y-37,x+24,y-94,paint);
            c.drawLine(x-24,y-94,x,y-119,paint);c.drawLine(x+24,y-94,x,y-119,paint);
            paint.setStyle(Paint.Style.FILL);
            int index=0;
            for(int row=0;row<4;row++){
                float ry=y-91+row*18;
                drawReindeer(c,x-24,ry,frame*.22f+index*.72f,false);index++;
                drawReindeer(c,x+24,ry,frame*.22f+index*.72f,false);index++;
            }
            drawReindeer(c,x,y-119,frame*.22f+index*.72f,true);
            // Sleigh body and Santa remain behind the leading team.
            rect(c,0xffd5a05d,x-30,y-9,x+30,y+1);
            rect(c,0xffd0223d,x-25,y-5,x+25,y+28);rect(c,0xfff3c85e,x-22,y-2,x+22,y+2);
            rect(c,0xffffd2a0,x-12,y+2,x+12,y+17);rect(c,0xfff5f0e8,x-15,y-12,x+15,y-3);
            drawSantaHat(c,x,y-18,frame*.16f);
        }
        private void drawSantaHat(Canvas c,float x,float y,float phase){
            // Soft wind-blown cap: the tip bends and sways continuously.
            float sway=(float)Math.sin(phase)*5.5f;
            float lift=(float)Math.cos(phase*.8f)*1.8f;
            Path cap=new Path();
            cap.moveTo(x-15,y+4);cap.lineTo(x-11,y-8);cap.lineTo(x-4+sway*.45f,y-18);
            cap.quadTo(x+1+sway,y-27+lift,x+7+sway,y-31+lift);
            cap.quadTo(x+5+sway*1.25f,y-21+lift,x+11+sway,y-10);
            cap.lineTo(x+15,y+4);cap.close();
            paint.setColor(0xffd51e38);paint.setStyle(Paint.Style.FILL);c.drawPath(cap,paint);
            rect(c,0xffffffff,x-17,y+1,x+17,y+6);
            float pomX=x+7+sway, pomY=y-31+lift;
            rect(c,0xffffffff,pomX-4,pomY-4,pomX+4,pomY+4);
            paint.setStyle(Paint.Style.FILL);
        }
        private void drawBra(Canvas c,float x,float y,float scale,float phase){
            // Shaped pixel-art bra: rounded cups, center bridge, curved straps and band.
            c.save();c.translate(x,y);c.scale(scale,scale);
            float flutter=(float)Math.sin(phase)*1.8f;
            Path band=new Path();band.moveTo(-29,3);band.quadTo(0,12+flutter,29,3);
            band.lineTo(27,9);band.quadTo(0,18+flutter, -27,9);band.close();
            paint.setColor(0xffbd477b);paint.setStyle(Paint.Style.FILL);c.drawPath(band,paint);
            Path left=new Path();left.moveTo(-29,1);left.quadTo(-28,-15,-16,-16);
            left.quadTo(-5,-17,-3,-2);left.quadTo(-14,7,-25,3);left.close();
            Path right=new Path();right.moveTo(29,1);right.quadTo(28,-15,16,-16);
            right.quadTo(5,-17,3,-2);right.quadTo(14,7,25,3);right.close();
            paint.setColor(0xffff78ad);c.drawPath(left,paint);c.drawPath(right,paint);
            paint.setColor(0xffffb5d0);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(2.2f);
            c.drawPath(left,paint);c.drawPath(right,paint);
            paint.setStyle(Paint.Style.FILL);
            rect(c,0xffffd8e6,-4,-7,4,5);
            paint.setColor(0xfff5c4d8);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(2.4f);
            Path straps=new Path();straps.moveTo(-21,-10);straps.quadTo(-31,-22,-26,-27);
            straps.moveTo(21,-10);straps.quadTo(31,-22,26,-27);c.drawPath(straps,paint);
            paint.setStyle(Paint.Style.FILL);
            c.restore();
        }
        private void hud(Canvas c){
            label(c,"SCORE "+score,18,29,17,0xffffffff);label(c,"♥ "+hp,715,29,20,0xffff667b);
        }
        private void drawBoss(Canvas c){
            // Camera switches to classic side-on boss arena.
            rect(c,0xff1a2a47,0,325,800,450);rect(c,0xffdceeff,0,318,800,328);
            for(int i=0;i<7;i++)rect(c,0xff263e5b,i*125,265+(i%2)*22,i*125+95,325);
            // Santa on the left.
            rect(c,0xffc9233d,155,255,225,325);rect(c,0xffffd1a1,174,226,207,262);
            rect(c,0xffffffff,168,247,212,256);rect(c,0xfff7f0e7,165,220,215,229);
            // Krampus on the right.
            rect(c,0xff63283d,560,215,655,325);rect(c,0xffa94b50,570,180,645,235);
            rect(c,0xffe7b36e,570,170,585,188);rect(c,0xffe7b36e,630,170,645,188);
            rect(c,0xff17131e,585,200,595,210);rect(c,0xff17131e,620,200,630,210);
            label(c,"KRAMPUS",560,155,17,0xffffd37a);
            rect(c,0xff5a1d2c,550,90,690,106);rect(c,0xffe14c5e,550,90,550+140*(krampusHp/8f),106);
            label(c,"BOSS",550,78,13,0xffffffff);hud(c);
            rect(c,0xff244b72,625,365,780,430);label(c,"АТАКА",670,405,18,0xffffffff);
            rect(c,0xff244b72,20,365,170,430);label(c,"УКЛОН",58,405,18,0xffffffff);
            if(messageTimer>0){label(c,message,180,52,17,0xffffe18a);}
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            float x=e.getX()*800f/getWidth(),y=e.getY()*450f/getHeight();
            if(e.getAction()==MotionEvent.ACTION_DOWN){
                if(state==MENU||state==OVER){startNew();return true;}
                if(state==BOSS){
                    if(x>600&&y>340){attackFlash=true;return true;}
                    if(x<190&&y>340){dodgeTimer=70;invulnerable=18;message="УКЛОНЕНИЕ!";messageTimer=30;return true;}
                }
                targetX=Math.max(55,Math.min(745,x));targetY=Math.max(95,Math.min(390,y));return true;
            }
            if(e.getAction()==MotionEvent.ACTION_MOVE && state==FLIGHT){
                targetX=Math.max(55,Math.min(745,x));targetY=Math.max(95,Math.min(390,y));return true;
            }
            return true;
        }
        @Override public boolean onKeyDown(int keyCode, KeyEvent event){
            if(keyCode==KeyEvent.KEYCODE_DPAD_CENTER || keyCode==KeyEvent.KEYCODE_ENTER || keyCode==KeyEvent.KEYCODE_BUTTON_A){
                if(state==MENU||state==OVER){startNew();return true;}
                if(state==BOSS){attackFlash=true;return true;}
            }
            if(keyCode==KeyEvent.KEYCODE_BUTTON_B || keyCode==KeyEvent.KEYCODE_ESCAPE){
                if(state==BOSS){dodgeTimer=70;invulnerable=18;return true;}
                if(state==FLIGHT){state=MENU;return true;}
            }
            if(state==FLIGHT){
                if(keyCode==KeyEvent.KEYCODE_DPAD_LEFT)targetX-=34;
                if(keyCode==KeyEvent.KEYCODE_DPAD_RIGHT)targetX+=34;
                if(keyCode==KeyEvent.KEYCODE_DPAD_UP)targetY-=28;
                if(keyCode==KeyEvent.KEYCODE_DPAD_DOWN)targetY+=28;
                targetX=Math.max(55,Math.min(745,targetX));targetY=Math.max(95,Math.min(390,targetY));
                return true;
            }
            return super.onKeyDown(keyCode,event);
        }
        @Override public boolean onGenericMotionEvent(MotionEvent event){
            if((event.getSource()&InputDevice.SOURCE_JOYSTICK)==InputDevice.SOURCE_JOYSTICK && event.getAction()==MotionEvent.ACTION_MOVE && state==FLIGHT){
                float ax=event.getAxisValue(MotionEvent.AXIS_X), ay=event.getAxisValue(MotionEvent.AXIS_Y);
                if(Math.abs(ax)>.18f)targetX=Math.max(55,Math.min(745,sx+ax*180));
                if(Math.abs(ay)>.18f)targetY=Math.max(95,Math.min(390,sy+ay*150));
                return true;
            }
            return super.onGenericMotionEvent(event);
        }
        private void startNew(){state=FLIGHT;hp=3;score=0;frame=0;sx=400;sy=300;targetX=sx;targetY=sy;hazards.clear();braOnHead=false;messageTimer=0;dodgeTimer=0;}
    }
}

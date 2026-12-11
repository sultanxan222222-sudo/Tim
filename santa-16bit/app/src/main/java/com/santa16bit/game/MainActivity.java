package com.santa16bit.game;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.*;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.view.*;
import java.util.*;
import java.util.Locale;

public class MainActivity extends Activity {
    private GameView game;
    private TextToSpeech voice;
    private AudioEngine audio;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().getDecorView().setSystemUiVisibility(5894 | 1024 | 512);
        voice = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) voice.setLanguage(Locale.US);
        });
        audio = new AudioEngine();
        audio.start();
        game = new GameView();
        setContentView(game);
    }
    @Override protected void onPause() { super.onPause(); if (game != null) game.stopLoop(); if (audio != null) audio.pause(); }
    @Override protected void onResume() { super.onResume(); if (game != null) game.startLoop(); if (audio != null) audio.resume(); }
    @Override protected void onDestroy() {
        if (voice != null) { voice.stop(); voice.shutdown(); }
        if (audio != null) audio.release();
        super.onDestroy();
    }


    // Warm orchestral-style arrangement of the public-domain Jingle Bells melody.
    // Locally synthesized strings, woodwind lead, soft bells and bass; no recorded samples.
    private static class AudioEngine {
        private static final int RATE=22050, BLOCK=512;
        private static final int[] NOTES={659,659,659,659,659,659,659,784,523,587,659,698,698,698,698,698,659,659,659,659,587,587,659,587,784};
        private static final float[] BEATS={.5f,.5f,1f,.5f,.5f,1f,.5f,.5f,.5f,.5f,2f,.5f,.5f,.5f,.5f,.5f,.5f,.5f,.5f,.5f,.5f,.5f,.5f,1f,1f};
        private static final int[][] CHORDS={{262,330,392},{262,330,392},{262,330,392},{262,330,392},
            {349,440,523},{262,330,392},{262,330,392},{392,494,587},
            {262,330,392},{349,440,523},{262,330,392},{349,440,523},
            {349,440,523},{349,440,523},{349,440,523},{349,440,523},
            {262,330,392},{262,330,392},{262,330,392},{262,330,392},
            {392,494,587},{392,494,587},{262,330,392},{392,494,587},{392,494,587}};
        private AudioTrack track;
        private Thread thread;
        private volatile boolean running, paused;
        private volatile int effectSamples;
        private int noteIndex=0, noteSample=0;
        private double leadPhase=0, padPhase1=0, padPhase2=0, bassPhase=0, bellPhase=0, effectPhase=0;
        private float envelope=0;
        AudioEngine(){
            int min=AudioTrack.getMinBufferSize(RATE,AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT);
            track=new AudioTrack(AudioManager.STREAM_MUSIC,RATE,AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT,Math.max(min,BLOCK*8),AudioTrack.MODE_STREAM);
        }
        void start(){ if(thread!=null)return; running=true; thread=new Thread(()->{
            short[] pcm=new short[BLOCK];
            while(running){
                if(paused){try{Thread.sleep(80);}catch(InterruptedException ignored){} continue;}
                for(int i=0;i<BLOCK;i++){
                    int hz=NOTES[noteIndex];
                    int[] chord=CHORDS[noteIndex];
                    int duration=Math.max(1,(int)(RATE*60.0/108.0*BEATS[noteIndex]));
                    float pos=noteSample/(float)duration;
                    float attack=Math.min(1f,pos*12f);
                    float release=Math.min(1f,(1f-pos)*7f);
                    envelope=Math.min(attack,release);
                    double vibrato=1.0+0.0022*Math.sin(2.0*Math.PI*5.1*noteSample/RATE);
                    // Rounded legato string/woodwind lead with gentle vibrato.
                    double lead=Math.sin(leadPhase)*0.105 + Math.sin(leadPhase*2.0)*0.018 + Math.sin(leadPhase*3.0)*0.006;
                    leadPhase+=2.0*Math.PI*hz*vibrato/RATE;
                    // Soft sustained string triad under the melody.
                    double pad=(Math.sin(padPhase1)+Math.sin(padPhase2)+Math.sin(padPhase1*1.5))*0.027;
                    padPhase1+=2.0*Math.PI*chord[0]/RATE;
                    padPhase2+=2.0*Math.PI*chord[1]/RATE;
                    // Gentle pizzicato/cello pulse on the chord root.
                    double bass=Math.sin(bassPhase)*0.055;
                    bassPhase+=2.0*Math.PI*(chord[0]/2.0)/RATE;
                    // A restrained celesta sparkle, not a sharp arcade beep.
                    double bell=Math.sin(bellPhase)*Math.exp(-((noteSample%Math.max(1,duration))/(RATE*.22)))*0.018;
                    bellPhase+=2.0*Math.PI*hz*2.0/RATE;
                    double sample=lead*envelope+pad*0.72+bass+bell;
                    if(effectSamples>0){
                        double t=1.0-(effectSamples/5200.0);
                        sample+=Math.sin(2.0*Math.PI*(190.0+250.0*t)*effectPhase)*0.16*(1.0-t);
                        effectPhase+=1.0/RATE;effectSamples--;
                    }
                    pcm[i]=(short)(Math.max(-0.75,Math.min(0.75,sample))*32767);
                    noteSample++;
                    if(noteSample>=duration){
                        noteSample=0;noteIndex=(noteIndex+1)%NOTES.length;
                    }
                }
                if(track!=null)track.write(pcm,0,BLOCK);
            }
        },"SantaOrchestra"); thread.setDaemon(true); thread.start(); }
        void collision(int kind){ effectSamples=kind==0?7000:5200; effectPhase=0; }
        void pause(){paused=true;if(track!=null)track.pause();}
        void resume(){paused=false;if(track!=null){try{track.play();}catch(Exception ignored){}}}
        void release(){running=false;if(thread!=null){try{thread.join(250);}catch(InterruptedException ignored){}}if(track!=null){try{track.stop();}catch(Exception ignored){}track.release();track=null;}thread=null;}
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
                if(frame%92==0) hazards.add(new Hazard(820,188+random.nextInt(34),5.0f+random.nextFloat()*1.2f,1,false));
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
                        if(audio!=null)audio.collision(1);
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
            if(audio!=null)audio.collision(type);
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
                if((i&1)==0){
                    float impX=x+105+(float)Math.sin(frame*.045f+i)*3f;
                    drawKrampusMinion(c,impX,191+(float)Math.sin(frame*.12f+i)*1.5f,frame*.16f+i);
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
        private void drawKrampusMinion(Canvas c,float x,float roofY,float phase){
            float bob=(float)Math.sin(phase)*2.2f, swing=(float)Math.sin(phase*1.7f);
            paint.setColor(0x55304760);c.drawOval(x-17,roofY-2,x+18,roofY+5,paint);
            paint.setColor(0xff56304f);c.drawOval(x-12,roofY-28+bob,x+12,roofY-5+bob,paint);
            paint.setColor(0xff8e4967);c.drawOval(x-10,roofY-38+bob,x+10,roofY-20+bob,paint);
            paint.setColor(0xffd7b58b);
            Path horns=new Path();horns.moveTo(x-8,roofY-33+bob);horns.quadTo(x-17,roofY-48+bob,x-14,roofY-51+bob);horns.quadTo(x-7,roofY-46+bob,x-5,roofY-36+bob);
            horns.moveTo(x+7,roofY-33+bob);horns.quadTo(x+17,roofY-48+bob,x+14,roofY-51+bob);horns.quadTo(x+7,roofY-46+bob,x+5,roofY-36+bob);c.drawPath(horns,paint);
            paint.setColor(0xffffd15a);c.drawCircle(x-4,roofY-31+bob,2.4f,paint);c.drawCircle(x+4,roofY-31+bob,2.4f,paint);
            paint.setColor(0xff211522);c.drawCircle(x-4,roofY-31+bob,1.1f,paint);c.drawCircle(x+4,roofY-31+bob,1.1f,paint);
            paint.setColor(0xff321d30);c.drawOval(x-5,roofY-25+bob,x+5,roofY-21+bob,paint);
            paint.setColor(0xff8e4967);paint.setStrokeWidth(4.5f);paint.setStrokeCap(Paint.Cap.ROUND);
            float ex=x+14+swing*4, ey=roofY-22+bob-swing*3;
            c.drawLine(x+7,roofY-23+bob,ex,ey,paint);c.drawLine(ex,ey,x+17+swing*7,roofY-31+bob-swing*7,paint);
            c.drawLine(x-7,roofY-23+bob,x-16,roofY-15+bob+(float)Math.cos(phase)*2,paint);
            paint.setStrokeCap(Paint.Cap.BUTT);paint.setColor(0xff35213a);
            c.drawOval(x-10,roofY-9+bob,x-2,roofY-4+bob,paint);c.drawOval(x+2,roofY-9+bob,x+10,roofY-4+bob,paint);
            paint.setColor(0xffa65b76);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(2.2f);
            Path tail=new Path();tail.moveTo(x-8,roofY-13+bob);tail.quadTo(x-21,roofY-10+bob,x-18,roofY-19+bob);c.drawPath(tail,paint);paint.setStyle(Paint.Style.FILL);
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
            // A readable side-view team: nine individually animated reindeer in a 3x3 flying formation.
            float bob=(float)Math.sin(frame*.10f)*3.5f;
            float wind=(float)Math.sin(frame*.08f)*2.5f;
            // Harness lines are drawn first so the animals remain clearly readable.
            paint.setColor(0xffffd36b);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(2.2f);
            c.drawLine(x+10,y+7+bob,x+92,y-10+bob,paint);
            c.drawLine(x+10,y+17+bob,x+92,y+24+bob,paint);
            c.drawLine(x+92,y-10+bob,x+215,y-10+bob,paint);
            c.drawLine(x+92,y+24+bob,x+215,y+24+bob,paint);
            paint.setStyle(Paint.Style.FILL);
            // Back row first, then middle and front row. Rudolph leads at the very front.
            for(int row=2;row>=0;row--){
                for(int col=2;col>=0;col--){
                    int index=row*3+col;
                    float dx=x+100+col*43+(row%2)*12;
                    float dy=y-30+row*28+bob+(float)Math.sin(frame*.10f+index*.55f)*2.4f;
                    drawSideReindeer(c,dx,dy,frame*.24f+index*.67f,index==8);
                }
            }
            // Sleigh runners and polished golden trim.
            paint.setColor(0xffe8bd58);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(4);
            Path runner=new Path();runner.moveTo(x-73,y+35+bob);runner.quadTo(x-20,y+51+bob,x+34,y+31+bob);
            c.drawPath(runner,paint);paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xfff7d77d);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1.5f);
            c.drawLine(x-65,y+37+bob,x+25,y+37+bob,paint);paint.setStyle(Paint.Style.FILL);
            // Sleigh seat and high curved back.
            Path sleigh=new Path();sleigh.moveTo(x-65,y-7+bob);sleigh.quadTo(x-83,y-30+bob,x-54,y-43+bob);
            sleigh.lineTo(x-42,y-15+bob);sleigh.lineTo(x+27,y-15+bob);sleigh.lineTo(x+38,y+22+bob);
            sleigh.quadTo(x+3,y+34+bob,x-52,y+23+bob);sleigh.close();
            paint.setColor(0xffa51f39);c.drawPath(sleigh,paint);
            paint.setColor(0xffe7b54c);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(3);c.drawPath(sleigh,paint);paint.setStyle(Paint.Style.FILL);
            rect(c,0xffd52c46,x-46,y-12+bob,x+24,y+20+bob);
            rect(c,0xffffd66c,x-49,y+17+bob,x+31,y+22+bob);
            // Santa's full figure: red coat, black belt, gloves, boots and detailed expressive face.
            float sx=x-12, headY=y-42+bob;
            rect(c,0xfff1c7a0,sx-13,y-35+bob,sx+17,y-8+bob);
            rect(c,0xffd52b43,sx-25,y-12+bob,sx+24,y+23+bob);
            rect(c,0xfff4e9df,sx-26,y+17+bob,sx+25,y+25+bob);
            rect(c,0xff4b2930,sx-24,y+5+bob,sx+24,y+11+bob);
            rect(c,0xffffd45e,sx-3,y+5+bob,sx+5,y+11+bob);
            // Arms and mittens move gently as Santa holds the reins.
            float arm=(float)Math.sin(frame*.15f)*3f;
            paint.setColor(0xffd52b43);paint.setStrokeWidth(8);paint.setStrokeCap(Paint.Cap.ROUND);
            c.drawLine(sx-17,y-4+bob,sx-31,y+5+bob+arm,paint);
            c.drawLine(sx+16,y-4+bob,sx+29,y-1+bob-arm,paint);
            paint.setColor(0xffffd0a0);paint.setStrokeWidth(7);
            c.drawLine(sx-31,y+5+bob+arm,sx-36,y+3+bob+arm,paint);
            c.drawLine(sx+29,y-1+bob-arm,sx+35,y-5+bob-arm,paint);
            paint.setStrokeCap(Paint.Cap.BUTT);
            drawSantaFace(c,sx+2,headY,frame);
            drawSantaHat(c,sx+2,headY-8,frame*.19f+wind*.05f);
        }
        private void drawSideReindeer(Canvas c,float x,float y,float phase,boolean rudolph){
            float gallop=(float)Math.sin(phase);
            float tuck=(float)Math.cos(phase);
            int coat=rudolph?0xff9a542e:0xff87502f;
            int highlight=rudolph?0xffd18a4d:0xffbd8050;
            // Torso, shoulder, rump and neck, with a light winter sheen.
            paint.setColor(coat);paint.setStyle(Paint.Style.FILL);
            c.drawOval(x-17,y-7,x+15,y+10,paint);
            rect(c,highlight,x-12,y-6,x+7,y-2);
            Path neck=new Path();neck.moveTo(x+7,y-5);neck.quadTo(x+12,y-17,x+20,y-17);
            neck.quadTo(x+26,y-14,x+22,y-5);neck.lineTo(x+14,y+3);neck.close();
            paint.setColor(coat);c.drawPath(neck,paint);
            // Head and muzzle.
            c.drawOval(x+14,y-22,x+31,y-8,paint);
            paint.setColor(0xffe8bd91);c.drawOval(x+25,y-16,x+34,y-9,paint);
            paint.setColor(0xff241c20);c.drawCircle(x+28,y-14,1.5f,paint);
            paint.setColor(0xffffffff);c.drawCircle(x+22,y-18,2.2f,paint);
            paint.setColor(0xff241c20);c.drawCircle(x+22.8f,y-18,1.1f,paint);
            // Ears and branching antlers.
            paint.setColor(0xff9a603d);
            Path ear=new Path();ear.moveTo(x+15,y-18);ear.lineTo(x+8,y-25);ear.lineTo(x+19,y-21);ear.close();c.drawPath(ear,paint);
            paint.setColor(0xffe6d1a5);paint.setStrokeWidth(2.4f);paint.setStrokeCap(Paint.Cap.ROUND);
            c.drawLine(x+18,y-21,x+15,y-31,paint);c.drawLine(x+15,y-27,x+10,y-31,paint);
            c.drawLine(x+15,y-27,x+19,y-30,paint);
            c.drawLine(x+24,y-21,x+27,y-31,paint);c.drawLine(x+27,y-27,x+23,y-31,paint);
            c.drawLine(x+27,y-27,x+32,y-30,paint);paint.setStrokeCap(Paint.Cap.BUTT);
            // Four articulated legs: upper/lower segments, visible knees and hooves.
            drawDeerLeg(c,x-11,y+4,phase,0,coat);
            drawDeerLeg(c,x+7,y+4,phase,1,coat);
            drawDeerLeg(c,x-5,y+6,phase+1.8f,2,coat);
            drawDeerLeg(c,x+12,y+5,phase+1.8f,3,coat);
            // Tail flick.
            paint.setColor(0xffe8d6b8);c.drawOval(x-22,y-5-tuck,x-15,y+1-tuck,paint);
            if(rudolph){
                paint.setColor(0xffff334e);c.drawCircle(x+33,y-12,3.8f,paint);
                paint.setColor(0xffffb4bd);c.drawCircle(x+32,y-13,1.3f,paint);
            }
        }
        private void drawDeerLeg(Canvas c,float hipX,float hipY,float phase,int leg,int color){
            float p=phase+(leg%2==0?0:(float)Math.PI);
            float swing=(float)Math.sin(p)*5.2f;
            float kneeX=hipX+swing*.55f;
            float kneeY=hipY+9+(float)Math.cos(p)*2.2f;
            float hoofX=hipX+swing;
            float hoofY=hipY+19+(float)Math.sin(p+1.1f)*3.2f;
            paint.setColor(color);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(3.4f);paint.setStrokeCap(Paint.Cap.ROUND);
            c.drawLine(hipX,hipY,kneeX,kneeY,paint);
            c.drawLine(kneeX,kneeY,hoofX,hoofY,paint);
            paint.setStyle(Paint.Style.FILL);paint.setColor(0xffd49a66);c.drawCircle(kneeX,kneeY,2.2f,paint);
            paint.setColor(0xff35252a);c.drawOval(hoofX-3,hoofY-1,hoofX+3,hoofY+3,paint);
            paint.setStrokeCap(Paint.Cap.BUTT);
        }
        private void drawSantaFace(Canvas c,float x,float y,float tick){
            // Warm, expressive face with blinking eyes, nose, cheeks, moustache and layered beard.
            paint.setColor(0xffffd2aa);c.drawOval(x-15,y-18,x+15,y+16,paint);
            paint.setColor(0xffeaa77f);c.drawOval(x-15,y-4,x-9,y+5,paint);c.drawOval(x+9,y-4,x+15,y+5,paint);
            // Eyes blink for two frames every few seconds.
            boolean blink=((int)tick%150)<4;
            paint.setColor(0xff38252a);
            if(!blink){c.drawOval(x-8,y-5,x-4,y+1,paint);c.drawOval(x+4,y-5,x+8,y+1,paint);}
            else {paint.setStrokeWidth(1.8f);c.drawLine(x-8,y-2,x-4,y-2,paint);c.drawLine(x+4,y-2,x+8,y-2,paint);}
            // Brows and rosy cheeks.
            paint.setColor(0xff78463b);paint.setStrokeWidth(1.8f);
            c.drawLine(x-9,y-8,x-3,y-9,paint);c.drawLine(x+3,y-9,x+9,y-8,paint);
            paint.setColor(0xffff8e87);c.drawCircle(x-10,y+3,3,paint);c.drawCircle(x+10,y+3,3,paint);
            paint.setColor(0xffd87562);c.drawCircle(x,y-1,3.2f,paint);
            // Moustache curls.
            paint.setColor(0xffffffff);
            Path moustache=new Path();moustache.moveTo(x,y+4);moustache.quadTo(x-7,y-1,x-13,y+4);
            moustache.quadTo(x-8,y+10,x-2,y+7);moustache.quadTo(x+1,y+10,x,y+4);
            moustache.moveTo(x,y+4);moustache.quadTo(x+7,y-1,x+13,y+4);
            moustache.quadTo(x+8,y+10,x+2,y+7);moustache.quadTo(x-1,y+10,x,y+4);
            c.drawPath(moustache,paint);
            // Full pointed beard.
            Path beard=new Path();beard.moveTo(x-12,y+7);beard.quadTo(x,y+11,x+12,y+7);
            beard.quadTo(x+10,y+25,x,y+29);beard.quadTo(x-10,y+25,x-12,y+7);beard.close();
            paint.setColor(0xfff5f1e9);c.drawPath(beard,paint);
            paint.setColor(0xffffffff);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1.4f);
            c.drawLine(x-6,y+14,x-3,y+22,paint);c.drawLine(x+5,y+14,x+2,y+22,paint);
            paint.setStyle(Paint.Style.FILL);
            // Small moving smile visible below moustache.
            paint.setColor(0xff7b3536);
            if(((int)(tick/18)%2)==0)c.drawOval(x-2,y+10,x+3,y+12,paint);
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

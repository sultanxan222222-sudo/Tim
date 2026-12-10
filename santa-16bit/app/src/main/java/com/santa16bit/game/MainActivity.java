package com.santa16bit.game;

import android.app.Activity;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.view.*;
import android.graphics.*;
import java.util.*;
import java.util.Locale;

public class MainActivity extends Activity {
    GameView game;
    TextToSpeech tts;
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().getDecorView().setSystemUiVisibility(5894 | 1024 | 512);
        tts = new TextToSpeech(this, status -> { if(status==TextToSpeech.SUCCESS) tts.setLanguage(Locale.US); });
        game = new GameView();
        setContentView(game);
    }
    @Override protected void onPause(){ super.onPause(); if(game!=null) game.pause(); }
    @Override protected void onResume(){ super.onResume(); if(game!=null) game.resume(); }
    @Override protected void onDestroy(){ if(tts!=null){tts.stop();tts.shutdown();} super.onDestroy(); }

    class GameView extends SurfaceView implements Runnable {
        SurfaceHolder holder; Thread thread; volatile boolean running=true, paused=false;
        Paint p=new Paint(); Random random=new Random();
        float santaX=.5f,santaY=.68f; int score=0,hp=3,tick=0; boolean boss=false,gameOver=false;
        ArrayList<Thing> things=new ArrayList<>(); String joke=""; int jokeTimer=0;
        class Thing { float x,y,v; int type; Thing(float a,float b,float c,int d){x=a;y=b;v=c;type=d;} }
        GameView(){super(MainActivity.this); holder=getHolder(); setFocusable(true);}
        void pause(){paused=true;} void resume(){paused=false;if(thread==null||!thread.isAlive()){running=true;thread=new Thread(this);thread.start();}}
        public void run(){
            while(running){ if(!paused && holder.getSurface().isValid()){ Canvas c=holder.lockCanvas(); if(c!=null){drawGame(c);holder.unlockCanvasAndPost(c);} } try{Thread.sleep(33);}catch(Exception e){} }
        }
        void color(Canvas c,int col,float l,float t,float r,float b){p.setColor(col);p.setStyle(Paint.Style.FILL);c.drawRect(l,t,r,b,p);}
        void text(Canvas c,String s,float x,float y,int size,int col){p.setColor(col);p.setTextSize(size);p.setTypeface(Typeface.create("monospace",Typeface.BOLD));c.drawText(s,x,y,p);}
        void drawGame(Canvas c){
            int w=c.getWidth(),h=c.getHeight(); c.save(); c.scale(w/800f,h/450f);
            color(c,0xff071b35,0,0,800,450);
            if(!boss){
                // snowy rooftops scrolling beneath Santa
                for(int i=0;i<8;i++){int x=(i*137-(tick*3)%137);color(c,0xff344b63,x,70+(i%3)*75,x+105,450);color(c,0xffdcecff,x,65+(i%3)*75,x+105,73+(i%3)*75);}
                for(int i=0;i<45;i++){float x=(i*97+tick*2)%800,y=(i*53+tick*3)%450;color(c,0xffd7efff,x,y,x+2,y+2);}
                if(tick%55==0) things.add(new Thing(random.nextInt(740)+30,-20,3+random.nextFloat()*2,random.nextInt(3)));
                for(Iterator<Thing> it=things.iterator();it.hasNext();){Thing o=it.next();o.y+=o.v;
                    if(o.type==0){ // laundry line / bra hazard
                        color(c,0xfff6d7e5,o.x-28,o.y,o.x+28,o.y+3); color(c,0xffff80b5,o.x-18,o.y+2,o.x-2,o.y+18);color(c,0xffff80b5,o.x+2,o.y+2,o.x+18,o.y+18);
                    } else if(o.type==1){color(c,0xffeaf7ff,o.x-8,o.y-8,o.x+8,o.y+8);color(c,0xff5aa5e8,o.x-12,o.y-2,o.x+12,o.y+2);}
                    else {color(c,0xff8b2734,o.x-12,o.y-12,o.x+12,o.y+12);text(c,"!",o.x-4,o.y+5,16,0xffffffff);}
                    if(Math.abs(o.x-santaX*800)<38 && Math.abs(o.y-santaY*450)<32){hp--;it.remove(); if(o.type==0){joke="ОПЯТЬ БЕЛЬЁ?!";jokeTimer=80;}else{joke="WHAT THE FUCK?!";jokeTimer=65;if(tts!=null)tts.speak("What the fuck",TextToSpeech.QUEUE_FLUSH,null,"hit");} if(hp<=0)gameOver=true;}
                    else if(o.y>470){it.remove();score+=10;}
                }
                // sleigh + reindeer pixel silhouette
                color(c,0xff8b542d,santaX*800-34,santaY*450+7,santaX*800+34,santaY*450+16);
                color(c,0xffc51f35,santaX*800-20,santaY*450-8,santaX*800+20,santaY*450+10);
                color(c,0xffffd5a1,santaX*800-8,santaY*450-20,santaX*800+8,santaY*450-7);
                color(c,0xfff2d7a0,santaX*800-45,santaY*450-15,santaX*800-28,santaY*450-4);
                color(c,0xfff2d7a0,santaX*800+28,santaY*450-15,santaX*800+45,santaY*450-4);
                text(c,"SCORE "+score,18,30,18,0xffffffff);text(c,"♥ "+hp,700,30,20,0xffff6677);
                if(score>600){boss=true;things.clear();}
                if(jokeTimer>0){text(c,joke,260,95,24,0xffffe66d);jokeTimer--;}
                text(c,"DRAG TO FLY  •  AVOID THE ROOFTOPS!",210,430,13,0xffcde8ff);
            } else {
                // side-view boss arena
                color(c,0xff18243d,0,340,800,450);color(c,0xffd8efff,0,330,800,340);
                color(c,0xffc51f35,170,260,245,340);color(c,0xffffd5a1,195,225,225,265);
                color(c,0xff65243b,560,220,650,340);color(c,0xffa33a48,575,185,635,230);
                text(c,"BOSS: KRAMPUS",285,48,26,0xffffd66b);text(c,"TAP RIGHT TO THROW SNOWBALLS",210,420,14,0xffffffff);
                if(tick%45==0)things.add(new Thing(560,250,0,1));
                for(Iterator<Thing> it=things.iterator();it.hasNext();){Thing o=it.next();o.x-=5;if(o.x<225){it.remove();hp--;if(hp<=0)gameOver=true;} }
                text(c,"SANTA HP "+hp,20,35,18,0xffffffff);
                if(tick%240==0)score+=100;
                if(tick>1800){boss=false;tick=0;score+=500;}
            }
            if(gameOver){color(c,0xdd000000,0,0,800,450);text(c,"SANTA DOWN!",285,205,36,0xffff5555);text(c,"TAP TO TRY AGAIN",285,245,18,0xffffffff);}
            tick++; c.restore();
        }
        @Override public boolean onTouchEvent(android.view.MotionEvent e){
            float x=e.getX()/getWidth(),y=e.getY()/getHeight();
            if(gameOver && e.getAction()==1){hp=3;score=0;tick=0;boss=false;gameOver=false;things.clear();return true;}
            if(boss && e.getAction()==1){score+=5;return true;}
            if(e.getAction()==MotionEvent.ACTION_MOVE||e.getAction()==MotionEvent.ACTION_DOWN){santaX=Math.max(.08f,Math.min(.92f,x));santaY=Math.max(.18f,Math.min(.86f,y));return true;}
            return true;
        }
    }
}

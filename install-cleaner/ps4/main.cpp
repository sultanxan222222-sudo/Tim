#include <errno.h>
#include <stdint.h>
#include <stdio.h>
#include <string.h>
#include <sys/stat.h>
#include <unistd.h>
#include <orbis/Pad.h>
#include "graphics.h"
#include "../src/scanner.h"

static Color rgb(uint8_t r,uint8_t g,uint8_t b){ Color c={r,g,b}; return c; }
static void rect(Scene2D*s,int x,int y,int w,int h,Color c){s->DrawRectangle(x,y,w,h,c);}
static const uint8_t FONT[][5]={
{0x7e,0x11,0x11,0x11,0x7e},{0x7f,0x49,0x49,0x49,0x36},{0x3e,0x41,0x41,0x41,0x22},{0x7f,0x41,0x41,0x22,0x1c},{0x7f,0x49,0x49,0x49,0x41},{0x7f,0x09,0x09,0x09,0x01},{0x3e,0x41,0x49,0x49,0x7a},{0x7f,0x08,0x08,0x08,0x7f},{0x00,0x41,0x7f,0x41,0x00},{0x20,0x40,0x41,0x3f,0x01},{0x7f,0x08,0x14,0x22,0x41},{0x7f,0x40,0x40,0x40,0x40},{0x7f,0x02,0x0c,0x02,0x7f},{0x7f,0x04,0x08,0x10,0x7f},{0x3e,0x41,0x41,0x41,0x3e},{0x7f,0x09,0x09,0x09,0x06},{0x3e,0x41,0x51,0x21,0x5e},{0x7f,0x09,0x19,0x29,0x46},{0x46,0x49,0x49,0x49,0x31},{0x01,0x01,0x7f,0x01,0x01},{0x3f,0x40,0x40,0x40,0x3f},{0x1f,0x20,0x40,0x20,0x1f},{0x3f,0x40,0x38,0x40,0x3f},{0x63,0x14,0x08,0x14,0x63},{0x07,0x08,0x70,0x08,0x07},{0x61,0x51,0x49,0x45,0x43},
{0x3e,0x41,0x41,0x41,0x3e},{0x00,0x42,0x7f,0x40,0x00},{0x42,0x61,0x51,0x49,0x46},{0x21,0x41,0x45,0x4b,0x31},{0x18,0x14,0x12,0x7f,0x10},{0x27,0x45,0x45,0x45,0x39},{0x3c,0x4a,0x49,0x49,0x30},{0x01,0x71,0x09,0x05,0x03},{0x36,0x49,0x49,0x49,0x36},{0x06,0x49,0x49,0x29,0x1e}};
static void txt(Scene2D*s,const char*t,int x,int y,int scale,Color color){
 for(int n=0;t[n];++n){char ch=t[n];if(ch>='a'&&ch<='z')ch=(char)(ch-'a'+'A');const uint8_t*g=0;
 if(ch>='A'&&ch<='Z')g=FONT[ch-'A'];else if(ch>='0'&&ch<='9')g=FONT[26+ch-'0'];
 if(g){for(int c=0;c<5;c++)for(int r=0;r<7;r++)if((g[c]>>r)&1)rect(s,x+c*scale,y+r*scale,scale,scale,color);}
 else if(ch==':'){rect(s,x,y+scale,scale,scale,color);rect(s,x,y+4*scale,scale,scale,color);}
 else if(ch=='-')rect(s,x,y+3*scale,4*scale,scale,color);
 else if(ch=='.')rect(s,x,y+6*scale,scale,scale,color);
 x+=6*scale;}
}
struct Results{size_t count;uint64_t bytes;char lines[9][128];size_t shown;};
static int collect(const ic_scan_entry*e,void*u){
 Results*r=(Results*)u;r->count++;r->bytes+=e->size_bytes;
 if(r->shown<9){const char*kind=e->type==IC_SCAN_DIRECTORY?"DIR":e->type==IC_SCAN_PKG_FILE?"PKG":e->type==IC_SCAN_SYMLINK?"LINK":"FILE";
 snprintf(r->lines[r->shown],sizeof(r->lines[0]),"%s %llu %s",kind,(unsigned long long)e->size_bytes,e->path);r->shown++;}
 return 1;
}
static bool exists_dir(const char*p){struct stat st;return stat(p,&st)==0&&S_ISDIR(st.st_mode)&&access(p,R_OK)==0;}
static void scan(Results*r){
 memset(r,0,sizeof(*r));
 const char*roots[]={"/user/temp","/user/app_tmp"};
 for(size_t i=0;i<sizeof(roots)/sizeof(roots[0]);i++)if(exists_dir(roots[i])){size_t seen=0;(void)ic_scan_tree(roots[i],2,collect,r,&seen);}
}
static void button(Scene2D*s,int x,int y,int w,const char*label,bool active,Color cyan,Color white){
 rect(s,x,y,w,74,active?rgb(28,92,112):rgb(31,45,65));
 rect(s,x,y,w,4,active?cyan:rgb(75,95,120));
 txt(s,label,x+24,y+25,3,active?white:rgb(150,170,195));
}
int main(){
 setvbuf(stdout,NULL,_IONBF,0);scePadInit();int pad=scePadOpen(0,ORBIS_PAD_PORT_TYPE_STANDARD,0,NULL);
 Scene2D*scene=new Scene2D(1920,1080,4);if(!scene->Init(0x1200000,2))return 1;scene->SetActiveFrameBuffer(0);
 Results results;scan(&results);int frame=0,previous=0,selected=0;
 char status[96]="READY - SELECT SEARCH TO SCAN";
 const Color white=rgb(235,242,255),muted=rgb(135,157,183),cyan=rgb(50,220,220),red=rgb(240,110,95);
 for(;;){OrbisPadData state;memset(&state,0,sizeof(state));if(pad>=0)scePadReadState(pad,&state);int b=(int)state.buttons;
 if(((b&ORBIS_PAD_BUTTON_LEFT)&&!(previous&ORBIS_PAD_BUTTON_LEFT))||((b&ORBIS_PAD_BUTTON_UP)&&!(previous&ORBIS_PAD_BUTTON_UP)))selected=0;
 if(((b&ORBIS_PAD_BUTTON_RIGHT)&&!(previous&ORBIS_PAD_BUTTON_RIGHT))||((b&ORBIS_PAD_BUTTON_DOWN)&&!(previous&ORBIS_PAD_BUTTON_DOWN)))selected=1;
 if((b&ORBIS_PAD_BUTTON_CROSS)&&!(previous&ORBIS_PAD_BUTTON_CROSS)){
   if(selected==0){scan(&results);snprintf(status,sizeof(status),"SEARCH FINISHED - REVIEW THE INVENTORY");}
   else snprintf(status,sizeof(status),"CLEAN LOCKED - NO VERIFIED SAFE TARGETS");
 }
 if((b&ORBIS_PAD_BUTTON_TRIANGLE)&&!(previous&ORBIS_PAD_BUTTON_TRIANGLE)){scan(&results);snprintf(status,sizeof(status),"RESCAN FINISHED");}
 if((b&ORBIS_PAD_BUTTON_CIRCLE)&&!(previous&ORBIS_PAD_BUTTON_CIRCLE))break;previous=b;
 scene->FrameBufferClear();rect(scene,0,0,1920,1080,rgb(8,14,25));rect(scene,0,0,1920,9,cyan);
 txt(scene,"PS4 INSTALL CLEANER",110,65,7,cyan);txt(scene,"READ ONLY DIAGNOSTIC BUILD",115,155,3,white);
 rect(scene,100,225,1720,610,rgb(20,33,52));
 txt(scene,"TEMP AND APP TEMP INVENTORY",145,260,3,white);
 button(scene,145,300,260,"SEARCH",selected==0,cyan,white);
 button(scene,430,300,260,"CLEAN",selected==1,cyan,white);
 txt(scene,status,740,330,2,cyan);
 char summary[100];snprintf(summary,sizeof(summary),"ENTRIES %llu  SIZE %llu MB",(unsigned long long)results.count,(unsigned long long)(results.bytes/1048576));
 txt(scene,summary,145,320,3,cyan);
 for(size_t i=0;i<results.shown;i++)txt(scene,results.lines[i],145,390+(int)i*43,2,muted);
 txt(scene,"NO AUTOMATIC DELETION IN THIS BUILD",145,790,3,red);
 txt(scene,"LEFT RIGHT - NAVIGATE   X - SELECT",115,900,3,white);
 txt(scene,"TRIANGLE - RESCAN   CIRCLE - EXIT",115,950,2,muted);
 txt(scene,"CLEAN IS LOCKED UNTIL SAFE OWNERSHIP IS PROVEN",115,990,2,red);
 scene->SubmitFlip(frame);scene->FrameWait(frame);scene->FrameBufferSwap();++frame;
 }
 if(pad>=0)scePadClose(pad);delete scene;return 0;
}

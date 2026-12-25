#include <errno.h>
#include <stdint.h>
#include <stdio.h>
#include <string.h>
#include <dirent.h>
#include <sys/stat.h>
#include <unistd.h>
#include <orbis/Pad.h>
#include <orbis/UserService.h>
#ifdef IC_USE_GOLDHEN
#include <GoldHEN.h>
#endif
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
 else if(ch=='['||ch==']')rect(s,x,y,scale,7*scale,color);
 else if(ch=='_')rect(s,x,y+6*scale,4*scale,scale,color);
 x+=6*scale;}
}
static const int MAX_ROWS=32;
struct Row { char path[IC_SCAN_PATH_MAX]; char title_id[16]; uint64_t size; uint64_t previous_size; unsigned stable_scans; bool growing; bool selected; bool pkg_file; };
struct Results { Row rows[MAX_ROWS]; size_t count; size_t total; uint64_t bytes; };
struct RootInfo { int rc; size_t seen; };
static RootInfo g_roots[2];
#ifdef IC_USE_GOLDHEN
static struct jailbreak_backup g_jb_backup;
#endif
static int g_jb_rc = -1;
static bool g_fs_root = false;
static bool ensure_filesystem_access(){
 DIR*d=opendir("/system");
 if(d){closedir(d);g_fs_root=true;return true;}
#ifdef IC_USE_GOLDHEN
 g_jb_rc=sys_sdk_jailbreak(&g_jb_backup);
 if(g_jb_rc==0){d=opendir("/system");if(d){closedir(d);g_fs_root=true;}}
#else
 g_jb_rc=ENOTSUP;
#endif
 return g_fs_root;
}
static bool has_id(const char*p,char*out){
 const char*start=0; for(const char*q=p;*q;q++){if((memcmp(q,"CUSA",4)==0||memcmp(q,"PPSA",4)==0)){bool ok=true;for(int i=4;i<9;i++)if(q[i]<'0'||q[i]>'9')ok=false;if(ok){start=q;break;}}}
 if(!start){strcpy(out,"UNKNOWN");return false;}memcpy(out,start,9);out[9]=0;return true;
}
static int collect(const ic_scan_entry*e,void*u){
 Results*r=(Results*)u;r->total++;r->bytes+=e->size_bytes;
 if(e->type==IC_SCAN_DIRECTORY||e->type==IC_SCAN_SYMLINK)return 1;
 if(r->count>=MAX_ROWS)return 1;
 Row &v=r->rows[r->count++];memset(&v,0,sizeof(v));strncpy(v.path,e->path,sizeof(v.path)-1);v.size=e->size_bytes;v.pkg_file=(e->type==IC_SCAN_PKG_FILE);has_id(e->path,v.title_id);return 1;
}
static bool is_installed(const char*id){
 if(!id||strcmp(id,"UNKNOWN")==0)return false;DIR*d=opendir("/user/app");if(!d)return false;struct dirent*e;bool found=false;
 while((e=readdir(d))!=0){if(strcmp(e->d_name,id)==0){found=true;break;}}closedir(d);return found;
}
static void scan(Results*r){
 Results fresh;memset(&fresh,0,sizeof(fresh));
 const char*roots[]={"/user/temp","/app_tmp"};
 memset(g_roots,0,sizeof(g_roots));
 if(!ensure_filesystem_access()){
   for(size_t i=0;i<2;i++)g_roots[i].rc=EACCES;
   return;
 }
 for(size_t i=0;i<2;i++){
   size_t seen=0;
   g_roots[i].rc=ic_scan_tree(roots[i],8,collect,&fresh,&seen);
   g_roots[i].seen=seen;
 }
 for(size_t i=0;i<fresh.count;i++){
   for(size_t j=0;j<r->count;j++)if(strcmp(fresh.rows[i].path,r->rows[j].path)==0){
     fresh.rows[i].previous_size=r->rows[j].size;
     fresh.rows[i].selected=r->rows[j].selected;
     fresh.rows[i].pkg_file=fresh.rows[i].pkg_file||r->rows[j].pkg_file;
     if(fresh.rows[i].size>r->rows[j].size){fresh.rows[i].growing=true;fresh.rows[i].stable_scans=0;}
     else {fresh.rows[i].growing=r->rows[j].growing;fresh.rows[i].stable_scans=r->rows[j].stable_scans+1;}
     break;
   }
 }
 *r=fresh;
}
static void button(Scene2D*s,int x,int y,int w,const char*label,bool active,Color cyan,Color white){
 rect(s,x,y,w,64,active?rgb(28,92,112):rgb(31,45,65));rect(s,x,y,w,4,active?cyan:rgb(75,95,120));
 txt(s,label,x+24,y+22,3,active?white:rgb(150,170,195));
}
int main(){
 setvbuf(stdout,NULL,_IONBF,0);

 // OpenOrbis requires the active PS4 user ID; user ID 0 is not a valid
 // substitute on all consoles. Initialize UserService before ScePad.
 int userId=-1;
 int userServiceReady=0;
 int padReady=0;
 int pad=-1;
 OrbisUserServiceInitializeParams userParams;
 memset(&userParams,0,sizeof(userParams));
 userParams.priority=ORBIS_KERNEL_PRIO_FIFO_LOWEST;
 int userServiceRc=sceUserServiceInitialize(&userParams);
 if(userServiceRc==0){
   userServiceReady=1;
   (void)sceUserServiceGetInitialUser(&userId);
 }
 int padInitRc=scePadInit();
 if(padInitRc==0)padReady=1;
 int padOpenRc=-1;
 if(padReady && userId>=0){
   pad=scePadOpen(userId,ORBIS_PAD_PORT_TYPE_STANDARD,0,NULL);
   padOpenRc=pad;
   // If another PS4 component already owns the pad handle, reuse its handle.
   if((uint32_t)pad==0x80920004u)pad=scePadGetHandle(userId,ORBIS_PAD_PORT_TYPE_STANDARD,0);
 }

 Scene2D*scene=new Scene2D(1920,1080,4);if(!scene->Init(0x1200000,2)){
   if(pad>=0)scePadClose(pad);
   if(userServiceReady)sceUserServiceTerminate();
   delete scene;
   return 1;
 }scene->SetActiveFrameBuffer(0);
 Results results;memset(&results,0,sizeof(results));scan(&results);
 int frame=0,previous=0,selected=0,focus=0,scroll=0;
 char status[112]="SEARCH TO BUILD INVENTORY";
 if(!g_fs_root)snprintf(status,sizeof(status),"GOLDHEN ROOT ACCESS FAILED 0x%08X",(unsigned)g_jb_rc);
 if(pad<0)snprintf(status,sizeof(status),"PAD WAITING - USER %d OPEN %08X",(int)userId,(unsigned)padOpenRc);
 const Color white=rgb(235,242,255),muted=rgb(135,157,183),cyan=rgb(50,220,220),red=rgb(240,110,95),green=rgb(105,220,145),yellow=rgb(240,195,90);
 for(;;){
   // Retry controller discovery periodically, as recommended by the
   // OpenOrbis hardware controller diagnostic sample.
   if(pad<0 && padReady && (frame%60)==0){
     if(userId<0 && userServiceReady)(void)sceUserServiceGetInitialUser(&userId);
     if(userId>=0){
       pad=scePadOpen(userId,ORBIS_PAD_PORT_TYPE_STANDARD,0,NULL);
       if((uint32_t)pad==0x80920004u)pad=scePadGetHandle(userId,ORBIS_PAD_PORT_TYPE_STANDARD,0);
     }
   }
   OrbisPadData state;memset(&state,0,sizeof(state));
   int readRc=(pad>=0)?scePadReadState(pad,&state):-1;
   bool inputReady=(readRc>=0 && state.connected!=0);
   int b=inputReady?(int)state.buttons:0;
   if(!inputReady)previous=0;
 if((b&ORBIS_PAD_BUTTON_LEFT)&&!(previous&ORBIS_PAD_BUTTON_LEFT))focus=0;
 if((b&ORBIS_PAD_BUTTON_RIGHT)&&!(previous&ORBIS_PAD_BUTTON_RIGHT))focus=1;
 if((b&ORBIS_PAD_BUTTON_UP)&&!(previous&ORBIS_PAD_BUTTON_UP)){if(focus==1)focus=0;else if(selected>0){selected--;if(selected<scroll)scroll=selected;}}
 if((b&ORBIS_PAD_BUTTON_DOWN)&&!(previous&ORBIS_PAD_BUTTON_DOWN)){if(focus==0&&results.count){selected++;if(selected>=results.count)selected=(int)results.count-1;if(selected>=scroll+9)scroll=selected-8;}}
 if((b&ORBIS_PAD_BUTTON_SQUARE)&&!(previous&ORBIS_PAD_BUTTON_SQUARE)&&results.count){Row&v=results.rows[selected];if(!v.growing&&v.stable_scans>=2&&!v.pkg_file&&!is_installed(v.title_id)){v.selected=!v.selected;snprintf(status,sizeof(status),v.selected?"MARKED - REVIEW BEFORE CLEAN":"MARK REMOVED");}else snprintf(status,sizeof(status),"PROTECTED / WAIT FOR MORE SIZE SAMPLES");}
 if((b&ORBIS_PAD_BUTTON_CROSS)&&!(previous&ORBIS_PAD_BUTTON_CROSS)){
   if(focus==0){scan(&results);selected=0;scroll=0;snprintf(status,sizeof(status),"SEARCH COMPLETE - REVIEW TITLES AND SIZES");}
   else {size_t marked=0;for(size_t i=0;i<results.count;i++)if(results.rows[i].selected)marked++;snprintf(status,sizeof(status),"CLEAN BLOCKED - %llu MARKED, EVIDENCE REQUIRED",(unsigned long long)marked);}
 }
 if((b&ORBIS_PAD_BUTTON_TRIANGLE)&&!(previous&ORBIS_PAD_BUTTON_TRIANGLE)){scan(&results);snprintf(status,sizeof(status),"RESCAN COMPLETE - SIZE CHANGES CHECKED");}
 if((b&ORBIS_PAD_BUTTON_CIRCLE)&&!(previous&ORBIS_PAD_BUTTON_CIRCLE))break;previous=b;
 scene->FrameBufferClear();rect(scene,0,0,1920,1080,rgb(8,14,25));rect(scene,0,0,1920,8,cyan);
 txt(scene,"PS4 INSTALL CLEANER",100,45,6,cyan);txt(scene,"UNIVERSAL INSTALL INVENTORY",105,115,3,white);
 rect(scene,75,175,1770,760,rgb(20,33,52));
 button(scene,110,205,235,"SEARCH",focus==0,cyan,white);button(scene,365,205,235,"CLEAN",focus==1,cyan,white);
 txt(scene,status,650,228,2,cyan);
 size_t markedCount=0;for(size_t k=0;k<results.count;k++)if(results.rows[k].selected)markedCount++;
 char summary[100];snprintf(summary,sizeof(summary),"OBJECTS %llu  SIZE %llu MB  SELECTED %llu",(unsigned long long)results.total,(unsigned long long)(results.bytes/1048576),(unsigned long long)markedCount);
 txt(scene,summary,110,290,2,white);
 char rootLine[96];
 snprintf(rootLine,sizeof(rootLine),"TEMP ROOT: %s %d  ENTRIES %llu",g_roots[0].rc==0?"OK":"ERR",g_roots[0].rc,(unsigned long long)g_roots[0].seen);
 txt(scene,rootLine,110,330,2,g_roots[0].rc==0?green:red);
 snprintf(rootLine,sizeof(rootLine),"APP_TMP ROOT: %s %d  ENTRIES %llu",g_roots[1].rc==0?"OK":"ERR",g_roots[1].rc,(unsigned long long)g_roots[1].seen);
 txt(scene,rootLine,690,330,2,g_roots[1].rc==0?green:red);
 txt(scene,g_fs_root?"FILESYSTEM ACCESS: ROOT":"FILESYSTEM ACCESS: SANDBOXED",110,360,2,g_fs_root?green:red);
 for(int i=0;i<9;i++){int n=scroll+i;if(n>=(int)results.count)break;Row&v=results.rows[n];int y=385+i*54;
   if(n==selected)rect(scene,95,y-8,1710,48,rgb(39,62,88));
   txt(scene,v.selected?"[X]":"[ ]",112,y,2,v.selected?yellow:white);
   txt(scene,v.title_id,185,y,2,cyan);
   char info[112];const char*stateText=v.pkg_file?"PKG - PROTECTED":(is_installed(v.title_id)?"INSTALLED":(v.growing?"GROWING - PROTECT":(v.stable_scans>=2?"STATIC - REVIEW":"NEED MORE SAMPLES")));
   snprintf(info,sizeof(info),"%llu MB  %s",(unsigned long long)(v.size/1048576),stateText);
   txt(scene,info,390,y,2,v.pkg_file||v.growing||is_installed(v.title_id)?green:muted);
 }
 txt(scene,"UP DOWN - LIST   SQUARE - MARK / UNMARK   LEFT RIGHT - BUTTONS",110,875,2,white);
 txt(scene,"X - ACTIVATE   TRIANGLE - RESCAN   CIRCLE - EXIT",110,915,2,muted);
 txt(scene,"CLEAN IS SAFETY-LOCKED UNTIL TRANSACTION OWNERSHIP IS VERIFIED",110,965,2,red);
 scene->SubmitFlip(frame);scene->FrameWait(frame);scene->FrameBufferSwap();++frame;
 }
 if(pad>=0)scePadClose(pad);
 if(userServiceReady)sceUserServiceTerminate();
 delete scene;return 0;
}

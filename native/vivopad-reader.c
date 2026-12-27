// SPDX-License-Identifier: GPL-3.0-or-later
// Android shell-UID, read-only, exact-device evdev reader. Loopback-only.
#define _GNU_SOURCE
#include <sys/types.h>
#include <sys/socket.h>
#include <sys/ioctl.h>
#include <sys/stat.h>
#include <netinet/in.h>
#include <netinet/tcp.h>
#include <arpa/inet.h>
#include <linux/input.h>
#include <poll.h>
#include <fcntl.h>
#include <unistd.h>
#include <signal.h>
#include <errno.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <stdint.h>
#include <time.h>
#define PORT 46482
#define SLOTS 32
typedef struct {int id,x,y;} Contact;
typedef struct {Contact c[SLOTS];int slot,button,discard;} Pad;
static void reset(Pad *p){memset(p,0,sizeof(*p));for(int i=0;i<SLOTS;i++)p->c[i].id=-1;}
static int64_t now_ms(void){struct timespec t;clock_gettime(CLOCK_MONOTONIC,&t);return (int64_t)t.tv_sec*1000+t.tv_nsec/1000000;}
static int send_all(int s,const char *p,size_t n){while(n){ssize_t r=send(s,p,n,MSG_NOSIGNAL);if(r<0&&errno==EINTR)continue;if(r<=0)return -1;p+=r;n-=r;}return 0;}
static int msg(int s,const char *p){return send_all(s,p,strlen(p));}
static int frame(int s,Pad *p,int64_t t){int n=0;int64_t x=0,y=0;char b[128];for(int i=0;i<SLOTS;i++)if(p->c[i].id>=0){n++;x+=p->c[i].x;y+=p->c[i].y;}
 snprintf(b,sizeof(b),"F %lld %d %.3f %.3f %d\n",(long long)t,n,n?(double)x/n:0,n?(double)y/n:0,p->button);return msg(s,b);}
static int event(int s,Pad *p,const struct input_event *e){
 if(e->type==EV_SYN&&e->code==SYN_DROPPED){reset(p);p->discard=1;return msg(s,"C\n");}
 if(p->discard){if(e->type==EV_KEY&&e->code==BTN_TOUCH&&e->value==0){reset(p);}return 0;}
 if(e->type==EV_ABS){
  if(e->code==ABS_MT_SLOT){p->slot=e->value>=0&&e->value<SLOTS?e->value:-1;return 0;}
  if(p->slot>=0){Contact *c=&p->c[p->slot];switch(e->code){case ABS_MT_TRACKING_ID:c->id=e->value;break;case ABS_MT_POSITION_X:c->x=e->value;break;case ABS_MT_POSITION_Y:c->y=e->value;break;}}
 }
 if(e->type==EV_KEY&&e->code==BTN_MOUSE)p->button=e->value!=0;
 if(e->type==EV_KEY&&e->code==BTN_TOUCH&&e->value==0)for(int i=0;i<SLOTS;i++)p->c[i].id=-1;
 if(e->type==EV_SYN&&e->code==SYN_REPORT)return frame(s,p,e->input_event_sec?(int64_t)e->input_event_sec*1000+e->input_event_usec/1000:now_ms());
 return 0;
}
static int find_pad(struct input_absinfo *x,struct input_absinfo *y){
 for(int i=0;i<256;i++){char path[64],name[256]={0};struct input_id id;struct input_absinfo slot;
  snprintf(path,sizeof(path),"/dev/input/event%d",i);
  int fd=open(path,O_RDONLY|O_NONBLOCK|O_CLOEXEC);if(fd<0)continue;
  if(ioctl(fd,EVIOCGID,&id)>=0&&id.vendor==0x245a&&id.product==0x8276&&
    ioctl(fd,EVIOCGNAME(sizeof(name)),name)>=0&&strstr(name,"vivo Smart Keyboard 2")&&
    ioctl(fd,EVIOCGABS(ABS_MT_SLOT),&slot)>=0&&slot.maximum<SLOTS&&
    ioctl(fd,EVIOCGABS(ABS_MT_POSITION_X),x)>=0&&ioctl(fd,EVIOCGABS(ABS_MT_POSITION_Y),y)>=0&&
    x->maximum>x->minimum&&y->maximum>y->minimum){fprintf(stderr,"Touchpad found: %s\n",path);return fd;}
  close(fd);
 }return -1;
}
static int line(int s,char *b,size_t cap){size_t i=0;while(i+1<cap){char c;ssize_t n=recv(s,&c,1,0);if(n<=0)return -1;if(c=='\n'){b[i]=0;return 0;}b[i++]=c;}return -1;}
static int read_token(const char *path,char *token){FILE *f=fopen(path,"r");if(!f)return -1;int ok=fgets(token,65,f)!=NULL;fclose(f);if(!ok||strlen(token)!=64||strspn(token,"0123456789abcdef")!=64)return -1;return 0;}
static void client(int s,const char *token){
 struct timeval tv={.tv_sec=3};setsockopt(s,SOL_SOCKET,SO_RCVTIMEO,&tv,sizeof(tv));setsockopt(s,SOL_SOCKET,SO_SNDTIMEO,&tv,sizeof(tv));
 int one=1;setsockopt(s,IPPROTO_TCP,TCP_NODELAY,&one,sizeof(one));
 char b[160],expected[80];snprintf(expected,sizeof(expected),"AUTH %s",token);
 if(line(s,b,sizeof(b))||strcmp(b,expected))return;
 snprintf(b,sizeof(b),"OK %s\n",token);if(msg(s,b))return;
 struct input_absinfo x,y;int fd=find_pad(&x,&y);
 if(fd<0){msg(s,"WAIT\n");fprintf(stderr,"Matching touchpad unavailable\n");return;}
 snprintf(b,sizeof(b),"D %d %d %d %d\n",x.minimum,x.maximum,y.minimum,y.maximum);
 if(msg(s,b)){close(fd);return;}
 fprintf(stderr,"Authenticated streaming client\n");
 Pad p;reset(&p);
 // If attached while a finger is down, wait for that contact cycle to end.
 unsigned long keys[(KEY_MAX+8*sizeof(unsigned long))/(8*sizeof(unsigned long))]={0};
 if(ioctl(fd,EVIOCGKEY(sizeof(keys)),keys)>=0 &&
    ((keys[BTN_TOUCH/(8*sizeof(unsigned long))]>>(BTN_TOUCH%(8*sizeof(unsigned long))))&1))p.discard=1;
 for(;;){
  struct pollfd fds[2]={{s,POLLIN,0},{fd,POLLIN,0}};
  int n=poll(fds,2,500);if(n<0&&errno==EINTR)continue;if(n<0)break;
  if(fds[0].revents)break;
  if(fds[1].revents&(POLLERR|POLLHUP|POLLNVAL))break;
  if(!n){if(msg(s,"P\n"))break;continue;}
  if(fds[1].revents&POLLIN){struct input_event ev[64];ssize_t len=read(fd,ev,sizeof(ev));if(len<0&&(errno==EAGAIN||errno==EINTR))continue;if(len<=0||len%sizeof(ev[0]))break;
   int fail=0;for(size_t i=0;i<(size_t)len/sizeof(ev[0]);i++){if(event(s,&p,&ev[i])){fail=1;break;}}if(fail)break;
  }
 }
 close(fd);fprintf(stderr,"Streaming client disconnected\n");
}
int main(int argc,char **argv){
 if(argc!=3||(strcmp(argv[1],"--daemon")&&strcmp(argv[1],"--foreground"))){fputs("Usage: vivopad-reader --daemon TOKEN_FILE\n",stderr);return 2;}
 char token[65];if(read_token(argv[2],token)){fputs("Cannot read app authentication file\n",stderr);return 2;}
 signal(SIGPIPE,SIG_IGN);umask(077);
 int server=socket(AF_INET,SOCK_STREAM|SOCK_CLOEXEC,0);if(server<0){perror("socket");return 1;}
 int yes=1;setsockopt(server,SOL_SOCKET,SO_REUSEADDR,&yes,sizeof(yes));
 struct sockaddr_in a={.sin_family=AF_INET,.sin_port=htons(PORT),.sin_addr.s_addr=htonl(INADDR_LOOPBACK)};
 if(bind(server,(struct sockaddr*)&a,sizeof(a))||listen(server,2)){perror("bind/listen");return 1;}
 if(!strcmp(argv[1],"--daemon")){
  int log=open("/data/local/tmp/vivopad-reader.log",O_CREAT|O_TRUNC|O_WRONLY|O_NOFOLLOW,0600);
  if(log<0){perror("log");return 1;}
  pid_t p=fork();if(p<0){perror("fork");return 1;}if(p>0)return 0;
  if(setsid()<0)_exit(1);
  signal(SIGHUP,SIG_IGN);
  int dn=open("/dev/null",O_RDONLY);if(dn>=0){dup2(dn,0);close(dn);}dup2(log,1);dup2(log,2);if(log>2)close(log);
 }
 fprintf(stderr,"Reader ready, local loopback port %d; only vivo 245a:8276 touchpad\n",PORT);
 for(;;){int s=accept(server,NULL,NULL);if(s<0){if(errno==EINTR)continue;perror("accept");return 1;}client(s,token);close(s);}
}

#define main reader_main
#include "../native/vivopad-reader.c"
#undef main
int main(void){
 int fds[2];if(socketpair(AF_UNIX,SOCK_STREAM,0,fds))return 1;
 Pad p;reset(&p);
 // Drain frames concurrently so repeated events cannot fill socket buffer.
 pid_t child=fork();if(child<0)return 1;
 if(!child){close(fds[0]);char b[4096];ssize_t n;while((n=read(fds[1],b,sizeof(b)))>0)if(write(1,b,n)!=n)_exit(1);_exit(0);}
 close(fds[1]);
 struct input_event e;long long t;unsigned ty,code;int val;
 while(scanf("%lld %u %u %d",&t,&ty,&code,&val)==4){
  memset(&e,0,sizeof(e));e.input_event_sec=t/1000+1;e.input_event_usec=t%1000*1000;e.type=ty;e.code=code;e.value=val;
  if(event(fds[0],&p,&e))return 2;
 }close(fds[0]);return 0;
}

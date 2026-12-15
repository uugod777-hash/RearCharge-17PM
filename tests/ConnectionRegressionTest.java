package com.tgwgroup.MiRearScreenSwitcher;
import android.content.*;
import android.os.*;
import rikka.shizuku.Shizuku;

public final class ConnectionRegressionTest {
    private static int checks;
    private static void check(boolean condition,String message) { checks++; if(!condition) throw new AssertionError(message); }
    private static final class Token implements IBinder { boolean alive=true; public boolean isBinderAlive(){return alive;} }
    private static final class Client implements ServiceConnection {
        IBinder received; int connects, disconnects;
        public void onServiceConnected(ComponentName name,IBinder binder){received=binder; connects++;}
        public void onServiceDisconnected(ComponentName name){received=null; disconnects++;}
    }
    private static void bind(Client client) { TaskServiceClient.bind(null,client); Handler.drain(); }
    private static void unbind(Client client) { TaskServiceClient.unbind(null,client,false); Handler.drain(); }
    private static ServiceConnection latest() { return Shizuku.attempts.get(Shizuku.attempts.size()-1); }
    public static void main(String[] args) {
        Client a=new Client(),b=new Client();
        bind(a); bind(b);
        check(Shizuku.attempts.size()==1,"two owners must share one bind");
        Token token=new Token(); latest().onServiceConnected(null,token); Handler.drain();
        check(a.received==token && b.received==token,"both owners receive service");
        bind(a); check(a.connects==1,"duplicate bind does not duplicate delivery");
        unbind(a); check(Shizuku.removes==0,"one owner cannot destroy another owner's service");
        unbind(b); check(Shizuku.removes==1,"last owner removes service");

        a=new Client(); bind(a); ServiceConnection stale=latest();
        Handler.advance(6000); ServiceConnection current=latest();
        check(stale!=current,"timeout must create a new attempt");
        stale.onServiceConnected(null,new Token()); Handler.drain();
        check(a.connects==0,"late stale connection must be ignored");
        token=new Token(); current.onServiceConnected(null,token); Handler.drain();
        check(a.received==token,"current attempt remains deliverable");
        token.alive=false; int before=Shizuku.attempts.size(); bind(a);
        check(Shizuku.attempts.size()==before+1 && a.disconnects==1,"explicit request detects dead cached binder");
        unbind(a);

        a=new Client(); before=Shizuku.attempts.size(); bind(a); Handler.advance(120000);
        check(Shizuku.attempts.size()==before+7,"initial attempt plus capped retries in the first two minutes");
        Handler.advance(120000);
        check(Shizuku.attempts.size()==before+11,"retry loop keeps polling with capped backoff");
        int afterPolling=Shizuku.attempts.size();
        unbind(a); Handler.advance(120000);
        check(Shizuku.attempts.size()==afterPolling,"unbinding stops all background retries");

        // A process already running before Shizuku starts asks the manager for a binder.
        Shizuku.running=false; Context.lastBroadcast=null;
        TaskServiceClient.setContext(new Context());
        a=new Client(); before=Shizuku.attempts.size(); bind(a);
        check(Shizuku.attempts.size()==before,"no service bind before a binder exists");
        Intent request=Context.lastBroadcast;
        check(request!=null,"late-start reconnect asks Shizuku for a binder");
        check("rikka.shizuku.intent.action.REQUEST_BINDER".equals(request.getAction()),"request uses Shizuku's binder action");
        check("moe.shizuku.privileged.api".equals(request.getPackage()),"request is scoped to the Shizuku package");
        check(request.getComponent()!=null && "moe.shizuku.manager.receiver.ShizukuReceiver".equals(request.getComponent().getClassName()),"request names Shizuku's exported receiver");
        Bundle extras=request.getBundleExtra("data");
        check(extras!=null && extras.getBinder("binder")!=null,"request carries a callback binder");
        Token fresh=new Token(); TaskServiceClient.acceptBinder(fresh); Handler.advance(300);
        check(Shizuku.installedBinder==fresh,"fresh binder is installed into the Shizuku API");
        check(Shizuku.attempts.size()==before+1,"fresh binder starts a service bind");
        latest().onServiceConnected(null,new Token()); Handler.drain();
        check(a.connects==1,"late Shizuku start delivers the user service"); unbind(a);
        Shizuku.running=true;

        a=new Client(); Shizuku.permitted=false; before=Shizuku.attempts.size(); bind(a); Handler.advance(120000);
        check(Shizuku.attempts.size()==before,"denied permission must not spin");
        Shizuku.permitted=true; Shizuku.permission.onRequestPermissionResult(0,0); Handler.drain();
        check(Shizuku.attempts.size()==before+1,"permission event starts a connection"); unbind(a);
        System.out.println("PASS: "+checks+" connection lifecycle assertions");
    }
}

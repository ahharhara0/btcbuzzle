package org.bitcoinpuzzle.offline;



import android.app.Notification;

import android.app.NotificationChannel;

import android.app.NotificationManager;

import android.app.PendingIntent;

import android.app.Service;

import android.content.Intent;

import android.os.Build;

import android.os.IBinder;

import android.os.PowerManager;

import java.math.BigInteger;

import java.util.concurrent.atomic.AtomicBoolean;



public final class ScanService extends Service {

    public static final String ACTION_START="org.bitcoinpuzzle.offline.START", ACTION_STOP="org.bitcoinpuzzle.offline.STOP";

    public static final String EXTRA_ADDRESS="address", EXTRA_START="start", EXTRA_END="end", EXTRA_MODE="mode", EXTRA_THREADS="threads";

    private static final String CHANNEL="scan";

    private static final AtomicBoolean RUNNING=new AtomicBoolean(false);

    private Thread worker; private PowerManager.WakeLock wake;

    @Override public void onCreate(){super.onCreate();createChannel();}

    @Override public int onStartCommand(Intent i,int flags,int id){

        if(i==null || ACTION_STOP.equals(i.getAction())){ stopScan(); return START_NOT_STICKY; }

        if(!RUNNING.compareAndSet(false,true))return START_STICKY;

        String address=i.getStringExtra(EXTRA_ADDRESS), start=i.getStringExtra(EXTRA_START), end=i.getStringExtra(EXTRA_END);

        int mode=i.getIntExtra(EXTRA_MODE,1), threads=i.getIntExtra(EXTRA_THREADS,1);

        startForeground(41,notification("Starting offline scanâ€¦"));

        PowerManager pm=(PowerManager)getSystemService(POWER_SERVICE); wake=pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"BTCOffline:Scan"); wake.acquire();

        worker=new Thread(()->scan(address,start,end,mode,threads),"btc-offline-scan");worker.start();return START_STICKY;

    }

    private void scan(String address,String start,String end,int mode,int threads){

        try{

            BigInteger lo=new BigInteger(start,16), hi=new BigInteger(end,16); if(lo.signum()<=0 || hi.compareTo(lo)<0)throw new IllegalArgumentException("Invalid scan range");

            int count=Math.max(1,Math.min(threads,Runtime.getRuntime().availableProcessors()));

            BigInteger span=hi.subtract(lo).add(BigInteger.ONE); BigInteger[] step=span.divideAndRemainder(BigInteger.valueOf(count));

            Thread[] pool=new Thread[count]; AtomicBoolean found=new AtomicBoolean(false);

            for(int t=0;t<count;t++){

                BigInteger from=lo.add(step[0].multiply(BigInteger.valueOf(t))).add(BigInteger.valueOf(Math.min(t,step[1].intValue())));

                BigInteger size=step[0].add(BigInteger.valueOf(t<step[1].intValue()?1:0)); BigInteger to=from.add(size).subtract(BigInteger.ONE); final BigInteger first=from,last=to;

                pool[t]=new Thread(()->{BigInteger k=first;long checked=0;while(RUNNING.get()&&!found.get()&&k.compareTo(last)<=0){try{if(address.equals(Bitcoin.address(k))){found.set(true);publish("MATCH FOUND | hex "+k.toString(16)+" | WIF "+Bitcoin.compressedWif(k));return;}}catch(Exception ignored){} k=k.add(BigInteger.ONE);checked++;if((checked&255)==0 && mode==1)try{Thread.sleep(1);}catch(InterruptedException e){return;}if((checked&4095)==0)publish("Scanning Â· "+checked+" checked on worker");}},"btc-search-"+t);

                pool[t].start();

            }

            for(Thread x:pool)x.join();

            if(RUNNING.get()&&!found.get())publish("Range finished Â· no match");

        }catch(InterruptedException ignored){}catch(Throwable e){publish("Scan error Â· "+e.getMessage());}finally{RUNNING.set(false);if(wake!=null&&wake.isHeld())wake.release();if(Build.VERSION.SDK_INT>=24)stopForeground(STOP_FOREGROUND_REMOVE);else stopForeground(true);stopSelf();sendBroadcast(new Intent(MainActivity.ACTION_SCAN_STATE));}

    }

    private void stopScan(){RUNNING.set(false);if(worker!=null)worker.interrupt();if(wake!=null&&wake.isHeld())wake.release();if(Build.VERSION.SDK_INT>=24)stopForeground(STOP_FOREGROUND_REMOVE);else stopForeground(true);stopSelf();sendBroadcast(new Intent(MainActivity.ACTION_SCAN_STATE));}

    private void publish(String s){NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);nm.notify(41,notification(s.startsWith("MATCH FOUND")?"Match found · open app to view result":s));Intent x=new Intent(MainActivity.ACTION_SCAN_PROGRESS);x.putExtra("message",s);sendBroadcast(x);}

    private Notification notification(String s){Intent open=new Intent(this,MainActivity.class);PendingIntent pi=PendingIntent.getActivity(this,0,open,PendingIntent.FLAG_UPDATE_CURRENT|(Build.VERSION.SDK_INT>=23?PendingIntent.FLAG_IMMUTABLE:0));return new Notification.Builder(this,CHANNEL).setContentTitle("BTC Puzzle Offline").setContentText(s).setSmallIcon(android.R.drawable.ic_menu_search).setContentIntent(pi).setOngoing(RUNNING.get()).build();}

    private void createChannel(){if(Build.VERSION.SDK_INT>=26)((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(new NotificationChannel(CHANNEL,"Offline scan",NotificationManager.IMPORTANCE_LOW));}

    @Override public void onDestroy(){stopScan();super.onDestroy();}

    @Override public IBinder onBind(Intent i){return null;}

}


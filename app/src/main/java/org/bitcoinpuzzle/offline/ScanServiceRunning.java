package org.bitcoinpuzzle.offline;
import android.content.Context;
import android.app.ActivityManager;
public final class ScanServiceRunning {
    public static boolean isRunning(Context c){ActivityManager m=(ActivityManager)c.getSystemService(Context.ACTIVITY_SERVICE);for(ActivityManager.RunningServiceInfo i:m.getRunningServices(Integer.MAX_VALUE))if(ScanService.class.getName().equals(i.service.getClassName()))return true;return false;}
    private ScanServiceRunning(){}
}

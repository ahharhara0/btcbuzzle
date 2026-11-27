package org.bitcoinpuzzle.offline;

import android.app.Activity;
import android.content.*;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.*;

public final class MainActivity extends Activity {
    public static final String ACTION_SCAN_PROGRESS="org.bitcoinpuzzle.offline.PROGRESS",ACTION_SCAN_STATE="org.bitcoinpuzzle.offline.STATE";
    private final List<Puzzle> puzzles=new ArrayList<>();private Spinner puzzleSpinner,modeSpinner,threadSpinner;private EditText address,start,end;private TextView status;private Button startButton;
    private final BroadcastReceiver events=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){if(ACTION_SCAN_PROGRESS.equals(i.getAction()))status.setText(i.getStringExtra("message")); updateButton();}};
    @Override public void onCreate(Bundle b){super.onCreate(b);buildUi();try{puzzles.addAll(PuzzleStore.load(this,"puzzles.csv"));puzzles.addAll(PuzzleStore.load(this,"puzzles-old.csv"));}catch(Exception e){status.setText("Could not load bundled puzzles: "+e.getMessage());}Collections.sort(puzzles,Comparator.comparingInt(p->p.id));List<String> labels=new ArrayList<>();for(Puzzle p:puzzles)labels.add(p.toString());puzzleSpinner.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,labels));puzzleSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onNothingSelected(AdapterView<?>a){}public void onItemSelected(AdapterView<?>a,View v,int pos,long id){if(pos>=0&&pos<puzzles.size()){Puzzle p=puzzles.get(pos);address.setText(p.address);start.setText(p.startHex);end.setText(p.endHex);}}});}
    private void buildUi(){LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(22,22,22,18);root.setBackgroundColor(Color.rgb(247,248,250));ScrollView scroll=new ScrollView(this);scroll.addView(root);setContentView(scroll);
        TextView title=text("BTC Puzzle · Offline",24,true);root.addView(title);TextView note=text("Local key search · no network · no ads",14,false);root.addView(note);
        root.addView(label("Puzzle list (bundled)"));puzzleSpinner=new Spinner(this);root.addView(puzzleSpinner);
        root.addView(label("Target legacy address"));address=input(root,"Bitcoin address");root.addView(label("Private-key range · hexadecimal"));LinearLayout range=new LinearLayout(this);start=new EditText(this);start.setSingleLine(true);start.setHint("Start hex");start.setInputType(1);end=new EditText(this);end.setSingleLine(true);end.setHint("End hex");end.setInputType(1);range.addView(start,new LinearLayout.LayoutParams(0,-2,1));range.addView(end,new LinearLayout.LayoutParams(0,-2,1));root.addView(range);
        root.addView(label("Performance mode"));modeSpinner=new Spinner(this);String[] modes={"Normal · 1 worker, battery friendly","Turbo · all available CPU workers","Ultra · all workers, no yielding"};modeSpinner.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,modes));root.addView(modeSpinner);
        root.addView(label("Worker limit"));threadSpinner=new Spinner(this);List<Integer> counts=new ArrayList<>();counts.add(1);for(int n=2;n<=Runtime.getRuntime().availableProcessors();n++)counts.add(n);threadSpinner.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,counts));root.addView(threadSpinner);modeSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onNothingSelected(AdapterView<?>a){}public void onItemSelected(AdapterView<?>a,View v,int pos,long id){if(pos>0)threadSpinner.setSelection(counts.size()-1);else threadSpinner.setSelection(0);}});
        startButton=new Button(this);startButton.setText("Start scan");root.addView(startButton);startButton.setOnClickListener(v->toggle());status=text("Ready · "+puzzles.size()+" bundled puzzles",14,false);status.setPadding(0,20,0,20);root.addView(status);
        TextView caveat=text("Ultra/Turbo are unlocked performance presets. Key search is probabilistic work; large ranges can take far longer than a device lifetime. Keep the phone cool and stop if it becomes hot.",12,false);root.addView(caveat);
    }
    private EditText input(LinearLayout root,String hint){EditText e=new EditText(this);e.setSingleLine(true);e.setHint(hint);root.addView(e);return e;}
    private TextView text(String s,int size,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);if(bold)t.setTypeface(null,1);t.setTextColor(Color.rgb(25,35,50));return t;}
    private TextView label(String s){TextView t=text(s,14,true);t.setPadding(0,16,0,4);return t;}
    private void toggle(){if(ScanServiceRunning.isRunning(this)){startService(new Intent(this,ScanService.class).setAction(ScanService.ACTION_STOP));status.setText("Stopping…");return;}try{String a=address.getText().toString().trim();if(a.isEmpty())throw new IllegalArgumentException("Enter a target address");String lo=start.getText().toString().trim(),hi=end.getText().toString().trim();if(lo.isEmpty()||hi.isEmpty())throw new IllegalArgumentException("Enter both hexadecimal range bounds");int mode=modeSpinner.getSelectedItemPosition();int threads=(Integer)threadSpinner.getSelectedItem();Intent i=new Intent(this,ScanService.class).setAction(ScanService.ACTION_START).putExtra(ScanService.EXTRA_ADDRESS,a).putExtra(ScanService.EXTRA_START,lo).putExtra(ScanService.EXTRA_END,hi).putExtra(ScanService.EXTRA_MODE,mode).putExtra(ScanService.EXTRA_THREADS,threads);if(android.os.Build.VERSION.SDK_INT>=26)startForegroundService(i);else startService(i);status.setText("Starting local scan…");}catch(Exception e){status.setText("Input error · "+e.getMessage());}}
    private void updateButton(){if(startButton!=null)startButton.setText(ScanServiceRunning.isRunning(this)?"Stop scan":"Start scan");}
    @Override protected void onResume(){super.onResume();IntentFilter f=new IntentFilter();f.addAction(ACTION_SCAN_PROGRESS);f.addAction(ACTION_SCAN_STATE);registerReceiver(events,f);updateButton();}
    @Override protected void onPause(){try{unregisterReceiver(events);}catch(Exception ignored){}super.onPause();}
}

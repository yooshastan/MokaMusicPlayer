package com.mokamusic.player.diagnostics;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** Owner-initiated local control. No intent extras, remote commands or automatic exports. */
public final class ResearchControlActivity extends Activity {
    private static final int EXPORT=410;
    private TextView state;
    private Button enable,disable,export;
    private boolean exporting;
    private boolean allowed(){
        return (com.mokamusic.player.BuildConfig.DEBUG && com.mokamusic.player.BuildConfig.YS_RESEARCH) && (getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE)!=0;
    }
    private File marker(){return new File(getNoBackupFilesDir(),"ys-research.enabled");}
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);
        if(!allowed()){finish();return;}
        setTitle("Moka Research");
        LinearLayout root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad=(int)(20*getResources().getDisplayMetrics().density);
        root.setPadding(pad,pad,pad,pad);
        TextView info=new TextView(this);
        info.setText("Owner-only numeric performance telemetry. Off until you enable it. No credentials, media identifiers, URLs, logs or automatic network export. Stop the current workload and restart the app normally after changing collection. Export only after stopping the workload; choose a local destination in the system file picker.");
        root.addView(info);
        state=new TextView(this);root.addView(state);
        enable=button(root,"Enable local collection",()->setConsent(true));
        disable=button(root,"Disable local collection",()->setConsent(false));
        export=button(root,"Export retained telemetry ZIP",()->{
            Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("application/zip");
            i.putExtra(Intent.EXTRA_TITLE,"moka-research-"+System.currentTimeMillis()+".zip");
            try{startActivityForResult(i,EXPORT);}catch(Exception e){state.setText("No document picker available");}
        });
        button(root,"Close",this::finish);
        setContentView(root);refresh();
    }
    private Button button(LinearLayout root,String label,Runnable action){
        Button b=new Button(this);b.setText(label);b.setOnClickListener(v->action.run());root.addView(b);return b;
    }
    private void refresh(){
        boolean on=marker().isFile();
        state.setText(on?"Collection consent: ON (restart workload if previously stopped)":"Collection consent: OFF");
        enable.setEnabled(!on&&!exporting);disable.setEnabled(on&&!exporting);export.setEnabled(!exporting);
    }
    private void setConsent(boolean on){
        if(!allowed()||exporting)return;
        try{
            File f=marker();
            if(on){if(!f.isFile()&&!f.createNewFile())throw new IOException();}
            else if(f.exists()&&!f.delete())throw new IOException();
            refresh();
        }catch(Exception e){state.setText("Could not change consent; review local storage");}
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request!=EXPORT||result!=RESULT_OK||data==null||data.getData()==null||!allowed()||exporting)return;
        final Uri dest=data.getData();
        exporting=true;refresh();state.setText("Exporting fixed telemetry files...");
        final File dir=getNoBackupFilesDir();
        new Thread(()->{
            boolean ok=false;
            try(OutputStream out=getContentResolver().openOutputStream(dest,"wt")){
                if(out==null)throw new IOException();
                try(ZipOutputStream zip=new ZipOutputStream(out)){
                    for(int slot=0;slot<=7;slot++){
                        String name=slot==0?"ys-research.jsonl":"ys-research."+slot+".jsonl";
                        File source=new File(dir,name);
                        if(!source.isFile())continue;
                        if(java.nio.file.Files.isSymbolicLink(source.toPath()))throw new IOException();
                        byte[] bytes=new byte[131073];int total=0;
                        try(InputStream in=new FileInputStream(source)){
                            while(total<bytes.length){int n=in.read(bytes,total,bytes.length-total);if(n<0)break;if(n==0)throw new IOException();total+=n;}
                        }
                        if(total>131072)throw new IOException();
                        // Exclude an incomplete trailing write; no other app files are accessed.
                        while(total>0&&bytes[total-1]!='\n')total--;
                        if(total==0)continue;
                        zip.putNextEntry(new ZipEntry(name));zip.write(bytes,0,total);zip.closeEntry();
                    }
                }
                ok=true;
            }catch(Exception ignored){}
            final boolean success=ok;
            runOnUiThread(()->{exporting=false;if(!isFinishing()&&!isDestroyed()){refresh();state.setText(success?"Export complete. Collection consent: "+(marker().isFile()?"ON":"OFF"):"Export failed; discard incomplete ZIP.");}});
        },"YSResearchExport").start();
    }
}

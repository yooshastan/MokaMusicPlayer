package com.mokamusic.player.diagnostics;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/** Fixed app-private rotation. Single writer only. Fail closed on IO errors. */
final class ResearchRetention {
    static final int ARCHIVES=7;
    static File file(File dir,int slot){
        if(slot<0||slot>ARCHIVES)throw new IllegalArgumentException("slot");
        return new File(dir,slot==0?"ys-research.jsonl":"ys-research."+slot+".jsonl");
    }
    static File rotate(File dir)throws IOException{
        File live=file(dir,0);
        if(live.exists()&&live.length()>0){
            for(int i=ARCHIVES;i>0;i--){
                File from=file(dir,i-1);
                if(from.exists()){
                    if(!from.isFile()||Files.isSymbolicLink(from.toPath()))throw new IOException("unexpected source");
                    File to=file(dir,i);
                    if(to.exists()&&(!to.isFile()||Files.isSymbolicLink(to.toPath())))throw new IOException("unexpected target");
                    Files.move(from.toPath(),to.toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
        if(live.exists()&&(!live.isFile()||Files.isSymbolicLink(live.toPath())))throw new IOException("unexpected live file");
        try(java.io.FileOutputStream ignored=new java.io.FileOutputStream(live,false)){}
        return live;
    }
    private ResearchRetention(){}
}

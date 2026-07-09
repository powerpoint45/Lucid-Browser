package com.powerpoint45.lucidbrowser;

import android.content.ContentValues;
import android.content.Context;
import android.os.Environment;
import android.provider.MediaStore;

import com.powerpoint45.lucidbrowserpro.R;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class BrowserHandler {

    private static final ExecutorService executor = Executors.newSingleThreadExecutor();

    public static void dlImage(URL url, final MainActivity activity){
        final URL rl = url;
        executor.execute(new Runnable() {
            @Override
            public void run() {
                String finalFileName = "";
                File finalFile = null;
                try{
                    InputStream input = rl.openStream(); 
                    File storagePath = new File(Environment.getExternalStorageDirectory().toString()+"/Download/");
                    storagePath.mkdir();
                    try {     
                        String s = rl.toString();
                        finalFileName = s.substring(s.lastIndexOf('/')+1).trim();
                        if (!finalFileName.contains("."))
                            finalFileName = finalFileName+".png";
                        finalFile = new File(storagePath+"/"+finalFileName);
                        OutputStream output = new FileOutputStream(finalFile.getAbsolutePath());
                        try {
                            byte[] buffer = new byte[1024];
                            int bytesRead = 0;
                            while ((bytesRead = input.read(buffer, 0, buffer.length)) >= 0) {
                                output.write(buffer, 0, bytesRead);
                            }
                        } finally {
                            output.close();
                        }
                    } finally {
                        final String path = storagePath.toString()+"/"+finalFileName;
                        activity.runOnUiThread(() ->
                            Tools.toastString(activity.getResources().getString(R.string.savedimage)+" "+path, activity));
                        if (finalFile!=null)
                            addImageGallery(finalFile, activity.getApplicationContext());
                        input.close(); 
                    }
                }catch(Exception e){
                    activity.runOnUiThread(() -> Tools.toastString(R.string.failed, activity));
                }
            }
        });
    }

    static void addImageGallery(File file, Context context) {
        ContentValues values = new ContentValues();
        values.put(MediaStore.Images.Media.DATA, file.getAbsolutePath());
        values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
        context.getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
    }
}

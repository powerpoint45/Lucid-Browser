package com.powerpoint45.lucidbrowser;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;

import com.powerpoint45.lucidbrowserpro.R;

import java.io.BufferedReader;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DownloadHostsFileTask {
    private static final ExecutorService executor = Executors.newSingleThreadExecutor();

    private Context context;
    private DownloadFinishListener downloadFinishListener;
    private boolean updateWasDownloaded = false;
    private boolean forceDownload;

    public interface DownloadFinishListener {
        void onDownloadFinish();
    }

    public void setDownloadFinishListener(DownloadFinishListener downloadFinishListener) {
        this.downloadFinishListener = downloadFinishListener;
    }

    public DownloadHostsFileTask(Context context, boolean force) {
        this.context = context.getApplicationContext();
        forceDownload = force;
    }

    /**
     * Check if blocker files have been downloaded at all.
     * Used to detect first launch and force download.
     */
    public static boolean hasBeenDownloaded(Context ctx) {
        SharedPreferences prefs = ctx.getSharedPreferences("ad_block_prefs", Context.MODE_PRIVATE);
        return prefs.getLong("last_download_time", 0) != 0;
    }

    public void execute() {
        executor.execute(() -> {
            Set<String> result = doInBackground();
            onPostExecute(result);
        });
    }

    private Set<String> doInBackground() {
        Set<String> blockedDomains = null;
        SharedPreferences prefs = context.getSharedPreferences("ad_block_prefs", Context.MODE_PRIVATE);
        long lastDownloadTime = prefs.getLong("last_download_time", 0);
        long currentTime = System.currentTimeMillis();

        if (!forceDownload && currentTime - lastDownloadTime < 24 * 60 * 60 * 1000) {
            blockedDomains = loadBlockedDomainsFromFile();
            if (!blockedDomains.isEmpty()) {
                return blockedDomains;
            }
        }

        prefs.edit().putLong("last_download_time", System.currentTimeMillis()).apply();

        if (forceDownload || blockedDomains == null || prefs.getBoolean("hosts_auto_update", true)) {
            // Try network download — skip network check to be more resilient
            HttpURLConnection connection = null;
            try {
                URL url = new URL("https://raw.githubusercontent.com/AdAway/adaway.github.io/master/hosts.txt");
                connection = (HttpURLConnection) url.openConnection();
                Log.d("DownloadHostsFileTask", "URL: " + url.toString());
                BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()));
                String line;
                blockedDomains = new HashSet<>();
                while ((line = reader.readLine()) != null) {
                    if (!line.startsWith("#") && !line.trim().isEmpty()) {
                        String[] parts = line.split("\\s+");
                        if (parts.length > 1) {
                            blockedDomains.add(parts[1]);
                        }
                    }
                }
                reader.close();
                if (connection != null) {
                    connection.disconnect();
                }
            } catch (IOException e) {
                e.printStackTrace();
                return null;
            }
            updateWasDownloaded = true;
            saveBlockedDomainsToFile(blockedDomains, context);

            Set<String> trackerDomains = new HashSet<>();
            try {
                URL url = new URL("https://easylist.to/easylist/easyprivacy.txt");
                connection = (HttpURLConnection) url.openConnection();
                BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()));
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.startsWith("||") && !line.startsWith("||+$") && !line.startsWith("||^")) {
                        String domain = line.substring(2);
                        int idx = domain.indexOf("^");
                        if (idx > 0) domain = domain.substring(0, idx);
                        domain = domain.replaceAll("[\\|\\*\\$]", "").trim();
                        if (!domain.isEmpty() && !domain.startsWith("$")) {
                            trackerDomains.add(domain);
                        }
                    }
                }
                reader.close();
            } catch (IOException e) {
                e.printStackTrace();
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }
            saveTrackerDomainsToFile(trackerDomains, context);
        }

        return blockedDomains;
    }

    private void onPostExecute(Set<String> result) {
        final Handler mainHandler = new Handler(Looper.getMainLooper());

        if (downloadFinishListener != null) {
            mainHandler.post(() -> downloadFinishListener.onDownloadFinish());
        }

        if (result == null) {
            mainHandler.post(() ->
                Toast.makeText(context, R.string.adblock_hosts_file_failed_to_load, Toast.LENGTH_SHORT).show());
        } else if (!result.isEmpty()) {
            Properties.setAdBlockHosts(result);
            Set<String> trackerDomains = loadTrackerDomainsFromFile();
            if (!trackerDomains.isEmpty()) {
                Properties.setTrackerHosts(trackerDomains);
            }

            if (updateWasDownloaded) {
                mainHandler.post(() ->
                    Toast.makeText(context, R.string.adblock_hosts_file_loaded, Toast.LENGTH_SHORT).show());
            }
        } else {
            // Download returned empty — try loading from local file as fallback
            Set<String> localBlockedDomains = loadBlockedDomainsFromFile();
            if (!localBlockedDomains.isEmpty()) {
                Properties.setAdBlockHosts(localBlockedDomains);
                Set<String> trackerDomains = loadTrackerDomainsFromFile();
                if (!trackerDomains.isEmpty()) {
                    Properties.setTrackerHosts(trackerDomains);
                }
            }
        }
    }

    private boolean isNetworkAvailable() {
        ConnectivityManager connectivityManager = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo activeNetworkInfo = connectivityManager.getActiveNetworkInfo();
        return activeNetworkInfo != null && activeNetworkInfo.isConnected();
    }

    private Set<String> loadBlockedDomainsFromFile() {
        Set<String> blockedDomains = new HashSet<>();
        BufferedReader reader = null;
        try {
            reader = new BufferedReader(new InputStreamReader(context.openFileInput("ad_block_list.txt")));
            String line;
            while ((line = reader.readLine()) != null) {
                blockedDomains.add(line.trim());
            }
        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
        return blockedDomains;
    }

    private void saveBlockedDomainsToFile(Set<String> blockedDomains, Context context) {
        FileOutputStream fos = null;
        try {
            fos = context.openFileOutput("ad_block_list.txt", Context.MODE_PRIVATE);
            for (String domain : blockedDomains) {
                fos.write((domain + "\n").getBytes());
            }
        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            if (fos != null) {
                try {
                    fos.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    private Set<String> loadTrackerDomainsFromFile() {
        Set<String> trackerDomains = new HashSet<>();
        BufferedReader reader = null;
        try {
            reader = new BufferedReader(new InputStreamReader(context.openFileInput("tracker_block_list.txt")));
            String line;
            while ((line = reader.readLine()) != null) {
                trackerDomains.add(line.trim());
            }
        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
        return trackerDomains;
    }

    private void saveTrackerDomainsToFile(Set<String> trackerDomains, Context context) {
        FileOutputStream fos = null;
        try {
            fos = context.openFileOutput("tracker_block_list.txt", Context.MODE_PRIVATE);
            for (String domain : trackerDomains) {
                fos.write((domain + "\n").getBytes());
            }
        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            if (fos != null) {
                try {
                    fos.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
    }
}

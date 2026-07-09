package com.powerpoint45.lucidbrowser;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.AsyncTask;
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

public class DownloadHostsFileTask extends AsyncTask<Void, Void, Set<String>> {
    private Context context;
    private DownloadFinishListener downloadFinishListener;
    boolean updateWasDownloaded = false;

    interface DownloadFinishListener {
        void onDownloadFinish();
    }


    public void setDownloadFinishListener(DownloadFinishListener downloadFinishListener) {
        this.downloadFinishListener = downloadFinishListener;
    }



    boolean forceDownload;

    public DownloadHostsFileTask(Context context, boolean force) {
        this.context = context.getApplicationContext(); // Use application context to avoid memory leaks
        forceDownload = force;
    }

    @Override
    protected Set<String> doInBackground(Void... voids) {

        // Attempt to load the blocked domains from file first
        Set<String> blockedDomains = null;
        SharedPreferences prefs = context.getSharedPreferences("ad_block_prefs", Context.MODE_PRIVATE);
        long lastDownloadTime = prefs.getLong("last_download_time", 0);
        long currentTime = System.currentTimeMillis();

        // Check if it's been more than 24 hours
        if (!forceDownload && currentTime - lastDownloadTime < 24 * 60 * 60 * 1000) {
            // It's been less than 24 hours since the last download, try loading from file
            blockedDomains = loadBlockedDomainsFromFile();

            if (!blockedDomains.isEmpty()) {
                return blockedDomains; // Return the loaded list if it's not empty
            }
        }

        prefs.edit().putLong("last_download_time", System.currentTimeMillis()).apply();

        if (forceDownload || blockedDomains == null || prefs.getBoolean("hosts_auto_update",true)) {
            // If more than 24 hours have passed, or file is empty, proceed with downloading
            // (The rest of your existing download logic goes here)


            // If the list is empty, check network availability for download
            if (!isNetworkAvailable()) {
                return new HashSet<>(); // Return an empty set if no network is available
            }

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


    @Override
    protected void onPostExecute(Set<String> result) {
        if (downloadFinishListener!=null) {
            downloadFinishListener.onDownloadFinish();
        }

        if (result == null) {
            Toast.makeText(context, R.string.adblock_hosts_file_failed_to_load, Toast.LENGTH_SHORT).show();
        } else if (!result.isEmpty()) {
            Properties.setAdBlockHosts(result);
            Set<String> trackerDomains = loadTrackerDomainsFromFile();
            if (!trackerDomains.isEmpty()) {
                Properties.setTrackerHosts(trackerDomains);
            }

            if (updateWasDownloaded) {
                Toast.makeText(context, R.string.adblock_hosts_file_loaded, Toast.LENGTH_SHORT).show();
            }
        }
    }

    private boolean isNetworkAvailable() {
        ConnectivityManager connectivityManager = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo activeNetworkInfo = connectivityManager.getActiveNetworkInfo();
        return activeNetworkInfo != null && activeNetworkInfo.isConnected();
    }

    // Other methods remain unchanged...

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
            // Log error or inform the user if necessary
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

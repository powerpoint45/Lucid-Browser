package database;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity
public class DownloadItem {
    @PrimaryKey(autoGenerate = true)
    public int uid;

    @ColumnInfo(name = "fileName")
    public String fileName;

    @ColumnInfo(name = "url")
    public String url;

    @ColumnInfo(name = "mimeType")
    public String mimeType;

    @ColumnInfo(name = "downloadId")
    public long downloadId;

    @ColumnInfo(name = "time")
    public String time;
}

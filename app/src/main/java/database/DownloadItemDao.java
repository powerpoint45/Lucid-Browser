package database;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface DownloadItemDao {
    @Query("SELECT * FROM downloaditem ORDER BY uid DESC")
    List<DownloadItem> getAll();

    @Insert
    void insert(DownloadItem item);

    @Delete
    void delete(DownloadItem item);

    @Query("DELETE FROM downloaditem")
    void deleteAll();
}

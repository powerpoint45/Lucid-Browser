package database;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface ReadingListItemDao {
    @Insert
    void insertAll(ReadingListItem... items);

    @Query("SELECT * FROM readinglistitem ORDER BY uid DESC")
    List<ReadingListItem> getAll();

    @Query("DELETE FROM readinglistitem WHERE url = :url")
    void deleteByURL(String url);

    @Delete
    void delete(ReadingListItem item);

    @Query("DELETE FROM readinglistitem")
    void deleteAll();
}

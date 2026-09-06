package database;

import androidx.annotation.NonNull;
import androidx.room.DatabaseConfiguration;
import androidx.room.InvalidationTracker;
import androidx.room.RoomDatabase;
import androidx.room.RoomOpenHelper;
import androidx.room.migration.AutoMigrationSpec;
import androidx.room.migration.Migration;
import androidx.room.util.DBUtil;
import androidx.room.util.TableInfo;
import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.sqlite.db.SupportSQLiteOpenHelper;
import java.lang.Class;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.processing.Generated;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class AppDatabase_Impl extends AppDatabase {
  private volatile HistoryItemDao _historyItemDao;

  private volatile DownloadItemDao _downloadItemDao;

  private volatile ReadingListItemDao _readingListItemDao;

  @Override
  @NonNull
  protected SupportSQLiteOpenHelper createOpenHelper(@NonNull final DatabaseConfiguration config) {
    final SupportSQLiteOpenHelper.Callback _openCallback = new RoomOpenHelper(config, new RoomOpenHelper.Delegate(4) {
      @Override
      public void createAllTables(@NonNull final SupportSQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `HistoryItem` (`uid` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT, `url` TEXT, `time` TEXT)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `DownloadItem` (`uid` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `fileName` TEXT, `url` TEXT, `mimeType` TEXT, `downloadId` INTEGER NOT NULL, `time` TEXT)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `ReadingListItem` (`uid` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `url` TEXT, `title` TEXT, `savedTime` TEXT)");
        db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)");
        db.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '072e20dcef50c49cfba266c789144a86')");
      }

      @Override
      public void dropAllTables(@NonNull final SupportSQLiteDatabase db) {
        db.execSQL("DROP TABLE IF EXISTS `HistoryItem`");
        db.execSQL("DROP TABLE IF EXISTS `DownloadItem`");
        db.execSQL("DROP TABLE IF EXISTS `ReadingListItem`");
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onDestructiveMigration(db);
          }
        }
      }

      @Override
      public void onCreate(@NonNull final SupportSQLiteDatabase db) {
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onCreate(db);
          }
        }
      }

      @Override
      public void onOpen(@NonNull final SupportSQLiteDatabase db) {
        mDatabase = db;
        internalInitInvalidationTracker(db);
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onOpen(db);
          }
        }
      }

      @Override
      public void onPreMigrate(@NonNull final SupportSQLiteDatabase db) {
        DBUtil.dropFtsSyncTriggers(db);
      }

      @Override
      public void onPostMigrate(@NonNull final SupportSQLiteDatabase db) {
      }

      @Override
      @NonNull
      public RoomOpenHelper.ValidationResult onValidateSchema(
          @NonNull final SupportSQLiteDatabase db) {
        final HashMap<String, TableInfo.Column> _columnsHistoryItem = new HashMap<String, TableInfo.Column>(4);
        _columnsHistoryItem.put("uid", new TableInfo.Column("uid", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsHistoryItem.put("title", new TableInfo.Column("title", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsHistoryItem.put("url", new TableInfo.Column("url", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsHistoryItem.put("time", new TableInfo.Column("time", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysHistoryItem = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesHistoryItem = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoHistoryItem = new TableInfo("HistoryItem", _columnsHistoryItem, _foreignKeysHistoryItem, _indicesHistoryItem);
        final TableInfo _existingHistoryItem = TableInfo.read(db, "HistoryItem");
        if (!_infoHistoryItem.equals(_existingHistoryItem)) {
          return new RoomOpenHelper.ValidationResult(false, "HistoryItem(database.HistoryItem).\n"
                  + " Expected:\n" + _infoHistoryItem + "\n"
                  + " Found:\n" + _existingHistoryItem);
        }
        final HashMap<String, TableInfo.Column> _columnsDownloadItem = new HashMap<String, TableInfo.Column>(6);
        _columnsDownloadItem.put("uid", new TableInfo.Column("uid", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDownloadItem.put("fileName", new TableInfo.Column("fileName", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDownloadItem.put("url", new TableInfo.Column("url", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDownloadItem.put("mimeType", new TableInfo.Column("mimeType", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDownloadItem.put("downloadId", new TableInfo.Column("downloadId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDownloadItem.put("time", new TableInfo.Column("time", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysDownloadItem = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesDownloadItem = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoDownloadItem = new TableInfo("DownloadItem", _columnsDownloadItem, _foreignKeysDownloadItem, _indicesDownloadItem);
        final TableInfo _existingDownloadItem = TableInfo.read(db, "DownloadItem");
        if (!_infoDownloadItem.equals(_existingDownloadItem)) {
          return new RoomOpenHelper.ValidationResult(false, "DownloadItem(database.DownloadItem).\n"
                  + " Expected:\n" + _infoDownloadItem + "\n"
                  + " Found:\n" + _existingDownloadItem);
        }
        final HashMap<String, TableInfo.Column> _columnsReadingListItem = new HashMap<String, TableInfo.Column>(4);
        _columnsReadingListItem.put("uid", new TableInfo.Column("uid", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsReadingListItem.put("url", new TableInfo.Column("url", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsReadingListItem.put("title", new TableInfo.Column("title", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsReadingListItem.put("savedTime", new TableInfo.Column("savedTime", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysReadingListItem = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesReadingListItem = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoReadingListItem = new TableInfo("ReadingListItem", _columnsReadingListItem, _foreignKeysReadingListItem, _indicesReadingListItem);
        final TableInfo _existingReadingListItem = TableInfo.read(db, "ReadingListItem");
        if (!_infoReadingListItem.equals(_existingReadingListItem)) {
          return new RoomOpenHelper.ValidationResult(false, "ReadingListItem(database.ReadingListItem).\n"
                  + " Expected:\n" + _infoReadingListItem + "\n"
                  + " Found:\n" + _existingReadingListItem);
        }
        return new RoomOpenHelper.ValidationResult(true, null);
      }
    }, "072e20dcef50c49cfba266c789144a86", "5c884d5e30272740d24e9b3f62a04e2b");
    final SupportSQLiteOpenHelper.Configuration _sqliteConfig = SupportSQLiteOpenHelper.Configuration.builder(config.context).name(config.name).callback(_openCallback).build();
    final SupportSQLiteOpenHelper _helper = config.sqliteOpenHelperFactory.create(_sqliteConfig);
    return _helper;
  }

  @Override
  @NonNull
  protected InvalidationTracker createInvalidationTracker() {
    final HashMap<String, String> _shadowTablesMap = new HashMap<String, String>(0);
    final HashMap<String, Set<String>> _viewTables = new HashMap<String, Set<String>>(0);
    return new InvalidationTracker(this, _shadowTablesMap, _viewTables, "HistoryItem","DownloadItem","ReadingListItem");
  }

  @Override
  public void clearAllTables() {
    super.assertNotMainThread();
    final SupportSQLiteDatabase _db = super.getOpenHelper().getWritableDatabase();
    try {
      super.beginTransaction();
      _db.execSQL("DELETE FROM `HistoryItem`");
      _db.execSQL("DELETE FROM `DownloadItem`");
      _db.execSQL("DELETE FROM `ReadingListItem`");
      super.setTransactionSuccessful();
    } finally {
      super.endTransaction();
      _db.query("PRAGMA wal_checkpoint(FULL)").close();
      if (!_db.inTransaction()) {
        _db.execSQL("VACUUM");
      }
    }
  }

  @Override
  @NonNull
  protected Map<Class<?>, List<Class<?>>> getRequiredTypeConverters() {
    final HashMap<Class<?>, List<Class<?>>> _typeConvertersMap = new HashMap<Class<?>, List<Class<?>>>();
    _typeConvertersMap.put(HistoryItemDao.class, HistoryItemDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(DownloadItemDao.class, DownloadItemDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(ReadingListItemDao.class, ReadingListItemDao_Impl.getRequiredConverters());
    return _typeConvertersMap;
  }

  @Override
  @NonNull
  public Set<Class<? extends AutoMigrationSpec>> getRequiredAutoMigrationSpecs() {
    final HashSet<Class<? extends AutoMigrationSpec>> _autoMigrationSpecsSet = new HashSet<Class<? extends AutoMigrationSpec>>();
    return _autoMigrationSpecsSet;
  }

  @Override
  @NonNull
  public List<Migration> getAutoMigrations(
      @NonNull final Map<Class<? extends AutoMigrationSpec>, AutoMigrationSpec> autoMigrationSpecs) {
    final List<Migration> _autoMigrations = new ArrayList<Migration>();
    return _autoMigrations;
  }

  @Override
  public HistoryItemDao historyItemDao() {
    if (_historyItemDao != null) {
      return _historyItemDao;
    } else {
      synchronized(this) {
        if(_historyItemDao == null) {
          _historyItemDao = new HistoryItemDao_Impl(this);
        }
        return _historyItemDao;
      }
    }
  }

  @Override
  public DownloadItemDao downloadItemDao() {
    if (_downloadItemDao != null) {
      return _downloadItemDao;
    } else {
      synchronized(this) {
        if(_downloadItemDao == null) {
          _downloadItemDao = new DownloadItemDao_Impl(this);
        }
        return _downloadItemDao;
      }
    }
  }

  @Override
  public ReadingListItemDao readingListItemDao() {
    if (_readingListItemDao != null) {
      return _readingListItemDao;
    } else {
      synchronized(this) {
        if(_readingListItemDao == null) {
          _readingListItemDao = new ReadingListItemDao_Impl(this);
        }
        return _readingListItemDao;
      }
    }
  }
}

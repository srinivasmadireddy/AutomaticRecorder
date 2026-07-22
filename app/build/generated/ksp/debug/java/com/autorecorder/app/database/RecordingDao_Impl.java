package com.autorecorder.app.database;

import android.database.Cursor;
import android.os.CancellationSignal;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityDeletionOrUpdateAdapter;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.SharedSQLiteStatement;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import java.lang.Class;
import java.lang.Exception;
import java.lang.Long;
import java.lang.Object;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import javax.annotation.processing.Generated;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import kotlinx.coroutines.flow.Flow;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class RecordingDao_Impl implements RecordingDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<RecordingEntity> __insertionAdapterOfRecordingEntity;

  private final EntityDeletionOrUpdateAdapter<RecordingEntity> __updateAdapterOfRecordingEntity;

  private final SharedSQLiteStatement __preparedStmtOfSetFavorite;

  private final SharedSQLiteStatement __preparedStmtOfRename;

  private final SharedSQLiteStatement __preparedStmtOfDeleteById;

  public RecordingDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfRecordingEntity = new EntityInsertionAdapter<RecordingEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR ABORT INTO `recordings` (`id`,`title`,`filePath`,`thumbnailPath`,`createdAtMillis`,`durationMillis`,`sizeBytes`,`sourceName`,`resolutionLabel`,`hasAudio`,`displayName`,`contactName`,`phoneNumber`,`contactPhotoUri`,`recordingType`,`callDirection`,`favorite`,`videoAvailable`,`audioAvailable`,`waveformPath`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final RecordingEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getTitle());
        statement.bindString(3, entity.getFilePath());
        if (entity.getThumbnailPath() == null) {
          statement.bindNull(4);
        } else {
          statement.bindString(4, entity.getThumbnailPath());
        }
        statement.bindLong(5, entity.getCreatedAtMillis());
        statement.bindLong(6, entity.getDurationMillis());
        statement.bindLong(7, entity.getSizeBytes());
        statement.bindString(8, entity.getSourceName());
        statement.bindString(9, entity.getResolutionLabel());
        final int _tmp = entity.getHasAudio() ? 1 : 0;
        statement.bindLong(10, _tmp);
        statement.bindString(11, entity.getDisplayName());
        if (entity.getContactName() == null) {
          statement.bindNull(12);
        } else {
          statement.bindString(12, entity.getContactName());
        }
        if (entity.getPhoneNumber() == null) {
          statement.bindNull(13);
        } else {
          statement.bindString(13, entity.getPhoneNumber());
        }
        if (entity.getContactPhotoUri() == null) {
          statement.bindNull(14);
        } else {
          statement.bindString(14, entity.getContactPhotoUri());
        }
        statement.bindString(15, entity.getRecordingType());
        statement.bindString(16, entity.getCallDirection());
        final int _tmp_1 = entity.getFavorite() ? 1 : 0;
        statement.bindLong(17, _tmp_1);
        final int _tmp_2 = entity.getVideoAvailable() ? 1 : 0;
        statement.bindLong(18, _tmp_2);
        final int _tmp_3 = entity.getAudioAvailable() ? 1 : 0;
        statement.bindLong(19, _tmp_3);
        if (entity.getWaveformPath() == null) {
          statement.bindNull(20);
        } else {
          statement.bindString(20, entity.getWaveformPath());
        }
      }
    };
    this.__updateAdapterOfRecordingEntity = new EntityDeletionOrUpdateAdapter<RecordingEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE OR ABORT `recordings` SET `id` = ?,`title` = ?,`filePath` = ?,`thumbnailPath` = ?,`createdAtMillis` = ?,`durationMillis` = ?,`sizeBytes` = ?,`sourceName` = ?,`resolutionLabel` = ?,`hasAudio` = ?,`displayName` = ?,`contactName` = ?,`phoneNumber` = ?,`contactPhotoUri` = ?,`recordingType` = ?,`callDirection` = ?,`favorite` = ?,`videoAvailable` = ?,`audioAvailable` = ?,`waveformPath` = ? WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final RecordingEntity entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getTitle());
        statement.bindString(3, entity.getFilePath());
        if (entity.getThumbnailPath() == null) {
          statement.bindNull(4);
        } else {
          statement.bindString(4, entity.getThumbnailPath());
        }
        statement.bindLong(5, entity.getCreatedAtMillis());
        statement.bindLong(6, entity.getDurationMillis());
        statement.bindLong(7, entity.getSizeBytes());
        statement.bindString(8, entity.getSourceName());
        statement.bindString(9, entity.getResolutionLabel());
        final int _tmp = entity.getHasAudio() ? 1 : 0;
        statement.bindLong(10, _tmp);
        statement.bindString(11, entity.getDisplayName());
        if (entity.getContactName() == null) {
          statement.bindNull(12);
        } else {
          statement.bindString(12, entity.getContactName());
        }
        if (entity.getPhoneNumber() == null) {
          statement.bindNull(13);
        } else {
          statement.bindString(13, entity.getPhoneNumber());
        }
        if (entity.getContactPhotoUri() == null) {
          statement.bindNull(14);
        } else {
          statement.bindString(14, entity.getContactPhotoUri());
        }
        statement.bindString(15, entity.getRecordingType());
        statement.bindString(16, entity.getCallDirection());
        final int _tmp_1 = entity.getFavorite() ? 1 : 0;
        statement.bindLong(17, _tmp_1);
        final int _tmp_2 = entity.getVideoAvailable() ? 1 : 0;
        statement.bindLong(18, _tmp_2);
        final int _tmp_3 = entity.getAudioAvailable() ? 1 : 0;
        statement.bindLong(19, _tmp_3);
        if (entity.getWaveformPath() == null) {
          statement.bindNull(20);
        } else {
          statement.bindString(20, entity.getWaveformPath());
        }
        statement.bindLong(21, entity.getId());
      }
    };
    this.__preparedStmtOfSetFavorite = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE recordings SET favorite = ? WHERE id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfRename = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE recordings SET displayName = ? WHERE id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfDeleteById = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM recordings WHERE id = ?";
        return _query;
      }
    };
  }

  @Override
  public Object insert(final RecordingEntity recording,
      final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfRecordingEntity.insertAndReturnId(recording);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object update(final RecordingEntity recording,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __updateAdapterOfRecordingEntity.handle(recording);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object setFavorite(final long id, final boolean favorite,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfSetFavorite.acquire();
        int _argIndex = 1;
        final int _tmp = favorite ? 1 : 0;
        _stmt.bindLong(_argIndex, _tmp);
        _argIndex = 2;
        _stmt.bindLong(_argIndex, id);
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfSetFavorite.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object rename(final long id, final String displayName,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfRename.acquire();
        int _argIndex = 1;
        _stmt.bindString(_argIndex, displayName);
        _argIndex = 2;
        _stmt.bindLong(_argIndex, id);
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfRename.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object deleteById(final long id, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfDeleteById.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, id);
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfDeleteById.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<RecordingEntity>> observeAll() {
    final String _sql = "SELECT * FROM recordings ORDER BY createdAtMillis DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"recordings"}, new Callable<List<RecordingEntity>>() {
      @Override
      @NonNull
      public List<RecordingEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfFilePath = CursorUtil.getColumnIndexOrThrow(_cursor, "filePath");
          final int _cursorIndexOfThumbnailPath = CursorUtil.getColumnIndexOrThrow(_cursor, "thumbnailPath");
          final int _cursorIndexOfCreatedAtMillis = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAtMillis");
          final int _cursorIndexOfDurationMillis = CursorUtil.getColumnIndexOrThrow(_cursor, "durationMillis");
          final int _cursorIndexOfSizeBytes = CursorUtil.getColumnIndexOrThrow(_cursor, "sizeBytes");
          final int _cursorIndexOfSourceName = CursorUtil.getColumnIndexOrThrow(_cursor, "sourceName");
          final int _cursorIndexOfResolutionLabel = CursorUtil.getColumnIndexOrThrow(_cursor, "resolutionLabel");
          final int _cursorIndexOfHasAudio = CursorUtil.getColumnIndexOrThrow(_cursor, "hasAudio");
          final int _cursorIndexOfDisplayName = CursorUtil.getColumnIndexOrThrow(_cursor, "displayName");
          final int _cursorIndexOfContactName = CursorUtil.getColumnIndexOrThrow(_cursor, "contactName");
          final int _cursorIndexOfPhoneNumber = CursorUtil.getColumnIndexOrThrow(_cursor, "phoneNumber");
          final int _cursorIndexOfContactPhotoUri = CursorUtil.getColumnIndexOrThrow(_cursor, "contactPhotoUri");
          final int _cursorIndexOfRecordingType = CursorUtil.getColumnIndexOrThrow(_cursor, "recordingType");
          final int _cursorIndexOfCallDirection = CursorUtil.getColumnIndexOrThrow(_cursor, "callDirection");
          final int _cursorIndexOfFavorite = CursorUtil.getColumnIndexOrThrow(_cursor, "favorite");
          final int _cursorIndexOfVideoAvailable = CursorUtil.getColumnIndexOrThrow(_cursor, "videoAvailable");
          final int _cursorIndexOfAudioAvailable = CursorUtil.getColumnIndexOrThrow(_cursor, "audioAvailable");
          final int _cursorIndexOfWaveformPath = CursorUtil.getColumnIndexOrThrow(_cursor, "waveformPath");
          final List<RecordingEntity> _result = new ArrayList<RecordingEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final RecordingEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpTitle;
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            final String _tmpFilePath;
            _tmpFilePath = _cursor.getString(_cursorIndexOfFilePath);
            final String _tmpThumbnailPath;
            if (_cursor.isNull(_cursorIndexOfThumbnailPath)) {
              _tmpThumbnailPath = null;
            } else {
              _tmpThumbnailPath = _cursor.getString(_cursorIndexOfThumbnailPath);
            }
            final long _tmpCreatedAtMillis;
            _tmpCreatedAtMillis = _cursor.getLong(_cursorIndexOfCreatedAtMillis);
            final long _tmpDurationMillis;
            _tmpDurationMillis = _cursor.getLong(_cursorIndexOfDurationMillis);
            final long _tmpSizeBytes;
            _tmpSizeBytes = _cursor.getLong(_cursorIndexOfSizeBytes);
            final String _tmpSourceName;
            _tmpSourceName = _cursor.getString(_cursorIndexOfSourceName);
            final String _tmpResolutionLabel;
            _tmpResolutionLabel = _cursor.getString(_cursorIndexOfResolutionLabel);
            final boolean _tmpHasAudio;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfHasAudio);
            _tmpHasAudio = _tmp != 0;
            final String _tmpDisplayName;
            _tmpDisplayName = _cursor.getString(_cursorIndexOfDisplayName);
            final String _tmpContactName;
            if (_cursor.isNull(_cursorIndexOfContactName)) {
              _tmpContactName = null;
            } else {
              _tmpContactName = _cursor.getString(_cursorIndexOfContactName);
            }
            final String _tmpPhoneNumber;
            if (_cursor.isNull(_cursorIndexOfPhoneNumber)) {
              _tmpPhoneNumber = null;
            } else {
              _tmpPhoneNumber = _cursor.getString(_cursorIndexOfPhoneNumber);
            }
            final String _tmpContactPhotoUri;
            if (_cursor.isNull(_cursorIndexOfContactPhotoUri)) {
              _tmpContactPhotoUri = null;
            } else {
              _tmpContactPhotoUri = _cursor.getString(_cursorIndexOfContactPhotoUri);
            }
            final String _tmpRecordingType;
            _tmpRecordingType = _cursor.getString(_cursorIndexOfRecordingType);
            final String _tmpCallDirection;
            _tmpCallDirection = _cursor.getString(_cursorIndexOfCallDirection);
            final boolean _tmpFavorite;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfFavorite);
            _tmpFavorite = _tmp_1 != 0;
            final boolean _tmpVideoAvailable;
            final int _tmp_2;
            _tmp_2 = _cursor.getInt(_cursorIndexOfVideoAvailable);
            _tmpVideoAvailable = _tmp_2 != 0;
            final boolean _tmpAudioAvailable;
            final int _tmp_3;
            _tmp_3 = _cursor.getInt(_cursorIndexOfAudioAvailable);
            _tmpAudioAvailable = _tmp_3 != 0;
            final String _tmpWaveformPath;
            if (_cursor.isNull(_cursorIndexOfWaveformPath)) {
              _tmpWaveformPath = null;
            } else {
              _tmpWaveformPath = _cursor.getString(_cursorIndexOfWaveformPath);
            }
            _item = new RecordingEntity(_tmpId,_tmpTitle,_tmpFilePath,_tmpThumbnailPath,_tmpCreatedAtMillis,_tmpDurationMillis,_tmpSizeBytes,_tmpSourceName,_tmpResolutionLabel,_tmpHasAudio,_tmpDisplayName,_tmpContactName,_tmpPhoneNumber,_tmpContactPhotoUri,_tmpRecordingType,_tmpCallDirection,_tmpFavorite,_tmpVideoAvailable,_tmpAudioAvailable,_tmpWaveformPath);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Flow<List<RecordingEntity>> observeVideo() {
    final String _sql = "SELECT * FROM recordings WHERE videoAvailable = 1 ORDER BY createdAtMillis DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"recordings"}, new Callable<List<RecordingEntity>>() {
      @Override
      @NonNull
      public List<RecordingEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfFilePath = CursorUtil.getColumnIndexOrThrow(_cursor, "filePath");
          final int _cursorIndexOfThumbnailPath = CursorUtil.getColumnIndexOrThrow(_cursor, "thumbnailPath");
          final int _cursorIndexOfCreatedAtMillis = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAtMillis");
          final int _cursorIndexOfDurationMillis = CursorUtil.getColumnIndexOrThrow(_cursor, "durationMillis");
          final int _cursorIndexOfSizeBytes = CursorUtil.getColumnIndexOrThrow(_cursor, "sizeBytes");
          final int _cursorIndexOfSourceName = CursorUtil.getColumnIndexOrThrow(_cursor, "sourceName");
          final int _cursorIndexOfResolutionLabel = CursorUtil.getColumnIndexOrThrow(_cursor, "resolutionLabel");
          final int _cursorIndexOfHasAudio = CursorUtil.getColumnIndexOrThrow(_cursor, "hasAudio");
          final int _cursorIndexOfDisplayName = CursorUtil.getColumnIndexOrThrow(_cursor, "displayName");
          final int _cursorIndexOfContactName = CursorUtil.getColumnIndexOrThrow(_cursor, "contactName");
          final int _cursorIndexOfPhoneNumber = CursorUtil.getColumnIndexOrThrow(_cursor, "phoneNumber");
          final int _cursorIndexOfContactPhotoUri = CursorUtil.getColumnIndexOrThrow(_cursor, "contactPhotoUri");
          final int _cursorIndexOfRecordingType = CursorUtil.getColumnIndexOrThrow(_cursor, "recordingType");
          final int _cursorIndexOfCallDirection = CursorUtil.getColumnIndexOrThrow(_cursor, "callDirection");
          final int _cursorIndexOfFavorite = CursorUtil.getColumnIndexOrThrow(_cursor, "favorite");
          final int _cursorIndexOfVideoAvailable = CursorUtil.getColumnIndexOrThrow(_cursor, "videoAvailable");
          final int _cursorIndexOfAudioAvailable = CursorUtil.getColumnIndexOrThrow(_cursor, "audioAvailable");
          final int _cursorIndexOfWaveformPath = CursorUtil.getColumnIndexOrThrow(_cursor, "waveformPath");
          final List<RecordingEntity> _result = new ArrayList<RecordingEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final RecordingEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpTitle;
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            final String _tmpFilePath;
            _tmpFilePath = _cursor.getString(_cursorIndexOfFilePath);
            final String _tmpThumbnailPath;
            if (_cursor.isNull(_cursorIndexOfThumbnailPath)) {
              _tmpThumbnailPath = null;
            } else {
              _tmpThumbnailPath = _cursor.getString(_cursorIndexOfThumbnailPath);
            }
            final long _tmpCreatedAtMillis;
            _tmpCreatedAtMillis = _cursor.getLong(_cursorIndexOfCreatedAtMillis);
            final long _tmpDurationMillis;
            _tmpDurationMillis = _cursor.getLong(_cursorIndexOfDurationMillis);
            final long _tmpSizeBytes;
            _tmpSizeBytes = _cursor.getLong(_cursorIndexOfSizeBytes);
            final String _tmpSourceName;
            _tmpSourceName = _cursor.getString(_cursorIndexOfSourceName);
            final String _tmpResolutionLabel;
            _tmpResolutionLabel = _cursor.getString(_cursorIndexOfResolutionLabel);
            final boolean _tmpHasAudio;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfHasAudio);
            _tmpHasAudio = _tmp != 0;
            final String _tmpDisplayName;
            _tmpDisplayName = _cursor.getString(_cursorIndexOfDisplayName);
            final String _tmpContactName;
            if (_cursor.isNull(_cursorIndexOfContactName)) {
              _tmpContactName = null;
            } else {
              _tmpContactName = _cursor.getString(_cursorIndexOfContactName);
            }
            final String _tmpPhoneNumber;
            if (_cursor.isNull(_cursorIndexOfPhoneNumber)) {
              _tmpPhoneNumber = null;
            } else {
              _tmpPhoneNumber = _cursor.getString(_cursorIndexOfPhoneNumber);
            }
            final String _tmpContactPhotoUri;
            if (_cursor.isNull(_cursorIndexOfContactPhotoUri)) {
              _tmpContactPhotoUri = null;
            } else {
              _tmpContactPhotoUri = _cursor.getString(_cursorIndexOfContactPhotoUri);
            }
            final String _tmpRecordingType;
            _tmpRecordingType = _cursor.getString(_cursorIndexOfRecordingType);
            final String _tmpCallDirection;
            _tmpCallDirection = _cursor.getString(_cursorIndexOfCallDirection);
            final boolean _tmpFavorite;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfFavorite);
            _tmpFavorite = _tmp_1 != 0;
            final boolean _tmpVideoAvailable;
            final int _tmp_2;
            _tmp_2 = _cursor.getInt(_cursorIndexOfVideoAvailable);
            _tmpVideoAvailable = _tmp_2 != 0;
            final boolean _tmpAudioAvailable;
            final int _tmp_3;
            _tmp_3 = _cursor.getInt(_cursorIndexOfAudioAvailable);
            _tmpAudioAvailable = _tmp_3 != 0;
            final String _tmpWaveformPath;
            if (_cursor.isNull(_cursorIndexOfWaveformPath)) {
              _tmpWaveformPath = null;
            } else {
              _tmpWaveformPath = _cursor.getString(_cursorIndexOfWaveformPath);
            }
            _item = new RecordingEntity(_tmpId,_tmpTitle,_tmpFilePath,_tmpThumbnailPath,_tmpCreatedAtMillis,_tmpDurationMillis,_tmpSizeBytes,_tmpSourceName,_tmpResolutionLabel,_tmpHasAudio,_tmpDisplayName,_tmpContactName,_tmpPhoneNumber,_tmpContactPhotoUri,_tmpRecordingType,_tmpCallDirection,_tmpFavorite,_tmpVideoAvailable,_tmpAudioAvailable,_tmpWaveformPath);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Flow<List<RecordingEntity>> observeAudio() {
    final String _sql = "SELECT * FROM recordings WHERE videoAvailable = 0 ORDER BY createdAtMillis DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"recordings"}, new Callable<List<RecordingEntity>>() {
      @Override
      @NonNull
      public List<RecordingEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfFilePath = CursorUtil.getColumnIndexOrThrow(_cursor, "filePath");
          final int _cursorIndexOfThumbnailPath = CursorUtil.getColumnIndexOrThrow(_cursor, "thumbnailPath");
          final int _cursorIndexOfCreatedAtMillis = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAtMillis");
          final int _cursorIndexOfDurationMillis = CursorUtil.getColumnIndexOrThrow(_cursor, "durationMillis");
          final int _cursorIndexOfSizeBytes = CursorUtil.getColumnIndexOrThrow(_cursor, "sizeBytes");
          final int _cursorIndexOfSourceName = CursorUtil.getColumnIndexOrThrow(_cursor, "sourceName");
          final int _cursorIndexOfResolutionLabel = CursorUtil.getColumnIndexOrThrow(_cursor, "resolutionLabel");
          final int _cursorIndexOfHasAudio = CursorUtil.getColumnIndexOrThrow(_cursor, "hasAudio");
          final int _cursorIndexOfDisplayName = CursorUtil.getColumnIndexOrThrow(_cursor, "displayName");
          final int _cursorIndexOfContactName = CursorUtil.getColumnIndexOrThrow(_cursor, "contactName");
          final int _cursorIndexOfPhoneNumber = CursorUtil.getColumnIndexOrThrow(_cursor, "phoneNumber");
          final int _cursorIndexOfContactPhotoUri = CursorUtil.getColumnIndexOrThrow(_cursor, "contactPhotoUri");
          final int _cursorIndexOfRecordingType = CursorUtil.getColumnIndexOrThrow(_cursor, "recordingType");
          final int _cursorIndexOfCallDirection = CursorUtil.getColumnIndexOrThrow(_cursor, "callDirection");
          final int _cursorIndexOfFavorite = CursorUtil.getColumnIndexOrThrow(_cursor, "favorite");
          final int _cursorIndexOfVideoAvailable = CursorUtil.getColumnIndexOrThrow(_cursor, "videoAvailable");
          final int _cursorIndexOfAudioAvailable = CursorUtil.getColumnIndexOrThrow(_cursor, "audioAvailable");
          final int _cursorIndexOfWaveformPath = CursorUtil.getColumnIndexOrThrow(_cursor, "waveformPath");
          final List<RecordingEntity> _result = new ArrayList<RecordingEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final RecordingEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpTitle;
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            final String _tmpFilePath;
            _tmpFilePath = _cursor.getString(_cursorIndexOfFilePath);
            final String _tmpThumbnailPath;
            if (_cursor.isNull(_cursorIndexOfThumbnailPath)) {
              _tmpThumbnailPath = null;
            } else {
              _tmpThumbnailPath = _cursor.getString(_cursorIndexOfThumbnailPath);
            }
            final long _tmpCreatedAtMillis;
            _tmpCreatedAtMillis = _cursor.getLong(_cursorIndexOfCreatedAtMillis);
            final long _tmpDurationMillis;
            _tmpDurationMillis = _cursor.getLong(_cursorIndexOfDurationMillis);
            final long _tmpSizeBytes;
            _tmpSizeBytes = _cursor.getLong(_cursorIndexOfSizeBytes);
            final String _tmpSourceName;
            _tmpSourceName = _cursor.getString(_cursorIndexOfSourceName);
            final String _tmpResolutionLabel;
            _tmpResolutionLabel = _cursor.getString(_cursorIndexOfResolutionLabel);
            final boolean _tmpHasAudio;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfHasAudio);
            _tmpHasAudio = _tmp != 0;
            final String _tmpDisplayName;
            _tmpDisplayName = _cursor.getString(_cursorIndexOfDisplayName);
            final String _tmpContactName;
            if (_cursor.isNull(_cursorIndexOfContactName)) {
              _tmpContactName = null;
            } else {
              _tmpContactName = _cursor.getString(_cursorIndexOfContactName);
            }
            final String _tmpPhoneNumber;
            if (_cursor.isNull(_cursorIndexOfPhoneNumber)) {
              _tmpPhoneNumber = null;
            } else {
              _tmpPhoneNumber = _cursor.getString(_cursorIndexOfPhoneNumber);
            }
            final String _tmpContactPhotoUri;
            if (_cursor.isNull(_cursorIndexOfContactPhotoUri)) {
              _tmpContactPhotoUri = null;
            } else {
              _tmpContactPhotoUri = _cursor.getString(_cursorIndexOfContactPhotoUri);
            }
            final String _tmpRecordingType;
            _tmpRecordingType = _cursor.getString(_cursorIndexOfRecordingType);
            final String _tmpCallDirection;
            _tmpCallDirection = _cursor.getString(_cursorIndexOfCallDirection);
            final boolean _tmpFavorite;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfFavorite);
            _tmpFavorite = _tmp_1 != 0;
            final boolean _tmpVideoAvailable;
            final int _tmp_2;
            _tmp_2 = _cursor.getInt(_cursorIndexOfVideoAvailable);
            _tmpVideoAvailable = _tmp_2 != 0;
            final boolean _tmpAudioAvailable;
            final int _tmp_3;
            _tmp_3 = _cursor.getInt(_cursorIndexOfAudioAvailable);
            _tmpAudioAvailable = _tmp_3 != 0;
            final String _tmpWaveformPath;
            if (_cursor.isNull(_cursorIndexOfWaveformPath)) {
              _tmpWaveformPath = null;
            } else {
              _tmpWaveformPath = _cursor.getString(_cursorIndexOfWaveformPath);
            }
            _item = new RecordingEntity(_tmpId,_tmpTitle,_tmpFilePath,_tmpThumbnailPath,_tmpCreatedAtMillis,_tmpDurationMillis,_tmpSizeBytes,_tmpSourceName,_tmpResolutionLabel,_tmpHasAudio,_tmpDisplayName,_tmpContactName,_tmpPhoneNumber,_tmpContactPhotoUri,_tmpRecordingType,_tmpCallDirection,_tmpFavorite,_tmpVideoAvailable,_tmpAudioAvailable,_tmpWaveformPath);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Flow<List<RecordingEntity>> observeFavorites() {
    final String _sql = "SELECT * FROM recordings WHERE favorite = 1 ORDER BY createdAtMillis DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"recordings"}, new Callable<List<RecordingEntity>>() {
      @Override
      @NonNull
      public List<RecordingEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfFilePath = CursorUtil.getColumnIndexOrThrow(_cursor, "filePath");
          final int _cursorIndexOfThumbnailPath = CursorUtil.getColumnIndexOrThrow(_cursor, "thumbnailPath");
          final int _cursorIndexOfCreatedAtMillis = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAtMillis");
          final int _cursorIndexOfDurationMillis = CursorUtil.getColumnIndexOrThrow(_cursor, "durationMillis");
          final int _cursorIndexOfSizeBytes = CursorUtil.getColumnIndexOrThrow(_cursor, "sizeBytes");
          final int _cursorIndexOfSourceName = CursorUtil.getColumnIndexOrThrow(_cursor, "sourceName");
          final int _cursorIndexOfResolutionLabel = CursorUtil.getColumnIndexOrThrow(_cursor, "resolutionLabel");
          final int _cursorIndexOfHasAudio = CursorUtil.getColumnIndexOrThrow(_cursor, "hasAudio");
          final int _cursorIndexOfDisplayName = CursorUtil.getColumnIndexOrThrow(_cursor, "displayName");
          final int _cursorIndexOfContactName = CursorUtil.getColumnIndexOrThrow(_cursor, "contactName");
          final int _cursorIndexOfPhoneNumber = CursorUtil.getColumnIndexOrThrow(_cursor, "phoneNumber");
          final int _cursorIndexOfContactPhotoUri = CursorUtil.getColumnIndexOrThrow(_cursor, "contactPhotoUri");
          final int _cursorIndexOfRecordingType = CursorUtil.getColumnIndexOrThrow(_cursor, "recordingType");
          final int _cursorIndexOfCallDirection = CursorUtil.getColumnIndexOrThrow(_cursor, "callDirection");
          final int _cursorIndexOfFavorite = CursorUtil.getColumnIndexOrThrow(_cursor, "favorite");
          final int _cursorIndexOfVideoAvailable = CursorUtil.getColumnIndexOrThrow(_cursor, "videoAvailable");
          final int _cursorIndexOfAudioAvailable = CursorUtil.getColumnIndexOrThrow(_cursor, "audioAvailable");
          final int _cursorIndexOfWaveformPath = CursorUtil.getColumnIndexOrThrow(_cursor, "waveformPath");
          final List<RecordingEntity> _result = new ArrayList<RecordingEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final RecordingEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpTitle;
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            final String _tmpFilePath;
            _tmpFilePath = _cursor.getString(_cursorIndexOfFilePath);
            final String _tmpThumbnailPath;
            if (_cursor.isNull(_cursorIndexOfThumbnailPath)) {
              _tmpThumbnailPath = null;
            } else {
              _tmpThumbnailPath = _cursor.getString(_cursorIndexOfThumbnailPath);
            }
            final long _tmpCreatedAtMillis;
            _tmpCreatedAtMillis = _cursor.getLong(_cursorIndexOfCreatedAtMillis);
            final long _tmpDurationMillis;
            _tmpDurationMillis = _cursor.getLong(_cursorIndexOfDurationMillis);
            final long _tmpSizeBytes;
            _tmpSizeBytes = _cursor.getLong(_cursorIndexOfSizeBytes);
            final String _tmpSourceName;
            _tmpSourceName = _cursor.getString(_cursorIndexOfSourceName);
            final String _tmpResolutionLabel;
            _tmpResolutionLabel = _cursor.getString(_cursorIndexOfResolutionLabel);
            final boolean _tmpHasAudio;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfHasAudio);
            _tmpHasAudio = _tmp != 0;
            final String _tmpDisplayName;
            _tmpDisplayName = _cursor.getString(_cursorIndexOfDisplayName);
            final String _tmpContactName;
            if (_cursor.isNull(_cursorIndexOfContactName)) {
              _tmpContactName = null;
            } else {
              _tmpContactName = _cursor.getString(_cursorIndexOfContactName);
            }
            final String _tmpPhoneNumber;
            if (_cursor.isNull(_cursorIndexOfPhoneNumber)) {
              _tmpPhoneNumber = null;
            } else {
              _tmpPhoneNumber = _cursor.getString(_cursorIndexOfPhoneNumber);
            }
            final String _tmpContactPhotoUri;
            if (_cursor.isNull(_cursorIndexOfContactPhotoUri)) {
              _tmpContactPhotoUri = null;
            } else {
              _tmpContactPhotoUri = _cursor.getString(_cursorIndexOfContactPhotoUri);
            }
            final String _tmpRecordingType;
            _tmpRecordingType = _cursor.getString(_cursorIndexOfRecordingType);
            final String _tmpCallDirection;
            _tmpCallDirection = _cursor.getString(_cursorIndexOfCallDirection);
            final boolean _tmpFavorite;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfFavorite);
            _tmpFavorite = _tmp_1 != 0;
            final boolean _tmpVideoAvailable;
            final int _tmp_2;
            _tmp_2 = _cursor.getInt(_cursorIndexOfVideoAvailable);
            _tmpVideoAvailable = _tmp_2 != 0;
            final boolean _tmpAudioAvailable;
            final int _tmp_3;
            _tmp_3 = _cursor.getInt(_cursorIndexOfAudioAvailable);
            _tmpAudioAvailable = _tmp_3 != 0;
            final String _tmpWaveformPath;
            if (_cursor.isNull(_cursorIndexOfWaveformPath)) {
              _tmpWaveformPath = null;
            } else {
              _tmpWaveformPath = _cursor.getString(_cursorIndexOfWaveformPath);
            }
            _item = new RecordingEntity(_tmpId,_tmpTitle,_tmpFilePath,_tmpThumbnailPath,_tmpCreatedAtMillis,_tmpDurationMillis,_tmpSizeBytes,_tmpSourceName,_tmpResolutionLabel,_tmpHasAudio,_tmpDisplayName,_tmpContactName,_tmpPhoneNumber,_tmpContactPhotoUri,_tmpRecordingType,_tmpCallDirection,_tmpFavorite,_tmpVideoAvailable,_tmpAudioAvailable,_tmpWaveformPath);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Object getById(final long id, final Continuation<? super RecordingEntity> $completion) {
    final String _sql = "SELECT * FROM recordings WHERE id = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, id);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<RecordingEntity>() {
      @Override
      @Nullable
      public RecordingEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfFilePath = CursorUtil.getColumnIndexOrThrow(_cursor, "filePath");
          final int _cursorIndexOfThumbnailPath = CursorUtil.getColumnIndexOrThrow(_cursor, "thumbnailPath");
          final int _cursorIndexOfCreatedAtMillis = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAtMillis");
          final int _cursorIndexOfDurationMillis = CursorUtil.getColumnIndexOrThrow(_cursor, "durationMillis");
          final int _cursorIndexOfSizeBytes = CursorUtil.getColumnIndexOrThrow(_cursor, "sizeBytes");
          final int _cursorIndexOfSourceName = CursorUtil.getColumnIndexOrThrow(_cursor, "sourceName");
          final int _cursorIndexOfResolutionLabel = CursorUtil.getColumnIndexOrThrow(_cursor, "resolutionLabel");
          final int _cursorIndexOfHasAudio = CursorUtil.getColumnIndexOrThrow(_cursor, "hasAudio");
          final int _cursorIndexOfDisplayName = CursorUtil.getColumnIndexOrThrow(_cursor, "displayName");
          final int _cursorIndexOfContactName = CursorUtil.getColumnIndexOrThrow(_cursor, "contactName");
          final int _cursorIndexOfPhoneNumber = CursorUtil.getColumnIndexOrThrow(_cursor, "phoneNumber");
          final int _cursorIndexOfContactPhotoUri = CursorUtil.getColumnIndexOrThrow(_cursor, "contactPhotoUri");
          final int _cursorIndexOfRecordingType = CursorUtil.getColumnIndexOrThrow(_cursor, "recordingType");
          final int _cursorIndexOfCallDirection = CursorUtil.getColumnIndexOrThrow(_cursor, "callDirection");
          final int _cursorIndexOfFavorite = CursorUtil.getColumnIndexOrThrow(_cursor, "favorite");
          final int _cursorIndexOfVideoAvailable = CursorUtil.getColumnIndexOrThrow(_cursor, "videoAvailable");
          final int _cursorIndexOfAudioAvailable = CursorUtil.getColumnIndexOrThrow(_cursor, "audioAvailable");
          final int _cursorIndexOfWaveformPath = CursorUtil.getColumnIndexOrThrow(_cursor, "waveformPath");
          final RecordingEntity _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpTitle;
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            final String _tmpFilePath;
            _tmpFilePath = _cursor.getString(_cursorIndexOfFilePath);
            final String _tmpThumbnailPath;
            if (_cursor.isNull(_cursorIndexOfThumbnailPath)) {
              _tmpThumbnailPath = null;
            } else {
              _tmpThumbnailPath = _cursor.getString(_cursorIndexOfThumbnailPath);
            }
            final long _tmpCreatedAtMillis;
            _tmpCreatedAtMillis = _cursor.getLong(_cursorIndexOfCreatedAtMillis);
            final long _tmpDurationMillis;
            _tmpDurationMillis = _cursor.getLong(_cursorIndexOfDurationMillis);
            final long _tmpSizeBytes;
            _tmpSizeBytes = _cursor.getLong(_cursorIndexOfSizeBytes);
            final String _tmpSourceName;
            _tmpSourceName = _cursor.getString(_cursorIndexOfSourceName);
            final String _tmpResolutionLabel;
            _tmpResolutionLabel = _cursor.getString(_cursorIndexOfResolutionLabel);
            final boolean _tmpHasAudio;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfHasAudio);
            _tmpHasAudio = _tmp != 0;
            final String _tmpDisplayName;
            _tmpDisplayName = _cursor.getString(_cursorIndexOfDisplayName);
            final String _tmpContactName;
            if (_cursor.isNull(_cursorIndexOfContactName)) {
              _tmpContactName = null;
            } else {
              _tmpContactName = _cursor.getString(_cursorIndexOfContactName);
            }
            final String _tmpPhoneNumber;
            if (_cursor.isNull(_cursorIndexOfPhoneNumber)) {
              _tmpPhoneNumber = null;
            } else {
              _tmpPhoneNumber = _cursor.getString(_cursorIndexOfPhoneNumber);
            }
            final String _tmpContactPhotoUri;
            if (_cursor.isNull(_cursorIndexOfContactPhotoUri)) {
              _tmpContactPhotoUri = null;
            } else {
              _tmpContactPhotoUri = _cursor.getString(_cursorIndexOfContactPhotoUri);
            }
            final String _tmpRecordingType;
            _tmpRecordingType = _cursor.getString(_cursorIndexOfRecordingType);
            final String _tmpCallDirection;
            _tmpCallDirection = _cursor.getString(_cursorIndexOfCallDirection);
            final boolean _tmpFavorite;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfFavorite);
            _tmpFavorite = _tmp_1 != 0;
            final boolean _tmpVideoAvailable;
            final int _tmp_2;
            _tmp_2 = _cursor.getInt(_cursorIndexOfVideoAvailable);
            _tmpVideoAvailable = _tmp_2 != 0;
            final boolean _tmpAudioAvailable;
            final int _tmp_3;
            _tmp_3 = _cursor.getInt(_cursorIndexOfAudioAvailable);
            _tmpAudioAvailable = _tmp_3 != 0;
            final String _tmpWaveformPath;
            if (_cursor.isNull(_cursorIndexOfWaveformPath)) {
              _tmpWaveformPath = null;
            } else {
              _tmpWaveformPath = _cursor.getString(_cursorIndexOfWaveformPath);
            }
            _result = new RecordingEntity(_tmpId,_tmpTitle,_tmpFilePath,_tmpThumbnailPath,_tmpCreatedAtMillis,_tmpDurationMillis,_tmpSizeBytes,_tmpSourceName,_tmpResolutionLabel,_tmpHasAudio,_tmpDisplayName,_tmpContactName,_tmpPhoneNumber,_tmpContactPhotoUri,_tmpRecordingType,_tmpCallDirection,_tmpFavorite,_tmpVideoAvailable,_tmpAudioAvailable,_tmpWaveformPath);
          } else {
            _result = null;
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<RecordingEntity>> observeSince(final long sinceMillis) {
    final String _sql = "SELECT * FROM recordings WHERE createdAtMillis >= ? ORDER BY createdAtMillis DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, sinceMillis);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"recordings"}, new Callable<List<RecordingEntity>>() {
      @Override
      @NonNull
      public List<RecordingEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfFilePath = CursorUtil.getColumnIndexOrThrow(_cursor, "filePath");
          final int _cursorIndexOfThumbnailPath = CursorUtil.getColumnIndexOrThrow(_cursor, "thumbnailPath");
          final int _cursorIndexOfCreatedAtMillis = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAtMillis");
          final int _cursorIndexOfDurationMillis = CursorUtil.getColumnIndexOrThrow(_cursor, "durationMillis");
          final int _cursorIndexOfSizeBytes = CursorUtil.getColumnIndexOrThrow(_cursor, "sizeBytes");
          final int _cursorIndexOfSourceName = CursorUtil.getColumnIndexOrThrow(_cursor, "sourceName");
          final int _cursorIndexOfResolutionLabel = CursorUtil.getColumnIndexOrThrow(_cursor, "resolutionLabel");
          final int _cursorIndexOfHasAudio = CursorUtil.getColumnIndexOrThrow(_cursor, "hasAudio");
          final int _cursorIndexOfDisplayName = CursorUtil.getColumnIndexOrThrow(_cursor, "displayName");
          final int _cursorIndexOfContactName = CursorUtil.getColumnIndexOrThrow(_cursor, "contactName");
          final int _cursorIndexOfPhoneNumber = CursorUtil.getColumnIndexOrThrow(_cursor, "phoneNumber");
          final int _cursorIndexOfContactPhotoUri = CursorUtil.getColumnIndexOrThrow(_cursor, "contactPhotoUri");
          final int _cursorIndexOfRecordingType = CursorUtil.getColumnIndexOrThrow(_cursor, "recordingType");
          final int _cursorIndexOfCallDirection = CursorUtil.getColumnIndexOrThrow(_cursor, "callDirection");
          final int _cursorIndexOfFavorite = CursorUtil.getColumnIndexOrThrow(_cursor, "favorite");
          final int _cursorIndexOfVideoAvailable = CursorUtil.getColumnIndexOrThrow(_cursor, "videoAvailable");
          final int _cursorIndexOfAudioAvailable = CursorUtil.getColumnIndexOrThrow(_cursor, "audioAvailable");
          final int _cursorIndexOfWaveformPath = CursorUtil.getColumnIndexOrThrow(_cursor, "waveformPath");
          final List<RecordingEntity> _result = new ArrayList<RecordingEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final RecordingEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpTitle;
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            final String _tmpFilePath;
            _tmpFilePath = _cursor.getString(_cursorIndexOfFilePath);
            final String _tmpThumbnailPath;
            if (_cursor.isNull(_cursorIndexOfThumbnailPath)) {
              _tmpThumbnailPath = null;
            } else {
              _tmpThumbnailPath = _cursor.getString(_cursorIndexOfThumbnailPath);
            }
            final long _tmpCreatedAtMillis;
            _tmpCreatedAtMillis = _cursor.getLong(_cursorIndexOfCreatedAtMillis);
            final long _tmpDurationMillis;
            _tmpDurationMillis = _cursor.getLong(_cursorIndexOfDurationMillis);
            final long _tmpSizeBytes;
            _tmpSizeBytes = _cursor.getLong(_cursorIndexOfSizeBytes);
            final String _tmpSourceName;
            _tmpSourceName = _cursor.getString(_cursorIndexOfSourceName);
            final String _tmpResolutionLabel;
            _tmpResolutionLabel = _cursor.getString(_cursorIndexOfResolutionLabel);
            final boolean _tmpHasAudio;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfHasAudio);
            _tmpHasAudio = _tmp != 0;
            final String _tmpDisplayName;
            _tmpDisplayName = _cursor.getString(_cursorIndexOfDisplayName);
            final String _tmpContactName;
            if (_cursor.isNull(_cursorIndexOfContactName)) {
              _tmpContactName = null;
            } else {
              _tmpContactName = _cursor.getString(_cursorIndexOfContactName);
            }
            final String _tmpPhoneNumber;
            if (_cursor.isNull(_cursorIndexOfPhoneNumber)) {
              _tmpPhoneNumber = null;
            } else {
              _tmpPhoneNumber = _cursor.getString(_cursorIndexOfPhoneNumber);
            }
            final String _tmpContactPhotoUri;
            if (_cursor.isNull(_cursorIndexOfContactPhotoUri)) {
              _tmpContactPhotoUri = null;
            } else {
              _tmpContactPhotoUri = _cursor.getString(_cursorIndexOfContactPhotoUri);
            }
            final String _tmpRecordingType;
            _tmpRecordingType = _cursor.getString(_cursorIndexOfRecordingType);
            final String _tmpCallDirection;
            _tmpCallDirection = _cursor.getString(_cursorIndexOfCallDirection);
            final boolean _tmpFavorite;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfFavorite);
            _tmpFavorite = _tmp_1 != 0;
            final boolean _tmpVideoAvailable;
            final int _tmp_2;
            _tmp_2 = _cursor.getInt(_cursorIndexOfVideoAvailable);
            _tmpVideoAvailable = _tmp_2 != 0;
            final boolean _tmpAudioAvailable;
            final int _tmp_3;
            _tmp_3 = _cursor.getInt(_cursorIndexOfAudioAvailable);
            _tmpAudioAvailable = _tmp_3 != 0;
            final String _tmpWaveformPath;
            if (_cursor.isNull(_cursorIndexOfWaveformPath)) {
              _tmpWaveformPath = null;
            } else {
              _tmpWaveformPath = _cursor.getString(_cursorIndexOfWaveformPath);
            }
            _item = new RecordingEntity(_tmpId,_tmpTitle,_tmpFilePath,_tmpThumbnailPath,_tmpCreatedAtMillis,_tmpDurationMillis,_tmpSizeBytes,_tmpSourceName,_tmpResolutionLabel,_tmpHasAudio,_tmpDisplayName,_tmpContactName,_tmpPhoneNumber,_tmpContactPhotoUri,_tmpRecordingType,_tmpCallDirection,_tmpFavorite,_tmpVideoAvailable,_tmpAudioAvailable,_tmpWaveformPath);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Flow<Long> observeTotalSize() {
    final String _sql = "SELECT COALESCE(SUM(sizeBytes), 0) FROM recordings";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"recordings"}, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final Long _result;
          if (_cursor.moveToFirst()) {
            final long _tmp;
            _tmp = _cursor.getLong(0);
            _result = _tmp;
          } else {
            _result = 0L;
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Object getAllOldestFirst(final Continuation<? super List<RecordingEntity>> $completion) {
    final String _sql = "SELECT * FROM recordings ORDER BY createdAtMillis ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<RecordingEntity>>() {
      @Override
      @NonNull
      public List<RecordingEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfFilePath = CursorUtil.getColumnIndexOrThrow(_cursor, "filePath");
          final int _cursorIndexOfThumbnailPath = CursorUtil.getColumnIndexOrThrow(_cursor, "thumbnailPath");
          final int _cursorIndexOfCreatedAtMillis = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAtMillis");
          final int _cursorIndexOfDurationMillis = CursorUtil.getColumnIndexOrThrow(_cursor, "durationMillis");
          final int _cursorIndexOfSizeBytes = CursorUtil.getColumnIndexOrThrow(_cursor, "sizeBytes");
          final int _cursorIndexOfSourceName = CursorUtil.getColumnIndexOrThrow(_cursor, "sourceName");
          final int _cursorIndexOfResolutionLabel = CursorUtil.getColumnIndexOrThrow(_cursor, "resolutionLabel");
          final int _cursorIndexOfHasAudio = CursorUtil.getColumnIndexOrThrow(_cursor, "hasAudio");
          final int _cursorIndexOfDisplayName = CursorUtil.getColumnIndexOrThrow(_cursor, "displayName");
          final int _cursorIndexOfContactName = CursorUtil.getColumnIndexOrThrow(_cursor, "contactName");
          final int _cursorIndexOfPhoneNumber = CursorUtil.getColumnIndexOrThrow(_cursor, "phoneNumber");
          final int _cursorIndexOfContactPhotoUri = CursorUtil.getColumnIndexOrThrow(_cursor, "contactPhotoUri");
          final int _cursorIndexOfRecordingType = CursorUtil.getColumnIndexOrThrow(_cursor, "recordingType");
          final int _cursorIndexOfCallDirection = CursorUtil.getColumnIndexOrThrow(_cursor, "callDirection");
          final int _cursorIndexOfFavorite = CursorUtil.getColumnIndexOrThrow(_cursor, "favorite");
          final int _cursorIndexOfVideoAvailable = CursorUtil.getColumnIndexOrThrow(_cursor, "videoAvailable");
          final int _cursorIndexOfAudioAvailable = CursorUtil.getColumnIndexOrThrow(_cursor, "audioAvailable");
          final int _cursorIndexOfWaveformPath = CursorUtil.getColumnIndexOrThrow(_cursor, "waveformPath");
          final List<RecordingEntity> _result = new ArrayList<RecordingEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final RecordingEntity _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpTitle;
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            final String _tmpFilePath;
            _tmpFilePath = _cursor.getString(_cursorIndexOfFilePath);
            final String _tmpThumbnailPath;
            if (_cursor.isNull(_cursorIndexOfThumbnailPath)) {
              _tmpThumbnailPath = null;
            } else {
              _tmpThumbnailPath = _cursor.getString(_cursorIndexOfThumbnailPath);
            }
            final long _tmpCreatedAtMillis;
            _tmpCreatedAtMillis = _cursor.getLong(_cursorIndexOfCreatedAtMillis);
            final long _tmpDurationMillis;
            _tmpDurationMillis = _cursor.getLong(_cursorIndexOfDurationMillis);
            final long _tmpSizeBytes;
            _tmpSizeBytes = _cursor.getLong(_cursorIndexOfSizeBytes);
            final String _tmpSourceName;
            _tmpSourceName = _cursor.getString(_cursorIndexOfSourceName);
            final String _tmpResolutionLabel;
            _tmpResolutionLabel = _cursor.getString(_cursorIndexOfResolutionLabel);
            final boolean _tmpHasAudio;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfHasAudio);
            _tmpHasAudio = _tmp != 0;
            final String _tmpDisplayName;
            _tmpDisplayName = _cursor.getString(_cursorIndexOfDisplayName);
            final String _tmpContactName;
            if (_cursor.isNull(_cursorIndexOfContactName)) {
              _tmpContactName = null;
            } else {
              _tmpContactName = _cursor.getString(_cursorIndexOfContactName);
            }
            final String _tmpPhoneNumber;
            if (_cursor.isNull(_cursorIndexOfPhoneNumber)) {
              _tmpPhoneNumber = null;
            } else {
              _tmpPhoneNumber = _cursor.getString(_cursorIndexOfPhoneNumber);
            }
            final String _tmpContactPhotoUri;
            if (_cursor.isNull(_cursorIndexOfContactPhotoUri)) {
              _tmpContactPhotoUri = null;
            } else {
              _tmpContactPhotoUri = _cursor.getString(_cursorIndexOfContactPhotoUri);
            }
            final String _tmpRecordingType;
            _tmpRecordingType = _cursor.getString(_cursorIndexOfRecordingType);
            final String _tmpCallDirection;
            _tmpCallDirection = _cursor.getString(_cursorIndexOfCallDirection);
            final boolean _tmpFavorite;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfFavorite);
            _tmpFavorite = _tmp_1 != 0;
            final boolean _tmpVideoAvailable;
            final int _tmp_2;
            _tmp_2 = _cursor.getInt(_cursorIndexOfVideoAvailable);
            _tmpVideoAvailable = _tmp_2 != 0;
            final boolean _tmpAudioAvailable;
            final int _tmp_3;
            _tmp_3 = _cursor.getInt(_cursorIndexOfAudioAvailable);
            _tmpAudioAvailable = _tmp_3 != 0;
            final String _tmpWaveformPath;
            if (_cursor.isNull(_cursorIndexOfWaveformPath)) {
              _tmpWaveformPath = null;
            } else {
              _tmpWaveformPath = _cursor.getString(_cursorIndexOfWaveformPath);
            }
            _item = new RecordingEntity(_tmpId,_tmpTitle,_tmpFilePath,_tmpThumbnailPath,_tmpCreatedAtMillis,_tmpDurationMillis,_tmpSizeBytes,_tmpSourceName,_tmpResolutionLabel,_tmpHasAudio,_tmpDisplayName,_tmpContactName,_tmpPhoneNumber,_tmpContactPhotoUri,_tmpRecordingType,_tmpCallDirection,_tmpFavorite,_tmpVideoAvailable,_tmpAudioAvailable,_tmpWaveformPath);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }
}

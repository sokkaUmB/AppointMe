package com.agenda.clienti.data.database;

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
import com.agenda.clienti.data.model.AppointmentEntity;
import java.lang.Class;
import java.lang.Exception;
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
public final class AppointmentDao_Impl implements AppointmentDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<AppointmentEntity> __insertionAdapterOfAppointmentEntity;

  private final EntityDeletionOrUpdateAdapter<AppointmentEntity> __updateAdapterOfAppointmentEntity;

  private final SharedSQLiteStatement __preparedStmtOfDelete;

  private final SharedSQLiteStatement __preparedStmtOfMarkReminderSent;

  private final SharedSQLiteStatement __preparedStmtOfDeleteAll;

  public AppointmentDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfAppointmentEntity = new EntityInsertionAdapter<AppointmentEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `appointments` (`id`,`title`,`clientName`,`clientSmsName`,`clientPhone`,`dataOra`,`note`,`reminderMinutesBefore`,`templateId`,`lastModified`,`reminderSent`) VALUES (?,?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @Nullable final AppointmentEntity entity) {
        if (entity.getId() == null) {
          statement.bindNull(1);
        } else {
          statement.bindString(1, entity.getId());
        }
        if (entity.getTitle() == null) {
          statement.bindNull(2);
        } else {
          statement.bindString(2, entity.getTitle());
        }
        if (entity.getClientName() == null) {
          statement.bindNull(3);
        } else {
          statement.bindString(3, entity.getClientName());
        }
        if (entity.getClientSmsName() == null) {
          statement.bindNull(4);
        } else {
          statement.bindString(4, entity.getClientSmsName());
        }
        if (entity.getClientPhone() == null) {
          statement.bindNull(5);
        } else {
          statement.bindString(5, entity.getClientPhone());
        }
        statement.bindLong(6, entity.getDataOra());
        if (entity.getNote() == null) {
          statement.bindNull(7);
        } else {
          statement.bindString(7, entity.getNote());
        }
        statement.bindLong(8, entity.getReminderMinutesBefore());
        statement.bindLong(9, entity.getTemplateId());
        statement.bindLong(10, entity.getLastModified());
        final int _tmp = entity.getReminderSent() ? 1 : 0;
        statement.bindLong(11, _tmp);
      }
    };
    this.__updateAdapterOfAppointmentEntity = new EntityDeletionOrUpdateAdapter<AppointmentEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE OR ABORT `appointments` SET `id` = ?,`title` = ?,`clientName` = ?,`clientSmsName` = ?,`clientPhone` = ?,`dataOra` = ?,`note` = ?,`reminderMinutesBefore` = ?,`templateId` = ?,`lastModified` = ?,`reminderSent` = ? WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @Nullable final AppointmentEntity entity) {
        if (entity.getId() == null) {
          statement.bindNull(1);
        } else {
          statement.bindString(1, entity.getId());
        }
        if (entity.getTitle() == null) {
          statement.bindNull(2);
        } else {
          statement.bindString(2, entity.getTitle());
        }
        if (entity.getClientName() == null) {
          statement.bindNull(3);
        } else {
          statement.bindString(3, entity.getClientName());
        }
        if (entity.getClientSmsName() == null) {
          statement.bindNull(4);
        } else {
          statement.bindString(4, entity.getClientSmsName());
        }
        if (entity.getClientPhone() == null) {
          statement.bindNull(5);
        } else {
          statement.bindString(5, entity.getClientPhone());
        }
        statement.bindLong(6, entity.getDataOra());
        if (entity.getNote() == null) {
          statement.bindNull(7);
        } else {
          statement.bindString(7, entity.getNote());
        }
        statement.bindLong(8, entity.getReminderMinutesBefore());
        statement.bindLong(9, entity.getTemplateId());
        statement.bindLong(10, entity.getLastModified());
        final int _tmp = entity.getReminderSent() ? 1 : 0;
        statement.bindLong(11, _tmp);
        if (entity.getId() == null) {
          statement.bindNull(12);
        } else {
          statement.bindString(12, entity.getId());
        }
      }
    };
    this.__preparedStmtOfDelete = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM appointments WHERE id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfMarkReminderSent = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE appointments SET reminderSent = 1 WHERE id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfDeleteAll = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM appointments";
        return _query;
      }
    };
  }

  @Override
  public Object insert(final AppointmentEntity appointment,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __insertionAdapterOfAppointmentEntity.insert(appointment);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object update(final AppointmentEntity appointment,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __updateAdapterOfAppointmentEntity.handle(appointment);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object delete(final String id, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfDelete.acquire();
        int _argIndex = 1;
        if (id == null) {
          _stmt.bindNull(_argIndex);
        } else {
          _stmt.bindString(_argIndex, id);
        }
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
          __preparedStmtOfDelete.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object markReminderSent(final String id, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfMarkReminderSent.acquire();
        int _argIndex = 1;
        if (id == null) {
          _stmt.bindNull(_argIndex);
        } else {
          _stmt.bindString(_argIndex, id);
        }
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
          __preparedStmtOfMarkReminderSent.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object deleteAll(final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfDeleteAll.acquire();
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
          __preparedStmtOfDeleteAll.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<AppointmentEntity>> getAll() {
    final String _sql = "SELECT * FROM appointments ORDER BY dataOra ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"appointments"}, new Callable<List<AppointmentEntity>>() {
      @Override
      @NonNull
      public List<AppointmentEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfClientName = CursorUtil.getColumnIndexOrThrow(_cursor, "clientName");
          final int _cursorIndexOfClientSmsName = CursorUtil.getColumnIndexOrThrow(_cursor, "clientSmsName");
          final int _cursorIndexOfClientPhone = CursorUtil.getColumnIndexOrThrow(_cursor, "clientPhone");
          final int _cursorIndexOfDataOra = CursorUtil.getColumnIndexOrThrow(_cursor, "dataOra");
          final int _cursorIndexOfNote = CursorUtil.getColumnIndexOrThrow(_cursor, "note");
          final int _cursorIndexOfReminderMinutesBefore = CursorUtil.getColumnIndexOrThrow(_cursor, "reminderMinutesBefore");
          final int _cursorIndexOfTemplateId = CursorUtil.getColumnIndexOrThrow(_cursor, "templateId");
          final int _cursorIndexOfLastModified = CursorUtil.getColumnIndexOrThrow(_cursor, "lastModified");
          final int _cursorIndexOfReminderSent = CursorUtil.getColumnIndexOrThrow(_cursor, "reminderSent");
          final List<AppointmentEntity> _result = new ArrayList<AppointmentEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final AppointmentEntity _item;
            final String _tmpId;
            if (_cursor.isNull(_cursorIndexOfId)) {
              _tmpId = null;
            } else {
              _tmpId = _cursor.getString(_cursorIndexOfId);
            }
            final String _tmpTitle;
            if (_cursor.isNull(_cursorIndexOfTitle)) {
              _tmpTitle = null;
            } else {
              _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            }
            final String _tmpClientName;
            if (_cursor.isNull(_cursorIndexOfClientName)) {
              _tmpClientName = null;
            } else {
              _tmpClientName = _cursor.getString(_cursorIndexOfClientName);
            }
            final String _tmpClientSmsName;
            if (_cursor.isNull(_cursorIndexOfClientSmsName)) {
              _tmpClientSmsName = null;
            } else {
              _tmpClientSmsName = _cursor.getString(_cursorIndexOfClientSmsName);
            }
            final String _tmpClientPhone;
            if (_cursor.isNull(_cursorIndexOfClientPhone)) {
              _tmpClientPhone = null;
            } else {
              _tmpClientPhone = _cursor.getString(_cursorIndexOfClientPhone);
            }
            final long _tmpDataOra;
            _tmpDataOra = _cursor.getLong(_cursorIndexOfDataOra);
            final String _tmpNote;
            if (_cursor.isNull(_cursorIndexOfNote)) {
              _tmpNote = null;
            } else {
              _tmpNote = _cursor.getString(_cursorIndexOfNote);
            }
            final int _tmpReminderMinutesBefore;
            _tmpReminderMinutesBefore = _cursor.getInt(_cursorIndexOfReminderMinutesBefore);
            final int _tmpTemplateId;
            _tmpTemplateId = _cursor.getInt(_cursorIndexOfTemplateId);
            final long _tmpLastModified;
            _tmpLastModified = _cursor.getLong(_cursorIndexOfLastModified);
            final boolean _tmpReminderSent;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfReminderSent);
            _tmpReminderSent = _tmp != 0;
            _item = new AppointmentEntity(_tmpId,_tmpTitle,_tmpClientName,_tmpClientSmsName,_tmpClientPhone,_tmpDataOra,_tmpNote,_tmpReminderMinutesBefore,_tmpTemplateId,_tmpLastModified,_tmpReminderSent);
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
  public Object getById(final String id,
      final Continuation<? super AppointmentEntity> $completion) {
    final String _sql = "SELECT * FROM appointments WHERE id = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    if (id == null) {
      _statement.bindNull(_argIndex);
    } else {
      _statement.bindString(_argIndex, id);
    }
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<AppointmentEntity>() {
      @Override
      @Nullable
      public AppointmentEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfClientName = CursorUtil.getColumnIndexOrThrow(_cursor, "clientName");
          final int _cursorIndexOfClientSmsName = CursorUtil.getColumnIndexOrThrow(_cursor, "clientSmsName");
          final int _cursorIndexOfClientPhone = CursorUtil.getColumnIndexOrThrow(_cursor, "clientPhone");
          final int _cursorIndexOfDataOra = CursorUtil.getColumnIndexOrThrow(_cursor, "dataOra");
          final int _cursorIndexOfNote = CursorUtil.getColumnIndexOrThrow(_cursor, "note");
          final int _cursorIndexOfReminderMinutesBefore = CursorUtil.getColumnIndexOrThrow(_cursor, "reminderMinutesBefore");
          final int _cursorIndexOfTemplateId = CursorUtil.getColumnIndexOrThrow(_cursor, "templateId");
          final int _cursorIndexOfLastModified = CursorUtil.getColumnIndexOrThrow(_cursor, "lastModified");
          final int _cursorIndexOfReminderSent = CursorUtil.getColumnIndexOrThrow(_cursor, "reminderSent");
          final AppointmentEntity _result;
          if (_cursor.moveToFirst()) {
            final String _tmpId;
            if (_cursor.isNull(_cursorIndexOfId)) {
              _tmpId = null;
            } else {
              _tmpId = _cursor.getString(_cursorIndexOfId);
            }
            final String _tmpTitle;
            if (_cursor.isNull(_cursorIndexOfTitle)) {
              _tmpTitle = null;
            } else {
              _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            }
            final String _tmpClientName;
            if (_cursor.isNull(_cursorIndexOfClientName)) {
              _tmpClientName = null;
            } else {
              _tmpClientName = _cursor.getString(_cursorIndexOfClientName);
            }
            final String _tmpClientSmsName;
            if (_cursor.isNull(_cursorIndexOfClientSmsName)) {
              _tmpClientSmsName = null;
            } else {
              _tmpClientSmsName = _cursor.getString(_cursorIndexOfClientSmsName);
            }
            final String _tmpClientPhone;
            if (_cursor.isNull(_cursorIndexOfClientPhone)) {
              _tmpClientPhone = null;
            } else {
              _tmpClientPhone = _cursor.getString(_cursorIndexOfClientPhone);
            }
            final long _tmpDataOra;
            _tmpDataOra = _cursor.getLong(_cursorIndexOfDataOra);
            final String _tmpNote;
            if (_cursor.isNull(_cursorIndexOfNote)) {
              _tmpNote = null;
            } else {
              _tmpNote = _cursor.getString(_cursorIndexOfNote);
            }
            final int _tmpReminderMinutesBefore;
            _tmpReminderMinutesBefore = _cursor.getInt(_cursorIndexOfReminderMinutesBefore);
            final int _tmpTemplateId;
            _tmpTemplateId = _cursor.getInt(_cursorIndexOfTemplateId);
            final long _tmpLastModified;
            _tmpLastModified = _cursor.getLong(_cursorIndexOfLastModified);
            final boolean _tmpReminderSent;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfReminderSent);
            _tmpReminderSent = _tmp != 0;
            _result = new AppointmentEntity(_tmpId,_tmpTitle,_tmpClientName,_tmpClientSmsName,_tmpClientPhone,_tmpDataOra,_tmpNote,_tmpReminderMinutesBefore,_tmpTemplateId,_tmpLastModified,_tmpReminderSent);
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
  public Object getBetweenDates(final long start, final long end,
      final Continuation<? super List<AppointmentEntity>> $completion) {
    final String _sql = "SELECT * FROM appointments WHERE dataOra BETWEEN ? AND ? ORDER BY dataOra ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, start);
    _argIndex = 2;
    _statement.bindLong(_argIndex, end);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<AppointmentEntity>>() {
      @Override
      @NonNull
      public List<AppointmentEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfClientName = CursorUtil.getColumnIndexOrThrow(_cursor, "clientName");
          final int _cursorIndexOfClientSmsName = CursorUtil.getColumnIndexOrThrow(_cursor, "clientSmsName");
          final int _cursorIndexOfClientPhone = CursorUtil.getColumnIndexOrThrow(_cursor, "clientPhone");
          final int _cursorIndexOfDataOra = CursorUtil.getColumnIndexOrThrow(_cursor, "dataOra");
          final int _cursorIndexOfNote = CursorUtil.getColumnIndexOrThrow(_cursor, "note");
          final int _cursorIndexOfReminderMinutesBefore = CursorUtil.getColumnIndexOrThrow(_cursor, "reminderMinutesBefore");
          final int _cursorIndexOfTemplateId = CursorUtil.getColumnIndexOrThrow(_cursor, "templateId");
          final int _cursorIndexOfLastModified = CursorUtil.getColumnIndexOrThrow(_cursor, "lastModified");
          final int _cursorIndexOfReminderSent = CursorUtil.getColumnIndexOrThrow(_cursor, "reminderSent");
          final List<AppointmentEntity> _result = new ArrayList<AppointmentEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final AppointmentEntity _item;
            final String _tmpId;
            if (_cursor.isNull(_cursorIndexOfId)) {
              _tmpId = null;
            } else {
              _tmpId = _cursor.getString(_cursorIndexOfId);
            }
            final String _tmpTitle;
            if (_cursor.isNull(_cursorIndexOfTitle)) {
              _tmpTitle = null;
            } else {
              _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            }
            final String _tmpClientName;
            if (_cursor.isNull(_cursorIndexOfClientName)) {
              _tmpClientName = null;
            } else {
              _tmpClientName = _cursor.getString(_cursorIndexOfClientName);
            }
            final String _tmpClientSmsName;
            if (_cursor.isNull(_cursorIndexOfClientSmsName)) {
              _tmpClientSmsName = null;
            } else {
              _tmpClientSmsName = _cursor.getString(_cursorIndexOfClientSmsName);
            }
            final String _tmpClientPhone;
            if (_cursor.isNull(_cursorIndexOfClientPhone)) {
              _tmpClientPhone = null;
            } else {
              _tmpClientPhone = _cursor.getString(_cursorIndexOfClientPhone);
            }
            final long _tmpDataOra;
            _tmpDataOra = _cursor.getLong(_cursorIndexOfDataOra);
            final String _tmpNote;
            if (_cursor.isNull(_cursorIndexOfNote)) {
              _tmpNote = null;
            } else {
              _tmpNote = _cursor.getString(_cursorIndexOfNote);
            }
            final int _tmpReminderMinutesBefore;
            _tmpReminderMinutesBefore = _cursor.getInt(_cursorIndexOfReminderMinutesBefore);
            final int _tmpTemplateId;
            _tmpTemplateId = _cursor.getInt(_cursorIndexOfTemplateId);
            final long _tmpLastModified;
            _tmpLastModified = _cursor.getLong(_cursorIndexOfLastModified);
            final boolean _tmpReminderSent;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfReminderSent);
            _tmpReminderSent = _tmp != 0;
            _item = new AppointmentEntity(_tmpId,_tmpTitle,_tmpClientName,_tmpClientSmsName,_tmpClientPhone,_tmpDataOra,_tmpNote,_tmpReminderMinutesBefore,_tmpTemplateId,_tmpLastModified,_tmpReminderSent);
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

  @Override
  public Object getPendingReminders(final long now,
      final Continuation<? super List<AppointmentEntity>> $completion) {
    final String _sql = "SELECT * FROM appointments WHERE reminderSent = 0 AND dataOra > ? AND (dataOra - reminderMinutesBefore * 60000) <= ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, now);
    _argIndex = 2;
    _statement.bindLong(_argIndex, now);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<AppointmentEntity>>() {
      @Override
      @NonNull
      public List<AppointmentEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfClientName = CursorUtil.getColumnIndexOrThrow(_cursor, "clientName");
          final int _cursorIndexOfClientSmsName = CursorUtil.getColumnIndexOrThrow(_cursor, "clientSmsName");
          final int _cursorIndexOfClientPhone = CursorUtil.getColumnIndexOrThrow(_cursor, "clientPhone");
          final int _cursorIndexOfDataOra = CursorUtil.getColumnIndexOrThrow(_cursor, "dataOra");
          final int _cursorIndexOfNote = CursorUtil.getColumnIndexOrThrow(_cursor, "note");
          final int _cursorIndexOfReminderMinutesBefore = CursorUtil.getColumnIndexOrThrow(_cursor, "reminderMinutesBefore");
          final int _cursorIndexOfTemplateId = CursorUtil.getColumnIndexOrThrow(_cursor, "templateId");
          final int _cursorIndexOfLastModified = CursorUtil.getColumnIndexOrThrow(_cursor, "lastModified");
          final int _cursorIndexOfReminderSent = CursorUtil.getColumnIndexOrThrow(_cursor, "reminderSent");
          final List<AppointmentEntity> _result = new ArrayList<AppointmentEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final AppointmentEntity _item;
            final String _tmpId;
            if (_cursor.isNull(_cursorIndexOfId)) {
              _tmpId = null;
            } else {
              _tmpId = _cursor.getString(_cursorIndexOfId);
            }
            final String _tmpTitle;
            if (_cursor.isNull(_cursorIndexOfTitle)) {
              _tmpTitle = null;
            } else {
              _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            }
            final String _tmpClientName;
            if (_cursor.isNull(_cursorIndexOfClientName)) {
              _tmpClientName = null;
            } else {
              _tmpClientName = _cursor.getString(_cursorIndexOfClientName);
            }
            final String _tmpClientSmsName;
            if (_cursor.isNull(_cursorIndexOfClientSmsName)) {
              _tmpClientSmsName = null;
            } else {
              _tmpClientSmsName = _cursor.getString(_cursorIndexOfClientSmsName);
            }
            final String _tmpClientPhone;
            if (_cursor.isNull(_cursorIndexOfClientPhone)) {
              _tmpClientPhone = null;
            } else {
              _tmpClientPhone = _cursor.getString(_cursorIndexOfClientPhone);
            }
            final long _tmpDataOra;
            _tmpDataOra = _cursor.getLong(_cursorIndexOfDataOra);
            final String _tmpNote;
            if (_cursor.isNull(_cursorIndexOfNote)) {
              _tmpNote = null;
            } else {
              _tmpNote = _cursor.getString(_cursorIndexOfNote);
            }
            final int _tmpReminderMinutesBefore;
            _tmpReminderMinutesBefore = _cursor.getInt(_cursorIndexOfReminderMinutesBefore);
            final int _tmpTemplateId;
            _tmpTemplateId = _cursor.getInt(_cursorIndexOfTemplateId);
            final long _tmpLastModified;
            _tmpLastModified = _cursor.getLong(_cursorIndexOfLastModified);
            final boolean _tmpReminderSent;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfReminderSent);
            _tmpReminderSent = _tmp != 0;
            _item = new AppointmentEntity(_tmpId,_tmpTitle,_tmpClientName,_tmpClientSmsName,_tmpClientPhone,_tmpDataOra,_tmpNote,_tmpReminderMinutesBefore,_tmpTemplateId,_tmpLastModified,_tmpReminderSent);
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

  @Override
  public Object search(final String query,
      final Continuation<? super List<AppointmentEntity>> $completion) {
    final String _sql = "SELECT * FROM appointments WHERE title LIKE '%' || ? || '%' OR clientName LIKE '%' || ? || '%' ORDER BY dataOra ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    if (query == null) {
      _statement.bindNull(_argIndex);
    } else {
      _statement.bindString(_argIndex, query);
    }
    _argIndex = 2;
    if (query == null) {
      _statement.bindNull(_argIndex);
    } else {
      _statement.bindString(_argIndex, query);
    }
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<AppointmentEntity>>() {
      @Override
      @NonNull
      public List<AppointmentEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfClientName = CursorUtil.getColumnIndexOrThrow(_cursor, "clientName");
          final int _cursorIndexOfClientSmsName = CursorUtil.getColumnIndexOrThrow(_cursor, "clientSmsName");
          final int _cursorIndexOfClientPhone = CursorUtil.getColumnIndexOrThrow(_cursor, "clientPhone");
          final int _cursorIndexOfDataOra = CursorUtil.getColumnIndexOrThrow(_cursor, "dataOra");
          final int _cursorIndexOfNote = CursorUtil.getColumnIndexOrThrow(_cursor, "note");
          final int _cursorIndexOfReminderMinutesBefore = CursorUtil.getColumnIndexOrThrow(_cursor, "reminderMinutesBefore");
          final int _cursorIndexOfTemplateId = CursorUtil.getColumnIndexOrThrow(_cursor, "templateId");
          final int _cursorIndexOfLastModified = CursorUtil.getColumnIndexOrThrow(_cursor, "lastModified");
          final int _cursorIndexOfReminderSent = CursorUtil.getColumnIndexOrThrow(_cursor, "reminderSent");
          final List<AppointmentEntity> _result = new ArrayList<AppointmentEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final AppointmentEntity _item;
            final String _tmpId;
            if (_cursor.isNull(_cursorIndexOfId)) {
              _tmpId = null;
            } else {
              _tmpId = _cursor.getString(_cursorIndexOfId);
            }
            final String _tmpTitle;
            if (_cursor.isNull(_cursorIndexOfTitle)) {
              _tmpTitle = null;
            } else {
              _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            }
            final String _tmpClientName;
            if (_cursor.isNull(_cursorIndexOfClientName)) {
              _tmpClientName = null;
            } else {
              _tmpClientName = _cursor.getString(_cursorIndexOfClientName);
            }
            final String _tmpClientSmsName;
            if (_cursor.isNull(_cursorIndexOfClientSmsName)) {
              _tmpClientSmsName = null;
            } else {
              _tmpClientSmsName = _cursor.getString(_cursorIndexOfClientSmsName);
            }
            final String _tmpClientPhone;
            if (_cursor.isNull(_cursorIndexOfClientPhone)) {
              _tmpClientPhone = null;
            } else {
              _tmpClientPhone = _cursor.getString(_cursorIndexOfClientPhone);
            }
            final long _tmpDataOra;
            _tmpDataOra = _cursor.getLong(_cursorIndexOfDataOra);
            final String _tmpNote;
            if (_cursor.isNull(_cursorIndexOfNote)) {
              _tmpNote = null;
            } else {
              _tmpNote = _cursor.getString(_cursorIndexOfNote);
            }
            final int _tmpReminderMinutesBefore;
            _tmpReminderMinutesBefore = _cursor.getInt(_cursorIndexOfReminderMinutesBefore);
            final int _tmpTemplateId;
            _tmpTemplateId = _cursor.getInt(_cursorIndexOfTemplateId);
            final long _tmpLastModified;
            _tmpLastModified = _cursor.getLong(_cursorIndexOfLastModified);
            final boolean _tmpReminderSent;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfReminderSent);
            _tmpReminderSent = _tmp != 0;
            _item = new AppointmentEntity(_tmpId,_tmpTitle,_tmpClientName,_tmpClientSmsName,_tmpClientPhone,_tmpDataOra,_tmpNote,_tmpReminderMinutesBefore,_tmpTemplateId,_tmpLastModified,_tmpReminderSent);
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

package com.lifelink.app.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Transaction;

import com.lifelink.app.model.BloodRequest;

import java.util.List;

@Dao
public interface RequestDao {

    @Query("SELECT * FROM requests WHERE status IN ('open', 'Open') ORDER BY createdAt DESC")
    LiveData<List<BloodRequest>> open();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<BloodRequest> requests);

    @Query("DELETE FROM requests")
    void clear();

    @Transaction
    default void replaceAll(List<BloodRequest> requests) {
        clear();
        insertAll(requests);
    }
}

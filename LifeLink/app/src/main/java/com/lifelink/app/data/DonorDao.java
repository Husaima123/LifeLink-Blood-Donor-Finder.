package com.lifelink.app.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Transaction;

import com.lifelink.app.model.Donor;

import java.util.List;

@Dao
public interface DonorDao {

    /** Empty string = "any". Longest-ago donors first (most likely eligible). */
    @Query("SELECT * FROM donors " +
           "WHERE (:group = '' OR bloodGroup = :group) " +
           "AND (:city = '' OR cityLower = :city) " +
           "AND available = 1 " +
           "ORDER BY lastDonation ASC")
    LiveData<List<Donor>> search(String group, String city);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<Donor> donors);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(Donor donor);

    @Query("UPDATE donors SET available = :available WHERE id = :id")
    void updateAvailability(String id, boolean available);

    @Query("DELETE FROM donors")
    void clear();

    @Transaction
    default void replaceAll(List<Donor> donors) {
        clear();
        insertAll(donors);
    }
}

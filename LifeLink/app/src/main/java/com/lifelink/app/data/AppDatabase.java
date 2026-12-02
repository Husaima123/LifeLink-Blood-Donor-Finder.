package com.lifelink.app.data;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import com.lifelink.app.model.BloodRequest;
import com.lifelink.app.model.Donor;

@Database(entities = {Donor.class, BloodRequest.class}, version = 2, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {

    public abstract DonorDao donorDao();
    public abstract RequestDao requestDao();

    private static volatile AppDatabase INSTANCE;

    public static AppDatabase get(Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(context.getApplicationContext(),
                                    AppDatabase.class, "lifelink.db")
                            .fallbackToDestructiveMigration() // it's only a cache
                            .build();
                }
            }
        }
        return INSTANCE;
    }
}

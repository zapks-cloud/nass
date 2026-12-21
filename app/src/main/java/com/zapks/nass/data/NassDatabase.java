package com.zapks.nass.data;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

@Database(entities = {ScanRecord.class}, version = 1, exportSchema = false)
public abstract class NassDatabase extends RoomDatabase {

    private static NassDatabase instance;

    public abstract ScanDao scans();

    public static synchronized NassDatabase get(Context context) {
        if (instance == null) {
            instance = Room.databaseBuilder(context.getApplicationContext(),
                    NassDatabase.class, "nass.db").build();
        }
        return instance;
    }
}

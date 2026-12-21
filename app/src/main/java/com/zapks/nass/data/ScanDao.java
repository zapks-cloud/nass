package com.zapks.nass.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface ScanDao {

    @Insert
    long insert(ScanRecord record);

    @Query("SELECT * FROM scans ORDER BY createdAt DESC")
    List<ScanRecord> all();

    @Query("SELECT * FROM scans WHERE text LIKE '%' || :query || '%' ORDER BY createdAt DESC")
    List<ScanRecord> search(String query);

    @Query("DELETE FROM scans WHERE id = :id")
    void delete(long id);

    @Query("SELECT COUNT(*) FROM scans")
    int count();

    @Query("SELECT COALESCE(SUM(words), 0) FROM scans")
    int totalWords();
}

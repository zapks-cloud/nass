package com.zapks.nass.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** One extraction in the local history. */
@Entity(tableName = "scans")
public class ScanRecord {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public long createdAt;

    public String text;

    public int words;

    public String language;

    public ScanRecord(long createdAt, String text, int words, String language) {
        this.createdAt = createdAt;
        this.text = text;
        this.words = words;
        this.language = language;
    }
}

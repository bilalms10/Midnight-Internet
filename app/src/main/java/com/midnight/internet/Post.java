package com.midnight.internet;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "posts")
public class Post {
    @PrimaryKey
    @NonNull
    public String id;
    public String roomId;
    public String text;
    public long createdAt;
    public long expiresAt;

    public Post(@NonNull String id, String roomId, String text, long createdAt, long expiresAt) {
        this.id = id;
        this.roomId = roomId;
        this.text = text;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
    }
}

package com.midnight.internet;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface PostDao {
    @Query("SELECT * FROM posts ORDER BY createdAt DESC")
    List<Post> getAll();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(Post post);

    @Query("DELETE FROM posts WHERE expiresAt <= :now")
    void deleteExpired(long now);

    @Query("SELECT COUNT(*) FROM posts WHERE roomId = :roomId")
    int countByRoom(String roomId);
}

package com.raphael.assistant.data.local

import android.content.Context
import androidx.room.*
import com.raphael.assistant.data.model.TaskStatus
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val details: String = "",
    val status: String = TaskStatus.TODO.name,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "activity")
data class ActivityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: String,
    val title: String,
    val detail: String = "",
    val time: Long = System.currentTimeMillis()
)

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey val id: String,
    val role: String,
    val content: String,
    val timestamp: Long,
    val isError: Boolean = false
)

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY CASE status WHEN 'IN_PROGRESS' THEN 0 WHEN 'TODO' THEN 1 ELSE 2 END, updatedAt DESC")
    fun observeAll(): Flow<List<TaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(task: TaskEntity): Long

    @Query("UPDATE tasks SET status = :status, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String, updatedAt: Long = System.currentTimeMillis())

    @Delete
    suspend fun delete(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE status = 'DONE'")
    suspend fun clearDone()
}

@Dao
interface ActivityDao {
    @Query("SELECT * FROM activity ORDER BY time DESC LIMIT 200")
    fun observeRecent(): Flow<List<ActivityEntity>>

    @Insert
    suspend fun insert(event: ActivityEntity)

    @Query("DELETE FROM activity")
    suspend fun clear()
}

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages ORDER BY timestamp ASC")
    fun observeAll(): Flow<List<MessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(message: MessageEntity)

    @Query("DELETE FROM messages")
    suspend fun clear()
}

@Database(
    entities = [TaskEntity::class, ActivityEntity::class, MessageEntity::class],
    version = 1,
    exportSchema = false
)
abstract class RaphaelDatabase : RoomDatabase() {
    abstract fun tasks(): TaskDao
    abstract fun activity(): ActivityDao
    abstract fun messages(): MessageDao

    companion object {
        @Volatile private var INSTANCE: RaphaelDatabase? = null

        fun get(context: Context): RaphaelDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(
                context.applicationContext,
                RaphaelDatabase::class.java,
                "raphael.db"
            ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
        }
    }
}

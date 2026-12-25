package com.example.data.db

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.KeystoreMetadataEntity
import com.example.data.ProjectEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
    @Query("SELECT * FROM recent_projects ORDER BY lastOpenedAt DESC")
    fun observeAll(): Flow<List<ProjectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(project: ProjectEntity)

    @Query("DELETE FROM recent_projects WHERE path = :path")
    suspend fun deleteByPath(path: String)

    @Query("DELETE FROM recent_projects")
    suspend fun clearAll()
}

@Dao
interface KeystoreDao {
    @Query("SELECT * FROM keystores ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<KeystoreMetadataEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: KeystoreMetadataEntity)

    @Query("DELETE FROM keystores WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Database(
    entities = [ProjectEntity::class, KeystoreMetadataEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun keystoreDao(): KeystoreDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "code_studio.db",
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also { instance = it }
            }
        }
    }
}

class LocalMetadataRepository(private val db: AppDatabase) {
    val recentProjects: Flow<List<ProjectEntity>> = db.projectDao().observeAll()
    val savedKeystores: Flow<List<KeystoreMetadataEntity>> = db.keystoreDao().observeAll()

    suspend fun recordProject(project: ProjectEntity) = db.projectDao().upsert(project)
    suspend fun removeProject(path: String) = db.projectDao().deleteByPath(path)
    suspend fun clearRecentProjects() = db.projectDao().clearAll()

    suspend fun saveKeystoreMetadata(entry: KeystoreMetadataEntity) = db.keystoreDao().upsert(entry)
    suspend fun deleteKeystoreMetadata(id: String) = db.keystoreDao().deleteById(id)
}

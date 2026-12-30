package com.matrice.data.local

import android.content.Context
import androidx.room3.Database
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.AndroidSQLiteDriver

@Entity(tableName = "history", indices = [Index("content", "source", unique = true)])
data class HistoryEntity(
    val content: String,
    /** The name of a `HistorySource`. */
    val source: String,
    val createdAt: Long,
    /** A `QrStyleConfig` as JSON. */
    val style: String?,
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
)

@Entity(tableName = "templates", indices = [Index("name", unique = true)])
data class TemplateEntity(
    val name: String,
    /** A `QrStyleConfig` as JSON. */
    val style: String,
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
)

// The schema isn't exported: the app is only built on CI, which has no place to keep the file
@Database(entities = [HistoryEntity::class, TemplateEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun qrDao(): QrDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder<AppDatabase>(context, "matrice.db")
                .setDriver(AndroidSQLiteDriver())
                .build()
    }
}

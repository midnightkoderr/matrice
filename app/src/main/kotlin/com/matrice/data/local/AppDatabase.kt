package com.matrice.data.local

import android.content.Context
import androidx.room3.ColumnInfo
import androidx.room3.Database
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.async.executeSQL
import androidx.sqlite.driver.AndroidSQLiteDriver

@Entity(tableName = "history", indices = [Index("content", "source", "symbology", unique = true)])
data class HistoryEntity(
    val content: String,
    /** The name of a `HistorySource`. */
    val source: String,
    val createdAt: Long,
    /** A `QrStyleConfig` as JSON. */
    val style: String?,
    /** The name of a `Symbology`. */
    @ColumnInfo(defaultValue = "QR") val symbology: String,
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
@Database(entities = [HistoryEntity::class, TemplateEntity::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun qrDao(): QrDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder<AppDatabase>(context, "matrice.db")
                .setDriver(AndroidSQLiteDriver())
                .addMigrations(AddSymbology)
                .build()
    }
}

/** Version 2 adds barcodes: the history remembers the kind of each code. */
private object AddSymbology : Migration(1, 2) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.executeSQL("ALTER TABLE history ADD COLUMN symbology TEXT NOT NULL DEFAULT 'QR'")
        connection.executeSQL("DROP INDEX IF EXISTS index_history_content_source")
        connection.executeSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS index_history_content_source_symbology " +
                "ON history (content, source, symbology)",
        )
    }
}

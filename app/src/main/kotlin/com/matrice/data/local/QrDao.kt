package com.matrice.data.local

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface QrDao {
    @Query("SELECT * FROM history ORDER BY createdAt DESC, id DESC")
    fun history(): Flow<List<HistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putHistory(item: HistoryEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addMissingHistory(items: List<HistoryEntity>)

    @Query("DELETE FROM history WHERE id = :id")
    suspend fun deleteHistory(id: Long)

    @Query("DELETE FROM history")
    suspend fun clearHistory()

    @Query("SELECT * FROM templates ORDER BY name COLLATE NOCASE")
    fun templates(): Flow<List<TemplateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putTemplate(template: TemplateEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addMissingTemplates(templates: List<TemplateEntity>)

    @Query("DELETE FROM templates WHERE id = :id")
    suspend fun deleteTemplate(id: Long)
}

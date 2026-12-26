package ru.iching.book.data

import android.content.Context
import androidx.room.*
import androidx.room.Room
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Entity(tableName = "casts")
data class CastEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val timestamp: Long, val question: String, val throwValues: String, val originalNumber: Int, val changingLines: String, val changedNumber: Int)

@Dao interface CastDao {
    @Query("SELECT * FROM casts ORDER BY timestamp DESC") fun observeAll(): Flow<List<CastEntity>>
    @Insert suspend fun insert(item: CastEntity)
    @Query("DELETE FROM casts WHERE id = :id") suspend fun delete(id: Long)
    @Query("DELETE FROM casts") suspend fun clear()
}

@Database(entities = [CastEntity::class], version = 1, exportSchema = true)
abstract class IChingDb : RoomDatabase() {
    abstract fun castDao(): CastDao
    companion object { fun create(context: Context) = Room.databaseBuilder(context, IChingDb::class.java, "iching-history.db").build() }
}

private val Context.settingsStore by preferencesDataStore(name = "iching_settings")
class SettingsRepository(private val context: Context) {
    private val favorites = stringSetPreferencesKey("favorites")
    private val bronze = booleanPreferencesKey("bronze_theme")
    val favoriteIds: Flow<Set<String>> = context.settingsStore.data.map { it[favorites] ?: emptySet() }
    val bronzeTheme: Flow<Boolean> = context.settingsStore.data.map { it[bronze] ?: true }
    suspend fun toggleFavorite(number: Int) { context.settingsStore.edit { p -> val s = (p[favorites] ?: emptySet()).toMutableSet(); if (!s.add(number.toString())) s.remove(number.toString()); p[favorites] = s } }
    suspend fun setBronze(value: Boolean) { context.settingsStore.edit { it[bronze] = value } }
}

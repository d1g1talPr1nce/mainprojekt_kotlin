package cz.utb.qrguard.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import cz.utb.qrguard.model.ScanResult
import kotlinx.coroutines.flow.Flow

// Přístup k tabulce s historií kontrol.
@Dao
interface ScanHistoryDao {

    // Nejnovější kontrola je první. Flow sám ohlásí změnu po uložení i smazání.
    @Query("SELECT * FROM scan_history ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<ScanResult>>

    @Insert
    suspend fun insert(result: ScanResult)

    @Query("DELETE FROM scan_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM scan_history")
    suspend fun deleteAll()
}

package cz.utb.qrguard.data

import cz.utb.qrguard.model.ScanResult
import kotlinx.coroutines.flow.Flow

// Jediná cesta ke historii kontrol. ViewModel pracuje jen s tímto rozhraním,
// takže o Room nic neví a jde v testech nahradit.
interface HistoryRepository {

    fun observeAll(): Flow<List<ScanResult>>

    suspend fun save(result: ScanResult)

    suspend fun delete(id: Long)

    suspend fun deleteAll()
}

// Uložení do Room databáze.
class RoomHistoryRepository(private val dao: ScanHistoryDao) : HistoryRepository {

    override fun observeAll(): Flow<List<ScanResult>> = dao.observeAll()

    // id si doplní Room, proto ho před uložením vynulujeme.
    override suspend fun save(result: ScanResult) = dao.insert(result.copy(id = 0))

    override suspend fun delete(id: Long) = dao.deleteById(id)

    override suspend fun deleteAll() = dao.deleteAll()
}

package cz.utb.qrguard.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import cz.utb.qrguard.model.ScanResult
import cz.utb.qrguard.model.WarningType

// Room umí uložit jen jednoduché typy, seznam upozornění proto převedeme na text.
class WarningsConverter {

    @TypeConverter
    fun fromWarnings(warnings: List<WarningType>): String =
        warnings.joinToString(",") { it.name }

    // Neznámou hodnotu (např. po přejmenování upozornění v nové verzi) přeskočíme.
    // Jinak by valueOf() vyhodil výjimku a aplikace by při načtení historie spadla.
    @TypeConverter
    fun toWarnings(value: String): List<WarningType> =
        value.split(",")
            .filter { it.isNotBlank() }
            .mapNotNull { name -> WarningType.entries.firstOrNull { it.name == name } }
}

@Database(entities = [ScanResult::class], version = 1, exportSchema = false)
@TypeConverters(WarningsConverter::class)
abstract class QRGuardDatabase : RoomDatabase() {

    abstract fun scanHistoryDao(): ScanHistoryDao

    companion object {
        @Volatile
        private var instance: QRGuardDatabase? = null

        // Databáze je jedna na celou aplikaci, aby se neotevírala znovu při každé změně obrazovky.
        fun getInstance(context: Context): QRGuardDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    QRGuardDatabase::class.java,
                    "qrguard.db"
                ).build().also { instance = it }
            }
    }
}

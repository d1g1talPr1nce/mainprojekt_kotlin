package cz.utb.qrguard.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class WarningType(val label: String) {
    INSECURE_HTTP("Nezabezpečené připojení (http://)"),
    IP_ADDRESS("Odkaz obsahuje IP adresu místo domény."),
    URL_SHORTENER("Použit známy zkracovač odkazů.")
}

// Zároveň slouží jako tabulka v Room databázi – projekt je malý,
// takže zvlášť entitu a zvlášť model nepotřebujeme.
@Entity(tableName = "scan_history")
data class ScanResult(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullUrl : String,
    val domain : String,
    val warnings: List<WarningType>,
    val timestamp: Long = System.currentTimeMillis()
    )

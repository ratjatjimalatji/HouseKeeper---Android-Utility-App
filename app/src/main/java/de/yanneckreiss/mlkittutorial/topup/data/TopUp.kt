package de.yanneckreiss.mlkittutorial.topup.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A prepaid electricity purchase (spec "Log a top-up", progress 2.9): units added to the meter,
 * and what they cost if the user entered it. Stored as an event, never as a meter reading.
 */
@Entity(tableName = "top_ups")
data class TopUp(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    /** Epoch millis when it was logged. */
    @ColumnInfo(name = "timestamp") val timestamp: Long,
    /** ISO date (yyyy-MM-dd) in the device's zone, like `Entry.date`. */
    @ColumnInfo(name = "date") val date: String,
    @ColumnInfo(name = "units_kwh") val unitsKwh: Double,
    /** Rand paid; null when not entered. */
    @ColumnInfo(name = "amount_rand") val amountRand: Double? = null,
)

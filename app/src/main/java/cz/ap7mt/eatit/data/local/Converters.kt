package cz.ap7mt.eatit.data.local

import androidx.room.TypeConverter
import java.time.Instant
import java.time.LocalDate

/**
 * SQLite stores only numbers, text and blobs. These functions tell Room how to
 * store java.time types. Enums need no converter: Room stores their name as text.
 */
class Converters {

    @TypeConverter
    fun localDateToEpochDay(date: LocalDate?): Long? = date?.toEpochDay()

    @TypeConverter
    fun epochDayToLocalDate(epochDay: Long?): LocalDate? = epochDay?.let(LocalDate::ofEpochDay)

    @TypeConverter
    fun instantToEpochMilli(instant: Instant?): Long? = instant?.toEpochMilli()

    @TypeConverter
    fun epochMilliToInstant(epochMilli: Long?): Instant? = epochMilli?.let(Instant::ofEpochMilli)
}

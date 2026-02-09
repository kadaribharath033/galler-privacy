package com.example.privacygallary.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface CalendarDao {
    @Query("SELECT * FROM calendar_events")
    fun getAllEvents(): Flow<List<CalendarEvent>>

    @Query("SELECT * FROM calendar_events WHERE date = :date")
    fun getEventsForDate(date: LocalDate): Flow<List<CalendarEvent>>
    
    @Query("SELECT * FROM calendar_events WHERE date >= :startDate AND date <= :endDate")
    fun getEventsForMonth(startDate: LocalDate, endDate: LocalDate): Flow<List<CalendarEvent>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: CalendarEvent)

    @Delete
    suspend fun deleteEvent(event: CalendarEvent)
}

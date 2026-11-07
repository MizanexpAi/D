package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CoraminDao {

    // --- PDF BOOKS ---
    @Query("SELECT * FROM pdf_books ORDER BY lastReadTimestamp DESC")
    fun observeAllBooks(): Flow<List<PdfBookEntity>>

    @Query("SELECT COUNT(*) FROM pdf_books")
    suspend fun countBooks(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBook(book: PdfBookEntity): Long

    @Update
    suspend fun updateBook(book: PdfBookEntity)

    @Query("DELETE FROM pdf_books WHERE id = :bookId")
    suspend fun deleteBook(bookId: Long)

    // --- 20-DAY HABITS ---
    @Query("SELECT * FROM habits_20d ORDER BY id ASC")
    fun observeAllHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits_20d")
    suspend fun getAllHabitsOnce(): List<HabitEntity>

    @Query("SELECT COUNT(*) FROM habits_20d")
    suspend fun countHabits(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabit(habit: HabitEntity): Long

    @Update
    suspend fun updateHabit(habit: HabitEntity)

    @Query("DELETE FROM habits_20d WHERE id = :habitId")
    suspend fun deleteHabit(habitId: Long)

    // --- GOAL MICRO-TASKS ---
    @Query("SELECT * FROM micro_tasks ORDER BY id ASC")
    fun observeMicroTasks(): Flow<List<MicroTaskEntity>>

    @Query("SELECT COUNT(*) FROM micro_tasks")
    suspend fun countMicroTasks(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMicroTask(task: MicroTaskEntity): Long

    @Update
    suspend fun updateMicroTask(task: MicroTaskEntity)

    @Query("DELETE FROM micro_tasks WHERE id = :taskId")
    suspend fun deleteMicroTask(taskId: Long)

    // --- DAILY PROOF LOGS ---
    @Query("SELECT * FROM proof_logs ORDER BY timestamp DESC")
    fun observeProofLogs(): Flow<List<ProofLogEntity>>

    @Query("SELECT COUNT(*) FROM proof_logs")
    suspend fun countProofLogs(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProofLog(log: ProofLogEntity): Long

    // --- FOCUS VIOLATIONS ---
    @Query("SELECT * FROM focus_violations ORDER BY timestamp DESC")
    fun observeViolations(): Flow<List<ViolationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertViolation(violation: ViolationEntity): Long

    @Query("DELETE FROM focus_violations")
    suspend fun clearViolations()

    // --- WEEKLY STUDY DURATION & FOCUS VIOLATION TELEMETRY ---
    @Query("SELECT * FROM daily_study_telemetry ORDER BY epochDay ASC LIMIT 7")
    fun observeWeeklyTelemetry(): Flow<List<DailyTelemetryEntity>>

    @Query("SELECT * FROM daily_study_telemetry WHERE epochDay = :epochDay LIMIT 1")
    suspend fun getTelemetryForDay(epochDay: Long): DailyTelemetryEntity?

    @Query("SELECT COUNT(*) FROM daily_study_telemetry")
    suspend fun countTelemetryDays(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTelemetryDay(entity: DailyTelemetryEntity)
}

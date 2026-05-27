package com.example.nutriSee.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FoodLogDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(foodLog: FoodLog)

    // ─── FLOW (Reactive) ─────────────────────────────────────────────────────

    @Query("""
        SELECT * FROM food_log 
        WHERE userId = :userId 
        AND tanggal BETWEEN :startOfDay AND :endOfDay 
        ORDER BY tanggal DESC
    """)
    fun getByTanggal(userId: Int, startOfDay: Long, endOfDay: Long): Flow<List<FoodLog>>

    @Query("SELECT * FROM food_log WHERE userId = :userId ORDER BY tanggal DESC")
    fun getAll(userId: Int): Flow<List<FoodLog>>

    // ─── SUSPEND (One-time query) ─────────────────────────────────────────────

    @Query("""
        SELECT * FROM food_log
        WHERE userId = :userId
        AND tanggal >= :startOfDay
        ORDER BY tanggal DESC
    """)
    suspend fun getTodayLogs(userId: Int, startOfDay: Long): List<FoodLog>

    /** Dipakai DiaryViewModel — sama seperti getByTanggal tapi suspend */
    @Query("""
        SELECT * FROM food_log
        WHERE userId = :userId
        AND tanggal >= :startMs
        AND tanggal <= :endMs
        ORDER BY tanggal DESC
    """)
    suspend fun getByUserAndDateRange(userId: Int, startMs: Long, endMs: Long): List<FoodLog>

    // ─── AGGREGASI HARIAN ────────────────────────────────────────────────────

    @Query("""
        SELECT COALESCE(SUM(kalori), 0) FROM food_log
        WHERE userId = :userId
        AND tanggal >= :startOfDay
    """)
    suspend fun getTodayCalories(userId: Int, startOfDay: Long): Float

    @Query("""
        SELECT COALESCE(SUM(karbo), 0) FROM food_log
        WHERE userId = :userId AND tanggal >= :startOfDay
    """)
    suspend fun getTodayCarbs(userId: Int, startOfDay: Long): Float

    @Query("""
        SELECT COALESCE(SUM(protein), 0) FROM food_log
        WHERE userId = :userId AND tanggal >= :startOfDay
    """)
    suspend fun getTodayProtein(userId: Int, startOfDay: Long): Float

    @Query("""
        SELECT COALESCE(SUM(lemak), 0) FROM food_log
        WHERE userId = :userId AND tanggal >= :startOfDay
    """)
    suspend fun getTodayFat(userId: Int, startOfDay: Long): Float

    // ─── WEEKLY CHART ────────────────────────────────────────────────────────

    @Query("""
        SELECT COALESCE(SUM(kalori), 0) FROM food_log
        WHERE userId = :userId
        AND tanggal >= :startMs
        AND tanggal < :endMs
    """)
    suspend fun getCaloriesInRange(userId: Int, startMs: Long, endMs: Long): Float

    @Query("""
        SELECT COALESCE(SUM(karbo), 0) FROM food_log
        WHERE userId = :userId
        AND tanggal >= :startMs
        AND tanggal < :endMs
    """)
    suspend fun getCarbsInRange(userId: Int, startMs: Long, endMs: Long): Float

    @Query("""
        SELECT COALESCE(SUM(protein), 0) FROM food_log
        WHERE userId = :userId
        AND tanggal >= :startMs
        AND tanggal < :endMs
    """)
    suspend fun getProteinInRange(userId: Int, startMs: Long, endMs: Long): Float

    @Query("""
        SELECT COALESCE(SUM(lemak), 0) FROM food_log
        WHERE userId = :userId
        AND tanggal >= :startMs
        AND tanggal < :endMs
    """)
    suspend fun getFatInRange(userId: Int, startMs: Long, endMs: Long): Float

    // ─── DELETE ──────────────────────────────────────────────────────────────

    @Query("DELETE FROM food_log WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM food_log WHERE userId = :userId")
    suspend fun clearAll(userId: Int)

    /** Nama lama — tetap ada supaya kode lain tidak break */
    @Query("DELETE FROM food_log WHERE userId = :userId AND tanggal BETWEEN :startOfDay AND :endOfDay")
    suspend fun deleteByDateRange(userId: Int, startOfDay: Long, endOfDay: Long)

    /** Alias yang dipanggil DiaryViewModel */
    @Query("DELETE FROM food_log WHERE userId = :userId AND tanggal BETWEEN :startMs AND :endMs")
    suspend fun deleteByUserAndDateRange(userId: Int, startMs: Long, endMs: Long)
}
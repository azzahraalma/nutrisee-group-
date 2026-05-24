package com.example.nutriSee.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ActivityLogDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(log: ActivityLog)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(logs: List<ActivityLog>)

    // ─── FLOW (Reactive) ─────────────────────────────────────────────────────

    @Query("""
        SELECT * FROM activity_logs 
        WHERE userId = :userId AND tanggal = :tanggal 
        ORDER BY waktuMulai DESC
    """)
    fun getByTanggal(userId: Int, tanggal: String): Flow<List<ActivityLog>>

    // ─── SUSPEND (One-time query) ─────────────────────────────────────────────

    /** Dipakai DiaryViewModel */
    @Query("""
        SELECT * FROM activity_logs
        WHERE userId = :userId AND tanggal = :tanggal
        ORDER BY waktuMulai DESC
    """)
    suspend fun getByUserAndDate(userId: Int, tanggal: String): List<ActivityLog>

    /** Untuk aggregasi kalori terbakar hari ini (Home/Dashboard) */
    @Query("""
        SELECT COALESCE(SUM(kaloriTerbakar), 0) FROM activity_logs
        WHERE userId = :userId AND tanggal = :tanggal
    """)
    suspend fun getTotalKaloriByDate(userId: Int, tanggal: String): Double

    @Query("""
        SELECT COUNT(*) FROM activity_logs 
        WHERE userId = :userId AND waktuMulai = :waktuMulai AND waktuSelesai = :waktuSelesai
    """)
    suspend fun countByTimeRange(userId: Int, waktuMulai: Long, waktuSelesai: Long): Int

    // ─── DELETE ──────────────────────────────────────────────────────────────

    /** Nama lama — tetap ada */
    @Query("DELETE FROM activity_logs WHERE userId = :userId AND tanggal = :tanggal")
    suspend fun deleteByTanggal(userId: Int, tanggal: String)

    /** Alias yang dipanggil DiaryViewModel */
    @Query("DELETE FROM activity_logs WHERE userId = :userId AND tanggal = :tanggal")
    suspend fun deleteByUserAndDate(userId: Int, tanggal: String)
}
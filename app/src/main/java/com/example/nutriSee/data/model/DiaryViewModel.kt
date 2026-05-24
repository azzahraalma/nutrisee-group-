package com.example.nutriSee.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.nutriSee.FirebaseManager
import com.example.nutriSee.data.AppDatabase
import com.example.nutriSee.data.model.DiaryItem
import com.example.nutriSee.data.model.toDiaryItem
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class DiaryViewModel(application: Application) : AndroidViewModel(application) {

    private val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val db  = AppDatabase.getInstance(application)

    private val userId: Int
        get() {
            val prefs = getApplication<Application>()
                .getSharedPreferences("user_prefs", android.content.Context.MODE_PRIVATE)
            return prefs.getInt("USER_ID", 1)
        }

    // uid Firebase dari current user
    private val uid: String
        get() = FirebaseManager.auth.currentUser?.uid ?: ""

    // ── State ─────────────────────────────────────────────────────────────────
    private val _selectedDate = MutableLiveData(getTodayString())
    val selectedDate: LiveData<String> = _selectedDate

    private val _diaryItems = MutableLiveData<List<DiaryItem>>(emptyList())
    val diaryItems: LiveData<List<DiaryItem>> = _diaryItems

    private val _kaloriDikonsumsi = MutableLiveData(0)
    val kaloriDikonsumsi: LiveData<Int> = _kaloriDikonsumsi

    private val _kaloriDibakar = MutableLiveData(0)
    val kaloriDibakar: LiveData<Int> = _kaloriDibakar

    private val _netKalori = MutableLiveData(0)
    val netKalori: LiveData<Int> = _netKalori

    private val _isLoading = MutableLiveData(false)
    val isLoading: LiveData<Boolean> = _isLoading

    init {
        selectDate(getTodayString())
    }

    // ── Public ────────────────────────────────────────────────────────────────
    fun getTodayString(): String = sdf.format(Date())

    fun selectDate(tanggal: String) {
        _selectedDate.value = tanggal
        loadLogs(tanggal)
    }

    fun deleteAllForDate(tanggal: String) {
        viewModelScope.launch {
            // Hapus aktivitas dari Room
            db.activityLogDao().deleteByUserAndDate(userId, tanggal)

            // Hapus food logs dari Firebase
            val currentUid = uid
            if (currentUid.isNotEmpty()) {
                try {
                    val (start, end) = dateStringToRange(tanggal)
                    val snapshot = FirebaseManager.db
                        .collection("users").document(currentUid)
                        .collection("foodLogs")
                        .whereGreaterThanOrEqualTo("tanggal", start)
                        .whereLessThanOrEqualTo("tanggal", end)
                        .get()
                        .await()

                    for (doc in snapshot.documents) {
                        doc.reference.delete().await()
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }

            loadLogs(tanggal)
        }
    }

    // ── Private ───────────────────────────────────────────────────────────────
    private fun loadLogs(tanggal: String) {
        _isLoading.value = true
        viewModelScope.launch {
            try {
                val (start, end) = dateStringToRange(tanggal)

                // ── Makanan dari Firebase ──────────────────────────────────
                val foodItems = mutableListOf<DiaryItem.Makanan>()
                val currentUid = uid
                if (currentUid.isNotEmpty()) {
                    try {
                        val snapshot = FirebaseManager.db
                            .collection("users").document(currentUid)
                            .collection("foodLogs")
                            .whereGreaterThanOrEqualTo("tanggal", start)
                            .whereLessThanOrEqualTo("tanggal", end)
                            .get()
                            .await()

                        for (doc in snapshot.documents) {
                            val d = doc.data ?: continue
                            foodItems.add(
                                DiaryItem.Makanan(
                                    id       = doc.id.hashCode().toLong(),
                                    nama     = d["nama"] as? String ?: "",
                                    kategori = d["kategori"] as? String ?: "",
                                    kalori   = (d["kalori"] as? Number)?.toDouble() ?: 0.0,
                                    porsi    = (d["porsi"] as? Number)?.toInt() ?: 1,
                                    waktuMs  = (d["tanggal"] as? Number)?.toLong() ?: start
                                )
                            )
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }

                // ── Aktivitas dari Room DB ─────────────────────────────────
                val activityLogs  = db.activityLogDao().getByUserAndDate(userId, tanggal)
                val activityItems = activityLogs.map { it.toDiaryItem() }

                // ── Gabung & sort ──────────────────────────────────────────
                val all = (foodItems + activityItems)
                    .sortedByDescending { it.waktuMs }

                _diaryItems.postValue(all)

                val masuk  = foodItems.sumOf    { it.kalori }.toInt()
                val keluar = activityItems.sumOf { it.kaloriTerbakar }.toInt()
                _kaloriDikonsumsi.postValue(masuk)
                _kaloriDibakar.postValue(keluar)
                _netKalori.postValue(masuk - keluar)

            } catch (e: Exception) {
                e.printStackTrace()
                _diaryItems.postValue(emptyList())
            } finally {
                _isLoading.postValue(false)
            }
        }
    }

    private fun dateStringToRange(tanggal: String): Pair<Long, Long> {
        val date = sdf.parse(tanggal) ?: Date()
        val cal  = Calendar.getInstance().apply { time = date }
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val start = cal.timeInMillis
        cal.set(Calendar.HOUR_OF_DAY, 23)
        cal.set(Calendar.MINUTE, 59)
        cal.set(Calendar.SECOND, 59)
        cal.set(Calendar.MILLISECOND, 999)
        val end = cal.timeInMillis
        return start to end
    }
}
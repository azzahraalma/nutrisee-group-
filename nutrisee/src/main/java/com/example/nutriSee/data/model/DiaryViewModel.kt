package com.example.nutriSee.data.model

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.nutriSee.FirebaseManager
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import com.example.nutriSee.data.model.DiaryViewModel

class DiaryViewModel(application: Application) : AndroidViewModel(application) {

    private val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    private val uid: String
        get() = FirebaseManager.auth.currentUser?.uid ?: ""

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

    fun getTodayString(): String = sdf.format(Date())

    fun selectDate(tanggal: String) {
        _selectedDate.value = tanggal
        loadLogs(tanggal)
    }

    fun deleteAllForDate(tanggal: String) {
        viewModelScope.launch {
            val currentUid = uid
            if (currentUid.isEmpty()) return@launch

            try {
                val (start, end) = dateStringToRange(tanggal)

                // Hapus foodLogs
                val foodSnap = FirebaseManager.db
                    .collection("users").document(currentUid)
                    .collection("foodLogs")
                    .whereGreaterThanOrEqualTo("tanggal", start)
                    .whereLessThanOrEqualTo("tanggal", end)
                    .get().await()
                for (doc in foodSnap.documents) doc.reference.delete().await()

                // Hapus activityLogs
                val actSnap = FirebaseManager.db
                    .collection("users").document(currentUid)
                    .collection("activityLogs")
                    .whereEqualTo("tanggal", tanggal)
                    .get().await()
                for (doc in actSnap.documents) doc.reference.delete().await()

            } catch (e: Exception) {
                e.printStackTrace()
            }

            loadLogs(tanggal)
        }
    }

    private fun loadLogs(tanggal: String) {
        _isLoading.value = true
        viewModelScope.launch {
            val currentUid = uid
            if (currentUid.isEmpty()) {
                _isLoading.postValue(false)
                return@launch
            }

            try {
                val (start, end) = dateStringToRange(tanggal)

                // Load makanan dari Firestore
                val foodItems = mutableListOf<DiaryItem.Makanan>()
                try {
                    val snap = FirebaseManager.db
                        .collection("users").document(currentUid)
                        .collection("foodLogs")
                        .whereGreaterThanOrEqualTo("tanggal", start)
                        .whereLessThanOrEqualTo("tanggal", end)
                        .get().await()

                    for (doc in snap.documents) {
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

                // Load aktivitas dari Firestore
                val activityItems = mutableListOf<DiaryItem.Aktivitas>()
                try {
                    val snap = FirebaseManager.db
                        .collection("users").document(currentUid)
                        .collection("activityLogs")
                        .whereEqualTo("tanggal", tanggal)
                        .get().await()

                    for (doc in snap.documents) {
                        val d = doc.data ?: continue
                        activityItems.add(
                            DiaryItem.Aktivitas(
                                id             = doc.id.hashCode().toLong(),
                                nama           = d["nama"] as? String ?: "",
                                icon           = d["icon"] as? String ?: "🏃",
                                kaloriTerbakar = (d["kaloriTerbakar"] as? Number)?.toDouble() ?: 0.0,
                                durasiMenit    = (d["durasiMenit"] as? Number)?.toInt() ?: 0,
                                waktuMs        = (d["waktuMs"] as? Number)?.toLong() ?: start
                            )
                        )
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }

                val all = (foodItems + activityItems).sortedByDescending { it.waktuMs }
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
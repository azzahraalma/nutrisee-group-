package com.example.nutriSee.ui

import com.example.nutriSee.ui.adapter.WeekDateAdapter
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.nutriSee.R
import com.example.nutriSee.databinding.FragmentDiaryBinding
import com.example.nutriSee.ui.adapter.DiaryAdapter
import com.google.android.material.floatingactionbutton.FloatingActionButton
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class DiaryFragment : Fragment() {

    private var _binding: FragmentDiaryBinding? = null
    private val binding get() = _binding!!

    // Pakai AndroidViewModel factory karena DiaryViewModel butuh Application context
    private val viewModel: DiaryViewModel by viewModels {
        androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.getInstance(
            requireActivity().application
        )
    }

    private val adapter = DiaryAdapter()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDiaryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        hideFab()
        setupRecyclerView()
        setupWeekDatePicker()
        observeViewModel()

        binding.btnBack.setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        binding.btnMenu.setOnClickListener {
            showDeleteAllMenu()
        }
    }

    override fun onResume() {
        super.onResume()
        hideFab()
        // Refresh data setiap kali balik ke fragment ini (misal setelah tambah makanan/aktivitas)
        viewModel.selectDate(viewModel.selectedDate.value ?: viewModel.getTodayString())
    }

    override fun onPause() {
        super.onPause()
        showFab()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        showFab()
        _binding = null
    }

    private fun hideFab() {
        activity?.findViewById<FloatingActionButton>(R.id.fabAdd)?.visibility = View.GONE
    }

    private fun showFab() {
        activity?.findViewById<FloatingActionButton>(R.id.fabAdd)?.visibility = View.VISIBLE
    }

    private fun setupRecyclerView() {
        binding.rvDiary.layoutManager = LinearLayoutManager(requireContext())
        binding.rvDiary.adapter = adapter
        binding.rvDiary.isNestedScrollingEnabled = false
    }

    private fun setupWeekDatePicker() {
        val sdf      = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val dayNames = listOf("MIN", "SEN", "SEL", "RAB", "KAM", "JUM", "SAB")
        val cal      = Calendar.getInstance()

        // Mundur ke Senin minggu ini
        while (cal.get(Calendar.DAY_OF_WEEK) != Calendar.MONDAY) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }

        val days = mutableListOf<Pair<String, String>>()
        repeat(7) {
            val dayName = dayNames[cal.get(Calendar.DAY_OF_WEEK) - 1]
            val dayNum  = cal.get(Calendar.DAY_OF_MONTH).toString()
            days.add("$dayName\n$dayNum" to sdf.format(cal.time))
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }

        val weekAdapter = WeekDateAdapter(
            days         = days,
            selectedDate = viewModel.selectedDate.value ?: sdf.format(Date())
        ) { tanggal ->
            viewModel.selectDate(tanggal)
        }

        binding.rvWeekDates.layoutManager =
            LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        binding.rvWeekDates.adapter = weekAdapter
    }

    private fun observeViewModel() {
        viewModel.diaryItems.observe(viewLifecycleOwner) { items ->
            adapter.submitList(items)
            binding.layoutDiaryEmpty.visibility =
                if (items.isEmpty()) View.VISIBLE else View.GONE
        }

        viewModel.netKalori.observe(viewLifecycleOwner) { net ->
            binding.txtNetKalori.text = net.toString()
        }
        viewModel.kaloriDikonsumsi.observe(viewLifecycleOwner) { masuk ->
            binding.txtKaloriDikonsumsi.text = masuk.toString()
        }
        viewModel.kaloriDibakar.observe(viewLifecycleOwner) { bakar ->
            binding.txtKaloriDibakar.text = bakar.toString()
        }

        viewModel.isLoading.observe(viewLifecycleOwner) { loading ->
            binding.pbDiaryLoading.visibility = if (loading) View.VISIBLE else View.GONE
        }
    }

    private fun showDeleteAllMenu() {
        AlertDialog.Builder(requireContext())
            .setTitle("Hapus Semua Riwayat")
            .setMessage("Yakin ingin menghapus semua riwayat aktivitas dan makanan hari ini?")
            .setPositiveButton("Hapus") { _, _ ->
                val tanggal = viewModel.selectedDate.value ?: viewModel.getTodayString()
                viewModel.deleteAllForDate(tanggal)
                Toast.makeText(requireContext(), "Semua riwayat dihapus", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Batal", null)
            .show()
    }
}
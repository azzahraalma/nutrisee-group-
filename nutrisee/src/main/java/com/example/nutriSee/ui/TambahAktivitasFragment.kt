package com.example.nutriSee.ui

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.example.nutriSee.FirebaseManager
import com.example.nutriSee.databinding.FragmentTambahAktivitasBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TambahAktivitasFragment : Fragment() {

    private var _binding: FragmentTambahAktivitasBinding? = null
    private val binding get() = _binding!!

    private var userId: Int = -1
    private var uid: String = ""
    private var beratBadan: Double = 60.0
    private var durasi: Int = 1
    private var selectedIntensitas = "Sedang"
    private var selectedActivity: ActivityItem? = null

    private val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    data class ActivityItem(
        val name: String,
        val icon: String,
        val kategori: String,
        val metRendah: Double,
        val metSedang: Double,
        val metTinggi: Double
    )

    private val activityCatalog = listOf(
        ActivityItem("Berjalan",            "🚶", "Kardio",  2.5,  3.5,  4.5),
        ActivityItem("Jogging",             "🏃", "Kardio",  5.0,  7.0,  8.5),
        ActivityItem("Berlari",             "🏃", "Kardio",  7.5,  9.8, 12.8),
        ActivityItem("Lari sprint",         "🏃", "Kardio", 11.0, 13.5, 16.0),
        ActivityItem("Naik tangga",         "🪜", "Kardio",  4.0,  6.0,  8.0),
        ActivityItem("Hiking",              "🥾", "Outdoor", 4.0,  6.0,  7.5),
        ActivityItem("Bersepeda",           "🚴", "Kardio",  4.0,  8.0, 12.0),
        ActivityItem("Sepeda statis",       "🚴", "Gym",     3.5,  6.8, 11.0),
        ActivityItem("Renang gaya bebas",   "🏊", "Renang",  5.0,  8.0, 10.0),
        ActivityItem("Renang gaya dada",    "🏊", "Renang",  3.5,  5.3,  7.0),
        ActivityItem("Renang punggung",     "🏊", "Renang",  3.0,  4.8,  6.5),
        ActivityItem("Badminton",           "🏸", "Tim",     4.5,  7.0, 10.0),
        ActivityItem("Basket",              "🏀", "Tim",     5.0,  8.0,  9.5),
        ActivityItem("Sepak bola",          "⚽", "Tim",     5.0,  7.0,  9.0),
        ActivityItem("Futsal",              "⚽", "Tim",     7.0,  9.0, 11.0),
        ActivityItem("Voli",                "🏐", "Tim",     3.0,  4.0,  6.0),
        ActivityItem("Tenis",               "🎾", "Tim",     5.0,  7.3,  9.0),
        ActivityItem("Angkat beban",        "🏋️", "Gym",     2.5,  3.5,  6.0),
        ActivityItem("Gym umum",            "🏋️", "Gym",     3.5,  5.5,  7.0),
        ActivityItem("Push up",             "💪", "Gym",     3.0,  3.8,  5.0),
        ActivityItem("Sit up",              "💪", "Gym",     2.5,  3.0,  4.5),
        ActivityItem("Squat",               "💪", "Gym",     3.5,  5.0,  6.5),
        ActivityItem("Plank",               "💪", "Gym",     3.0,  4.0,  5.0),
        ActivityItem("Burpees",             "💪", "Gym",     6.0,  8.0, 10.0),
        ActivityItem("Jumping jack",        "🤸", "Gym",     5.5,  8.0,  9.5),
        ActivityItem("Lompat tali",         "🤸", "Gym",     8.0, 11.0, 13.0),
        ActivityItem("HIIT",                "🔥", "Gym",     7.0, 10.0, 14.0),
        ActivityItem("Senam aerobik",       "🤸", "Senam",   4.5,  6.5,  8.0),
        ActivityItem("Zumba",               "💃", "Senam",   4.0,  6.0,  8.0),
        ActivityItem("Yoga",                "🧘", "Senam",   2.0,  3.0,  4.5),
        ActivityItem("Pilates",             "🧘", "Senam",   2.5,  3.5,  5.0),
        ActivityItem("Menari",              "💃", "Senam",   3.5,  5.5,  7.5),
        ActivityItem("Karate / bela diri",  "🥋", "Senam",   4.0,  7.0, 10.0),
        ActivityItem("Berkebun",            "🌱", "Harian",  2.5,  3.5,  4.5),
        ActivityItem("Bersih-bersih rumah", "🧹", "Harian",  2.0,  3.3,  4.0),
    )

    // "Semua" dipindah ke paling akhir
    private val categories by lazy {
        activityCatalog.map { it.kategori }.distinct() + listOf("Semua")
    }

    // Default tampilkan Kardio dulu, bukan semua
    private var displayedActivities = activityCatalog.filter { it.kategori == "Kardio" }
    private lateinit var activityAdapter: ActivityPickerAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTambahAktivitasBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        userId = arguments?.getInt("USER_ID", -1) ?: -1
        if (userId == -1) userId = requireActivity().intent.getIntExtra("USER_ID", -1)
        uid = FirebaseManager.auth.currentUser?.uid ?: ""

        fetchBeratBadan()
        setupCategoryChips()
        setupActivityGrid()
        setupIntensitasChips()
        setupDurasiControl()
        setupTambahButton()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun fetchBeratBadan() {
        if (uid.isEmpty()) return
        FirebaseManager.db
            .collection("users").document(uid)
            .collection("profile").document("data")
            .get()
            .addOnSuccessListener { doc ->
                beratBadan = doc.getDouble("berat") ?: 60.0
                updateKaloriDisplay()
            }
            .addOnFailureListener {
                beratBadan = 60.0
                updateKaloriDisplay()
            }
    }

    private fun setupCategoryChips() {
        val chipGroup = binding.chipGroupKategori
        chipGroup.removeAllViews()

        categories.forEachIndexed { index, cat ->
            val chip = com.google.android.material.chip.Chip(requireContext()).apply {
                text = cat
                isCheckable = true
                isChecked = index == 0  // Kardio selected by default
                chipStrokeWidth = 2f
                chipStrokeColor = android.content.res.ColorStateList.valueOf(Color.parseColor("#0D7A45"))

                if (index == 0) {
                    setChipBackgroundColor(android.content.res.ColorStateList.valueOf(Color.parseColor("#0D7A45")))
                    setTextColor(Color.WHITE)
                } else {
                    setChipBackgroundColor(android.content.res.ColorStateList.valueOf(Color.WHITE))
                    setTextColor(Color.parseColor("#0D7A45"))
                }

                setOnCheckedChangeListener { _, isChecked ->
                    if (isChecked) {
                        setChipBackgroundColor(android.content.res.ColorStateList.valueOf(Color.parseColor("#0D7A45")))
                        setTextColor(Color.WHITE)
                        filterByCategory(cat)
                    } else {
                        setChipBackgroundColor(android.content.res.ColorStateList.valueOf(Color.WHITE))
                        setTextColor(Color.parseColor("#0D7A45"))
                    }
                }
            }
            chipGroup.addView(chip)
        }
    }

    private fun filterByCategory(kategori: String) {
        displayedActivities = if (kategori == "Semua") activityCatalog
        else activityCatalog.filter { it.kategori == kategori }
        activityAdapter.submitList(displayedActivities.toList())
    }

    private fun setupActivityGrid() {
        activityAdapter = ActivityPickerAdapter(requireContext()) { item ->
            selectedActivity = item
            binding.tvNamaAktivitasTerpilih.text = "${item.icon} ${item.name}"
            binding.tvNamaAktivitasTerpilih.visibility = View.VISIBLE
            updateLabelFromMet(item.metSedang)
            updateKaloriDisplay()
        }
        binding.rvAktivitas.apply {
            layoutManager = GridLayoutManager(requireContext(), 3)
            adapter = activityAdapter
            isNestedScrollingEnabled = true
        }
        activityAdapter.submitList(displayedActivities.toList())
    }

    private fun updateLabelFromMet(metSedang: Double) {
        val label = when {
            metSedang < 3.0 -> "🧘 Sangat Ringan"
            metSedang < 5.0 -> "🚶 Ringan"
            metSedang < 7.0 -> "🏃 Sedang"
            metSedang < 9.0 -> "💪 Intens"
            else            -> "🔥 Sangat Intens"
        }
        binding.txtLabelIntensitas.text = label
    }

    private fun setupIntensitasChips() {
        val chips = listOf(
            binding.chipRendah to "Rendah",
            binding.chipSedang to "Sedang",
            binding.chipTinggi to "Tinggi"
        )
        updateIntensitasChipUI(chips, binding.chipSedang)
        chips.forEach { (chip, label) ->
            chip.setOnClickListener {
                selectedIntensitas = label
                updateIntensitasChipUI(chips, chip)
                updateKaloriDisplay()
            }
        }
    }

    private fun updateIntensitasChipUI(chips: List<Pair<TextView, String>>, selected: TextView) {
        chips.forEach { (chip, _) ->
            if (chip == selected) {
                chip.setBackgroundResource(com.example.nutriSee.R.drawable.bg_chip_selected)
                chip.setTextColor(Color.WHITE)
            } else {
                chip.setBackgroundResource(com.example.nutriSee.R.drawable.bg_chip_unselected)
                chip.setTextColor(Color.parseColor("#0D7A45"))
            }
        }
    }

    private fun setupDurasiControl() {
        durasi = 1
        binding.txtDurasiCount.text = durasi.toString()
        binding.btnPlusAktivitas.setOnClickListener {
            durasi = (durasi + 1).coerceAtMost(300)
            binding.txtDurasiCount.text = durasi.toString()
            updateKaloriDisplay()
        }
        binding.btnMinusAktivitas.setOnClickListener {
            durasi = (durasi - 1).coerceAtLeast(1)
            binding.txtDurasiCount.text = durasi.toString()
            updateKaloriDisplay()
        }
    }

    private fun calculateKalori(): Double {
        val act = selectedActivity ?: return 0.0
        val met = when (selectedIntensitas) {
            "Rendah" -> act.metRendah
            "Tinggi" -> act.metTinggi
            else     -> act.metSedang
        }
        return met * beratBadan * (durasi / 60.0)
    }

    private fun updateKaloriDisplay() {
        val kalori = calculateKalori().toInt()
        binding.txtEstimasiKalori.text = kalori.toString()
        val progress = (kalori / 500f * 100).toInt().coerceIn(0, 100)
        binding.pbEstimasi.progress = progress
    }

    private fun setupTambahButton() {
        binding.btnTambahAktivitas.setOnClickListener {
            val act = selectedActivity
            if (act == null) {
                Toast.makeText(requireContext(), "Pilih aktivitas terlebih dahulu", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (uid.isEmpty()) {
                Toast.makeText(requireContext(), "Session error, silakan login ulang", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val kaloriTerbakar = calculateKalori()
            val waktuSekarang  = System.currentTimeMillis()
            val tanggal        = sdf.format(Date(waktuSekarang))

            val logId = FirebaseManager.db
                .collection("users").document(uid)
                .collection("activityLogs").document().id

            val data = hashMapOf(
                "id"             to logId,
                "nama"           to act.name,
                "icon"           to act.icon,
                "kategori"       to act.kategori,
                "intensitas"     to selectedIntensitas,
                "kaloriTerbakar" to kaloriTerbakar,
                "durasiMenit"    to durasi,
                "tanggal"        to tanggal,
                "waktuMs"        to waktuSekarang
            )

            FirebaseManager.db
                .collection("users").document(uid)
                .collection("activityLogs").document(logId)
                .set(data)
                .addOnSuccessListener {
                    Toast.makeText(
                        requireContext(),
                        "${act.icon} ${act.name} ($durasi menit) berhasil ditambahkan!",
                        Toast.LENGTH_SHORT
                    ).show()
                    (parentFragment as? TambahDataFragment)?.onDataSaved()
                }
                .addOnFailureListener { e ->
                    Toast.makeText(requireContext(), "Gagal simpan: ${e.message}", Toast.LENGTH_SHORT).show()
                }
        }
    }
}

class ActivityPickerAdapter(
    private val context: Context,
    private val onItemClick: (TambahAktivitasFragment.ActivityItem) -> Unit
) : ListAdapter<TambahAktivitasFragment.ActivityItem, ActivityPickerAdapter.VH>(DIFF) {

    private var selectedPos = -1

    inner class VH(
        val tvName: TextView,
        val card: com.google.android.material.card.MaterialCardView
    ) : RecyclerView.ViewHolder(card)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val dp = context.resources.displayMetrics.density

        val card = com.google.android.material.card.MaterialCardView(context).apply {
            layoutParams = ViewGroup.MarginLayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).also { it.setMargins(5, 5, 5, 5) }
            radius = 16f * dp
            cardElevation = 0f
            strokeWidth = (1.5f * dp).toInt()
            strokeColor = Color.parseColor("#0D7A45")
            setCardBackgroundColor(Color.WHITE)
        }

        val inner = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = android.view.Gravity.CENTER
            setPadding((8*dp).toInt(), (10*dp).toInt(), (8*dp).toInt(), (10*dp).toInt())
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        val tvName = TextView(context).apply {
            textSize = 11f
            setTextColor(Color.parseColor("#0D7A45"))
            gravity = android.view.Gravity.CENTER
            maxLines = 2
            setTypeface(null, android.graphics.Typeface.BOLD)
        }

        inner.addView(tvName)
        card.addView(inner)
        return VH(tvName, card)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = getItem(position)
        val dp   = context.resources.displayMetrics.density
        holder.tvName.text = item.name

        val isSelected = position == selectedPos
        holder.card.strokeWidth = if (isSelected) (3f * dp).toInt() else (1.5f * dp).toInt()
        holder.card.setCardBackgroundColor(if (isSelected) Color.parseColor("#0D7A45") else Color.WHITE)
        holder.tvName.setTextColor(if (isSelected) Color.WHITE else Color.parseColor("#0D7A45"))

        holder.card.setOnClickListener {
            val prev = selectedPos
            selectedPos = holder.adapterPosition
            if (prev >= 0) notifyItemChanged(prev)
            notifyItemChanged(selectedPos)
            onItemClick(item)
        }
    }

    companion object {
        val DIFF = object : DiffUtil.ItemCallback<TambahAktivitasFragment.ActivityItem>() {
            override fun areItemsTheSame(a: TambahAktivitasFragment.ActivityItem, b: TambahAktivitasFragment.ActivityItem) = a.name == b.name
            override fun areContentsTheSame(a: TambahAktivitasFragment.ActivityItem, b: TambahAktivitasFragment.ActivityItem) = a == b
        }
    }
}
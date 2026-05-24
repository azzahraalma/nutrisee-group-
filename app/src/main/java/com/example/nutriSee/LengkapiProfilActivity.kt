package com.example.nutriSee

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import com.example.nutriSee.data.AppDatabase
import com.example.nutriSee.data.UserProfile
import com.example.nutriSee.databinding.ActivityLengkapiProfilBinding
import com.example.nutriSee.ui.HomeActivity
import kotlinx.coroutines.launch
import java.util.Calendar

class LengkapiProfilActivity : BaseActivity() {

    private lateinit var binding: ActivityLengkapiProfilBinding
    private var selectedPhotoUri: Uri? = null
    private var userId: Int = -1
    private var uid: String = ""

    private val jenisKelaminOptions = arrayOf("Laki-laki", "Perempuan")

    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            selectedPhotoUri = it
            binding.ivProfilePhoto.setImageURI(it)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLengkapiProfilBinding.inflate(layoutInflater)
        setContentView(binding.root)

        userId = intent.getIntExtra("USER_ID", -1)
        if (userId == -1) userId = SessionManager.getUserId(this)

        uid = FirebaseManager.auth.currentUser?.uid ?: run {
            startActivity(Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            })
            finish()
            return
        }

        setupClickListeners()
        loadExistingProfile()
    }

    private fun setupClickListeners() {
        binding.btnAddPhoto.setOnClickListener { pickImageLauncher.launch("image/*") }
        binding.ivProfilePhoto.setOnClickListener { pickImageLauncher.launch("image/*") }

        binding.tvJenisKelamin.setOnClickListener {
            val currentSelection = jenisKelaminOptions.indexOf(binding.tvJenisKelamin.text.toString())
            AlertDialog.Builder(this)
                .setTitle("Pilih Jenis Kelamin")
                .setSingleChoiceItems(jenisKelaminOptions, currentSelection.coerceAtLeast(0)) { dialog, which ->
                    binding.tvJenisKelamin.text = jenisKelaminOptions[which]
                    binding.tvJenisKelamin.setTextColor(getColor(android.R.color.black))
                    dialog.dismiss()
                }
                .show()
        }

        binding.tvTanggalLahir.setOnClickListener {
            val calendar = Calendar.getInstance()
            DatePickerDialog(
                this,
                { _, year, month, day ->
                    binding.tvTanggalLahir.text = String.format("%02d-%02d-%04d", day, month + 1, year)
                },
                calendar.get(Calendar.YEAR) - 20,
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        binding.btnSimpan.setOnClickListener { saveProfile() }
    }

    private fun loadExistingProfile() {
        // Coba load dari Room dulu (lebih cepat, offline)
        lifecycleScope.launch {
            val localProfile = AppDatabase.getInstance(this@LengkapiProfilActivity)
                .userProfileDao()
                .getProfileByUserId(userId)

            if (localProfile != null) {
                binding.etNama.setText(localProfile.nama)
                binding.tvTanggalLahir.text = localProfile.tanggalLahir
                binding.etBerat.setText(localProfile.berat.toString())
                binding.etTinggi.setText(localProfile.tinggi.toString())
                binding.etTargetBerat.setText(localProfile.targetBerat.toString())
                binding.tvJenisKelamin.text = localProfile.jenisKelamin
                localProfile.fotoPath?.let { path ->
                    if (path.isNotEmpty()) {
                        selectedPhotoUri = Uri.parse(path)
                        binding.ivProfilePhoto.setImageURI(selectedPhotoUri)
                    }
                }
            } else {
                // Fallback: load dari Firestore kalau Room kosong
                loadFromFirestore()
            }
        }
    }

    private fun loadFromFirestore() {
        FirebaseManager.db.collection("users")
            .document(uid)
            .collection("profile")
            .document("data")
            .get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) {
                    binding.etNama.setText(doc.getString("nama") ?: "")
                    binding.tvTanggalLahir.text = doc.getString("tanggalLahir") ?: ""
                    binding.etBerat.setText(doc.getDouble("berat")?.toString() ?: "")
                    binding.etTinggi.setText(doc.getDouble("tinggi")?.toString() ?: "")
                    binding.etTargetBerat.setText(doc.getDouble("targetBerat")?.toString() ?: "")
                    binding.tvJenisKelamin.text = doc.getString("jenisKelamin") ?: "Laki-laki"
                }
            }
    }

    private fun saveProfile() {
        val nama         = binding.etNama.text.toString().trim()
        val tanggal      = binding.tvTanggalLahir.text.toString()
        val beratStr     = binding.etBerat.text.toString().trim()
        val tinggiStr    = binding.etTinggi.text.toString().trim()
        val targetStr    = binding.etTargetBerat.text.toString().trim()
        val jenisKelamin = binding.tvJenisKelamin.text.toString()

        when {
            nama.isEmpty()                       -> { Toast.makeText(this, "Nama wajib diisi!", Toast.LENGTH_SHORT).show(); return }
            tanggal == "00-00-0000"              -> { Toast.makeText(this, "Pilih tanggal lahir!", Toast.LENGTH_SHORT).show(); return }
            jenisKelamin !in jenisKelaminOptions -> { Toast.makeText(this, "Pilih jenis kelamin!", Toast.LENGTH_SHORT).show(); return }
            beratStr.isEmpty()                   -> { Toast.makeText(this, "Berat wajib diisi!", Toast.LENGTH_SHORT).show(); return }
            tinggiStr.isEmpty()                  -> { Toast.makeText(this, "Tinggi wajib diisi!", Toast.LENGTH_SHORT).show(); return }
            targetStr.isEmpty()                  -> { Toast.makeText(this, "Target berat wajib diisi!", Toast.LENGTH_SHORT).show(); return }
        }

        val berat       = beratStr.toFloat()
        val tinggi      = tinggiStr.toFloat()
        val targetBerat = targetStr.toFloat()
        val fotoPath    = selectedPhotoUri?.toString() ?: ""

        // ── 1. Simpan ke Room DB dulu (ini yang dicek SplashActivity) ─────────
        val userProfile = UserProfile(
            userId       = userId,
            nama         = nama,
            jenisKelamin = jenisKelamin,
            tanggalLahir = tanggal,
            berat        = berat,
            tinggi       = tinggi,
            targetBerat  = targetBerat,
            fotoPath     = fotoPath
        )

        lifecycleScope.launch {
            try {
                AppDatabase.getInstance(this@LengkapiProfilActivity)
                    .userProfileDao()
                    .saveProfile(userProfile)
            } catch (e: Exception) {
                // Room gagal — tetap lanjut simpan ke Firestore
                android.util.Log.e("LengkapiProfil", "Room save failed: ${e.message}")
            }
        }

        // ── 2. Simpan ke Firestore (backup / sync) ────────────────────────────
        val profileData = hashMapOf(
            "nama"         to nama,
            "jenisKelamin" to jenisKelamin,
            "tanggalLahir" to tanggal,
            "berat"        to berat,
            "tinggi"       to tinggi,
            "targetBerat"  to targetBerat,
            "fotoPath"     to fotoPath
        )

        FirebaseManager.db.collection("users")
            .document(uid)
            .collection("profile")
            .document("data")
            .set(profileData)
            .addOnSuccessListener {
                Toast.makeText(this, "Profil berhasil disimpan!", Toast.LENGTH_SHORT).show()
                startActivity(
                    Intent(this, HomeActivity::class.java).apply {
                        putExtra("USER_ID", userId)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    }
                )
                finish()
            }
            .addOnFailureListener { e ->
                // Firestore gagal tapi Room sudah tersimpan — tetap bisa lanjut
                Toast.makeText(this, "Profil tersimpan lokal, gagal sync online: ${e.message}", Toast.LENGTH_LONG).show()
                startActivity(
                    Intent(this, HomeActivity::class.java).apply {
                        putExtra("USER_ID", userId)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    }
                )
                finish()
            }
    }
}
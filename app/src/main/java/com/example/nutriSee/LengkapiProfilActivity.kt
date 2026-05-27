package com.example.nutriSee

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.nutriSee.databinding.ActivityLengkapiProfilBinding
import java.util.Calendar

class LengkapiProfilActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLengkapiProfilBinding
    private var userId: Int = -1
    private var uid: String = ""
    private var selectedJenisKelamin: String = "Laki-laki"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLengkapiProfilBinding.inflate(layoutInflater)
        setContentView(binding.root)

        userId = intent.getIntExtra("USER_ID", -1)
        uid = FirebaseManager.auth.currentUser?.uid ?: ""

        setupListeners()
    }

    private fun setupListeners() {
        // Tanggal Lahir pakai tvTanggalLahir (TextView), bukan EditText
        binding.tvTanggalLahir.setOnClickListener { showDatePicker() }

        // Jenis Kelamin pakai tvJenisKelamin (TextView), toggle saat diklik
        binding.tvJenisKelamin.setOnClickListener {
            selectedJenisKelamin = if (selectedJenisKelamin == "Laki-laki") "Perempuan" else "Laki-laki"
            binding.tvJenisKelamin.text = selectedJenisKelamin
        }

        binding.btnSimpan.setOnClickListener {
            val nama         = binding.etNama.text.toString().trim()
            val tinggi       = binding.etTinggi.text.toString().trim().toDoubleOrNull()
            val berat        = binding.etBerat.text.toString().trim().toDoubleOrNull()
            val targetBerat  = binding.etTargetBerat.text.toString().trim().toDoubleOrNull()
            val tanggalLahir = binding.tvTanggalLahir.text.toString().trim()
            val jenisKelamin = selectedJenisKelamin

            if (nama.isEmpty() || tinggi == null || berat == null || targetBerat == null
                || tanggalLahir == "00-00-0000" || tanggalLahir.isEmpty()) {
                Toast.makeText(this, "Semua data wajib diisi!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val data = hashMapOf(
                "nama"        to nama,
                "tinggi"      to tinggi,
                "berat"       to berat,
                "targetBerat" to targetBerat,
                "tanggalLahir" to tanggalLahir,
                "jenisKelamin" to jenisKelamin,
                "fotoPath"    to ""
            )

            FirebaseManager.db.collection("users").document(uid)
                .collection("profile").document("data")
                .set(data)
                .addOnSuccessListener {
                    Toast.makeText(this, "Profil berhasil disimpan!", Toast.LENGTH_SHORT).show()
                    val intent = Intent(this, HomeActivity::class.java)
                    intent.putExtra("USER_ID", userId)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                    finish()
                }
                .addOnFailureListener { e ->
                    Toast.makeText(this, "Gagal: ${e.message}", Toast.LENGTH_SHORT).show()
                }
        }
    }

    private fun showDatePicker() {
        val cal = Calendar.getInstance()
        DatePickerDialog(
            this,
            { _, y, m, d ->
                val date = String.format("%02d-%02d-%d", d, m + 1, y)
                binding.tvTanggalLahir.text = date  // set ke TextView, bukan EditText
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }
}
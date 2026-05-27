package com.example.nutriSee

import android.content.Intent
import android.graphics.Rect
import android.graphics.Typeface
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.style.StyleSpan
import android.view.WindowManager
import android.widget.Toast
import com.example.nutriSee.databinding.ActivityLoginBinding

class LoginActivity : BaseActivity() {

    private lateinit var binding: ActivityLoginBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN)

        val rootView = binding.root
        rootView.viewTreeObserver.addOnGlobalLayoutListener {
            val rect = Rect()
            rootView.getWindowVisibleDisplayFrame(rect)
            val screenHeight = rootView.rootView.height
            val keypadHeight = screenHeight - rect.bottom

            if (keypadHeight > screenHeight * 0.15f) {
                rootView.scrollTo(0, keypadHeight + 170)
            } else {
                rootView.scrollTo(0, 0)
            }
        }

        setupSpannable()
        setupClickListeners()
    }

    private fun setupSpannable() {
        val text = "Belum Punya Akun? Daftar"
        val spannable = SpannableString(text)
        spannable.setSpan(
            StyleSpan(Typeface.BOLD),
            text.indexOf("Daftar"),
            text.length,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        binding.tvGoRegisterSpan.text = spannable
    }

    private fun setupClickListeners() {
        binding.tvForgotPassword.setOnClickListener {
            navigateTo(Intent(this, ForgotPasswordActivity::class.java))
        }

        binding.btnSignIn.setOnClickListener {
            val email    = binding.etEmail.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Email dan password wajib diisi!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            doLogin(email, password)
        }

        binding.tvGoRegisterSpan.setOnClickListener {
            navigateTo(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun doLogin(email: String, password: String) {
        FirebaseManager.auth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener { result ->
                val uid = result.user?.uid ?: return@addOnSuccessListener
                SessionManager.saveSession(this, uid.hashCode())

                FirebaseManager.db.collection("users")
                    .document(uid)
                    .collection("profile")
                    .document("data")
                    .get()
                    .addOnSuccessListener { doc ->
                        val intent = if (doc.exists()) {
                            Toast.makeText(this, "Selamat datang kembali!", Toast.LENGTH_SHORT).show()
                            Intent(this, HomeActivity::class.java)
                        } else {
                            Toast.makeText(this, "Silakan lengkapi profil dulu!", Toast.LENGTH_LONG).show()
                            Intent(this, LengkapiProfilActivity::class.java)
                        }
                        intent.putExtra("USER_ID", uid.hashCode())
                        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        startActivity(intent)
                        finish()
                    }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Email atau password salah!", Toast.LENGTH_SHORT).show()
            }
    }
}

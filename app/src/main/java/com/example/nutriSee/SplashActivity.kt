package com.example.nutriSee

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import com.example.nutriSee.HomeActivity

@SuppressLint("CustomSplashScreen")
class SplashActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        val userId = SessionManager.getUserId(this)

        if (userId == -1) {
            findViewById<Button>(R.id.btnMulai).apply {
                visibility = View.VISIBLE
                setOnClickListener {
                    startActivity(Intent(this@SplashActivity, LoginActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    })
                    finish()
                }
            }
        } else {
            findViewById<Button>(R.id.btnMulai).visibility = View.GONE
            checkSession(userId)
        }
    }

    private fun checkSession(userId: Int) {
        val uid = FirebaseManager.auth.currentUser?.uid ?: run {
            // Tidak ada user Firebase yang login, arahkan ke Login
            startActivity(Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            })
            finish()
            return
        }

        FirebaseManager.db.collection("users")
            .document(uid)
            .collection("profile")
            .document("data")
            .get()
            .addOnSuccessListener { doc ->
                val intent = if (doc.exists()) {
                    Intent(this, HomeActivity::class.java)
                } else {
                    Intent(this, LengkapiProfilActivity::class.java)
                }
                intent.putExtra("USER_ID", userId)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                finish()
            }
            .addOnFailureListener {
                // Gagal fetch, fallback ke Login
                startActivity(Intent(this, LoginActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                })
                finish()
            }
    }
}
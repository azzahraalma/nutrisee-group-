package com.example.nutriSee.ui

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import com.example.nutriSee.ProfilActivity              // ← FIX DI SINI
import com.example.nutriSee.databinding.FragmentTambahDataBinding

class TambahDataFragment : Fragment() {

    private var _binding: FragmentTambahDataBinding? = null
    private val binding get() = _binding!!

    private var userId: Int = -1

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTambahDataBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        userId = arguments?.getInt("USER_ID", -1)
            ?.takeIf { it != -1 }
            ?: requireActivity().intent.getIntExtra("USER_ID", -1)

        setupViewPager()
        setupTabClick()
        setupBottomNav()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    // ── Dipanggil child fragment setelah berhasil simpan ──────────────────────
    fun onDataSaved() {
        requireActivity().supportFragmentManager.popBackStack(
            null,
            androidx.fragment.app.FragmentManager.POP_BACK_STACK_INCLUSIVE
        )
    }

    private fun setupViewPager() {
        val adapter = TambahDataPagerAdapter(this)
        binding.viewPager.adapter = adapter
        binding.viewPager.isUserInputEnabled = true

        binding.viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                updateTabUI(position)
                animateIndicator(position)
            }
        })

        updateTabUI(0)
        animateIndicator(0)
    }

    private fun setupTabClick() {
        binding.tabMakan.setOnClickListener {
            binding.viewPager.currentItem = 0
        }
        binding.tabAktivitas.setOnClickListener {
            binding.viewPager.currentItem = 1
        }
    }

    private fun updateTabUI(position: Int) {
        if (position == 0) {
            binding.tabMakan.setTextColor(Color.parseColor("#0D7A45"))
            binding.tabAktivitas.setTextColor(Color.parseColor("#9E9E9E"))
        } else {
            binding.tabMakan.setTextColor(Color.parseColor("#9E9E9E"))
            binding.tabAktivitas.setTextColor(Color.parseColor("#0D7A45"))
        }
    }

    private fun animateIndicator(position: Int) {
        binding.tabIndicator.post {
            val tabWidth = binding.tabMakan.width.toFloat()
            val targetX  = position * tabWidth
            binding.tabIndicator.animate()
                .translationX(targetX)
                .setDuration(250)
                .setInterpolator(AccelerateDecelerateInterpolator())
                .start()
        }
    }

    private fun setupBottomNav() {
        binding.navBeranda.setOnClickListener {
            parentFragmentManager.popBackStack()
        }
        binding.navProfil.setOnClickListener {
            val intent = Intent(requireContext(),ProfilActivity::class.java)
            intent.putExtra("USER_ID", userId)
            startActivity(intent)
        }
        binding.fabAdd.setOnClickListener { }
    }

    inner class TambahDataPagerAdapter(fragment: Fragment) : FragmentStateAdapter(fragment) {
        override fun getItemCount(): Int = 2

        override fun createFragment(position: Int): Fragment {
            val args = Bundle().apply {
                putInt("USER_ID", userId)
            }
            return if (position == 0) {
                TambahMakananFragment().apply  { arguments = args }
            } else {
                TambahAktivitasFragment().apply { arguments = args }
            }
        }
    }
}
package com.arboy.tudu

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.arboy.tudu.data.Intro
import com.arboy.tudu.databinding.ActivityMainBinding
import com.arboy.tudu.ui.setUp

/** Introduction. Skipped once it has been seen. */
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        val intro = Intro(this)
        if (intro.seen) {
            openHome()
            return
        }

        val binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.language.setUp()
        binding.startButton.setOnClickListener {
            intro.seen = true
            openHome()
        }
    }

    private fun openHome() {
        startActivity(Intent(this, HomeActivity::class.java))
        finish()
    }
}

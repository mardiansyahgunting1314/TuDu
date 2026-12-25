package com.arboy.tudu

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.net.toUri
import com.arboy.tudu.databinding.ActivityAboutBinding
import com.arboy.tudu.ui.setUp
import com.google.android.material.snackbar.Snackbar

class AboutActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val binding = ActivityAboutBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.language.setUp()
        val version = packageManager.getPackageInfo(packageName, 0).versionName
        binding.version.text = getString(R.string.version, version)
        binding.githubButton.setOnClickListener {
            // The browser does the networking; TuDu itself has no internet permission.
            try {
                startActivity(Intent(Intent.ACTION_VIEW, getString(R.string.github_url).toUri()))
            } catch (e: ActivityNotFoundException) {
                Snackbar.make(binding.root, R.string.no_browser, Snackbar.LENGTH_LONG).show()
            }
        }
    }
}

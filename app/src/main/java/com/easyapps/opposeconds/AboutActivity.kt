package com.easyapps.opposeconds

import android.app.Activity
import android.app.Dialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.Window
import android.view.WindowManager
import android.view.animation.OvershootInterpolator
import android.widget.ImageView
import android.widget.TextView
import androidx.core.net.toUri
import com.google.android.material.button.MaterialButton
import com.google.android.material.snackbar.Snackbar

class AboutActivity : Activity() {

    private companion object {
        const val STATE_EASTER_EGG_SHOWING = "easter_egg_showing"
        const val URL_GITHUB = "https://github.com/marcdroid/OppoSeconds"
        const val URL_MATERIAL_3 = "https://m3.material.io/"
    }

    private var easterEggDialog: Dialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_about)

        val backButton = findViewById<MaterialButton>(R.id.backButton)
        val appIcon = findViewById<ImageView>(R.id.aboutAppIcon)
        val appVersionText = findViewById<TextView>(R.id.aboutAppVersion)
        val githubCard = findViewById<View>(R.id.githubCard)
        val material3Card = findViewById<View>(R.id.material3Card)

        backButton.setOnClickListener {
            finish()
        }

        appIcon.setOnClickListener {
            showEasterEggDialog(showSnackbar = true)
        }

        githubCard.setOnClickListener {
            openUrl(URL_GITHUB)
        }

        material3Card.setOnClickListener {
            openUrl(URL_MATERIAL_3)
        }

        val versionName = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0)).versionName
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(packageName, 0).versionName
            }
        } catch (_: Exception) {
            "1.0.0"
        }

        appVersionText.text = getString(R.string.version_format, versionName)

        if (savedInstanceState?.getBoolean(STATE_EASTER_EGG_SHOWING) == true) {
            showEasterEggDialog(showSnackbar = false)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(STATE_EASTER_EGG_SHOWING, easterEggDialog?.isShowing == true)
    }

    override fun onDestroy() {
        easterEggDialog?.dismiss()
        easterEggDialog = null
        super.onDestroy()
    }

    private fun showEasterEggDialog(showSnackbar: Boolean) {
        if (easterEggDialog?.isShowing == true) return

        val dialog = Dialog(this).apply {
            requestWindowFeature(Window.FEATURE_NO_TITLE)
            setContentView(R.layout.dialog_easter_egg)
            window?.setBackgroundDrawableResource(android.R.color.transparent)
            window?.setLayout(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT
            )
            setCanceledOnTouchOutside(true)

            val rootView = findViewById<View>(R.id.easterEggRoot)
            rootView?.setOnClickListener {
                dismiss()
            }

            findViewById<View>(R.id.easterEggCard)?.apply {
                scaleX = 0.85f
                scaleY = 0.85f
                alpha = 0f
                animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .alpha(1f)
                    .setDuration(240L)
                    .setInterpolator(OvershootInterpolator(1.1f))
                    .start()
            }

            findViewById<View>(R.id.easterEggImage)?.setOnClickListener {
                dismiss()
            }

            setOnDismissListener {
                if (easterEggDialog === this) {
                    easterEggDialog = null
                }
            }
        }

        easterEggDialog = dialog
        dialog.show()

        if (showSnackbar) {
            dialog.findViewById<View>(R.id.easterEggRoot)?.let { rootView ->
                Snackbar.make(rootView, R.string.easter_egg_thanks, Snackbar.LENGTH_LONG).show()
            }
        }
    }

    private fun openUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
        } catch (_: ActivityNotFoundException) {
        }
    }
}

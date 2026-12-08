package org.levimc.launcher.core.minecraft

import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.view.ViewTreeObserver
import android.widget.Button
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.content.ContextCompat
import org.levimc.launcher.R
import org.levimc.launcher.ui.activities.BaseActivity
import org.levimc.launcher.ui.dialogs.CustomAlertDialog
import org.levimc.launcher.util.LauncherBackgroundController
import java.util.ArrayDeque
import java.util.Locale
import java.util.concurrent.Executors

class MinecraftLoadingActivity : BaseActivity(), MinecraftRuntimePreparer.ProgressListener {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val executor = Executors.newSingleThreadExecutor()

    private lateinit var backgroundView: ImageView
    private lateinit var wordmarkView: TextView
    private lateinit var percentView: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var statusView: TextView
    private lateinit var detailView: TextView
    private lateinit var logView: TextView
    private lateinit var logScroll: ScrollView
    private lateinit var elapsedView: TextView
    private lateinit var returnButton: Button
    private lateinit var trace: LaunchTrace

    @Volatile
    private var returningToLauncher = false
    private var preparingStarted = false
    private var enteringGame = false
    private var lastLogMessage: String? = null
    private val visibleLogMessages = ArrayDeque<String>()

    private val elapsedTicker = object : Runnable {
        override fun run() {
            if (isFinishing || isDestroyed) return
            elapsedView.text = String.format(Locale.US, "%.1f s", trace.elapsedMs() / 1000f)
            mainHandler.postDelayed(this, ELAPSED_UPDATE_MS)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        LauncherBackgroundController.suspendForMinecraft()
        super.onCreate(savedInstanceState)
        trace = LaunchTrace.ensure(intent)
        trace.mark("MinecraftLoadingActivity onCreate")
        LaunchMetrics.begin(this, trace)
        applyLaunchOrientation()
        hideSystemUi()
        window.decorView.setOnSystemUiVisibilityChangeListener {
            window.decorView.post { hideSystemUi() }
        }
        setContentView(R.layout.activity_minecraft_loading)

        backgroundView = findViewById(R.id.minecraftLaunchBackground)
        wordmarkView = findViewById(R.id.minecraftLaunchWordmark)
        percentView = findViewById(R.id.minecraftLaunchPercent)
        progressBar = findViewById(R.id.minecraftLaunchProgress)
        statusView = findViewById(R.id.minecraftLaunchStatus)
        detailView = findViewById(R.id.minecraftLaunchDetail)
        logView = findViewById(R.id.minecraftLaunchLog)
        logScroll = findViewById(R.id.minecraftLaunchLogScroll)
        elapsedView = findViewById(R.id.minecraftLaunchElapsed)
        returnButton = findViewById(R.id.minecraftLaunchReturn)

        LoadScreenAssets.applyBackground(backgroundView)
        applyWordmark()

        returnButton.setOnClickListener {
            appendLog("Returning to launcher")
            returnToLauncher()
        }

        applyLaunchTheme()
        elapsedView.text = String.format(Locale.US, "%.1f s", 0f)
        progressBar.progress = 0
        percentView.text = "0%"
        statusView.setText(R.string.skynox_loading_status)
        detailView.text = ""
        mainHandler.post(elapsedTicker)

        MinecraftLaunchSession.clear()
        trace.milestone("Launch screen ready")
        appendLog("Launch started (${if (LaunchMetrics.isColdStart()) "cold" else "warm"} start)")
        startPreparingAfterFirstDraw()
    }

    private fun applyWordmark() {
        val text = getString(R.string.skynox_wordmark)
        val styled = SpannableString(text)
        val noxStart = text.lastIndexOf("Nox", ignoreCase = true)
        if (noxStart >= 0) {
            styled.setSpan(
                ForegroundColorSpan(ContextCompat.getColor(this, R.color.skynox_pink)),
                noxStart,
                (noxStart + 3).coerceAtMost(text.length),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
        wordmarkView.text = styled
    }

    override fun shouldSkipNavBar(): Boolean = true

    override fun avoidsCutoutWithoutShell(): Boolean = false

    override fun onResume() {
        super.onResume()
        hideSystemUi()
        mainHandler.removeCallbacks(elapsedTicker)
        mainHandler.post(elapsedTicker)
    }

    override fun onPause() {
        mainHandler.removeCallbacks(elapsedTicker)
        super.onPause()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideSystemUi()
        }
    }

    private fun startPreparingAfterFirstDraw() {
        val content = window.decorView
        content.viewTreeObserver.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                if (content.viewTreeObserver.isAlive) {
                    content.viewTreeObserver.removeOnPreDrawListener(this)
                }
                content.post {
                    hideSystemUi()
                    startPreparingOnce("loading first frame drawn")
                }
                return true
            }
        })
        content.postDelayed({
            hideSystemUi()
            startPreparingOnce("loading first frame fallback")
        }, FIRST_FRAME_FALLBACK_MS)
    }

    private fun startPreparingOnce(reason: String) {
        if (preparingStarted) return
        preparingStarted = true
        trace.milestone("Runtime preparation continuing")
        appendLog("Preparing game")
        startPreparing()
    }

    private fun applyLaunchOrientation() {
        val version = MinecraftRuntimePreparer.resolveGameVersion(intent)
        val launchVertically = version?.launchVertically
            ?: intent.getBooleanExtra("LAUNCH_VERTICALLY", false)
        if (launchVertically) {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
    }

    private fun startPreparing() {
        executor.execute {
            try {
                val gameIntent = Intent(intent).apply {
                    setClass(this@MinecraftLoadingActivity, MinecraftActivity::class.java)
                }
                val preparedRuntime = MinecraftRuntimePreparer.prepare(this, gameIntent, this)
                MinecraftLaunchSession.setPreparedRuntime(preparedRuntime)

                mainHandler.post {
                    if (returningToLauncher || isFinishing || isDestroyed) return@post
                    updateProgress(100, getString(R.string.minecraft_loading_complete), getString(R.string.minecraft_loading_entering_game))
                    trace.milestone("Entering game")
                    appendLog(LaunchMetrics.summary())
                    val stageSummary = LaunchMetrics.formatStages()
                    if (stageSummary.isNotEmpty()) {
                        appendLog("Stages: $stageSummary")
                    }
                    appendLog("Entering Minecraft")
                    showSkippedIncompatibleModsIfNeeded(preparedRuntime, gameIntent)
                }
            } catch (throwable: Throwable) {
                LaunchMetrics.fail(this, throwable)
                mainHandler.post {
                    showFailure(throwable)
                }
            }
        }
    }

    override fun onProgress(progress: Int, status: String, detail: String?) {
        mainHandler.post {
            updateProgress(progress, status, detail)
        }
    }

    override fun onLog(message: String) {
        mainHandler.post {
            appendLog(message)
        }
    }

    private fun updateProgress(progress: Int, status: String, detail: String?) {
        if (isFinishing || isDestroyed) return
        val bounded = progress.coerceIn(0, 100)
        progressBar.progress = bounded
        percentView.text = "$bounded%"
        statusView.text = status
        detailView.text = detail.orEmpty()
    }

    private fun appendLog(message: String) {
        if (isFinishing || isDestroyed) return
        if (message == lastLogMessage) return
        lastLogMessage = message
        visibleLogMessages.addLast(String.format(Locale.US, "[+%dms] %s",
                trace.elapsedMs(), trace.formatForUi(message)))
        while (visibleLogMessages.size > MAX_VISIBLE_LOG_LINES) {
            visibleLogMessages.removeFirst()
        }
        logView.text = visibleLogMessages.joinToString(separator = "\n", postfix = "\n")
        logScroll.post {
            logScroll.fullScroll(ScrollView.FOCUS_DOWN)
        }
    }

    private fun showFailure(throwable: Throwable) {
        if (isFinishing || isDestroyed) return
        val message = throwable.message ?: throwable.javaClass.simpleName
        statusView.setText(R.string.minecraft_loading_failed)
        percentView.text = "—"
        detailView.visibility = View.GONE
        progressBar.progressTintList = ColorStateList.valueOf(
                ContextCompat.getColor(this, R.color.error))
        trace.error("Launch failed", message)
        appendLog("Launch failed")
        appendLog(message)
        appendLog(LaunchMetrics.summary())
        returnButton.visibility = View.VISIBLE
    }

    private fun applyLaunchTheme() {
        val pink = ContextCompat.getColor(this, R.color.skynox_pink)
        progressBar.progressTintList = ColorStateList.valueOf(pink)
        progressBar.progressBackgroundTintList = ColorStateList.valueOf(withAlpha(pink, 48))
        statusView.setTextColor(ContextCompat.getColor(this, R.color.loading_text_primary))
        detailView.setTextColor(ContextCompat.getColor(this, R.color.loading_text_secondary))
        returnButton.backgroundTintList = null
    }

    private fun withAlpha(color: Int, alpha: Int): Int {
        return Color.argb(
            alpha.coerceIn(0, 255),
            Color.red(color),
            Color.green(color),
            Color.blue(color)
        )
    }

    private fun transitionToGame(gameIntent: Intent) {
        if (enteringGame) return
        enteringGame = true

        if (returningToLauncher || isFinishing || isDestroyed) return
        startActivity(gameIntent)
        overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
        finish()
        overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
    }

    private fun showSkippedIncompatibleModsIfNeeded(
        preparedRuntime: MinecraftRuntimePreparer.PreparedRuntime,
        gameIntent: Intent
    ) {
        val skippedMods = preparedRuntime.skippedIncompatibleMods
        if (skippedMods.isEmpty()) {
            transitionToGame(gameIntent)
            return
        }

        val minecraftVersion = preparedRuntime.version?.versionCode
            ?.takeIf { it.isNotBlank() }
            ?: getString(R.string.minecraft)
        val modList = skippedMods.joinToString(separator = "\n") { "- $it" }
        val dialog = CustomAlertDialog(this)
            .setTitleText(getString(R.string.dialog_title_incompatible_mods))
            .setMessage(getString(R.string.dialog_message_incompatible_mods, minecraftVersion, modList))
            .setBlurBackground(true)
            .setPositiveButton(getString(R.string.dialog_positive_ok)) {
                transitionToGame(gameIntent)
            }
        dialog.setCancelable(false)
        dialog.show()
    }

    override fun onBackPressed() {
        appendLog("Returning to launcher")
        returnToLauncher()
    }

    private fun returnToLauncher() {
        if (returningToLauncher) return
        returningToLauncher = true

        MinecraftLaunchSession.clear()
        MinecraftProcessRestarter.restartLauncherAfterMinecraftExit(this)
        finish()
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(elapsedTicker)
        executor.shutdownNow()
        super.onDestroy()
    }

    private fun hideSystemUi() {
        val decorView = window.decorView

        window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isStatusBarContrastEnforced = false
            window.isNavigationBarContrastEnforced = false
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
            decorView.windowInsetsController?.let { controller ->
                controller.systemBarsBehavior =
                    WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
            }
        }

        decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
    }

    private companion object {
        private const val FIRST_FRAME_FALLBACK_MS = 240L
        private const val ELAPSED_UPDATE_MS = 250L
        private const val MAX_VISIBLE_LOG_LINES = 48
    }
}

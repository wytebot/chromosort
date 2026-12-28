package app.waterrush.gamev1

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.util.Log
import com.startapp.sdk.adsbase.StartAppSDK
import app.waterrush.gamev1.ui.*

class MainActivity : ComponentActivity() {
    private val vm: GameViewModel by viewModels()
    private lateinit var music: Music
    private lateinit var ads: Ads

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        music = Music(applicationContext)
        // Configure test mode before SDK initialization. Only one initialization path is used:
        // code initialization (the manifest auto-init provider is removed in AndroidManifest.xml).
        StartAppSDK.setTestAdsEnabled(BuildConfig.TEST_ADS)
        ads = Ads(this)
        StartAppSDK.initParams(applicationContext, "211174818")
            .setReturnAdsEnabled(false)
            .setCallback {
                Log.i("ChromoAds", "Start.io initialized; testAds=${BuildConfig.TEST_ADS}")
                ads.preload()
            }
            .init()
        setContent {
            MaterialTheme(darkColorScheme(primary = Cyan, surface = Navy)) {
                val p by vm.progress.collectAsStateWithLifecycle()
                LaunchedEffect(p.loaded, p.music) { if (p.loaded) music.setVolume(p.music) }
                App(vm, ads)
            }
        }
    }

    override fun onStart() { super.onStart(); music.show() }
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        music.front(hasFocus)
    }
    override fun onStop() { music.hide(); super.onStop() }
    override fun onDestroy() { music.release(); super.onDestroy() }
}

@Composable
private fun App(vm: GameViewModel, ads: Ads) {
    val p by vm.progress.collectAsStateWithLifecycle()
    var screen by rememberSaveable { mutableStateOf("splash") }
    var number by rememberSaveable { mutableIntStateOf(1) }
    var help by rememberSaveable { mutableStateOf(false) }
    SideEffect { vm.sound.volume = p.volume }
    fun play(n: Int) { number = n; vm.open(n); screen = "game" }
    // After process death the screen is restored but the puzzle has to be reloaded.
    LaunchedEffect(p.loaded) { if (p.loaded && screen == "game" && vm.level == null) vm.open(number) }

    BackHandler(screen == "levels" || screen == "settings") { screen = "lobby" }
    when {
        screen == "splash" || !p.loaded -> Splash(!p.lowGraphics) { screen = "lobby" }
        screen == "lobby" -> Lobby(p, vm.today, { screen = "levels" }, { play(0) }, { play(-1) }, { vm.claimDailyReward() }, { screen = "settings" }, { help = true }, { screen = "multi" })
        screen == "multi" -> Multiplayer(vm, p, ads, { screen = "lobby" })
        screen == "levels" -> LevelSelect(p, { screen = "lobby" }, ::play)
        screen == "settings" -> Settings(p, vm::edit) { screen = "lobby" }
        else -> GameScreen(vm, p, ads, { screen = if (number <= 0) "lobby" else "levels" })
    }
    if (help) GameDialog("How to play", { help = false }, "Got it", { help = false }) {
        Label("Tap a tube, then another, or drag between them. You can pour onto the same colour or into an empty tube. Fill each tube with a single colour to win.")
    }
}

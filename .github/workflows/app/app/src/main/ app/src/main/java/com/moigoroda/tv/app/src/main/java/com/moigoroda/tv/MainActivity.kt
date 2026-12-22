package com.moigoroda.tv

import android.annotation.SuppressLint
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import org.json.JSONArray
import java.net.URL
import kotlin.concurrent.thread

data class CameraItem(val city: String, val title: String, val url: String, val type: String)

class MainActivity : AppCompatActivity() {

    private val configUrl = ""

    private var allCameras = mutableListOf<CameraItem>()
    private var currentList = listOf<CameraItem>()
    private var currentIndex = 0
    private var isPlayerOpen = false

    private lateinit var rootLayout: FrameLayout
    private lateinit var menuLayout: LinearLayout
    private lateinit var playerContainer: FrameLayout
    private lateinit var listView: ListView
    private lateinit var btnKaluga: Button
    private lateinit var btnVyksa: Button

    private lateinit var playerView: PlayerView
    private lateinit var webView: WebView
    private lateinit var tvOverlayTitle: TextView
    private var player: ExoPlayer? = null

    private val hideHandler = Handler(Looper.getMainLooper())
    private val hideRunnable = Runnable { tvOverlayTitle.visibility = View.GONE }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        rootLayout = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#10141D"))
        }

        menuLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(64, 48, 64, 48)
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, 36)
        }

        val appTitle = TextView(this).apply {
            text = "Мои города"
            setTextColor(Color.WHITE)
            textSize = 28f
            setPadding(0, 0, 60, 0)
        }

        btnKaluga = Button(this).apply {
            text = "Калуга"
            textSize = 18f
            setTextColor(Color.WHITE)
            isFocusable = true
            setOnClickListener { selectCity("Калуга") }
        }

        val spacer = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(24, 1)
        }

        btnVyksa = Button(this).apply {
            text = "Выкса"
            textSize = 18f
            setTextColor(Color.WHITE)
            isFocusable = true
            setOnClickListener { selectCity("Выкса") }
        }

        header.addView(appTitle)
        header.addView(btnKaluga)
        header.addView(spacer)
        header.addView(btnVyksa)

        listView = ListView(this).apply {
            dividerHeight = 2
            isFocusable = true
        }

        menuLayout.addView(header)
        menuLayout.addView(listView, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        ))

        playerContainer = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            visibility = View.GONE
        }

        playerView = PlayerView(this).apply {
            visibility = View.GONE
        }

        webView = WebView(this).apply {
            visibility = View.GONE
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                mediaPlaybackRequiresUserGesture = false
                loadWithOverviewMode = true
                useWideViewPort = true
                mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                userAgentString = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
            }
            webChromeClient = WebChromeClient()
            webViewClient = WebViewClient()
        }

        tvOverlayTitle = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 20f
            setBackgroundColor(Color.parseColor("#B3000000"))
            setPadding(28, 20, 28, 20)
        }

        val overlayParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.TOP or Gravity.START
        ).apply {
            setMargins(48, 48, 48, 48)
        }

        playerContainer.addView(playerView, FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        playerContainer.addView(webView, FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        playerContainer.addView(tvOverlayTitle, overlayParams)

        rootLayout.addView(menuLayout, FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        rootLayout.addView(playerContainer, FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)

        setContentView(rootLayout)
        loadCameras()
    }

    private fun loadCameras() {
        thread {
            val fallbackData = """
            [
              {"city":"Калуга","title":"Площадь Старый Торг (Ника ТВ)","url":"https://nikatv.ru/ny-captial-online","type":"web"},
              {"city":"Калуга","title":"Калуга — все основные камеры (CamRealTime)","url":"https://camrealtime.ru/kaluga-veb-kamery/","type":"web"},
              {"city":"Калуга","title":"Улица Кирова, д. 16 (Geocam)","url":"https://www.geocam.ru/in/kaluga/","type":"web"},
              {"city":"Калуга","title":"Набережная Яченского водохранилища (Webcam-Oko)","url":"https://www.webcam-oko.ru/kamery-kalugi-onlayn-v-realnom-vreme/","type":"web"},
              {"city":"Калуга","title":"Панорамы Калуги и Медведь Мансур (Webcam-Online)","url":"http://webcam-online.net/r/evropa/rossiya/kaluzhskaya-oblast/kaluga","type":"web"},
              {"city":"Калуга","title":"Улица Генерала Попова / Кирова (World-Cam)","url":"https://world-cam.ru/cams/kaluga-webcam-online/","type":"web"},
              {"city":"Калуга","title":"Каталог камер Калуги (YouWebcams)","url":"https://youwebcams.org/location/kaluga/","type":"web"},
              {"city":"Выкса","title":"Площадь Октябрьской революции (Выкса.РФ)","url":"https://xn--80ady2a0c.xn--p1ai/kamera.html","type":"web"},
              {"city":"Выкса","title":"Выкса онлайн — городские трансляции (Wyksa.ru)","url":"https://wyksa.ru/wyksa/online.php","type":"web"},
              {"city":"Выкса","title":"Обзорные камеры Выксы — 13 видов","url":"https://webcamera-online.ru/russia/nizhegorodskaja-gorkovskaja/vyksa.html","type":"web"},
              {"city":"Выкса","title":"Улицы Выксы в реальном времени","url":"https://xn----7sbbswbkfldgw7l.xn--p1ai/viksa.html","type":"web"},
              {"city":"Выкса","title":"Ближайшие трансляции Выксы и окрестностей","url":"https://xn--80ajm4ad8a.xn--80asehdb/vyksa","type":"web"}
            ]
            """.trimIndent()

            val jsonText = if (configUrl.startsWith("http")) {
                try { URL(configUrl).readText() } catch (e: Exception) { fallbackData }
            } else {
                fallbackData
            }

            val array = JSONArray(jsonText)
            val loaded = mutableListOf<CameraItem>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                loaded.add(
                    CameraItem(
                        city = obj.getString("city"),
                        title = obj.getString("title"),
                        url = obj.getString("url"),
                        type = obj.optString("type", "web")
                    )
                )
            }

            runOnUiThread {
                allCameras = loaded
                selectCity("Калуга")
                btnKaluga.requestFocus()
            }
        }
    }

    private fun selectCity(city: String) {
        btnKaluga.setBackgroundColor(if (city == "Калуга") Color.parseColor("#2B5B84") else Color.parseColor("#1E2533"))
        btnVyksa.setBackgroundColor(if (city == "Выкса") Color.parseColor("#2B5B84") else Color.parseColor("#1E2533"))

        currentList = allCameras.filter { it.city == city }
        val titles = currentList.map { it.title }

        listView.adapter = object : ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, titles) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val view = super.getView(position, convertView, parent) as TextView
                view.setTextColor(Color.WHITE)
                view.textSize = 20f
                view.setPadding(24, 24, 24, 24)
                return view
            }
        }

        listView.setOnItemClickListener { _, _, position, _ ->
            currentIndex = position
            openPlayer()
        }
    }

    private fun openPlayer() {
        if (currentList.isEmpty()) return
        isPlayerOpen = true
        menuLayout.visibility = View.GONE
        playerContainer.visibility = View.VISIBLE
        playCurrentCamera()
    }

    private fun closePlayer() {
        isPlayerOpen = false
        hideHandler.removeCallbacks(hideRunnable)
        player?.stop()
        webView.stopLoading()
        webView.loadUrl("about:blank")
        playerContainer.visibility = View.GONE
        menuLayout.visibility = View.VISIBLE
        listView.requestFocus()
    }

    private fun playCurrentCamera() {
        val cam = currentList[currentIndex]
        tvOverlayTitle.text = "${cam.city}: ${cam.title} (${currentIndex + 1}/${currentList.size})\n▲▼ — смена камеры"
        tvOverlayTitle.visibility = View.VISIBLE
        hideHandler.removeCallbacks(hideRunnable)
        hideHandler.postDelayed(hideRunnable, 5000)

        if (cam.type == "hls" || cam.url.endsWith(".m3u8")) {
            webView.stopLoading()
            webView.visibility = View.GONE
            playerView.visibility = View.VISIBLE
            if (player == null) {
                player = ExoPlayer.Builder(this).build().also { playerView.player = it }
            }
            player?.apply {
                setMediaItem(MediaItem.fromUri(cam.url))
                prepare()
                playWhenReady = true
            }
        } else {
            player?.stop()
            playerView.visibility = View.GONE
            webView.visibility = View.VISIBLE
            webView.loadUrl(cam.url)
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (isPlayerOpen && event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_CHANNEL_UP -> {
                    if (currentList.size > 1) {
                        currentIndex = if (currentIndex - 1 < 0) currentList.size - 1 else currentIndex - 1
                        playCurrentCamera()
                        return true
                    }
                }
                KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_CHANNEL_DOWN -> {
                    if (currentList.size > 1) {
                        currentIndex = (currentIndex + 1) % currentList.size
                        playCurrentCamera()
                        return true
                    }
                }
                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                    tvOverlayTitle.visibility = View.VISIBLE
                    hideHandler.removeCallbacks(hideRunnable)
                    hideHandler.postDelayed(hideRunnable, 5000)
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (isPlayerOpen) {
            if (webView.visibility == View.VISIBLE && webView.canGoBack()) {
                webView.goBack()
            } else {
                closePlayer()
            }
        } else {
            super.onBackPressed()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        hideHandler.removeCallbacks(hideRunnable)
        player?.release()
        webView.destroy()
    }
}

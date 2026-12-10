package com.duneglass.memories
import android.app.Activity
import android.os.*
import android.view.KeyEvent
import android.widget.*
import com.bumptech.glide.Glide
import org.json.*
import java.net.*
import kotlin.concurrent.thread
import kotlin.random.Random

data class Photo(val path: String, val album: String, val name: String)

class MainActivity : Activity() {
    private val srv = "http://192.168.100.186:8898"
    private lateinit var ivA: ImageView; private lateinit var ivB: ImageView
    private lateinit var tvAlbum: TextView; private lateinit var tvSub: TextView; private lateinit var tvWeather: TextView
    private var list = listOf<Photo>(); private var idx = 0; private var useA = true; private var paused = false
    private val h = Handler(Looper.getMainLooper())
    private val tick = object : Runnable { override fun run() { if (!paused && list.isNotEmpty()) { idx = (idx + 1) % list.size; showPhoto() }; h.postDelayed(this, 8000) } }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        ivA = findViewById(R.id.ivA); ivB = findViewById(R.id.ivB)
        tvAlbum = findViewById(R.id.tvAlbum); tvSub = findViewById(R.id.tvSub); tvWeather = findViewById(R.id.tvWeather)
        loadData()
    }

    private fun loadData() {
        thread {
            try {
                val arr = JSONObject(URL("$srv/api/list").readText()).getJSONArray("photos")
                val tmp = mutableListOf<Photo>()
                for (i in 0 until arr.length()) { val o = arr.getJSONObject(i); tmp.add(Photo(o.getString("path"), o.getString("album"), o.getString("name"))) }
                list = tmp
                val w = try { URL("$srv/api/weather").readText() } catch (_: Exception) { "江苏 晴" }
                runOnUiThread { tvWeather.text = w; if (list.isNotEmpty()) { showPhoto(); h.postDelayed(tick, 8000) } else tvSub.text = "群晖 /volume1/photo 目录下暂无照片" }
            } catch (e: Exception) { runOnUiThread { tvSub.text = "连接群晖相册失败: ${e.message}" } }
        }
    }

    private fun showPhoto() {
        val p = list[idx]; tvAlbum.text = p.album; tvSub.text = "${p.name}  (${idx + 1}/${list.size})"
        val cur = if (useA) ivA else ivB; val prev = if (useA) ivB else ivA; useA = !useA
        cur.animate().cancel(); cur.alpha = 0f
        val s1 = if (Random.nextBoolean()) 1.0f else 1.14f; val s2 = if (s1 == 1.0f) 1.14f else 1.0f
        cur.scaleX = s1; cur.scaleY = s1
        Glide.with(this).load("$srv/api/img?p=${URLEncoder.encode(p.path, "UTF-8")}").into(cur)
        cur.animate().alpha(1f).setDuration(1200).start()
        cur.animate().scaleX(s2).scaleY(s2).setDuration(8500).start()
        prev.animate().alpha(0f).setDuration(1200).start()
    }

    override fun onKeyDown(code: Int, e: KeyEvent?): Boolean {
        if (list.isEmpty()) return super.onKeyDown(code, e)
        when (code) {
            KeyEvent.KEYCODE_DPAD_RIGHT -> { idx = (idx + 1) % list.size; showPhoto(); return true }
            KeyEvent.KEYCODE_DPAD_LEFT -> { idx = (idx - 1 + list.size) % list.size; showPhoto(); return true }
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> { paused = !paused; Toast.makeText(this, if (paused) "已暂停" else "继续幻灯片", Toast.LENGTH_SHORT).show(); return true }
        }
        return super.onKeyDown(code, e)
    }
}

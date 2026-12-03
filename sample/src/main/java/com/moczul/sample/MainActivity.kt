package com.moczul.sample

import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.moczul.ok2curl.Configuration
import com.moczul.ok2curl.CurlCommandGenerator
import com.moczul.ok2curl.CurlInterceptor
import com.moczul.sample.modifier.AndroidBase64Decoder
import com.moczul.sample.modifier.BasicAuthorizationHeaderModifier
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Response
import java.io.IOException

class MainActivity : AppCompatActivity() {

    private lateinit var curlLog: TextView

    private val configuration = Configuration(
        headerModifiers = listOf(BasicAuthorizationHeaderModifier(AndroidBase64Decoder())),
    )

    private val commandGenerator = CurlCommandGenerator(configuration)

    private val client: OkHttpClient by lazy {
        val curlInterceptor = CurlInterceptor(configuration) { message ->
            Log.v(TAG, message)
        }
        OkHttpClient.Builder()
            .addInterceptor(curlInterceptor)
            .build()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = false

        val content = findViewById<View>(R.id.content)
        val initialLeft = content.paddingLeft
        val initialTop = content.paddingTop
        val initialRight = content.paddingRight
        val initialBottom = content.paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.root)) { _, windowInsets ->
            val bars = windowInsets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout(),
            )
            toolbar.setPadding(bars.left, bars.top, bars.right, 0)
            content.setPadding(
                initialLeft + bars.left,
                initialTop,
                initialRight + bars.right,
                initialBottom + bars.bottom,
            )
            windowInsets
        }

        curlLog = findViewById(R.id.curl_log)

        findViewById<View>(R.id.get_request).setOnClickListener {
            performRequest(RequestFactory.TYPE_GET)
        }

        findViewById<View>(R.id.post_request).setOnClickListener {
            performRequest(RequestFactory.TYPE_POST)
        }

        findViewById<View>(R.id.get_request_modified).setOnClickListener {
            performRequest(RequestFactory.TYPE_GET_MODIFIED)
        }
    }

    private fun performRequest(type: String) {
        val request = RequestFactory.getRequest(type)
        curlLog.text = commandGenerator.generate(request)

        // Executed asynchronously so CurlInterceptor logs the request via logcat
        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                Log.w(TAG, "Sample request failed", e)
            }

            override fun onResponse(call: Call, response: Response) {
                response.close()
            }
        })
    }

    companion object {
        private const val TAG = "Ok2Curl"
    }
}

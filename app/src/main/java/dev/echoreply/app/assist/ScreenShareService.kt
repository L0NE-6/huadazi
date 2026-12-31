package dev.echoreply.app.assist

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.view.WindowManager
import dev.echoreply.app.EchoLog
import dev.echoreply.core.config.ConfigKeys
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

/**
 * 远程协助：屏幕共享前台服务。
 *
 * 由 MainActivity / 设置页通过 MediaProjection 授权后启动：
 *  - 前台通知（channel：echoreply_assist，标题「屏幕共享中」）；
 *  - 用 ImageReader 按屏幕尺寸抓帧（RGBA_8888），每 [FRAME_INTERVAL_MS] 毫秒取最新一帧，
 *    压缩为 JPEG（质量 [JPEG_QUALITY]）；prefs 里 assist_url 非空时
 *    OkHttp PUT `${assist_url}/assist/frame`；
 *  - onDestroy 释放 projection / VirtualDisplay / ImageReader 并退出工作线程。
 * 所有系统 / 网络调用都包在 runCatching 中，失败只记日志不崩溃。
 */
class ScreenShareService : Service() {

    private var projection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private var workerThread: HandlerThread? = null
    private var worker: Handler? = null
    private var running: Boolean = false

    private val frameTask = object : Runnable {
        override fun run() {
            if (!running) return
            val handler = worker
            try {
                captureAndUpload()
            } catch (t: Throwable) {
                EchoLog.log(this@ScreenShareService, "assist frame failed: ${t.javaClass.simpleName}")
            } finally {
                if (running) handler?.postDelayed(this, FRAME_INTERVAL_MS)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        runCatching { startForegroundCompat() }
            .onFailure {
                EchoLog.log(this, "assist foreground failed: ${it.javaClass.simpleName}")
                stopSelf()
                return START_NOT_STICKY
            }
        val resultCode = intent?.getIntExtra(EXTRA_RESULT_CODE, 0) ?: 0
        val resultData = intent?.let { readResultData(it) }
        if (resultData == null) {
            EchoLog.log(this, "assist start without projection data")
            stopSelf()
            return START_NOT_STICKY
        }
        releaseResources()
        val started = runCatching { startProjection(resultCode, resultData) }
            .onFailure {
                EchoLog.log(this, "assist projection failed: ${it.javaClass.simpleName} ${it.message}")
            }
            .isSuccess
        if (!started) {
            stopSelf()
            return START_NOT_STICKY
        }
        running = true
        worker?.post(frameTask)
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        releaseResources()
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        super.onDestroy()
    }

    private fun startForegroundCompat() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_LOW)
        channel.description = "远程协助屏幕共享期间常驻显示"
        manager.createNotificationChannel(channel)
        val notification = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setContentTitle("屏幕共享中")
            .setContentText("正在向协助方共享屏幕，可随时在系统设置中停止本应用")
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun startProjection(resultCode: Int, data: Intent) {
        val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        val mp = manager.getMediaProjection(resultCode, data) ?: error("MediaProjection 不可用")
        val thread = HandlerThread("echoreply-assist").also { it.start() }
        val handler = Handler(thread.looper)
        // Android 14+ 要求在 createVirtualDisplay 之前注册回调；仅当前 projection 被停时才结束服务。
        mp.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() {
                if (projection === mp) runCatching { stopSelf() }
            }
        }, handler)

        val metrics = resources.displayMetrics
        var width = metrics.widthPixels
        var height = metrics.heightPixels
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
                val bounds = wm.currentWindowMetrics.bounds
                if (bounds.width() > 0 && bounds.height() > 0) {
                    width = bounds.width()
                    height = bounds.height()
                }
            }
        }
        if (width <= 0 || height <= 0) error("屏幕尺寸无效")
        val dpi = if (metrics.densityDpi < 160) 160 else metrics.densityDpi

        val reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
        val display = mp.createVirtualDisplay(
            "echoreply-assist",
            width,
            height,
            dpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader.surface,
            null,
            handler,
        )
        projection = mp
        virtualDisplay = display
        imageReader = reader
        workerThread = thread
        worker = handler
        EchoLog.log(this, "assist screen share started ${width}x${height}")
    }

    private fun captureAndUpload() {
        val prefs = getSharedPreferences(ConfigKeys.PREFS, Context.MODE_PRIVATE)
        val base = prefs.getString(KEY_ASSIST_URL, "").orEmpty().trim().trimEnd('/')
        if (base.isEmpty()) return
        val reader = imageReader ?: return
        val image = reader.acquireLatestImage() ?: return
        val jpeg = try {
            imageToJpeg(image)
        } finally {
            runCatching { image.close() }
        }
        if (jpeg == null || jpeg.isEmpty()) return
        runCatching {
            val request = Request.Builder()
                .url("$base/assist/frame")
                .put(jpeg.toRequestBody(JPEG_MEDIA_TYPE))
                .build()
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    EchoLog.log(this, "assist frame upload HTTP ${resp.code}")
                }
            }
        }.onFailure {
            EchoLog.log(this, "assist frame upload failed: ${it.javaClass.simpleName}")
        }
    }

    /** RGBA_8888 Image → JPEG 字节（处理 rowStride 对齐产生的行尾 padding）。 */
    private fun imageToJpeg(image: Image): ByteArray? {
        val width = image.width
        val height = image.height
        if (width <= 0 || height <= 0) return null
        val plane = image.planes[0]
        val pixelStride = plane.pixelStride
        val rowStride = plane.rowStride
        if (pixelStride <= 0) return null
        val rowPadding = rowStride - pixelStride * width
        val paddedWidth = width + (rowPadding / pixelStride).coerceAtLeast(0)
        val full = Bitmap.createBitmap(paddedWidth, height, Bitmap.Config.ARGB_8888)
        try {
            full.copyPixelsFromBuffer(plane.buffer)
            val cropped = if (paddedWidth == width) full else Bitmap.createBitmap(full, 0, 0, width, height)
            try {
                val out = ByteArrayOutputStream()
                if (!cropped.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)) return null
                return out.toByteArray()
            } finally {
                if (cropped !== full) cropped.recycle()
            }
        } finally {
            full.recycle()
        }
    }

    private fun releaseResources() {
        running = false
        runCatching { worker?.removeCallbacksAndMessages(null) }
        worker = null
        runCatching { virtualDisplay?.release() }
        virtualDisplay = null
        runCatching { imageReader?.close() }
        imageReader = null
        val oldProjection = projection
        projection = null
        runCatching { oldProjection?.stop() }
        runCatching { workerThread?.quitSafely() }
        workerThread = null
    }

    @Suppress("DEPRECATION")
    private fun readResultData(intent: Intent): Intent? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
        } else {
            intent.getParcelableExtra(EXTRA_RESULT_DATA)
        }

    companion object {
        const val EXTRA_RESULT_CODE = "resultCode"
        const val EXTRA_RESULT_DATA = "resultData"
        const val KEY_ASSIST_URL = "assist_url"
        private const val CHANNEL_ID = "echoreply_assist"
        private const val CHANNEL_NAME = "屏幕共享"
        private const val NOTIFICATION_ID = 1202
        private const val FRAME_INTERVAL_MS = 1500L
        private const val JPEG_QUALITY = 60
        private val JPEG_MEDIA_TYPE = "image/jpeg".toMediaType()

        private val client: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .connectTimeout(5, TimeUnit.SECONDS)
                .readTimeout(10, TimeUnit.SECONDS)
                .writeTimeout(10, TimeUnit.SECONDS)
                .callTimeout(15, TimeUnit.SECONDS)
                .build()
        }
    }
}

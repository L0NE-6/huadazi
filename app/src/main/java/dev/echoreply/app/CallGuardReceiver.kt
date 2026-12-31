package dev.echoreply.app

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.telecom.TelecomManager
import android.telephony.TelephonyManager

/**
 * 来电处理：监听 PHONE_STATE 广播。
 * - 来电（RINGING）：发一条「来电提醒」通知；开启 autoAnswerCall 且已授权时自动接听。
 * - 空闲（IDLE）：开启 autoHangupCall 且已授权时自动挂断（仅 Android 9+）。
 * 所有系统调用都包在 runCatching 中，权限不足或机型不支持时静默降级。
 */
class CallGuardReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        runCatching {
            if (intent.action != ACTION_PHONE_STATE) return
            val appCtx = context.applicationContext ?: context
            val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE)
            val number = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER)
            val hooks = EchoRepo.get(appCtx).load().hooks
            // 只记录状态与号码是否为空，不落号码全文。
            EchoLog.log(
                appCtx,
                "call state=${state ?: "null"} number=${if (number.isNullOrBlank()) "empty" else "present"}",
            )

            when (state) {
                TelephonyManager.EXTRA_STATE_RINGING -> {
                    notifyIncoming(appCtx, number)
                    if (hooks.autoAnswerCall) answerCall(appCtx)
                }
                TelephonyManager.EXTRA_STATE_IDLE -> {
                    if (hooks.autoHangupCall) hangupCall(appCtx)
                }
            }
        }
    }

    /** 发一条来电提醒通知（channel：echoreply_call）。 */
    private fun notifyIncoming(context: Context, number: String?) {
        runCatching {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH,
            )
            manager.createNotificationChannel(channel)
            val display = number?.trim()?.takeIf { it.isNotEmpty() } ?: "未知号码"
            val notification = Notification.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.sym_action_call)
                .setContentTitle("来电提醒")
                .setContentText("来电：$display")
                .setAutoCancel(true)
                .build()
            manager.notify(NOTIFICATION_ID, notification)
        }.onFailure {
            EchoLog.log(context, "call notify failed: ${it.javaClass.simpleName}")
        }
    }

    /** 自动接听：需要 ANSWER_PHONE_CALLS 权限，Android 9+。 */
    private fun answerCall(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        if (!hasAnswerPermission(context)) return
        runCatching {
            val telecom = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
            telecom.acceptRingingCall()
        }.onFailure {
            EchoLog.log(context, "call answer failed: ${it.javaClass.simpleName}")
        }
    }

    /** 自动挂断：需要 ANSWER_PHONE_CALLS 权限，仅 Android 9+ 支持。 */
    private fun hangupCall(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        if (!hasAnswerPermission(context)) return
        runCatching {
            val telecom = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
            telecom.endCall()
        }.onFailure {
            EchoLog.log(context, "call hangup failed: ${it.javaClass.simpleName}")
        }
    }

    private fun hasAnswerPermission(context: Context): Boolean = runCatching {
        context.checkSelfPermission(Manifest.permission.ANSWER_PHONE_CALLS) ==
            PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)

    companion object {
        const val CHANNEL_ID = "echoreply_call"
        private const val CHANNEL_NAME = "来电提醒"
        private const val NOTIFICATION_ID = 1201
        private const val ACTION_PHONE_STATE = "android.intent.action.PHONE_STATE"
    }
}

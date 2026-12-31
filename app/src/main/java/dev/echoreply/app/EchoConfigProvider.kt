package dev.echoreply.app

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Binder
import android.os.Bundle
import android.os.Process
import dev.echoreply.core.config.ConfigCodec
import dev.echoreply.core.config.ConfigKeys

/**
 * 宿主读取配置的通道：query 返回配置 JSON；call("state") 返回本地状态。
 * 只允许本应用与受支持的宿主包（ConfigKeys.HOST_PACKAGES + 抖音极速版）访问，其他应用拿到空结果。
 */
class EchoConfigProvider : ContentProvider() {

    override fun onCreate(): Boolean = true

    private fun callerAllowed(): Boolean {
        val uid = Binder.getCallingUid()
        if (uid == Process.myUid()) return true
        val ctx = context ?: return false
        val pkgs = runCatching { ctx.packageManager.getPackagesForUid(uid) }.getOrNull() ?: return false
        return pkgs.any { it == ctx.packageName || it in ConfigKeys.HOST_PACKAGES || it in EXTRA_HOST_PACKAGES }
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor {
        val cursor = MatrixCursor(arrayOf("config"))
        if (!callerAllowed()) return cursor
        val ctx = context ?: return cursor
        cursor.addRow(arrayOf(ConfigCodec.encode(EchoRepo.get(ctx).load())))
        return cursor
    }

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle {
        val out = Bundle()
        if (!callerAllowed()) {
            out.putBoolean("ok", false)
            return out
        }
        when (method) {
            ConfigKeys.STATE_CALL -> {
                val cfg = context?.let { EchoRepo.get(it).load() }
                out.putBoolean("configured", !cfg?.model?.key.isNullOrBlank())
                out.putInt("schema", cfg?.schema ?: 1)
                out.putString("app", ConfigKeys.APP_ID)
            }
            else -> out.putBoolean("ok", false)
        }
        return out
    }

    override fun getType(uri: Uri): String = "vnd.android.cursor.item/vnd.echoreply.config"

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0
}

/** ConfigKeys.HOST_PACKAGES 之外的补充宿主（M7：抖音极速版）。 */
private val EXTRA_HOST_PACKAGES = setOf("com.ss.android.ugc.aweme.lite")

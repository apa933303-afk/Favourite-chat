package com.github.markpairdha.whatsapp

import android.content.Context
import java.security.SecureRandom

object ZeroKnowledgeAudit {

    private val secureRng = SecureRandom()

    fun generateEphemeralNonceHex(bytes: Int = 16): String {
        val buf = ByteArray(bytes)
        secureRng.nextBytes(buf)
        return buf.joinToString("") { "%02x".format(it) }
    }

    fun verifyZeroBackupIntegrity(context: Context): Boolean {
        val flags = context.applicationInfo.flags
        val allowBackupFlag = android.content.pm.ApplicationInfo.FLAG_ALLOW_BACKUP
        return (flags and allowBackupFlag) == 0
    }
}

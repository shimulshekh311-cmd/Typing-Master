package com.example.data.security

import android.content.Context
import android.content.pm.ApplicationInfo
import com.example.BuildConfig

/**
 * Runtime package & build integrity guard to protect core engines (e.g., BijoyLayoutEngine)
 * against APK repackaging, package renaming, or tampering while staying 100% compatible with
 * Google Play App Signing, Amazon Appstore, and Uptodown distribution.
 */
object AppIntegrityGuard {

    // XOR-obfuscated expected applicationId ("com.aistudio.typingmaster.bngtyp")
    // Prevents trivial string search / modification in decompiled bytecode.
    private const val MASK = 0x5A
    private val encodedPackageBytes = intArrayOf(
        'c'.code xor MASK, 'o'.code xor MASK, 'm'.code xor MASK, '.'.code xor MASK,
        'a'.code xor MASK, 'i'.code xor MASK, 's'.code xor MASK, 't'.code xor MASK,
        'u'.code xor MASK, 'd'.code xor MASK, 'i'.code xor MASK, 'o'.code xor MASK,
        '.'.code xor MASK, 't'.code xor MASK, 'y'.code xor MASK, 'p'.code xor MASK,
        'i'.code xor MASK, 'n'.code xor MASK, 'g'.code xor MASK, 'm'.code xor MASK,
        'a'.code xor MASK, 's'.code xor MASK, 't'.code xor MASK, 'e'.code xor MASK,
        'r'.code xor MASK, '.'.code xor MASK, 'b'.code xor MASK, 'n'.code xor MASK,
        'g'.code xor MASK, 't'.code xor MASK, 'y'.code xor MASK, 'p'.code xor MASK
    )

    @Volatile
    private var verified: Boolean = true

    @Volatile
    private var boundOnce: Boolean = false

    private fun expectedPackageName(): String {
        val sb = StringBuilder(encodedPackageBytes.size)
        for (b in encodedPackageBytes) {
            sb.append((b xor MASK).toChar())
        }
        return sb.toString()
    }

    fun bindAndVerify(context: Context): Boolean {
        return try {
            val expected = expectedPackageName()
            val actualPkg = context.packageName
            val isPkgValid = actualPkg == expected
            val isDebuggableFlagSet = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
            val debugConsistent = if (!BuildConfig.DEBUG) !isDebuggableFlagSet else true
            val ok = isPkgValid && debugConsistent
            verified = ok
            boundOnce = true
            ok
        } catch (_: Throwable) {
            verified = false
            boundOnce = true
            false
        }
    }

    fun isVerified(): Boolean {
        return if (!boundOnce) true else verified
    }
}

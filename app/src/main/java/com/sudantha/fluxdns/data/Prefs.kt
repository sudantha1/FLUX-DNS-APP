package com.sudantha.fluxdns.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Connection settings (dashboard URL, username, password). Password is AES-GCM encrypted with an Android Keystore key. */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("flux_prefs", Context.MODE_PRIVATE)

    var baseUrl: String
        get() = sp.getString(KEY_URL, "") ?: ""
        set(v) = sp.edit().putString(KEY_URL, v).apply()

    var username: String
        get() = sp.getString(KEY_USER, "admin") ?: "admin"
        set(v) = sp.edit().putString(KEY_USER, v).apply()

    var password: String
        get() = sp.getString(KEY_PASS, null)?.let { decrypt(it) } ?: ""
        set(v) = sp.edit().putString(KEY_PASS, encrypt(v)).apply()

    val isConfigured: Boolean get() = baseUrl.isNotBlank()

    fun save(url: String, user: String, pass: String) {
        baseUrl = url
        username = user
        password = pass
    }

    private fun key(): SecretKey? = runCatching {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.secretKey ?: run {
            val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
            gen.init(
                KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .build(),
            )
            gen.generateKey()
        }
    }.getOrNull()

    private fun encrypt(plain: String): String {
        val k = key() ?: return "p:" + Base64.encodeToString(plain.toByteArray(), Base64.NO_WRAP)
        return runCatching {
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            c.init(Cipher.ENCRYPT_MODE, k)
            val iv = Base64.encodeToString(c.iv, Base64.NO_WRAP)
            val ct = Base64.encodeToString(c.doFinal(plain.toByteArray()), Base64.NO_WRAP)
            "e:$iv:$ct"
        }.getOrElse { "p:" + Base64.encodeToString(plain.toByteArray(), Base64.NO_WRAP) }
    }

    private fun decrypt(stored: String): String = runCatching {
        when {
            stored.startsWith("p:") -> String(Base64.decode(stored.substring(2), Base64.NO_WRAP))
            stored.startsWith("e:") -> {
                val parts = stored.split(":")
                val c = Cipher.getInstance("AES/GCM/NoPadding")
                c.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, Base64.decode(parts[1], Base64.NO_WRAP)))
                String(c.doFinal(Base64.decode(parts[2], Base64.NO_WRAP)))
            }
            else -> stored
        }
    }.getOrDefault("")

    companion object {
        private const val KEY_URL = "base_url"
        private const val KEY_USER = "username"
        private const val KEY_PASS = "password"
        private const val ALIAS = "flux_dns_creds"
    }
}

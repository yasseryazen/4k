package com.ys.neo4kglass

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

internal const val DEFAULT_SERVER = "http://tv.business-cloud-4.ru"

/** Credentials are device-local, encrypted and bound to this app's Android Keystore. */
internal class SessionStore(context: Context) {
    private val prefs = context.getSharedPreferences("ys_session_v1", Context.MODE_PRIVATE)
    private val alias = "ys_neo4k_session_aes_v1"
    private fun keystore() = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    private fun key(create: Boolean): SecretKey {
        val ks = keystore()
        (ks.getKey(alias, null) as? SecretKey)?.let { return it }
        check(create) { "Saved key unavailable" }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
            init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256).build())
            generateKey()
        }
    }
    fun read(): Credentials? {
        val blob = prefs.getString("account", null) ?: return null
        val parts = blob.split(':', limit = 2)
        require(parts.size == 2)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(false), GCMParameterSpec(128, Base64.decode(parts[0], Base64.NO_WRAP)))
        val clear = cipher.doFinal(Base64.decode(parts[1], Base64.NO_WRAP))
        try {
            val json = JSONObject(String(clear, Charsets.UTF_8))
            require(json.getString("host") == DEFAULT_SERVER && json.getBoolean("allowHttp"))
            return Credentials(DEFAULT_SERVER, json.getString("user"), json.getString("password"), true)
        } finally { clear.fill(0) }
    }
    fun save(c: Credentials) {
        require(c.host == DEFAULT_SERVER && c.allowHttp && c.user.isNotBlank() && c.password.isNotBlank())
        val clear = JSONObject().put("host", c.host).put("user", c.user).put("password", c.password).put("allowHttp", c.allowHttp).toString().toByteArray(Charsets.UTF_8)
        try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key(true))
            val encrypted = cipher.doFinal(clear)
            val blob = Base64.encodeToString(cipher.iv, Base64.NO_WRAP) + ":" + Base64.encodeToString(encrypted, Base64.NO_WRAP)
            check(prefs.edit().putString("account", blob).commit()) { "Could not save account" }
        } finally { clear.fill(0) }
    }
    fun clear() {
        check(prefs.edit().remove("account").commit()) { "Could not remove saved account" }
        val ks = keystore()
        if (ks.containsAlias(alias)) ks.deleteEntry(alias)
    }
}

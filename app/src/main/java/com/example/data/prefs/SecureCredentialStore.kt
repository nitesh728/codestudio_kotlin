package com.example.data.prefs

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.example.data.GitHubAccount
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Hardware-backed Android Keystore AES-256-GCM encrypted store for GitHub credentials.
 * Keystore signing passwords are NEVER stored here or anywhere on disk.
 */
class SecureCredentialStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun getOrCreateMasterKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private fun encrypt(plainText: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateMasterKey())
        val iv = cipher.iv
        val cipherText = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
        val dataB64 = Base64.encodeToString(cipherText, Base64.NO_WRAP)
        return "$ivB64:$dataB64"
    }

    private fun decrypt(payload: String): String? {
        val parts = payload.split(':')
        if (parts.size != 2) return null
        return runCatching {
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val data = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateMasterKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(data), Charsets.UTF_8)
        }.getOrNull()
    }

    fun saveGitHubToken(token: String) {
        val encrypted = encrypt(token.trim())
        prefs.edit().putString(KEY_GH_TOKEN, encrypted).apply()
    }

    fun getGitHubToken(): String? {
        val raw = prefs.getString(KEY_GH_TOKEN, null) ?: return null
        return decrypt(raw)
    }

    fun saveGitHubAccount(account: GitHubAccount) {
        prefs.edit()
            .putString(KEY_GH_LOGIN, account.login)
            .putString(KEY_GH_NAME, account.name)
            .putString(KEY_GH_EMAIL, account.email)
            .putString(KEY_GH_AVATAR, account.avatarUrl)
            .apply()
    }

    fun getGitHubAccount(): GitHubAccount? {
        val login = prefs.getString(KEY_GH_LOGIN, null) ?: return null
        if (getGitHubToken().isNullOrBlank()) return null
        return GitHubAccount(
            login = login,
            name = prefs.getString(KEY_GH_NAME, login).orEmpty(),
            email = prefs.getString(KEY_GH_EMAIL, "").orEmpty(),
            avatarUrl = prefs.getString(KEY_GH_AVATAR, "").orEmpty(),
        )
    }

    fun saveOAuthClientId(clientId: String) {
        prefs.edit().putString(KEY_GH_OAUTH_CLIENT_ID, clientId.trim()).apply()
    }

    fun getOAuthClientId(): String = prefs.getString(KEY_GH_OAUTH_CLIENT_ID, "").orEmpty()

    fun clearGitHubCredentials() {
        prefs.edit()
            .remove(KEY_GH_TOKEN)
            .remove(KEY_GH_LOGIN)
            .remove(KEY_GH_NAME)
            .remove(KEY_GH_EMAIL)
            .remove(KEY_GH_AVATAR)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "code_studio_secrets"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "code_studio_master_aes_key"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val KEY_GH_TOKEN = "gh_token_enc"
        private const val KEY_GH_LOGIN = "gh_login"
        private const val KEY_GH_NAME = "gh_name"
        private const val KEY_GH_EMAIL = "gh_email"
        private const val KEY_GH_AVATAR = "gh_avatar"
        private const val KEY_GH_OAUTH_CLIENT_ID = "gh_oauth_client_id"
    }
}

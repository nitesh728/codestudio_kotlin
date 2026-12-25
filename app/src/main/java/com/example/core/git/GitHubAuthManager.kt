package com.example.core.git

import com.example.data.DeviceCodeResponse
import com.example.data.GitHubAccount
import com.example.data.GitHubRepo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class GitHubAuthManager {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    suspend fun verifyPersonalAccessToken(token: String): Result<GitHubAccount> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = token.trim()
            if (clean.isEmpty()) error("Token cannot be empty.")
            val request = Request.Builder()
                .url("https://api.github.com/user")
                .header("Accept", "application/vnd.github+json")
                .header("Authorization", "Bearer $clean")
                .build()
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    error("GitHub authentication failed (HTTP ${response.code}). Check token scopes.")
                }
                val json = JSONObject(body)
                val login = json.getString("login")
                val name = json.optString("name").takeIf { it.isNotBlank() && it != "null" } ?: login
                val email = json.optString("email").takeIf { it.isNotBlank() && it != "null" }
                    ?: "$login@users.noreply.github.com"
                val avatar = json.optString("avatar_url").orEmpty()
                GitHubAccount(login = login, name = name, email = email, avatarUrl = avatar)
            }
        }
    }

    suspend fun fetchUserRepositories(token: String): Result<List<GitHubRepo>> = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url("https://api.github.com/user/repos?sort=updated&per_page=50&affiliation=owner,collaborator")
                .header("Accept", "application/vnd.github+json")
                .header("Authorization", "Bearer ${token.trim()}")
                .build()
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) error("Could not load repositories (HTTP ${response.code}).")
                val array = JSONArray(body)
                List(array.length()) { idx ->
                    val obj = array.getJSONObject(idx)
                    GitHubRepo(
                        fullName = obj.getString("full_name"),
                        name = obj.getString("name"),
                        description = obj.optString("description").takeIf { it != "null" }.orEmpty(),
                        cloneUrl = obj.getString("clone_url"),
                        isPrivate = obj.optBoolean("private", false),
                        defaultBranch = obj.optString("default_branch", "main"),
                        language = obj.optString("language").takeIf { it != "null" }.orEmpty(),
                    )
                }
            }
        }
    }

    /**
     * Initiates genuine GitHub OAuth Device Flow using a user-supplied OAuth App Client ID.
     */
    suspend fun requestDeviceCode(clientId: String): Result<DeviceCodeResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanId = clientId.trim()
            if (cleanId.isEmpty()) error("Enter your GitHub OAuth App Client ID.")
            val body = FormBody.Builder()
                .add("client_id", cleanId)
                .add("scope", "repo read:user user:email")
                .build()
            val request = Request.Builder()
                .url("https://github.com/login/device/code")
                .header("Accept", "application/json")
                .post(body)
                .build()
            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) error("OAuth device code request failed (HTTP ${response.code}).")
                val json = JSONObject(raw)
                if (json.has("error")) error(json.optString("error_description", json.getString("error")))
                DeviceCodeResponse(
                    deviceCode = json.getString("device_code"),
                    userCode = json.getString("user_code"),
                    verificationUri = json.getString("verification_uri"),
                    intervalSeconds = json.optInt("interval", 5).coerceAtLeast(3),
                    expiresInSeconds = json.optInt("expires_in", 900),
                )
            }
        }
    }

    suspend fun pollDeviceAccessToken(
        clientId: String,
        deviceCode: String,
        intervalSeconds: Int,
        maxWaitSeconds: Int = 180,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val deadline = System.currentTimeMillis() + maxWaitSeconds * 1000L
            var waitSec = intervalSeconds.coerceAtLeast(3)
            while (System.currentTimeMillis() < deadline) {
                delay(waitSec * 1000L)
                val body = FormBody.Builder()
                    .add("client_id", clientId.trim())
                    .add("device_code", deviceCode)
                    .add("grant_type", "urn:ietf:params:oauth:grant-type:device_code")
                    .build()
                val request = Request.Builder()
                    .url("https://github.com/login/oauth/access_token")
                    .header("Accept", "application/json")
                    .post(body)
                    .build()
                val tokenResult = client.newCall(request).execute().use { response ->
                    val raw = response.body?.string().orEmpty()
                    val json = JSONObject(raw)
                    when {
                        json.has("access_token") -> json.getString("access_token")
                        json.optString("error") == "authorization_pending" -> null
                        json.optString("error") == "slow_down" -> {
                            waitSec += 5
                            null
                        }
                        else -> error(json.optString("error_description", json.optString("error", "OAuth failed")))
                    }
                }
                if (!tokenResult.isNullOrBlank()) return@runCatching tokenResult
            }
            error("GitHub OAuth authorization timed out.")
        }
    }
}

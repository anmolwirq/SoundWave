package com.pulsecord.mobile.data

import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.util.UUID
import java.util.concurrent.Executors

/**
 * Lightweight zero-dependency HTTP server so users can push Google OAuth TV credentials,
 * repositories, or direct FLAC stream links from their phone browser.
 * - Uses reuseAddress + fallback ports (8090..8099) so it never gets stuck on BindException.
 * - Handles each request on its own worker thread so a mobile keep-alive socket never blocks others.
 */
class PhoneConfigServer(
    private val port: Int = 8090,
    private val onAddRepo: (MusicRepo) -> Unit,
    private val onPlayUrl: (String, String) -> Unit,
    private val onSaveYtAuth: (String, String) -> Unit = { _, _ -> },
    private val onSaveArtists: (String) -> Unit = {},
    private val onAddPlaylistLink: (String, String) -> Unit = { _, _ -> },
    private val onSaveOAuthClient: (String, String) -> Unit = { _, _ -> },
) {
    private var serverSocket: ServerSocket? = null
    private val workers = Executors.newCachedThreadPool()
    @Volatile
    private var running = false
    @Volatile
    private var boundPort: Int = port

    val isRunning: Boolean get() = running && serverSocket != null && serverSocket?.isClosed == false

    val url: String
        get() = "http://${localIpv4() ?: "tv-ip"}:$boundPort"

    fun start(): Boolean {
        if (isRunning) return true
        stop()
        for (candidate in port..(port + 9)) {
            try {
                val sock = ServerSocket()
                sock.reuseAddress = true
                sock.bind(InetSocketAddress(candidate))
                serverSocket = sock
                boundPort = candidate
                running = true
                workers.execute {
                    while (running) {
                        try {
                            val client = sock.accept()
                            workers.execute { runCatching { handle(client) } }
                        } catch (_: Exception) {
                            if (!running) break
                        }
                    }
                }
                return true
            } catch (_: Exception) {
                // try next port cleanly
            }
        }
        return false
    }

    fun stop() {
        running = false
        runCatching { serverSocket?.close() }
        serverSocket = null
    }

    private fun handle(socket: Socket) {
        socket.use { s ->
            s.soTimeout = 5000
            val reader = BufferedReader(InputStreamReader(s.getInputStream(), Charsets.UTF_8))
            val requestLine = reader.readLine() ?: return
            var contentLength = 0
            var line = reader.readLine()
            while (!line.isNullOrEmpty()) {
                if (line.startsWith("Content-Length:", ignoreCase = true)) {
                    contentLength = line.substringAfter(':').trim().toIntOrNull() ?: 0
                }
                line = reader.readLine()
            }

            var message = ""
            var isError = false
            if (requestLine.startsWith("POST ")) {
                val buf = CharArray(contentLength.coerceAtMost(65_536))
                var read = 0
                while (read < buf.size) {
                    val n = reader.read(buf, read, buf.size - read)
                    if (n <= 0) break
                    read += n
                }
                val form = parseForm(String(buf, 0, read))
                val action = form["action"].orEmpty()
                if (action == "repo") {
                    val name = form["name"].orEmpty().trim()
                    val baseUrl = form["url"].orEmpty().trim()
                    val typeStr = form["type"].orEmpty()
                    val type = RepoType.entries.firstOrNull { it.name == typeStr } ?: RepoType.JSON_ADDON
                    if (baseUrl.startsWith("http://") || baseUrl.startsWith("https://")) {
                        val repo = MusicRepo(
                            id = UUID.randomUUID().toString().take(8),
                            name = name.ifBlank { type.label },
                            type = type,
                            baseUrl = baseUrl,
                            username = form["username"].orEmpty().trim(),
                            secret = form["secret"].orEmpty().trim(),
                            userId = form["userId"].orEmpty().trim(),
                            enabled = true,
                            lossless = true,
                        )
                        onAddRepo(repo)
                        message = "Added repository: ${repo.name}"
                    } else {
                        message = "Please enter a valid http:// or https:// URL."
                    }
                } else if (action == "play") {
                    val streamUrl = form["streamUrl"].orEmpty().trim()
                    val title = form["title"].orEmpty().trim().ifBlank { "Direct Stream" }
                    if (streamUrl.startsWith("http://") || streamUrl.startsWith("https://")) {
                        onPlayUrl(streamUrl, title)
                        message = "Sent stream to TV: $title"
                    } else {
                        message = "Please enter a valid stream URL."
                    }
                } else if (action == "oauth") {
                    val cid = form["clientId"].orEmpty().trim()
                    val sec = form["clientSecret"].orEmpty().trim()
                    if (cid.isNotBlank() && sec.isNotBlank()) {
                        onSaveOAuthClient(cid, sec)
                        message = "Saved Google OAuth TV credentials! Showing your sign-in code on device…"
                    } else {
                        message = "Please enter both Client ID and Client Secret."
                    }
                } else if (action == "artists") {
                    val csv = form["artists"].orEmpty().trim()
                    if (csv.isNotBlank()) {
                        onSaveArtists(csv)
                        message = "Saved favorite artists! Refreshing your TV suggestions…"
                    } else {
                        message = "Please enter at least one artist or mood."
                    }
                } else if (action == "playlist") {
                    val link = form["link"].orEmpty().trim()
                    val title = form["title"].orEmpty().trim()
                    val id = extractPlaylistId(link)
                    if (id != null) {
                        onAddPlaylistLink(id, title)
                        message = "Added playlist to TV! Loading tracks…"
                    } else {
                        message = "Paste a valid YouTube Music playlist Share link (with ?list=...)."
                    }
                } else if (action == "ytauth") {
                    val rawCookie = form["cookie"].orEmpty().trim()
                        .removePrefix("Cookie:").removePrefix("cookie:").trim()
                    val authHeader = form["authHeader"].orEmpty().trim()
                    when {
                        rawCookie.isBlank() && authHeader.isBlank() -> {
                            isError = true
                            message = "No cookie detected. Please follow the instructions."
                        }
                        rawCookie.isNotBlank() &&
                            !rawCookie.contains("SAPISID=") &&
                            !rawCookie.contains("__Secure-3PAPISID=") &&
                            !rawCookie.contains("__Secure-1PAPISID=") &&
                            authHeader.isBlank() -> {
                            isError = true
                            message = "No SAPISID cookie detected. Copy the full Cookie header from music.youtube.com (must include SAPISID or __Secure-3PAPISID)."
                        }
                        else -> {
                            onSaveYtAuth(rawCookie, authHeader)
                            message = "Signed in! This TV is connecting and loading your YouTube Music suggestions…"
                        }
                    }
                } else if (action == "signout") {
                    onSaveYtAuth("", "")
                    message = "Signed out of YouTube Music on device."
                }
            }

            val html = buildHtml(message, isError)
            val bodyBytes = html.toByteArray(Charsets.UTF_8)
            val resp = buildString {
                append("HTTP/1.1 200 OK\r\n")
                append("Content-Type: text/html; charset=utf-8\r\n")
                append("Content-Length: ${bodyBytes.size}\r\n")
                append("Connection: close\r\n\r\n")
            }
            s.getOutputStream().apply {
                write(resp.toByteArray(Charsets.UTF_8))
                write(bodyBytes)
                flush()
            }
        }
    }

    private fun parseForm(body: String): Map<String, String> =
        body.split('&')
            .mapNotNull { pair ->
                val idx = pair.indexOf('=')
                if (idx <= 0) null
                else URLDecoder.decode(pair.substring(0, idx), "UTF-8") to
                    URLDecoder.decode(pair.substring(idx + 1), "UTF-8")
            }
            .toMap()

    private fun localIpv4(): String? = runCatching {
        NetworkInterface.getNetworkInterfaces().toList()
            .filter { it.isUp && !it.isLoopback }
            .flatMap { it.inetAddresses.toList() }
            .firstOrNull { it is Inet4Address && !it.isLoopbackAddress }
            ?.hostAddress
    }.getOrNull()

    private fun buildHtml(msg: String, isError: Boolean = false): String = """
        <!doctype html>
        <html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
        <title>SoundWave Sign-In</title>
        <style>
          body{margin:0;padding:24px;font-family:system-ui,-apple-system,sans-serif;background:#0B0C10;color:#F2F4F8;}
          .wrap{max-width:460px;margin:0 auto;}
          .brand{display:flex;align-items:center;gap:10px;margin-bottom:6px;}
          .badge{width:34px;height:34px;border-radius:10px;background:#FA2D48;display:flex;align-items:center;justify-content:center;font-weight:800;font-size:18px;}
          h1{font-size:22px;margin:0;} p{color:#9AA3B2;font-size:13.5px;line-height:1.45;margin:0 0 14px;}
          ol{margin:0 0 14px;padding-left:18px;color:#C8CDD8;font-size:13px;line-height:1.55;}
          .card{background:#151822;border:1px solid #262B3A;border-radius:16px;padding:18px;margin-bottom:14px;}
          h2{font-size:16px;margin:0 0 8px;color:#fff;}
          label{display:block;font-size:12px;color:#9AA3B2;margin:10px 0 4px;}
          input,select,textarea{width:100%;box-sizing:border-box;padding:11px 12px;border-radius:10px;border:1px solid #2E3446;background:#0E1017;color:#fff;font-size:13.5px;font-family:inherit;}
          textarea{min-height:92px;resize:vertical;}
          button,.btn-yt{margin-top:12px;display:block;width:100%;box-sizing:border-box;text-align:center;text-decoration:none;padding:12px;border:0;border-radius:10px;background:#FA2D48;color:#fff;font-weight:600;font-size:14.5px;cursor:pointer;}
          .btn-yt{background:#fff;color:#111;margin:8px 0 14px;}
          .ok{padding:12px 14px;border-radius:12px;background:#132B27;border:1px solid #2B6B5F;color:#7FF0D8;margin-bottom:16px;font-size:13.5px;}
          .err{padding:12px 14px;border-radius:12px;background:#2E161B;border:1px solid #8A2D3E;color:#FF94A6;margin-bottom:16px;font-size:13.5px;}
          summary{cursor:pointer;color:#C8CDD8;font-size:13.5px;font-weight:600;}
        </style></head><body><div class="wrap">
        <div class="brand"><div class="badge">♫</div><h1>SoundWave</h1></div>
        <p>Follow the steps below. This TV signs in by itself.</p>
        ${if (msg.isNotBlank()) "<div class=\"${if (isError) "err" else "ok"}\">${msg.replace("<", "&lt;")}</div>" else ""}
        <div class="card" style="border-color:#FA2D4880;">
          <h2>Sign in with YouTube Music Cookie</h2>
          <a class="btn-yt" href="https://music.youtube.com" target="_blank" rel="noopener">Open YouTube Music ↗</a>
          <ol>
            <li>Sign in on <b>music.youtube.com</b> in a browser.</li>
            <li>Copy your session <b>Cookie</b> header (contains <code>SAPISID</code> or <code>__Secure-3PAPISID</code>).</li>
            <li>Paste it below and tap <b>Connect TV</b> — no Google Cloud setup needed.</li>
          </ol>
          <form method="POST"><input type="hidden" name="action" value="ytauth">
            <textarea name="cookie" placeholder="Paste SAPISID / Session Cookie here..."></textarea>
            <button type="submit">Connect TV</button>
          </form>
        </div>
        <details class="card"><summary>Option 2: Google Device Code (google.com/device)</summary>
          <p style="font-size:12px;margin:10px 0 8px;">In Google Cloud Console: enable <b>YouTube Data API v3</b> → create <b>OAuth Client ID</b> → type <b>TVs and Limited Input devices</b> → paste once.</p>
          <form method="POST"><input type="hidden" name="action" value="oauth">
          <label>OAuth Client ID</label><input name="clientId" placeholder="123456-xxxx.apps.googleusercontent.com" required>
          <label>OAuth Client Secret</label><input name="clientSecret" type="password" placeholder="GOCSPX-..." required>
          <button type="submit" style="background:#4FA3FF;">Save & Get Code on device</button></form>
        </details>
        <details class="card"><summary>Quick Personalize & Playlist Share Link</summary>
          <form method="POST" style="margin-top:8px;"><input type="hidden" name="action" value="artists">
          <label>Favorite Artists or Moods (comma-separated)</label>
          <input name="artists" placeholder="Arijit Singh, The Weeknd, Anirudh, Lofi" required>
          <button type="submit" style="background:#FA2D48;">Save My Taste & Build Mixes</button></form>
          <hr style="border:0;border-top:1px solid #262B3A;margin:16px 0;">
          <form method="POST"><input type="hidden" name="action" value="playlist">
          <label>Import YouTube Music Playlist (Share → Copy Link)</label>
          <input name="link" placeholder="https://music.youtube.com/playlist?list=..." required>
          <label>Custom Name (optional)</label>
          <input name="title" placeholder="My Favorites">
          <button type="submit" style="background:#34D399;color:#000;">Add Playlist to TV</button></form>
        </details>
        <details class="card"><summary>Add Lossless Repository (Subsonic / Jellyfin / Addon)</summary>
          <form method="POST" style="margin-top:8px;"><input type="hidden" name="action" value="repo">
          <label>Type</label><select name="type">
            <option value="JSON_ADDON">JSON Addon Manifest (manifest.json)</option>
            <option value="SUBSONIC">Subsonic / OpenSubsonic / Navidrome</option>
            <option value="JELLYFIN">Jellyfin</option>
            <option value="PIPED">Piped Instance (YT Music audio)</option>
            <option value="INVIDIOUS">Invidious Instance (YT Music audio)</option>
          </select>
          <label>Display Name</label><input name="name" placeholder="My Lossless Repo">
          <label>Server / Manifest URL</label><input name="url" placeholder="https://example.com/manifest.json" required>
          <label>Username (Subsonic only)</label><input name="username" placeholder="Optional">
          <label>Password / API Key / Token</label><input name="secret" type="password" placeholder="Optional">
          <label>User ID (Jellyfin optional)</label><input name="userId" placeholder="Optional">
          <button type="submit" style="background:#34D399;color:#000;">Add Repository to TV</button></form>
        </details>
        <details class="card"><summary>Play Direct Stream URL</summary>
          <form method="POST" style="margin-top:8px;"><input type="hidden" name="action" value="play">
          <label>Title</label><input name="title" placeholder="FLAC Radio / Track">
          <label>Stream URL (.flac, .mp3, .m3u8, .opus)</label><input name="streamUrl" placeholder="https://..." required>
          <button type="submit" style="background:#4FA3FF;">Play on device</button></form>
        </details>
        </div></body></html>
    """.trimIndent()
}

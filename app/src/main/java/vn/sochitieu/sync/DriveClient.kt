package vn.sochitieu.sync

import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class DriveException(message: String, val code: Int = 0) : IOException(message)

/**
 * Gọi Google Drive REST API v3 trực tiếp, chỉ trong thư mục dữ liệu ẩn của app (appDataFolder):
 * app không thấy file nào khác của bạn và bạn cũng không thấy file này trong Drive thường.
 */
class DriveClient(private val token: String) {

    data class RemoteFile(val id: String)

    fun listFiles(): List<RemoteFile> {
        val q = URLEncoder.encode("name = '$FILE_NAME' and trashed = false", "UTF-8")
        val body = request(
            "GET",
            "$API/files?spaces=appDataFolder&q=$q&orderBy=createdTime&pageSize=20&fields=files(id)"
        )
        val arr = JSONObject(body).optJSONArray("files") ?: return emptyList()
        return List(arr.length()) { RemoteFile(arr.getJSONObject(it).getString("id")) }
    }

    fun download(id: String): String = request("GET", "$API/files/$id?alt=media")

    fun create(content: String): String {
        val boundary = "sct" + System.nanoTime()
        val meta = JSONObject().put("name", FILE_NAME).put("parents", org.json.JSONArray().put("appDataFolder"))
        val payload = "--$boundary\r\n" +
            "Content-Type: application/json; charset=UTF-8\r\n\r\n" +
            meta.toString() + "\r\n" +
            "--$boundary\r\n" +
            "Content-Type: application/json; charset=UTF-8\r\n\r\n" +
            content + "\r\n" +
            "--$boundary--"
        val resp = request(
            "POST",
            "$UPLOAD/files?uploadType=multipart&fields=id",
            body = payload,
            contentType = "multipart/related; boundary=$boundary"
        )
        return JSONObject(resp).getString("id")
    }

    fun update(id: String, content: String) {
        request(
            "POST",
            "$UPLOAD/files/$id?uploadType=media&fields=id",
            body = content,
            contentType = "application/json; charset=UTF-8",
            methodOverride = "PATCH"
        )
    }

    fun delete(id: String) {
        request("DELETE", "$API/files/$id")
    }

    private fun request(
        method: String,
        url: String,
        body: String? = null,
        contentType: String? = null,
        methodOverride: String? = null
    ): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = method
            conn.connectTimeout = 20_000
            conn.readTimeout = 60_000
            conn.setRequestProperty("Authorization", "Bearer $token")
            conn.setRequestProperty("Accept", "application/json")
            if (methodOverride != null) conn.setRequestProperty("X-HTTP-Method-Override", methodOverride)
            if (body != null) {
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", contentType ?: "application/json")
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.use { it.readBytes().toString(Charsets.UTF_8) } ?: ""
            if (code !in 200..299) throw DriveException(text.take(300), code)
            return text
        } finally {
            conn.disconnect()
        }
    }

    private companion object {
        const val API = "https://www.googleapis.com/drive/v3"
        const val UPLOAD = "https://www.googleapis.com/upload/drive/v3"
        const val FILE_NAME = "sochitieu-sync.json"
    }
}

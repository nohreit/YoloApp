package com.primal.yoloapp

import android.content.Context
import android.net.Uri
import android.util.Log
import android.widget.Toast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject


// Reuse one OkHttpClient
private val httpClient: OkHttpClient by lazy { OkHttpClient() }

// 🔧 Change this to your YOLOv8n server URL
private const val YOLO_SERVER_URL = "http://54.173.133.255:7860/infer"

fun uploadImageToServer(context: Context, uri: Uri) {
    val contentResolver = context.contentResolver

    print(contentResolver)

    CoroutineScope(Dispatchers.IO).launch {
        try {
            val inputStream = contentResolver.openInputStream(uri)
            if (inputStream == null) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Failed to read image", Toast.LENGTH_SHORT).show()
                }
                return@launch
            }

            val bytes = inputStream.readBytes()
            inputStream.close()

            val mediaType = "image/jpeg".toMediaType()
            val imageRequestBody = bytes.toRequestBody(mediaType)

            val multipartBody = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart(
                    "file",          // 🔴 must match your FastAPI param
                    "capture.jpg",
                    imageRequestBody
                )
                .build()

            val request = Request.Builder()
                .url(YOLO_SERVER_URL)
                .post(multipartBody)
                .build()

            val response = httpClient.newCall(request).execute()
            val responseBody = response.body?.string()

            withContext(Dispatchers.Main) {
                if (!response.isSuccessful || responseBody == null) {
                    Log.e("CameraXApp", "YOLO error ${response.code}: $responseBody")
                    Toast.makeText(
                        context,
                        "YOLO error: ${response.code}",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@withContext
                }

                // 🧠 Parse JSON from your FastAPI server
                try {
                    val json = JSONObject(responseBody)
                    val latencyMs = json.optInt("latency_ms", -1)
                    val detections = json.optJSONArray("detections")
                    val count = detections?.length() ?: 0

                    Log.d("CameraXApp", "YOLO detections: $responseBody")

                    Toast.makeText(
                        context,
                        "Detections: $count • ${latencyMs}ms",
                        Toast.LENGTH_LONG
                    ).show()

                    // Later: store detections in state to draw boxes in UI

                } catch (e: Exception) {
                    Log.e("CameraXApp", "JSON parse error", e)
                    Toast.makeText(
                        context,
                        "Parse error: ${e.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        } catch (e: Exception) {
            Log.e("CameraXApp", "Upload failed", e)
            withContext(Dispatchers.Main) {
                Toast.makeText(
                    context,
                    "Upload failed: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
}


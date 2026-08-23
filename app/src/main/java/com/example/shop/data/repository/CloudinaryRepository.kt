package com.example.shop.data.repository

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.shop.data.api.CloudinaryApi
import com.example.shop.model.CloudinaryResponse
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okio.BufferedSink
import retrofit2.HttpException
import java.io.InputStream

private const val TAG = "CloudinaryUpload"

class ProgressRequestBody(
    private val contentType: MediaType?,
    private val bytes: ByteArray,
    private val onProgress: (Float) -> Unit
) : RequestBody() {

    override fun contentType(): MediaType? = contentType

    override fun contentLength(): Long = bytes.size.toLong()

    override fun writeTo(sink: BufferedSink) {
        val totalBytes = contentLength()
        var bytesWritten = 0L
        val bufferSize = 2048

        var offset = 0

        while (offset < bytes.size) {

            val toWrite = minOf(bufferSize, bytes.size - offset)

            sink.write(bytes, offset, toWrite)

            offset += toWrite
            bytesWritten += toWrite

            onProgress(bytesWritten.toFloat() / totalBytes.toFloat())
        }
    }
}

class CloudinaryRepository(
    private val api: CloudinaryApi,
    private val uploadPreset: String = "circle_shop_preset"
) {

    suspend fun uploadMedia(
        context: Context,
        uri: Uri,
        isImage: Boolean,
        onProgress: (Float) -> Unit
    ): CloudinaryResponse {

        Log.e(TAG, "uploadMedia() called")
        Log.e(TAG, "URI = $uri")

        val bytes = try {
            readBytes(context, uri)
        } catch (e: Exception) {
            Log.e(TAG, "Error reading file", e)
            throw Exception("Failed reading file: ${e.message}")
        }

        val mimeType =
            context.contentResolver.getType(uri)
                ?: if (isImage) "image/jpeg" else "video/mp4"

        Log.e(TAG, "MimeType = $mimeType")
        Log.e(TAG, "File size = ${bytes.size}")

        val requestBody =
            ProgressRequestBody(
                mimeType.toMediaTypeOrNull(),
                bytes,
                onProgress
            )

        val fileName =
            if (isImage) "image.jpg"
            else "video.mp4"

        val filePart =
            MultipartBody.Part.createFormData(
                "file",
                fileName,
                requestBody
            )

        // Create upload_preset as RequestBody to match CloudinaryApi definition
        val uploadPresetRequestBody = uploadPreset.toRequestBody("text/plain".toMediaTypeOrNull())

        return try {

            Log.e(TAG, "Calling Cloudinary...")
            Log.e(TAG, "Using preset: $uploadPreset")

            val response =
                api.uploadFile(
                    uploadPresetRequestBody,
                    filePart
                )

            Log.e(TAG, "UPLOAD SUCCESS")
            Log.e(TAG, response.secureUrl)

            response

        } catch (e: HttpException) {

            val errorBody =
                e.response()?.errorBody()?.string()

            Log.e(
                TAG,
                "HTTP ${e.code()} : $errorBody"
            )

            throw Exception(
                "Upload failed: $errorBody"
            )

        } catch (e: Exception) {

            Log.e(
                TAG,
                "GENERAL ERROR",
                e
            )

            throw e
        }
    }

    private fun readBytes(
        context: Context,
        uri: Uri
    ): ByteArray {

        val inputStream: InputStream =
            context.contentResolver.openInputStream(uri)
                ?: throw Exception("Cannot open file")

        return try {

            inputStream.readBytes()

        } finally {

            inputStream.close()
        }
    }
}

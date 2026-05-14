package com.cartlogai.android.ui.camera

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.util.Base64
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageProxy
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cartlogai.android.data.model.*
import com.cartlogai.android.data.network.ApiService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream

data class CameraUiState(
    val isFrontCamera: Boolean = true,
    val isFlashOn: Boolean = false,
    val isProcessing: Boolean = false,
    val chatMessages: List<ChatMessageUi> = emptyList(),
    val searchResults: SearchResults? = null,
    val conversationHistory: List<Map<String, Any>> = emptyList(),
    val conversationId: Int? = null,
    val currentMessage: String = "",
    val error: String? = null
)

data class ChatMessageUi(
    val role: String,
    val content: String,
    val imageBase64: String? = null
)

class CameraViewModel(private val apiService: ApiService) : ViewModel() {

    private val _uiState = MutableStateFlow(CameraUiState())
    val uiState: StateFlow<CameraUiState> = _uiState

    fun toggleCamera() {
        _uiState.value = _uiState.value.copy(isFrontCamera = !_uiState.value.isFrontCamera)
    }

    fun toggleFlash() {
        _uiState.value = _uiState.value.copy(isFlashOn = !_uiState.value.isFlashOn)
    }

    fun onMessageChange(value: String) {
        _uiState.value = _uiState.value.copy(currentMessage = value)
    }

    fun sendTextMessage() {
        val message = _uiState.value.currentMessage.trim()
        if (message.isEmpty()) return
        _uiState.value = _uiState.value.copy(currentMessage = "")
        sendToBackend(message, null)
    }

    fun sendImageMessage(imageProxy: ImageProxy) {
        val base64 = imageProxyToBase64(imageProxy)
        imageProxy.close()

        if (base64 != null) {
            val message = _uiState.value.currentMessage.ifBlank { "What is this? Find it for me." }
            _uiState.value = _uiState.value.copy(currentMessage = "")
            sendToBackend(message, base64)
        }
    }

    fun clearResults() {
        _uiState.value = _uiState.value.copy(
            searchResults = null,
            chatMessages = emptyList(),
            conversationHistory = emptyList(),
            conversationId = null,
            error = null
        )
    }

    private fun sendToBackend(message: String, imageBase64: String?) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isProcessing = true,
                error = null,
                chatMessages = _uiState.value.chatMessages + ChatMessageUi("user", message, imageBase64)
            )

            try {
                val request = ChatRequest(
                    message = message,
                    conversation_id = _uiState.value.conversationId,
                    history = _uiState.value.conversationHistory,
                    image_data = imageBase64
                )

                val response = apiService.chat(request)

                if (response.isSuccessful) {
                    val body = response.body()!!
                    _uiState.value = _uiState.value.copy(
                        isProcessing = false,
                        chatMessages = _uiState.value.chatMessages + ChatMessageUi("assistant", body.message),
                        conversationHistory = body.history,
                        conversationId = body.conversation_id,
                        searchResults = body.results
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        isProcessing = false,
                        error = "Server error: ${response.code()}"
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isProcessing = false,
                    error = "Connection failed: ${e.localizedMessage}"
                )
            }
        }
    }

    private fun imageProxyToBase64(imageProxy: ImageProxy): String? {
        return try {
            val buffer = imageProxy.planes[0].buffer
            val bytes = ByteArray(buffer.remaining())
            buffer.get(bytes)

            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            val rotated = rotateBitmap(bitmap, imageProxy.imageInfo.rotationDegrees.toFloat())

            val outputStream = ByteArrayOutputStream()
            rotated.compress(Bitmap.CompressFormat.JPEG, 80, outputStream)
            Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun rotateBitmap(bitmap: Bitmap, degrees: Float): Bitmap {
        if (degrees == 0f) return bitmap
        val matrix = Matrix()
        matrix.postRotate(degrees)
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}

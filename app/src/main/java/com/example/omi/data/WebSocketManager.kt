package com.example.omi.data

import android.util.Base64
import android.util.Log
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import java.util.concurrent.TimeUnit

//This is the websocket connection implementation.
// It opens connection, tracks connection state (connected, disconnected etc)
// sends data to server in JSON format
// send audio in wav file, convert it to a base 64 byte string and transmit over the connection
// recieve data from server. Listen for incoming messages, listen for incoming audio files
//
//
//
//
//
//
//
//

class AudioWebSocketManager(
    private val onSeparatedAudioReceived: (Map<String, ByteArray>) -> Unit, //triggered when processed audio returns. passes a map where keys are labels, and values are byte arrays for the audio
    private val onStatusChanged: (String) -> Unit //listens for updates. either connected or "error"
) {

    private val client = OkHttpClient.Builder()
        .readTimeout(0, TimeUnit.MILLISECONDS) //timeout set to 0 so that connection remains open constantly
        .build()

    private var webSocket: WebSocket? = null //this websocket connection is null until connect() is called

    fun connect(serverUrl: String) {
        // e.g., "ws://YOUR_EC2_PUBLIC_IP:8000/audio_transfer"
        val request = Request.Builder()
            .url(serverUrl)
            .build()

        webSocket = client.newWebSocket(
            request,
            object :
                WebSocketListener() { //starts socket handshake in background. the listener reacts to events from server
                override fun onOpen(
                    webSocket: WebSocket,
                    response: Response
                ) { //this function fires when server approves connection. calls onstatuschanged to let app know connected successfully
                    Log.d("WebSocket", "Connected to AudioSep endpoint.")
                    onStatusChanged("Connected")
                }

                override fun onMessage(
                    webSocket: WebSocket,
                    text: String
                ) { //when server sends back message
                    Log.d("WebSocket", "Received separated audio JSON response from server.")
                    try {
                        val responseJson = JSONObject(text) //convert raw text into json object
                        val resultCodeMap =
                            mutableMapOf<String, ByteArray>() //creates map to store label and audio bytes

                        // Loop through returned categories (e.g., "speech", "guitar")
                        val keys =
                            responseJson.keys()  //these are all the keys in the json which are the labels
                        while (keys.hasNext()) { //iterates all the keys
                            val category = keys.next()
                            val base64Audio =
                                responseJson.getString(category) //extracts bse64 text string of audio

                            // Decode Base64 string back into raw audio bytes
                            val audioBytes = Base64.decode(
                                base64Audio,
                                Base64.NO_WRAP
                            ) //converts bse64 txt string to audio bytes (bytearray)
                            resultCodeMap[category] =
                                audioBytes //store byte array in map with its label name
                        }

                        // Return the map of separated category audio byte arrays
                        onSeparatedAudioReceived(resultCodeMap)

                    } catch (e: Exception) {
                        Log.e("WebSocket", "Error parsing server JSON response", e)
                    }
                }

                override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                    onStatusChanged("Disconnected") //handles closign of server
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    Log.e("WebSocket", "Connection error: ${t.message}", t)
                    onStatusChanged("Error: ${t.message}") //handles network failures, reports the error string to app
                }
            })
    }


    fun sendAudioForSeparation(wavBytes: ByteArray, categories: List<String>) { //to send audio to server
        try {
            // 1. Convert raw audio file bytes to Base64 string
            val base64Audio = Base64.encodeToString(wavBytes, Base64.NO_WRAP)

            // 2. Build categories JSON array
            val categoriesJsonArray = org.json.JSONArray()
            categories.forEach { categoriesJsonArray.put(it) }

            // 3. Assemble full JSON object
            val requestPayload = JSONObject().apply {
                put("categories", categoriesJsonArray)
                put("pcm_audio", base64Audio)
            }

            // 4. Send as Text over WebSocket
            webSocket?.send(requestPayload.toString())
            Log.d("WebSocket", "Audio payload sent successfully.")

        } catch (e: Exception) {
            Log.e("WebSocket", "Failed to encode and send audio payload", e)
        }
    }

    fun disconnect() {
        webSocket?.close(1000, "Client closing")
    }
}

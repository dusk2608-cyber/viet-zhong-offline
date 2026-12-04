package com.vietzhong.offline.engine

interface TokenCallback {
    fun onTokenBytes(bytes: ByteArray)
}

object LlamaBridge {
    init {
        System.loadLibrary("llama_android")
    }

    external fun initModel(modelPath: String, nThreads: Int): Long
    external fun freeModel(handle: Long)
    external fun generateStream(
        handle: Long,
        prompt: String,
        maxTokens: Int,
        callback: TokenCallback
    ): Int
    external fun stopGeneration()
}

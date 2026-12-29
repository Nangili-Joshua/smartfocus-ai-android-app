package com.smartfocus.ai.classifier

import android.content.Context
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt
import org.tensorflow.lite.Interpreter

/** Gives a title a number between 0 (entertainment) and 1 (learning). */
fun interface TitleModel {
    fun score(title: String): Float
}

/** Runs title_classifier.tflite with LiteRT (formerly TensorFlow Lite), entirely on the phone. */
class LiteRtTitleModel(private val context: Context) : TitleModel {
    private val input = ByteBuffer.allocateDirect(TITLE_SLOTS * Float.SIZE_BYTES).order(ByteOrder.nativeOrder())
    private val output = arrayOf(FloatArray(1))

    // Loaded when the first title arrives, so the app itself starts without delay.
    private val interpreter by lazy {
        val bytes = context.assets.open("title_classifier.tflite").use { it.readBytes() }
        val model = ByteBuffer.allocateDirect(bytes.size).order(ByteOrder.nativeOrder()).put(bytes)
        model.rewind()
        Interpreter(model, Interpreter.Options().setNumThreads(1))
    }

    @Synchronized
    override fun score(title: String): Float {
        val slots = titleSlots(title)
        for (position in 0 until TITLE_SLOTS) input.putFloat(position * Float.SIZE_BYTES, 0f)
        // Long titles must not count for more than short ones.
        val value = 1f / sqrt(slots.size.coerceAtLeast(1).toFloat())
        slots.forEach { input.putFloat(it * Float.SIZE_BYTES, value) }
        input.rewind()
        interpreter.run(input, output)
        return output[0][0]
    }
}

package com.example.utils

import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import java.nio.ByteBuffer

class MotionAnalyzer(
    var sensitivityThreshold: Float = 0.12f, // 12% change threshold
    private val onMotionDetected: (delta: Float) -> Unit
) : ImageAnalysis.Analyzer {

    private var previousLumaBuffer: ByteArray? = null
    private var lastAnalysisTimestamp = 0L

    override fun analyze(image: ImageProxy) {
        val currentTimestamp = System.currentTimeMillis()
        // Limit analysis to 5 times per second for CPU efficiency
        if (currentTimestamp - lastAnalysisTimestamp < 200) {
            image.close()
            return
        }
        lastAnalysisTimestamp = currentTimestamp

        val planes = image.planes
        if (planes.isEmpty()) {
            image.close()
            return
        }

        val yBuffer: ByteBuffer = planes[0].buffer
        val data = ByteArray(yBuffer.remaining())
        yBuffer.get(data)

        val previous = previousLumaBuffer
        if (previous != null && previous.size == data.size) {
            // Downsample pixel comparison (e.g., every 8th pixel) for performance
            var changedPixels = 0
            val totalSamples = data.size / 8
            if (totalSamples > 0) {
                for (i in 0 until data.size step 8) {
                    val diff = Math.abs((data[i].toInt() and 0xFF) - (previous[i].toInt() and 0xFF))
                    if (diff > 25) { // Pixel value change threshold
                        changedPixels++
                    }
                }

                val deltaRatio = changedPixels.toFloat() / totalSamples.toFloat()
                if (deltaRatio >= sensitivityThreshold) {
                    onMotionDetected(deltaRatio)
                }
            }
        }

        previousLumaBuffer = data
        image.close()
    }
}

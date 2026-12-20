package ar.com.westsoft.hearttissue.gl

import ar.com.westsoft.hearttissue.CellType
import ar.com.westsoft.hearttissue.ChannelState
import java.nio.ByteBuffer
import java.nio.ByteOrder

internal data class CurvePoint(val duration: Int, val voltage: Double)

internal class ChannelGpuSpec(
    val cellType: CellType,
    val alphaValues: FloatArray,
    val inactivationThreshold: Float,
    val activationThreshold: Float,
    val selfWeight: Float,
    val neighborWeight: Float,
    val isDead: Boolean,
    val restingArgb: Long,
    val openArgb: Long,
    val inactiveArgb: Long
)

internal data class CompiledChannelData(
    val alphaBuffer: ByteBuffer,
    val channelParamsBuffer: ByteBuffer
)

internal object TissueChannelConfig {
    const val CELL_STRIDE_BYTES = 32
    const val CELL_CHARGE_BYTE_OFFSET = 20
    const val CHANNEL_PARAMS_STRIDE_BYTES = 80

    const val DEFAULT_STEP = 700
    const val DEFAULT_VM = -70f
    const val DEFAULT_CHARGE = -70f

    private const val COLOR_MYO_RESTING = 0xFF0D47A1L
    private const val COLOR_AUTO_RESTING = 0xFF90CAF9L
    private const val COLOR_FAST_RESTING = 0xFF2196F3L
    private const val COLOR_DEAD = 0xFF000000L
    private const val COLOR_OPEN = 0xFFF9C80EL
    private const val COLOR_INACTIVE = 0xFFEA3546L

    fun buildCompiledChannelData(): CompiledChannelData {
        val specs = listOf(
            ChannelGpuSpec(
                cellType = CellType.MYOCELL,
                alphaValues = buildAlphaVector(myoPairs()) { (it + 20.0) * 1.3 },
                inactivationThreshold = -55f,
                activationThreshold = 0f,
                selfWeight = 0.4f,
                neighborWeight = 0.075f,
                isDead = false,
                restingArgb = COLOR_MYO_RESTING,
                openArgb = COLOR_OPEN,
                inactiveArgb = COLOR_INACTIVE
            ),
            ChannelGpuSpec(
                cellType = CellType.AUTOCELL,
                alphaValues = buildAlphaVector(autoPairs()) { (it + 10.0) * 1.3 },
                inactivationThreshold = -45f,
                activationThreshold = 0f,
                selfWeight = 0.6f,
                neighborWeight = 0.05f,
                isDead = false,
                restingArgb = COLOR_AUTO_RESTING,
                openArgb = COLOR_OPEN,
                inactiveArgb = COLOR_INACTIVE
            ),
            ChannelGpuSpec(
                cellType = CellType.FASTCELL,
                alphaValues = buildAlphaVector(fastPairs()) { (it + 20.0) * 1.3 },
                inactivationThreshold = -55f,
                activationThreshold = 0f,
                selfWeight = 0.4f,
                neighborWeight = 0.075f,
                isDead = false,
                restingArgb = COLOR_FAST_RESTING,
                openArgb = COLOR_OPEN,
                inactiveArgb = COLOR_INACTIVE
            ),
            ChannelGpuSpec(
                cellType = CellType.DEADCELL,
                alphaValues = buildAlphaVector(deadPairs()) { it },
                inactivationThreshold = -55f,
                activationThreshold = 0f,
                selfWeight = 0f,
                neighborWeight = 0f,
                isDead = true,
                restingArgb = COLOR_DEAD,
                openArgb = COLOR_DEAD,
                inactiveArgb = COLOR_DEAD
            )
        ).sortedBy { it.cellType.value }

        val totalAlphaFloats = specs.sumOf { it.alphaValues.size }
        val alphaBuffer = ByteBuffer
            .allocateDirect(totalAlphaFloats * Float.SIZE_BYTES)
            .order(ByteOrder.nativeOrder())

        val paramsBuffer = ByteBuffer
            .allocateDirect(specs.size * CHANNEL_PARAMS_STRIDE_BYTES)
            .order(ByteOrder.nativeOrder())

        var currentOffset = 0
        for (spec in specs) {
            for (v in spec.alphaValues) {
                alphaBuffer.putFloat(v)
            }

            paramsBuffer.putInt(currentOffset)
            paramsBuffer.putInt(spec.alphaValues.size)
            paramsBuffer.putFloat(spec.inactivationThreshold)
            paramsBuffer.putFloat(spec.activationThreshold)
            paramsBuffer.putFloat(spec.selfWeight)
            paramsBuffer.putFloat(spec.neighborWeight)
            paramsBuffer.putInt(if (spec.isDead) 1 else 0)
            paramsBuffer.putInt(0) // _pad
            putArgbAsVec4(paramsBuffer, spec.restingArgb)
            putArgbAsVec4(paramsBuffer, spec.openArgb)
            putArgbAsVec4(paramsBuffer, spec.inactiveArgb)

            currentOffset += spec.alphaValues.size
        }

        alphaBuffer.flip()
        paramsBuffer.flip()
        return CompiledChannelData(alphaBuffer = alphaBuffer, channelParamsBuffer = paramsBuffer)
    }

    fun createInitialGridBuffer(cols: Int, rows: Int, depth: Int = 1): ByteBuffer {
        val count = cols * rows * depth
        val buffer = ByteBuffer
            .allocateDirect(count * CELL_STRIDE_BYTES)
            .order(ByteOrder.nativeOrder())
        repeat(count) {
            putCell(buffer, cellType = CellType.MYOCELL)
        }
        buffer.flip()
        return buffer
    }

    fun createSingleCellBuffer(
        cellType: CellType,
        state: ChannelState = ChannelState.RESTING,
        step: Int = DEFAULT_STEP,
        vm: Float = DEFAULT_VM,
        charge: Float = DEFAULT_CHARGE
    ): ByteBuffer {
        val buffer = ByteBuffer
            .allocateDirect(CELL_STRIDE_BYTES)
            .order(ByteOrder.nativeOrder())
        putCell(buffer, cellType, state, step, vm, charge)
        buffer.flip()
        return buffer
    }

    private fun putCell(
        buffer: ByteBuffer,
        cellType: CellType,
        state: ChannelState = ChannelState.RESTING,
        step: Int = DEFAULT_STEP,
        vm: Float = DEFAULT_VM,
        charge: Float = DEFAULT_CHARGE
    ) {
        buffer.putInt(cellType.value)
        buffer.putInt(state.value)
        buffer.putInt(step)
        buffer.putInt(0) // _pad0
        buffer.putFloat(vm)
        buffer.putFloat(charge)
        buffer.putFloat(0f) // _pad1
        buffer.putFloat(0f) // _pad2
    }

    private fun putArgbAsVec4(buffer: ByteBuffer, argb: Long) {
        val a = ((argb ushr 24) and 0xFF) / 255f
        val r = ((argb ushr 16) and 0xFF) / 255f
        val g = ((argb ushr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        buffer.putFloat(r)
        buffer.putFloat(g)
        buffer.putFloat(b)
        buffer.putFloat(a)
    }

    private fun buildAlphaVector(
        pairs: List<CurvePoint>,
        transform: (Double) -> Double
    ): FloatArray {
        val transformed = pairs.map { CurvePoint(it.duration, transform(it.voltage)) }
        var lastVm = transformed.first().voltage
        val totalSize = 1 + transformed.sumOf { it.duration.coerceAtLeast(0) }
        val result = FloatArray(totalSize)
        var index = 0
        result[index++] = lastVm.toFloat()

        for (pair in transformed) {
            if (pair.duration <= 0) continue
            val deltaVolt = (pair.voltage - lastVm) / pair.duration
            repeat(pair.duration) {
                lastVm += deltaVolt
                result[index++] = lastVm.toFloat()
            }
        }
        return result
    }

    private fun myoPairs(): List<CurvePoint> = listOf(
        CurvePoint(0, -75.0), CurvePoint(5, -70.0),
        CurvePoint(30, 25.0), CurvePoint(5, 10.0), CurvePoint(5, 7.0), CurvePoint(400, 5.0),
        CurvePoint(10, 4.0), CurvePoint(10, 3.0), CurvePoint(10, 2.0), CurvePoint(10, 0.0),
        CurvePoint(10, -2.0), CurvePoint(10, -4.0), CurvePoint(10, -7.0), CurvePoint(10, -11.0),
        CurvePoint(10, -16.0), CurvePoint(10, -22.0), CurvePoint(10, -29.0), CurvePoint(10, -37.0),
        CurvePoint(10, -45.0), CurvePoint(10, -54.0), CurvePoint(10, -62.0), CurvePoint(10, -67.0),
        CurvePoint(10, -71.0), CurvePoint(10, -74.0), CurvePoint(10, -75.0), CurvePoint(10, -75.0),
        CurvePoint(10, -75.0), CurvePoint(10, -75.0), CurvePoint(10, -75.0), CurvePoint(400, -75.0)
    )

    private fun autoPairs(): List<CurvePoint> = listOf(
        CurvePoint(0, -55.0), CurvePoint(15, -53.0), CurvePoint(15, -50.0), CurvePoint(15, -43.0),
        CurvePoint(15, -35.0), CurvePoint(15, -27.0), CurvePoint(15, -17.0), CurvePoint(15, -7.0),
        CurvePoint(15, -1.0), CurvePoint(15, 5.0), CurvePoint(15, 7.0), CurvePoint(15, 8.0),
        CurvePoint(15, 8.0), CurvePoint(15, 8.0), CurvePoint(15, 7.0), CurvePoint(15, 6.0),
        CurvePoint(15, 4.0), CurvePoint(15, 1.0), CurvePoint(15, -2.0), CurvePoint(15, -6.0),
        CurvePoint(15, -10.0), CurvePoint(15, -14.0), CurvePoint(15, -19.0), CurvePoint(15, -24.0),
        CurvePoint(15, -29.0), CurvePoint(15, -34.0), CurvePoint(15, -38.0), CurvePoint(15, -42.0),
        CurvePoint(15, -46.0), CurvePoint(15, -50.0), CurvePoint(15, -54.0), CurvePoint(15, -57.0),
        CurvePoint(15, -60.0), CurvePoint(15, -62.0), CurvePoint(15, -64.0),
        CurvePoint(15, -65.0), CurvePoint(15, -65.0), CurvePoint(10, -65.0), CurvePoint(3000, -12.0)
    )

    private fun fastPairs(): List<CurvePoint> = listOf(
        CurvePoint(0, -75.0), CurvePoint(10, 25.0), CurvePoint(5, 10.0), CurvePoint(5, 7.0),
        CurvePoint(400, 5.0), CurvePoint(10, 4.0), CurvePoint(10, 3.0), CurvePoint(10, 2.0),
        CurvePoint(10, 0.0), CurvePoint(10, -2.0), CurvePoint(10, -4.0), CurvePoint(10, -7.0),
        CurvePoint(10, -11.0), CurvePoint(10, -16.0), CurvePoint(10, -22.0), CurvePoint(10, -29.0),
        CurvePoint(10, -37.0), CurvePoint(10, -45.0), CurvePoint(10, -54.0), CurvePoint(10, -62.0),
        CurvePoint(10, -67.0), CurvePoint(10, -71.0), CurvePoint(10, -74.0), CurvePoint(10, -75.0),
        CurvePoint(10, -75.0), CurvePoint(10, -75.0), CurvePoint(10, -75.0), CurvePoint(10, -75.0),
        CurvePoint(400, -75.0)
    )

    private fun deadPairs(): List<CurvePoint> = listOf(
        CurvePoint(0, -71.5)
    )
}

package ar.com.westsoft.hearttissue.gl

import android.content.Context
import android.opengl.GLES31
import ar.com.westsoft.hearttissue.CellType
import ar.com.westsoft.joyschool.electrictissuesimulator.R
import java.nio.ByteBuffer
import java.nio.ByteOrder

data class GridViewport(
    val left: Int = 0,
    val top: Int = 0,
    val width: Int = 0,
    val height: Int = 0,
    val glBottom: Int = 0
)

internal class TissueGlEngine(
    val cols: Int,
    val rows: Int,
    val depth: Int = 1
) {
    private var membranePotentialProgram = 0
    private var chargeUpdateProgram = 0
    private var syncColorsProgram = 0
    private var renderProgram = 0

    private var cellsBufferId = 0
    private var alphaBufferId = 0
    private var channelParamsBufferId = 0
    private var colorTextureId = 0
    private var quadVaoId = 0

    private var mpColsLoc = -1
    private var mpRowsLoc = -1
    private var mpDepthLoc = -1

    private var cuColsLoc = -1
    private var cuRowsLoc = -1
    private var cuDepthLoc = -1

    private var scColsLoc = -1
    private var scRowsLoc = -1

    private var renderColorTexLoc = -1
    private var renderColsLoc = -1
    private var renderRowsLoc = -1
    private var renderInsetLoc = -1
    private var renderBgColorLoc = -1

    private var isInitialized = false

    private val totalCells: Int get() = cols * rows * depth
    private val totalCellsBytes: Int get() = totalCells * TissueChannelConfig.CELL_STRIDE_BYTES

    fun initialize(context: Context, initialSnapshot: ByteArray?) {
        if (isInitialized) {
            release()
        }

        membranePotentialProgram = GlShaderUtils.createComputeProgram(
            source = GlShaderUtils.loadRawShaderSource(context, R.raw.tissue_membrane_potential),
            label = "tissue_membrane_potential"
        )
        chargeUpdateProgram = GlShaderUtils.createComputeProgram(
            source = GlShaderUtils.loadRawShaderSource(context, R.raw.tissue_charge_update),
            label = "tissue_charge_update"
        )
        syncColorsProgram = GlShaderUtils.createComputeProgram(
            source = GlShaderUtils.loadRawShaderSource(context, R.raw.tissue_sync_colors),
            label = "tissue_sync_colors"
        )
        renderProgram = GlShaderUtils.createGraphicsProgram(
            vertexSource = GlShaderUtils.loadRawShaderSource(context, R.raw.tissue_render_vert),
            fragmentSource = GlShaderUtils.loadRawShaderSource(context, R.raw.tissue_render_frag),
            label = "tissue_render"
        )

        mpColsLoc = GLES31.glGetUniformLocation(membranePotentialProgram, "uCols")
        mpRowsLoc = GLES31.glGetUniformLocation(membranePotentialProgram, "uRows")
        mpDepthLoc = GLES31.glGetUniformLocation(membranePotentialProgram, "uDepth")

        cuColsLoc = GLES31.glGetUniformLocation(chargeUpdateProgram, "uCols")
        cuRowsLoc = GLES31.glGetUniformLocation(chargeUpdateProgram, "uRows")
        cuDepthLoc = GLES31.glGetUniformLocation(chargeUpdateProgram, "uDepth")

        scColsLoc = GLES31.glGetUniformLocation(syncColorsProgram, "uCols")
        scRowsLoc = GLES31.glGetUniformLocation(syncColorsProgram, "uRows")

        renderColorTexLoc = GLES31.glGetUniformLocation(renderProgram, "uColorTex")
        renderColsLoc = GLES31.glGetUniformLocation(renderProgram, "uCols")
        renderRowsLoc = GLES31.glGetUniformLocation(renderProgram, "uRows")
        renderInsetLoc = GLES31.glGetUniformLocation(renderProgram, "uInsetFraction")
        renderBgColorLoc = GLES31.glGetUniformLocation(renderProgram, "uBackgroundColor")

        val buffers = IntArray(3)
        GLES31.glGenBuffers(3, buffers, 0)
        cellsBufferId = buffers[0]
        alphaBufferId = buffers[1]
        channelParamsBufferId = buffers[2]

        val initialCellsBuffer = if (initialSnapshot != null && initialSnapshot.size == totalCellsBytes) {
            ByteBuffer.allocateDirect(totalCellsBytes)
                .order(ByteOrder.nativeOrder())
                .apply {
                    put(initialSnapshot)
                    flip()
                }
        } else {
            TissueChannelConfig.createInitialGridBuffer(cols, rows, depth)
        }

        GLES31.glBindBuffer(GLES31.GL_SHADER_STORAGE_BUFFER, cellsBufferId)
        GLES31.glBufferData(
            GLES31.GL_SHADER_STORAGE_BUFFER,
            totalCellsBytes,
            initialCellsBuffer,
            GLES31.GL_DYNAMIC_DRAW
        )

        val compiledChannelData = TissueChannelConfig.buildCompiledChannelData()

        GLES31.glBindBuffer(GLES31.GL_SHADER_STORAGE_BUFFER, alphaBufferId)
        GLES31.glBufferData(
            GLES31.GL_SHADER_STORAGE_BUFFER,
            compiledChannelData.alphaBuffer.remaining(),
            compiledChannelData.alphaBuffer,
            GLES31.GL_STATIC_DRAW
        )

        GLES31.glBindBuffer(GLES31.GL_SHADER_STORAGE_BUFFER, channelParamsBufferId)
        GLES31.glBufferData(
            GLES31.GL_SHADER_STORAGE_BUFFER,
            compiledChannelData.channelParamsBuffer.remaining(),
            compiledChannelData.channelParamsBuffer,
            GLES31.GL_STATIC_DRAW
        )
        GLES31.glBindBuffer(GLES31.GL_SHADER_STORAGE_BUFFER, 0)

        val textures = IntArray(1)
        GLES31.glGenTextures(1, textures, 0)
        colorTextureId = textures[0]
        GLES31.glBindTexture(GLES31.GL_TEXTURE_2D, colorTextureId)
        GLES31.glTexStorage2D(GLES31.GL_TEXTURE_2D, 1, GLES31.GL_RGBA8, cols, rows)
        GLES31.glTexParameteri(GLES31.GL_TEXTURE_2D, GLES31.GL_TEXTURE_MIN_FILTER, GLES31.GL_NEAREST)
        GLES31.glTexParameteri(GLES31.GL_TEXTURE_2D, GLES31.GL_TEXTURE_MAG_FILTER, GLES31.GL_NEAREST)
        GLES31.glTexParameteri(GLES31.GL_TEXTURE_2D, GLES31.GL_TEXTURE_WRAP_S, GLES31.GL_CLAMP_TO_EDGE)
        GLES31.glTexParameteri(GLES31.GL_TEXTURE_2D, GLES31.GL_TEXTURE_WRAP_T, GLES31.GL_CLAMP_TO_EDGE)
        GLES31.glBindTexture(GLES31.GL_TEXTURE_2D, 0)

        val vaos = IntArray(1)
        GLES31.glGenVertexArrays(1, vaos, 0)
        quadVaoId = vaos[0]

        isInitialized = true
        syncColors()
    }

    fun stepSimulation() {
        if (!isInitialized) return

        val groupsX = (cols + WORKGROUP_SIZE - 1) / WORKGROUP_SIZE
        val groupsY = (rows + WORKGROUP_SIZE - 1) / WORKGROUP_SIZE

        GLES31.glBindBufferBase(GLES31.GL_SHADER_STORAGE_BUFFER, 0, cellsBufferId)
        GLES31.glBindBufferBase(GLES31.GL_SHADER_STORAGE_BUFFER, 1, alphaBufferId)
        GLES31.glBindBufferBase(GLES31.GL_SHADER_STORAGE_BUFFER, 2, channelParamsBufferId)

        // Pass 1: compute membrane potential (vm) for every cell
        GLES31.glUseProgram(membranePotentialProgram)
        GLES31.glUniform1i(mpColsLoc, cols)
        GLES31.glUniform1i(mpRowsLoc, rows)
        GLES31.glUniform1i(mpDepthLoc, depth)
        GLES31.glDispatchCompute(groupsX, groupsY, depth)

        GLES31.glMemoryBarrier(GLES31.GL_SHADER_STORAGE_BARRIER_BIT)

        // Pass 2: compute charge from neighbors, update channel state/step, and write cell color
        GLES31.glBindImageTexture(
            0,
            colorTextureId,
            0,
            false,
            0,
            GLES31.GL_WRITE_ONLY,
            GLES31.GL_RGBA8
        )
        GLES31.glUseProgram(chargeUpdateProgram)
        GLES31.glUniform1i(cuColsLoc, cols)
        GLES31.glUniform1i(cuRowsLoc, rows)
        GLES31.glUniform1i(cuDepthLoc, depth)
        GLES31.glDispatchCompute(groupsX, groupsY, depth)

        GLES31.glMemoryBarrier(
            GLES31.GL_SHADER_STORAGE_BARRIER_BIT or GLES31.GL_TEXTURE_FETCH_BARRIER_BIT
        )
    }

    fun syncColors() {
        if (!isInitialized) return

        val groupsX = (cols + WORKGROUP_SIZE - 1) / WORKGROUP_SIZE
        val groupsY = (rows + WORKGROUP_SIZE - 1) / WORKGROUP_SIZE

        GLES31.glBindBufferBase(GLES31.GL_SHADER_STORAGE_BUFFER, 0, cellsBufferId)
        GLES31.glBindBufferBase(GLES31.GL_SHADER_STORAGE_BUFFER, 2, channelParamsBufferId)
        GLES31.glBindImageTexture(
            0,
            colorTextureId,
            0,
            false,
            0,
            GLES31.GL_WRITE_ONLY,
            GLES31.GL_RGBA8
        )

        GLES31.glUseProgram(syncColorsProgram)
        GLES31.glUniform1i(scColsLoc, cols)
        GLES31.glUniform1i(scRowsLoc, rows)
        GLES31.glDispatchCompute(groupsX, groupsY, 1)

        GLES31.glMemoryBarrier(GLES31.GL_TEXTURE_FETCH_BARRIER_BIT)
    }

    fun setCell(col: Int, row: Int, cellType: CellType, z: Int = 0) {
        if (!isInitialized) return
        if (col !in 0 until cols || row !in 0 until rows || z !in 0 until depth) return

        val index = (z * rows + row) * cols + col
        val byteOffset = index * TissueChannelConfig.CELL_STRIDE_BYTES
        val cellData = TissueChannelConfig.createSingleCellBuffer(cellType)

        GLES31.glBindBuffer(GLES31.GL_SHADER_STORAGE_BUFFER, cellsBufferId)
        GLES31.glBufferSubData(
            GLES31.GL_SHADER_STORAGE_BUFFER,
            byteOffset,
            TissueChannelConfig.CELL_STRIDE_BYTES,
            cellData
        )
        GLES31.glBindBuffer(GLES31.GL_SHADER_STORAGE_BUFFER, 0)
        GLES31.glMemoryBarrier(GLES31.GL_SHADER_STORAGE_BARRIER_BIT)

        syncColors()
    }

    fun reset() {
        if (!isInitialized) return

        val initialCells = TissueChannelConfig.createInitialGridBuffer(cols, rows, depth)
        GLES31.glBindBuffer(GLES31.GL_SHADER_STORAGE_BUFFER, cellsBufferId)
        GLES31.glBufferSubData(
            GLES31.GL_SHADER_STORAGE_BUFFER,
            0,
            totalCellsBytes,
            initialCells
        )
        GLES31.glBindBuffer(GLES31.GL_SHADER_STORAGE_BUFFER, 0)
        GLES31.glMemoryBarrier(GLES31.GL_SHADER_STORAGE_BARRIER_BIT)

        syncColors()
    }

    fun readCellCharge(col: Int, row: Int, z: Int = 0): Float {
        if (!isInitialized) return TissueChannelConfig.DEFAULT_CHARGE

        val clampedCol = col.coerceIn(0, cols - 1)
        val clampedRow = row.coerceIn(0, rows - 1)
        val clampedZ = z.coerceIn(0, depth - 1)
        val byteOffset = ((clampedZ * rows + clampedRow) * cols + clampedCol) *
            TissueChannelConfig.CELL_STRIDE_BYTES

        GLES31.glMemoryBarrier(GLES31.GL_BUFFER_UPDATE_BARRIER_BIT)
        GLES31.glBindBuffer(GLES31.GL_SHADER_STORAGE_BUFFER, cellsBufferId)
        val mapped = GLES31.glMapBufferRange(
            GLES31.GL_SHADER_STORAGE_BUFFER,
            byteOffset,
            TissueChannelConfig.CELL_STRIDE_BYTES,
            GLES31.GL_MAP_READ_BIT
        ) as? ByteBuffer

        val charge = if (mapped != null) {
            mapped.order(ByteOrder.nativeOrder())
                .getFloat(TissueChannelConfig.CELL_CHARGE_BYTE_OFFSET)
        } else {
            TissueChannelConfig.DEFAULT_CHARGE
        }
        GLES31.glUnmapBuffer(GLES31.GL_SHADER_STORAGE_BUFFER)
        GLES31.glBindBuffer(GLES31.GL_SHADER_STORAGE_BUFFER, 0)
        return charge
    }

    fun captureSnapshot(): ByteArray? {
        if (!isInitialized) return null

        GLES31.glMemoryBarrier(GLES31.GL_BUFFER_UPDATE_BARRIER_BIT)
        GLES31.glBindBuffer(GLES31.GL_SHADER_STORAGE_BUFFER, cellsBufferId)
        val mapped = GLES31.glMapBufferRange(
            GLES31.GL_SHADER_STORAGE_BUFFER,
            0,
            totalCellsBytes,
            GLES31.GL_MAP_READ_BIT
        ) as? ByteBuffer

        val snapshot = if (mapped != null) {
            ByteArray(totalCellsBytes).also { bytes ->
                mapped.position(0)
                mapped.get(bytes)
            }
        } else {
            null
        }
        GLES31.glUnmapBuffer(GLES31.GL_SHADER_STORAGE_BUFFER)
        GLES31.glBindBuffer(GLES31.GL_SHADER_STORAGE_BUFFER, 0)
        return snapshot
    }

    fun render(
        surfaceWidth: Int,
        surfaceHeight: Int,
        gridViewport: GridViewport,
        backgroundColorArgb: Int,
        insetPx: Float
    ) {
        if (!isInitialized || surfaceWidth <= 0 || surfaceHeight <= 0) return

        val bgR = ((backgroundColorArgb ushr 16) and 0xFF) / 255f
        val bgG = ((backgroundColorArgb ushr 8) and 0xFF) / 255f
        val bgB = (backgroundColorArgb and 0xFF) / 255f
        val bgA = ((backgroundColorArgb ushr 24) and 0xFF) / 255f

        GLES31.glViewport(0, 0, surfaceWidth, surfaceHeight)
        GLES31.glClearColor(bgR, bgG, bgB, bgA)
        GLES31.glClear(GLES31.GL_COLOR_BUFFER_BIT)

        if (gridViewport.width <= 0 || gridViewport.height <= 0) return

        val cellWidthPx = gridViewport.width.toFloat() / cols
        val insetFraction = (insetPx / cellWidthPx).coerceIn(0f, 0.25f)

        GLES31.glViewport(
            gridViewport.left,
            gridViewport.glBottom,
            gridViewport.width,
            gridViewport.height
        )
        GLES31.glUseProgram(renderProgram)
        GLES31.glActiveTexture(GLES31.GL_TEXTURE0)
        GLES31.glBindTexture(GLES31.GL_TEXTURE_2D, colorTextureId)
        GLES31.glUniform1i(renderColorTexLoc, 0)
        GLES31.glUniform1i(renderColsLoc, cols)
        GLES31.glUniform1i(renderRowsLoc, rows)
        GLES31.glUniform1f(renderInsetLoc, insetFraction)
        GLES31.glUniform4f(renderBgColorLoc, bgR, bgG, bgB, bgA)

        GLES31.glBindVertexArray(quadVaoId)
        GLES31.glDrawArrays(GLES31.GL_TRIANGLE_STRIP, 0, 4)
        GLES31.glBindVertexArray(0)
        GLES31.glBindTexture(GLES31.GL_TEXTURE_2D, 0)
    }

    fun release() {
        if (!isInitialized) return
        if (membranePotentialProgram != 0) GLES31.glDeleteProgram(membranePotentialProgram)
        if (chargeUpdateProgram != 0) GLES31.glDeleteProgram(chargeUpdateProgram)
        if (syncColorsProgram != 0) GLES31.glDeleteProgram(syncColorsProgram)
        if (renderProgram != 0) GLES31.glDeleteProgram(renderProgram)

        val buffers = intArrayOf(cellsBufferId, alphaBufferId, channelParamsBufferId)
        GLES31.glDeleteBuffers(buffers.size, buffers, 0)

        val textures = intArrayOf(colorTextureId)
        GLES31.glDeleteTextures(1, textures, 0)

        val vaos = intArrayOf(quadVaoId)
        GLES31.glDeleteVertexArrays(1, vaos, 0)

        membranePotentialProgram = 0
        chargeUpdateProgram = 0
        syncColorsProgram = 0
        renderProgram = 0
        cellsBufferId = 0
        alphaBufferId = 0
        channelParamsBufferId = 0
        colorTextureId = 0
        quadVaoId = 0
        isInitialized = false
    }

    private companion object {
        const val WORKGROUP_SIZE = 8
    }
}

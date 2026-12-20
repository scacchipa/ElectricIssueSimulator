package ar.com.westsoft.hearttissue.gl

import android.content.Context
import android.opengl.GLSurfaceView
import android.os.SystemClock
import ar.com.westsoft.hearttissue.CellType
import java.util.concurrent.ConcurrentLinkedQueue
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.roundToInt

sealed interface TissueGlCommand {
    data class SetCell(val col: Int, val row: Int, val cellType: CellType) : TissueGlCommand
    data object Reset : TissueGlCommand
}

class TissueGlRenderer(
    context: Context,
    val cols: Int,
    val rows: Int,
    private val insetPx: Float,
    private val getInitialSnapshot: () -> ByteArray?,
    private val onSampledCharge: (Float) -> Unit
) : GLSurfaceView.Renderer {

    private val appContext = context.applicationContext
    private val engine = TissueGlEngine(cols = cols, rows = rows)
    private val pendingCommands = ConcurrentLinkedQueue<TissueGlCommand>()

    @Volatile
    var isPlaying: Boolean = true

    @Volatile
    var selectedCol: Int = cols / 2

    @Volatile
    var selectedRow: Int = rows / 2

    @Volatile
    var backgroundColorArgb: Int = 0xFFFFFFFF.toInt()

    @Volatile
    var gridViewport: GridViewport = GridViewport()
        private set

    private var surfaceWidth: Int = 0
    private var surfaceHeight: Int = 0
    private var lastStepTimeNs: Long = 0L

    fun enqueue(command: TissueGlCommand) {
        pendingCommands.add(command)
    }

    fun captureSnapshotOnGlThread(): ByteArray? = engine.captureSnapshot()

    fun releaseOnGlThread() {
        engine.release()
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        engine.initialize(appContext, getInitialSnapshot())
        lastStepTimeNs = 0L
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        surfaceWidth = width
        surfaceHeight = height
        gridViewport = computeCenteredViewport(width, height, cols, rows)
    }

    override fun onDrawFrame(gl: GL10?) {
        drainCommands()

        if (isPlaying) {
            val nowNs = SystemClock.elapsedRealtimeNanos()
            if (lastStepTimeNs == 0L || (nowNs - lastStepTimeNs) >= STEP_INTERVAL_NS) {
                engine.stepSimulation()
                val charge = engine.readCellCharge(selectedCol, selectedRow)
                onSampledCharge(charge)
                lastStepTimeNs = nowNs
            }
        } else {
            lastStepTimeNs = 0L
        }

        engine.render(
            surfaceWidth = surfaceWidth,
            surfaceHeight = surfaceHeight,
            gridViewport = gridViewport,
            backgroundColorArgb = backgroundColorArgb,
            insetPx = insetPx
        )
    }

    private fun drainCommands() {
        while (true) {
            val command = pendingCommands.poll() ?: break
            when (command) {
                is TissueGlCommand.SetCell -> engine.setCell(
                    col = command.col,
                    row = command.row,
                    cellType = command.cellType
                )
                TissueGlCommand.Reset -> {
                    engine.reset()
                    lastStepTimeNs = 0L
                }
            }
        }
    }

    private companion object {
        const val STEP_INTERVAL_NS = 30_000_000L

        fun computeCenteredViewport(
            surfaceWidth: Int,
            surfaceHeight: Int,
            cols: Int,
            rows: Int
        ): GridViewport {
            if (surfaceWidth <= 0 || surfaceHeight <= 0 || cols <= 0 || rows <= 0) {
                return GridViewport()
            }
            val targetAspect = cols.toFloat() / rows.toFloat()
            val surfaceAspect = surfaceWidth.toFloat() / surfaceHeight.toFloat()

            val gridWidth: Int
            val gridHeight: Int
            if (surfaceAspect > targetAspect) {
                gridHeight = surfaceHeight
                gridWidth = (surfaceHeight * targetAspect).roundToInt().coerceAtMost(surfaceWidth)
            } else {
                gridWidth = surfaceWidth
                gridHeight = (surfaceWidth / targetAspect).roundToInt().coerceAtMost(surfaceHeight)
            }

            val left = (surfaceWidth - gridWidth) / 2
            val top = (surfaceHeight - gridHeight) / 2
            val glBottom = surfaceHeight - top - gridHeight
            return GridViewport(
                left = left,
                top = top,
                width = gridWidth,
                height = gridHeight,
                glBottom = glBottom
            )
        }
    }
}

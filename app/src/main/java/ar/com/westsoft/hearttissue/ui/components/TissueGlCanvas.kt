package ar.com.westsoft.hearttissue.ui.components

import android.annotation.SuppressLint
import android.opengl.GLSurfaceView
import android.view.MotionEvent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import ar.com.westsoft.hearttissue.gl.TissueGlCommand
import ar.com.westsoft.hearttissue.gl.TissueGlRenderer
import ar.com.westsoft.hearttissue.model.TissueModel
import ar.com.westsoft.hearttissue.ui.theme.ElectricTissueSimulatorTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

@SuppressLint("ClickableViewAccessibility")
@Composable
fun TissueGlCanvas(
    colCount: Int,
    rowCount: Int,
    selectedCol: Int,
    selectedRow: Int,
    isPlaying: Boolean,
    commands: Flow<TissueGlCommand>,
    getInitialSnapshot: () -> ByteArray?,
    onSaveSnapshot: (ByteArray) -> Unit,
    onSampledCharge: (Float) -> Unit,
    onTouchCell: (col: Int, row: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (LocalInspectionMode.current) {
        TissuePreviewPlaceholder(
            colCount = colCount,
            rowCount = rowCount,
            modifier = modifier
        )
        return
    }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current
    val surfaceArgb = MaterialTheme.colorScheme.surface.toArgb()

    val currentGetInitialSnapshot by rememberUpdatedState(getInitialSnapshot)
    val currentOnSaveSnapshot by rememberUpdatedState(onSaveSnapshot)
    val currentOnSampledCharge by rememberUpdatedState(onSampledCharge)
    val currentOnTouchCell by rememberUpdatedState(onTouchCell)

    val insetPx = remember(density) { with(density) { 1.dp.toPx() } }

    val renderer = remember(colCount, rowCount) {
        TissueGlRenderer(
            context = context,
            cols = colCount,
            rows = rowCount,
            insetPx = insetPx,
            getInitialSnapshot = { currentGetInitialSnapshot() },
            onSampledCharge = { charge -> currentOnSampledCharge(charge) }
        )
    }

    val glSurfaceView = remember(renderer) {
        var lastTouchedCol = -1
        var lastTouchedRow = -1

        GLSurfaceView(context).apply {
            setEGLContextClientVersion(3)
            setEGLConfigChooser(8, 8, 8, 8, 0, 0)
            preserveEGLContextOnPause = true
            setRenderer(renderer)
            renderMode = if (isPlaying) {
                GLSurfaceView.RENDERMODE_CONTINUOUSLY
            } else {
                GLSurfaceView.RENDERMODE_WHEN_DIRTY
            }

            setOnTouchListener { view, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN,
                    MotionEvent.ACTION_MOVE -> {
                        val vp = renderer.gridViewport
                        if (vp.width > 0 && vp.height > 0) {
                            val relX = event.x - vp.left
                            val relY = event.y - vp.top
                            if (relX >= 0f && relX < vp.width && relY >= 0f && relY < vp.height) {
                                val col = ((relX / vp.width) * colCount).toInt()
                                    .coerceIn(0, colCount - 1)
                                val row = ((relY / vp.height) * rowCount).toInt()
                                    .coerceIn(0, rowCount - 1)
                                if (event.actionMasked == MotionEvent.ACTION_DOWN ||
                                    col != lastTouchedCol ||
                                    row != lastTouchedRow
                                ) {
                                    lastTouchedCol = col
                                    lastTouchedRow = row
                                    currentOnTouchCell(col, row)
                                }
                            }
                        }
                        view.parent?.requestDisallowInterceptTouchEvent(true)
                        true
                    }
                    MotionEvent.ACTION_UP,
                    MotionEvent.ACTION_CANCEL -> {
                        lastTouchedCol = -1
                        lastTouchedRow = -1
                        true
                    }
                    else -> false
                }
            }
        }
    }

    LaunchedEffect(renderer, glSurfaceView, isPlaying) {
        renderer.isPlaying = isPlaying
        glSurfaceView.renderMode = if (isPlaying) {
            GLSurfaceView.RENDERMODE_CONTINUOUSLY
        } else {
            GLSurfaceView.RENDERMODE_WHEN_DIRTY
        }
        glSurfaceView.requestRender()
    }

    LaunchedEffect(renderer, selectedCol, selectedRow) {
        renderer.selectedCol = selectedCol
        renderer.selectedRow = selectedRow
    }

    LaunchedEffect(renderer, glSurfaceView, surfaceArgb) {
        renderer.backgroundColorArgb = surfaceArgb
        glSurfaceView.requestRender()
    }

    LaunchedEffect(commands, renderer, glSurfaceView) {
        commands.collect { command ->
            renderer.enqueue(command)
            glSurfaceView.requestRender()
        }
    }

    DisposableEffect(lifecycleOwner, glSurfaceView, renderer) {
        var isGlPaused = false

        fun captureAndSaveSnapshot() {
            val latch = CountDownLatch(1)
            var snapshot: ByteArray? = null
            glSurfaceView.queueEvent {
                snapshot = renderer.captureSnapshotOnGlThread()
                latch.countDown()
            }
            latch.await(200, TimeUnit.MILLISECONDS)
            snapshot?.let { currentOnSaveSnapshot(it) }
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    isGlPaused = false
                    glSurfaceView.onResume()
                }
                Lifecycle.Event.ON_PAUSE -> {
                    if (!isGlPaused) {
                        captureAndSaveSnapshot()
                        isGlPaused = true
                        glSurfaceView.onPause()
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (!isGlPaused) {
                captureAndSaveSnapshot()
                glSurfaceView.queueEvent {
                    renderer.releaseOnGlThread()
                }
                isGlPaused = true
                glSurfaceView.onPause()
            }
        }
    }

    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surface),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            factory = { glSurfaceView },
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun TissuePreviewPlaceholder(
    colCount: Int,
    rowCount: Int,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surface),
        contentAlignment = Alignment.Center
    ) {
        if (colCount <= 0 || rowCount <= 0) return@Box
        Canvas(
            modifier = Modifier.aspectRatio(colCount.toFloat() / rowCount)
        ) {
            val cellSize = size.width / colCount
            val inset = 1.dp.toPx().coerceAtMost(cellSize / 4f)
            val drawSize = (cellSize - inset * 2f).coerceAtLeast(1f)
            val cellRect = Size(drawSize, drawSize)
            val centerX = colCount / 2
            val centerY = rowCount / 2

            for (row in 0 until rowCount) {
                for (col in 0 until colCount) {
                    val dx = col - centerX
                    val dy = row - centerY
                    val distSq = dx * dx + dy * dy
                    val argb = when {
                        distSq < 9 -> 0xFFEA3546.toInt()
                        distSq < 25 -> 0xFFF9C80E.toInt()
                        else -> 0xFF0D47A1.toInt()
                    }
                    drawRect(
                        color = Color(argb),
                        topLeft = Offset(col * cellSize + inset, row * cellSize + inset),
                        size = cellRect
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun TissueGlCanvasPreview() {
    ElectricTissueSimulatorTheme {
        TissueGlCanvas(
            colCount = TissueModel.DEFAULT_COLS,
            rowCount = TissueModel.DEFAULT_ROWS,
            selectedCol = 10,
            selectedRow = 10,
            isPlaying = true,
            commands = emptyFlow(),
            getInitialSnapshot = { null },
            onSaveSnapshot = {},
            onSampledCharge = {},
            onTouchCell = { _, _ -> },
            modifier = Modifier.size(280.dp)
        )
    }
}

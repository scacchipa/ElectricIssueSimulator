package ar.com.westsoft.hearttissue.model

import android.graphics.RectF

data class CoordGraphModel(val points: List<Pair<Float, Float>> = emptyList()) {
    val bound: RectF = computeBound(points)

    fun add(point: Pair<Float, Float>): CoordGraphModel {
        val nextPoints = if (points.size >= MAX_POINTS) {
            val startIndex = points.size - (MAX_POINTS - 1)
            ArrayList<Pair<Float, Float>>(MAX_POINTS).apply {
                for (i in startIndex until points.size) {
                    add(points[i])
                }
                add(point)
            }
        } else {
            ArrayList<Pair<Float, Float>>(points.size + 1).apply {
                addAll(points)
                add(point)
            }
        }
        return CoordGraphModel(nextPoints)
    }

    companion object {
        const val MAX_POINTS = 200
        private const val TOP_BOUND = 60f
        private const val BOTTOM_BOUND = -100f

        private fun computeBound(points: List<Pair<Float, Float>>): RectF {
            if (points.isEmpty()) return RectF()
            var minX = points[0].first
            var maxX = points[0].first
            for (i in 1 until points.size) {
                val x = points[i].first
                if (x < minX) minX = x
                if (x > maxX) maxX = x
            }
            return RectF(minX, TOP_BOUND, maxX, BOTTOM_BOUND)
        }
    }
}

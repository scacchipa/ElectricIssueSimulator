package ar.com.westsoft.hearttissue.gl

import android.content.Context
import android.opengl.GLES31
import androidx.annotation.RawRes

internal object GlShaderUtils {

    fun loadRawShaderSource(context: Context, @RawRes resId: Int): String {
        return context.resources.openRawResource(resId).bufferedReader().use { it.readText() }
    }

    fun createComputeProgram(source: String, label: String): Int {
        val shader = compileShader(GLES31.GL_COMPUTE_SHADER, source, label)
        val program = GLES31.glCreateProgram()
        check(program != 0) { "Failed to create compute program ($label)" }

        GLES31.glAttachShader(program, shader)
        GLES31.glLinkProgram(program)
        GLES31.glDeleteShader(shader)

        val linkStatus = IntArray(1)
        GLES31.glGetProgramiv(program, GLES31.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] == 0) {
            val log = GLES31.glGetProgramInfoLog(program)
            GLES31.glDeleteProgram(program)
            error("Failed to link compute program ($label): $log")
        }
        return program
    }

    fun createGraphicsProgram(
        vertexSource: String,
        fragmentSource: String,
        label: String
    ): Int {
        val vertexShader = compileShader(GLES31.GL_VERTEX_SHADER, vertexSource, "$label.vert")
        val fragmentShader = compileShader(GLES31.GL_FRAGMENT_SHADER, fragmentSource, "$label.frag")
        val program = GLES31.glCreateProgram()
        check(program != 0) { "Failed to create graphics program ($label)" }

        GLES31.glAttachShader(program, vertexShader)
        GLES31.glAttachShader(program, fragmentShader)
        GLES31.glLinkProgram(program)
        GLES31.glDeleteShader(vertexShader)
        GLES31.glDeleteShader(fragmentShader)

        val linkStatus = IntArray(1)
        GLES31.glGetProgramiv(program, GLES31.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] == 0) {
            val log = GLES31.glGetProgramInfoLog(program)
            GLES31.glDeleteProgram(program)
            error("Failed to link graphics program ($label): $log")
        }
        return program
    }

    private fun compileShader(type: Int, source: String, label: String): Int {
        val shader = GLES31.glCreateShader(type)
        check(shader != 0) { "Failed to create shader ($label)" }

        GLES31.glShaderSource(shader, source)
        GLES31.glCompileShader(shader)

        val compileStatus = IntArray(1)
        GLES31.glGetShaderiv(shader, GLES31.GL_COMPILE_STATUS, compileStatus, 0)
        if (compileStatus[0] == 0) {
            val log = GLES31.glGetShaderInfoLog(shader)
            GLES31.glDeleteShader(shader)
            error("Failed to compile shader ($label): $log")
        }
        return shader
    }
}

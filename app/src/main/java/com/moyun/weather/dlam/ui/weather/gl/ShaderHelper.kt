package com.moyun.weather.dlam.ui.weather.gl

import android.opengl.GLES20
import android.util.Log

/**
 * OpenGL ES 着色器工具类
 * 编译、链接着色器程序
 */
object ShaderHelper {
    private const val TAG = "ShaderHelper"

    fun compileVertexShader(shaderCode: String): Int {
        return compileShader(GLES20.GL_VERTEX_SHADER, shaderCode)
    }

    fun compileFragmentShader(shaderCode: String): Int {
        return compileShader(GLES20.GL_FRAGMENT_SHADER, shaderCode)
    }

    private fun compileShader(type: Int, shaderCode: String): Int {
        val shaderObjectId = GLES20.glCreateShader(type)
        if (shaderObjectId == 0) {
            Log.e(TAG, "Could not create new shader.")
            return 0
        }
        GLES20.glShaderSource(shaderObjectId, shaderCode)
        GLES20.glCompileShader(shaderObjectId)
        val compileStatus = IntArray(1)
        GLES20.glGetShaderiv(shaderObjectId, GLES20.GL_COMPILE_STATUS, compileStatus, 0)
        if (compileStatus[0] == 0) {
            Log.e(TAG, "Compilation of shader failed: ${GLES20.glGetShaderInfoLog(shaderObjectId)}")
            GLES20.glDeleteShader(shaderObjectId)
            return 0
        }
        return shaderObjectId
    }

    fun linkProgram(vertexShaderId: Int, fragmentShaderId: Int): Int {
        val programObjectId = GLES20.glCreateProgram()
        if (programObjectId == 0) {
            Log.e(TAG, "Could not create new program")
            return 0
        }
        GLES20.glAttachShader(programObjectId, vertexShaderId)
        GLES20.glAttachShader(programObjectId, fragmentShaderId)
        GLES20.glLinkProgram(programObjectId)
        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(programObjectId, GLES20.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] == 0) {
            Log.e(TAG, "Linking of program failed: ${GLES20.glGetProgramInfoLog(programObjectId)}")
            GLES20.glDeleteProgram(programObjectId)
            return 0
        }
        return programObjectId
    }

    fun buildProgram(vertexShaderSource: String, fragmentShaderSource: String): Int {
        val vertexShader = compileVertexShader(vertexShaderSource)
        val fragmentShader = compileFragmentShader(injectCommon(fragmentShaderSource))
        return linkProgram(vertexShader, fragmentShader)
    }

    /**
     * 注入公共 GLSL 函数库。
     *
     * 片元着色器中以 `$COMMON` 占位，待编译前替换为 [WeatherShaders.GLSL_COMMON]
     * 中的哈希/噪声/FBM/抖动等共用函数，避免在每个着色器里重复书写。
     * 未含占位符时原样返回。
     */
    private fun injectCommon(src: String): String =
        if (src.contains(COMMON_TOKEN)) src.replace(COMMON_TOKEN, WeatherShaders.GLSL_COMMON) else src

    private const val COMMON_TOKEN = "\$COMMON"
}

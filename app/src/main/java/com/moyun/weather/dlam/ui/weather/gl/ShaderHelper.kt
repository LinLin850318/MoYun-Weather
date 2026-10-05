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
        // 任一阶段编译失败（返回 0）都必须中止：
        // glCreateProgram(0) 与 glAttachShader(0) 是 GL 错误，且会静默产出
        // 一个不可用的 program，后续所有设置 uniform 的调用都会被丢弃。
        if (vertexShader == 0 || fragmentShader == 0) {
            Log.e(TAG, "buildProgram aborted: shader compilation failed")
            if (vertexShader != 0) GLES20.glDeleteShader(vertexShader)
            if (fragmentShader != 0) GLES20.glDeleteShader(fragmentShader)
            return 0
        }
        return linkProgram(vertexShader, fragmentShader)
    }

    /**
     * 当前 GL 上下文是否为 GLES 3.x
     *
     * 云层着色器使用了 `#version 300 es`、`flat varying`、动态索引 `vec4[int]`
     * 等 ES 3.0 特性，在 ES 2.0 上下文中会编译失败。调用方据此决定是否启用
     * 云层管线，避免整帧渲染被一个编译失败的 program 拖垮。
     *
     * 结果做缓存：GL 上下文重建时才会变化，而 `onSurfaceCreated` 每次上下文
     * 重建都会重新查询，无需主动失效。
     */
    fun isEs3Context(): Boolean {
        es3Cache?.let { return it }
        val version = GLES20.glGetString(GLES20.GL_VERSION).orEmpty()
        val shading = GLES20.glGetString(GLES20.GL_SHADING_LANGUAGE_VERSION).orEmpty()
        val isEs3 = Regex("""OpenGL ES (\d+)\.(\d+)""").find(version)?.let { m ->
            val major = m.groupValues[1].toInt()
            val minor = m.groupValues[2].toInt()
            major > 3 || (major == 3 && minor >= 0)
        } ?: shading.contains("300 es", ignoreCase = true)
        es3Cache = isEs3
        return isEs3
    }

    /** 上下文丢失时（onPause/onResume 或 Activity 重建）清空缓存 */
    fun invalidateContextCache() {
        es3Cache = null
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

    @Volatile
    private var es3Cache: Boolean? = null
}

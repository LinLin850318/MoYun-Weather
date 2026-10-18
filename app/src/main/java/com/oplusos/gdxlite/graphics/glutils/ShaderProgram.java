package com.oplusos.gdxlite.graphics.glutils;

import android.opengl.GLES20;
import android.opengl.GLES30;
import android.text.TextUtils;
import android.util.Log;
import com.oplusos.gdxlite.math.Matrix4;
import com.oplusos.gdxlite.math.Vector2;
import com.oplusos.gdxlite.math.Vector3;
import com.oplusos.gdxlite.utils.BufferUtils;
import com.oplusos.gdxlite.utils.Disposable;
import com.oplusos.gdxlite.utils.FileUtil;
import com.oplusos.gdxlite.utils.ObjectIntMap;
import com.oplusos.gdxlite.utils.ShaderUtils;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public class ShaderProgram implements Disposable {
    public static String prependFragmentCode = "";
    public static String prependVertexCode = "";
    public String[] attributeNames;
    public final ObjectIntMap attributeSizes;
    public final ObjectIntMap attributeTypes;
    public final ObjectIntMap attributes;
    public int fragmentShaderHandle;
    public final String fragmentShaderSource;
    public boolean isCompiled;
    public int mBufferMode;
    public String[] mFeedbackVaryings;
    public StringBuilder mLog;
    public IntBuffer params;
    public int program;
    public IntBuffer type;
    public String[] uniformNames;
    public final ObjectIntMap uniformSizes;
    public final ObjectIntMap uniformTypes;
    public final ObjectIntMap uniforms;
    public int vertexShaderHandle;
    public final String vertexShaderSource;

    @Retention(RetentionPolicy.SOURCE)
    public @interface BufferMode {
    }

    public ShaderProgram(String str, String str2) {
        this(str, str2, null, 35980);
    }

    public ShaderProgram(String str, String str2, String[] strArr, int i) {
        this.mLog = new StringBuilder();
        this.uniforms = new ObjectIntMap();
        this.uniformTypes = new ObjectIntMap();
        this.uniformSizes = new ObjectIntMap();
        this.attributes = new ObjectIntMap();
        this.attributeTypes = new ObjectIntMap();
        this.attributeSizes = new ObjectIntMap();
        this.params = BufferUtils.newIntBuffer(1);
        this.type = BufferUtils.newIntBuffer(1);
        this.mFeedbackVaryings = strArr;
        this.mBufferMode = i;
        String replaceIncludeFiles = ShaderUtils.replaceIncludeFiles(FileUtil.internalText(str));
        String replaceIncludeFiles2 = ShaderUtils.replaceIncludeFiles(FileUtil.internalText(str2));
        if (TextUtils.isEmpty(replaceIncludeFiles)) {
            throw new IllegalArgumentException("vertex shader must not be null");
        }
        if (TextUtils.isEmpty(replaceIncludeFiles2)) {
            throw new IllegalArgumentException("fragment shader must not be null");
        }
        String str3 = prependVertexCode;
        if (str3 != null && str3.length() > 0) {
            replaceIncludeFiles = prependVertexCode + replaceIncludeFiles;
        }
        String str4 = prependFragmentCode;
        if (str4 != null && str4.length() > 0) {
            replaceIncludeFiles2 = prependFragmentCode + replaceIncludeFiles2;
        }
        this.vertexShaderSource = replaceIncludeFiles;
        this.fragmentShaderSource = replaceIncludeFiles2;
        compileShaders(replaceIncludeFiles, replaceIncludeFiles2);
        if (isCompiled()) {
            fetchAttributes();
            fetchUniforms();
        }
        if (TextUtils.isEmpty(this.mLog)) {
            return;
        }
        Log.e("ShaderProgram", "ShaderProgram: " + ((Object) this.mLog));
    }

    public final void compileShaders(String str, String str2) {
        this.vertexShaderHandle = loadShader(35633, str);
        int loadShader = loadShader(35632, str2);
        this.fragmentShaderHandle = loadShader;
        if (this.vertexShaderHandle == -1 || loadShader == -1) {
            this.isCompiled = false;
            return;
        }
        int linkProgram = linkProgram(createProgram());
        this.program = linkProgram;
        if (linkProgram == -1) {
            this.isCompiled = false;
        } else {
            this.isCompiled = true;
        }
    }

    public final int loadShader(int i, String str) {
        IntBuffer newIntBuffer = BufferUtils.newIntBuffer(1);
        int glCreateShader = GLES20.glCreateShader(i);
        if (glCreateShader == 0) {
            return -1;
        }
        GLES20.glShaderSource(glCreateShader, str);
        GLES20.glCompileShader(glCreateShader);
        GLES20.glGetShaderiv(glCreateShader, 35713, newIntBuffer);
        if (newIntBuffer.get(0) != 0) {
            return glCreateShader;
        }
        String glGetShaderInfoLog = GLES20.glGetShaderInfoLog(glCreateShader);
        this.mLog.append(i == 35633 ? "Vertex shader\n" : "Fragment shader:\n");
        this.mLog.append(glGetShaderInfoLog);
        GLES20.glDeleteShader(glCreateShader);
        return -1;
    }

    public int createProgram() {
        int glCreateProgram = GLES20.glCreateProgram();
        if (glCreateProgram != 0) {
            return glCreateProgram;
        }
        return -1;
    }

    public int linkProgram(int i) {
        int i2;
        if (i == -1) {
            return -1;
        }
        GLES20.glAttachShader(i, this.vertexShaderHandle);
        GLES20.glAttachShader(i, this.fragmentShaderHandle);
        String[] strArr = this.mFeedbackVaryings;
        if (strArr != null && (i2 = this.mBufferMode) != -1) {
            GLES30.glTransformFeedbackVaryings(i, strArr, i2);
        }
        GLES20.glLinkProgram(i);
        ByteBuffer allocateDirect = ByteBuffer.allocateDirect(4);
        allocateDirect.order(ByteOrder.nativeOrder());
        IntBuffer asIntBuffer = allocateDirect.asIntBuffer();
        GLES20.glGetProgramiv(i, 35714, asIntBuffer);
        if (asIntBuffer.get(0) != 0) {
            return i;
        }
        this.mLog.append(GLES20.glGetProgramInfoLog(i));
        return -1;
    }

    public boolean isCompiled() {
        return this.isCompiled;
    }

    public final int fetchAttributeLocation(String str) {
        int i = this.attributes.get(str, -2);
        if (i != -2) {
            return i;
        }
        int glGetAttribLocation = GLES20.glGetAttribLocation(this.program, str);
        this.attributes.put(str, glGetAttribLocation);
        return glGetAttribLocation;
    }

    public int fetchUniformLocation(String str) {
        int i = this.uniforms.get(str, -2);
        if (i == -2 && (i = GLES20.glGetUniformLocation(this.program, str)) != -1) {
            this.uniforms.put(str, i);
        }
        return i;
    }

    public void setUniformi(String str, int i) {
        int fetchUniformLocation = fetchUniformLocation(str);
        if (fetchUniformLocation != -1) {
            GLES20.glUniform1i(fetchUniformLocation, i);
        }
    }

    public void setUniformf(String str, float f) {
        int fetchUniformLocation = fetchUniformLocation(str);
        if (fetchUniformLocation != -1) {
            GLES20.glUniform1f(fetchUniformLocation, f);
        }
    }

    public void setUniformf(String str, float f, float f2) {
        int fetchUniformLocation = fetchUniformLocation(str);
        if (fetchUniformLocation != -1) {
            GLES20.glUniform2f(fetchUniformLocation, f, f2);
        }
    }

    public void setUniformf(String str, float f, float f2, float f3) {
        int fetchUniformLocation = fetchUniformLocation(str);
        if (fetchUniformLocation != -1) {
            GLES20.glUniform3f(fetchUniformLocation, f, f2, f3);
        }
    }

    public void setUniform4fv(String str, float[] fArr, int i, int i2) {
        int fetchUniformLocation = fetchUniformLocation(str);
        if (fetchUniformLocation != -1) {
            GLES20.glUniform4fv(fetchUniformLocation, i2 / 4, fArr, i);
        }
    }

    public void setUniformMatrix(String str, Matrix4 matrix4) {
        setUniformMatrix(str, matrix4, false);
    }

    public void setUniformMatrix(String str, Matrix4 matrix4, boolean z) {
        setUniformMatrix(fetchUniformLocation(str), matrix4, z);
    }

    public void setUniformMatrix(int i, Matrix4 matrix4, boolean z) {
        GLES20.glUniformMatrix4fv(i, 1, z, matrix4.val, 0);
    }

    public void setUniformf(String str, Vector2 vector2) {
        setUniformf(str, vector2.x, vector2.y);
    }

    public void setUniformf(String str, Vector3 vector3) {
        setUniformf(str, vector3.x, vector3.y, vector3.z);
    }

    public void setVertexAttribute(int i, int i2, int i3, boolean z, int i4, Buffer buffer) {
        GLES20.glVertexAttribPointer(i, i2, i3, z, i4, buffer);
    }

    public void setVertexAttribute(int i, int i2, int i3, boolean z, int i4, int i5) {
        GLES20.glVertexAttribPointer(i, i2, i3, z, i4, i5);
    }

    public void begin() {
        GLES20.glUseProgram(this.program);
    }

    public void end() {
        GLES20.glUseProgram(0);
    }

    @Override // com.oplusos.gdxlite.utils.Disposable
    public void dispose() {
        GLES20.glUseProgram(0);
        GLES20.glDeleteShader(this.vertexShaderHandle);
        GLES20.glDeleteShader(this.fragmentShaderHandle);
        GLES20.glDeleteProgram(this.program);
    }

    public void disableVertexAttribute(String str) {
        int fetchAttributeLocation = fetchAttributeLocation(str);
        if (fetchAttributeLocation == -1) {
            return;
        }
        GLES20.glDisableVertexAttribArray(fetchAttributeLocation);
    }

    public void disableVertexAttribute(int i) {
        GLES20.glDisableVertexAttribArray(i);
    }

    public void enableVertexAttribute(int i) {
        GLES20.glEnableVertexAttribArray(i);
    }

    public final void fetchUniforms() {
        this.params.clear();
        GLES20.glGetProgramiv(this.program, 35718, this.params);
        int i = this.params.get(0);
        this.uniformNames = new String[i];
        for (int i2 = 0; i2 < i; i2++) {
            this.params.clear();
            this.params.put(0, 1);
            this.type.clear();
            String glGetActiveUniform = GLES20.glGetActiveUniform(this.program, i2, this.params, this.type);
            this.uniforms.put(glGetActiveUniform, GLES20.glGetUniformLocation(this.program, glGetActiveUniform));
            this.uniformTypes.put(glGetActiveUniform, this.type.get(0));
            this.uniformSizes.put(glGetActiveUniform, this.params.get(0));
            this.uniformNames[i2] = glGetActiveUniform;
        }
    }

    public final void fetchAttributes() {
        this.params.clear();
        GLES20.glGetProgramiv(this.program, 35721, this.params);
        int i = this.params.get(0);
        this.attributeNames = new String[i];
        for (int i2 = 0; i2 < i; i2++) {
            this.params.clear();
            this.params.put(0, 1);
            this.type.clear();
            String glGetActiveAttrib = GLES20.glGetActiveAttrib(this.program, i2, this.params, this.type);
            this.attributes.put(glGetActiveAttrib, GLES20.glGetAttribLocation(this.program, glGetActiveAttrib));
            this.attributeTypes.put(glGetActiveAttrib, this.type.get(0));
            this.attributeSizes.put(glGetActiveAttrib, this.params.get(0));
            this.attributeNames[i2] = glGetActiveAttrib;
        }
    }

    public int getAttributeLocation(String str) {
        return this.attributes.get(str, -1);
    }
}

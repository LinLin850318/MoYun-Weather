package com.oplus.weathereffect.holothunder;

import android.opengl.GLES20;
import android.os.SystemClock;
import com.oplusos.gdxlite.graphics.Mesh;
import com.oplusos.gdxlite.graphics.PixelFormat;
import com.oplusos.gdxlite.graphics.camera.OrthographicCamera;
import com.oplusos.gdxlite.graphics.framebuffer.FrameBuffer;
import com.oplusos.gdxlite.graphics.glutils.ShaderProgram;
import com.oplusos.gdxlite.graphics.glutils.VertexAttribute;
import com.oplusos.gdxlite.graphics.sprite.Sprite;
import com.oplusos.gdxlite.graphics.texture.DefaultTextureBinder;
import com.oplusos.gdxlite.graphics.texture.Texture;
import com.oplusos.gdxlite.graphics.texture.TextureBinder;
import com.oplusos.gdxlite.math.Color;
import com.oplusos.gdxlite.math.MathUtils;
import com.oplusos.gdxlite.math.Vector2;
import com.oplusos.gdxlite.objects.BackgroundVertices;
import com.oplusos.gdxlite.utils.Dispose;
import java.util.Vector;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public class LightningSprite extends Sprite {
    public short[] indices;
    public BackgroundVertices mBackground;
    public ValueInfo mBranchGlowOpacity;
    public ValueInfo mBranchGlowSlim;
    public ValueInfo mBranchMinOpacity;
    public ValueInfo mBranchMinSlim;
    public OrthographicCamera mCamera;
    public long mCountDownTime;
    public long mCountTime;
    public float mCurrentEnd;
    public int mCurrentSegesCount;
    public long mDeltaTime;
    public ShaderProgram mDownSampleProgram;
    public FrameBuffer mDualBlurFrameBuffer1;
    public FrameBuffer mDualBlurFrameBuffer2;
    public Vector2 mEndPoint;
    public Vector mEndPoints;
    public Vector mFadeOutFlag;
    public Vector mFindStarts;
    public FrameBuffer mFrameBuffer;
    public GlowDrawCountInfo mGlowDrawCountInfo1;
    public GlowDrawCountInfo mGlowDrawCountInfo2;
    public boolean mIsDaytime;
    public boolean mIsFromLeft;
    public boolean mIsVertical;
    public ShaderProgram mLightningBaseProgram;
    public LightningType mLightningType;
    public ValueInfo mMainGlowOpacity;
    public ValueInfo mMainGlowSlim;
    public Vector mMainLightningSegList;
    public ValueInfo mMainMinOpacity;
    public ValueInfo mMainMinSlim;
    public Mesh mMesh;
    public ValueInfo mMinOpacity;
    public ValueInfo mMinSlim;
    public int mNGeneration;
    public OnCompletionListener mOnCompletionListener;
    public Vector mOpacityAndSlimRatio;
    public ShaderProgram mProgram;
    public ShaderProgram mProgramDual;
    public Vector mSegList;
    public float[] mSpeedRatio;
    public float mStartOpacity;
    public Vector2 mStartPoint;
    public Vector mStartPoints;
    public float mStartSlim;
    public long mStartTime;
    public float mStep;
    public Texture mTexture;
    public TextureBinder mTextureBinder;
    public Texture mTextureDual;
    public int mTotalSegsCount;
    public ShaderProgram mUpSampleProgram;
    public VertexInfo mVertexInfo;
    public int mWinHeight;
    public int mWinWidth;
    public float[] particles;
    public float mKOffset = 0.18f;
    public int mMaxSegCount = 3000;
    public float mFlagPointX = 0.0f;
    public float mFlagPointY = 0.0f;
    public float mThreshold = 0.0f;
    public float mThresholdY = 0.0f;
    public boolean mFindByY = true;
    public boolean mFirstDraw = false;
    public boolean mFirstFinish = false;
    public int mNextSeg = 0;
    public boolean mFadeOutStartFlag = false;
    public float mFadeOutStartTime = 0.0f;
    public float mFadeOutDeltaTime = 0.0f;
    public float mFadeOutTime = 400.0f;
    public float mFadeOutDeltaOpacity = 0.04f;
    public float mTrickY0 = 1500.0f;
    public float mTrickY1 = 1300.0f;
    public float mTrickY2 = 1150.0f;
    public float mTrickY3 = 1000.0f;
    public float mTrickY4 = 900.0f;
    public float mPosition = 0.0f;
    public boolean mIsVerticalBefore = true;

    public interface OnCompletionListener {
        void onCompletion(LightningSprite lightningSprite);
    }

    public final float calculateOpacity(float f, float f2, int i) {
        float f3 = f + ((f2 * i) / 8.0f);
        if (f3 < 0.0f) {
            return 0.0f;
        }
        return f3;
    }

    public final float calculateSlim(float f, float f2, int i) {
        float f3 = f + (f2 * i);
        if (f3 < 0.0f) {
            return 0.0f;
        }
        return f3;
    }

    public final float calculateValue(float f, float f2, float f3) {
        if (f > f2 + f3) {
            return f - f3;
        }
        float f4 = f3 / 2.0f;
        if (f > f2 + f4) {
            return f - f4;
        }
        float f5 = f3 / 4.0f;
        return f > f2 + f5 ? f - f5 : f2;
    }

    public LightningSprite(Vector2 vector2, Vector2 vector22, int i, int i2, LightningType lightningType, boolean z) {
        this.mWinWidth = i;
        this.mWinHeight = i2;
        this.mIsDaytime = z;
        this.mLightningType = lightningType;
        initParaForVerticalLightning();
        setStartAndEnd(vector2, vector22);
    }

    public final void initParaForVerticalLightning() {
        this.mBranchMinOpacity = new ValueInfo(1.3f, 0.64f);
        this.mMainMinOpacity = new ValueInfo(2.6f, 0.8f);
        if (this.mIsDaytime) {
            this.mMainMinOpacity = new ValueInfo(2.4f, 0.7f);
        }
        this.mMinOpacity = new ValueInfo(2.0f, 1.6f);
        this.mBranchMinSlim = new ValueInfo(8.0f, 4.0f);
        this.mMainMinSlim = new ValueInfo(8.0f, 2.0f);
        this.mMinSlim = new ValueInfo(14.4f, 10.8f);
        this.mMainGlowOpacity = new ValueInfo(0.052f, 0.052f);
        this.mBranchGlowOpacity = new ValueInfo(0.045f, 0.045f);
        this.mMainGlowSlim = new ValueInfo(0.12f, 0.12f);
        this.mBranchGlowSlim = new ValueInfo(0.06f, 0.06f);
        this.mStartOpacity = 1.8f;
        this.mStartSlim = 8.0f;
        this.mGlowDrawCountInfo1 = new GlowDrawCountInfo(25, 40);
        this.mGlowDrawCountInfo2 = new GlowDrawCountInfo(100, 120);
    }

    public final void initParaForHorizentalLightning() {
        this.mBranchMinOpacity = new ValueInfo(1.3f, 0.64f);
        this.mMainMinOpacity = new ValueInfo(2.6f, 0.3f);
        this.mMinOpacity = new ValueInfo(1.8f, 1.6f);
        this.mBranchMinSlim = new ValueInfo(6.0f, 2.0f);
        this.mMainMinSlim = new ValueInfo(6.0f, 4.0f);
        this.mMinSlim = new ValueInfo(10.0f, 8.0f);
        this.mMainGlowOpacity = new ValueInfo(0.052f, 0.052f);
        this.mBranchGlowOpacity = new ValueInfo(0.045f, 0.045f);
        this.mMainGlowSlim = new ValueInfo(0.12f, 0.12f);
        this.mBranchGlowSlim = new ValueInfo(0.06f, 0.06f);
        this.mStartOpacity = 1.8f;
        this.mStartSlim = 8.0f;
        this.mGlowDrawCountInfo1 = new GlowDrawCountInfo(25, 40);
        this.mGlowDrawCountInfo2 = new GlowDrawCountInfo(100, 120);
    }

    public void create() {
        dispose();
        initOtherLightnings();
        this.mCurrentSegesCount = 0;
        this.mFirstDraw = false;
        this.mSpeedRatio = new float[20];
        int i = this.mMaxSegCount;
        this.particles = new float[i * 32];
        this.indices = new short[i * 6];
        this.mMesh = new Mesh(Mesh.VertexDataType.VertexBufferObject, true, i * 32, i * 6, new VertexAttribute(2, "a_position"), new VertexAttribute(2, "a_texCoord"), new VertexAttribute(4, "a_color"));
        this.mProgram = new ShaderProgram("thunder/lightningBolt.vert", "thunder/lightningBolt.frag");
        this.mProgramDual = new ShaderProgram("thunder/lightningBolt.vert", "thunder/lightningBolt.frag");
        this.mTexture = new Texture("thunder/lightingSeg.webp");
        this.mTextureDual = new Texture("thunder/lightingSeg.webp");
        OrthographicCamera orthographicCamera = new OrthographicCamera(this.mWinWidth, this.mWinHeight);
        this.mCamera = orthographicCamera;
        orthographicCamera.near = -1024.0f;
        orthographicCamera.far = 1024.0f;
        orthographicCamera.position.set(this.mWinWidth / 2.0f, this.mWinHeight / 2.0f, 0.0f);
        this.mCamera.update();
        this.mLightningBaseProgram = new ShaderProgram("base.vert", "thunder/lightningSprite.frag");
        this.mTextureBinder = new DefaultTextureBinder(0);
        this.mBackground = new BackgroundVertices(true, true);
        this.mUpSampleProgram = new ShaderProgram("base.vert", "thunder/upSample.frag");
        this.mDownSampleProgram = new ShaderProgram("base.vert", "thunder/downSample.frag");
        this.mSegList = new Vector();
        this.mMainLightningSegList = new Vector();
        this.mVertexInfo = new VertexInfo();
        setSpeedRatio();
    }

    public final void setSpeedRatio() {
        for (int i = 0; i < 20; i++) {
            this.mSpeedRatio[i] = MathUtils.random(1.0f, 3.0f);
        }
    }

    public void reset(Vector2 vector2, Vector2 vector22, LightningType lightningType) {
        this.mLightningType = lightningType;
        this.mCurrentSegesCount = 0;
        this.mFirstDraw = false;
        this.mFirstFinish = false;
        this.mFadeOutStartFlag = false;
        this.mFadeOutStartTime = 0.0f;
        this.mFadeOutDeltaTime = 0.0f;
        this.mFadeOutTime = 400.0f;
        this.mFadeOutDeltaOpacity = 0.04f;
        setStartAndEnd(vector2, vector22);
        setSpeedRatio();
    }

    public void render(float f, TextureBinder textureBinder) {
        int i;
        GLES20.glGetError();
        genMesh();
        this.mTextureBinder.begin();
        if (this.mDualBlurFrameBuffer2 == null) {
            this.mDualBlurFrameBuffer2 = new FrameBuffer(PixelFormat.RGBA_8888, this.mWinWidth, this.mWinHeight, false);
        }
        this.mDualBlurFrameBuffer2.begin();
        GLES20.glClearColor(0.0f, 0.0f, 0.0f, 0.0f);
        GLES20.glClear(16384);
        GLES20.glEnable(3042);
        GLES20.glBlendFunc(770, 1);
        this.mProgramDual.begin();
        Texture texture = this.mTextureDual;
        if (texture != null) {
            this.mProgramDual.setUniformi("CC_Texture0", textureBinder.bind(texture));
        }
        this.mProgramDual.setUniformMatrix("u_projViewTrans", this.mCamera.combined);
        float f2 = !this.mIsDaytime ? 1.5f : 1.2f;
        this.mProgramDual.setUniformf("u_opacity", 0.9f);
        this.mProgramDual.setUniformf("u_pow", f2);
        this.mMesh.render(this.mProgramDual, 4, 0, this.mNextSeg * 6);
        this.mProgramDual.end();
        this.mDualBlurFrameBuffer2.end(0, 0, this.mWinWidth, this.mWinHeight);
        dualBlur(this.mDualBlurFrameBuffer2);
        if (this.mFrameBuffer == null) {
            i = 3042;
            this.mFrameBuffer = new FrameBuffer(PixelFormat.RGBA_8888, this.mWinWidth, this.mWinHeight, false);
        } else {
            i = 3042;
        }
        this.mFrameBuffer.begin();
        GLES20.glClearColor(0.0f, 0.0f, 0.0f, 0.0f);
        GLES20.glClear(16384);
        GLES20.glEnable(i);
        GLES20.glBlendFunc(770, 1);
        this.mProgram.begin();
        Texture texture2 = this.mTexture;
        if (texture2 != null) {
            this.mProgram.setUniformi("CC_Texture0", textureBinder.bind(texture2));
        }
        this.mProgram.setUniformMatrix("u_projViewTrans", this.mCamera.combined);
        this.mProgram.setUniformf("u_opacity", 0.65f);
        this.mProgram.setUniformf("u_pow", f2);
        this.mMesh.render(this.mProgram, 4, 0, this.mNextSeg * 6);
        this.mProgram.end();
        this.mFrameBuffer.end(0, 0, this.mWinWidth, this.mWinHeight);
        this.mLightningBaseProgram.begin();
        GLES20.glEnable(i);
        this.mLightningBaseProgram.setUniformi("u_tex0", this.mTextureBinder.bind(this.mFrameBuffer.getColorBufferTexture()));
        this.mBackground.draw(this.mLightningBaseProgram);
        this.mLightningBaseProgram.end();
        this.mTextureBinder.end();
        GLES20.glEnable(i);
        GLES20.glBlendFunc(770, 771);
    }

    public final void dualBlur(FrameBuffer frameBuffer) {
        if (this.mDualBlurFrameBuffer1 == null) {
            this.mDualBlurFrameBuffer1 = new FrameBuffer(PixelFormat.RGBA_8888, this.mWinWidth, this.mWinHeight, false);
        }
        if (this.mDualBlurFrameBuffer2 == null) {
            this.mDualBlurFrameBuffer2 = new FrameBuffer(PixelFormat.RGBA_8888, this.mWinWidth, this.mWinHeight, false);
        }
        this.mDualBlurFrameBuffer1.begin();
        GLES20.glClearColor(0.0f, 0.0f, 0.0f, 1.0f);
        GLES20.glClear(16384);
        this.mDownSampleProgram.begin();
        GLES20.glEnable(3042);
        this.mDownSampleProgram.setUniformi("CC_Texture0", this.mTextureBinder.bind(frameBuffer.getColorBufferTexture()));
        this.mDownSampleProgram.setUniformf("u_resolution", this.mWinWidth, this.mWinHeight);
        this.mBackground.draw(this.mDownSampleProgram);
        this.mDownSampleProgram.end();
        this.mDualBlurFrameBuffer1.end(0, 0, this.mWinWidth, this.mWinHeight);
        this.mDualBlurFrameBuffer2.begin();
        GLES20.glClear(16384);
        this.mDownSampleProgram.begin();
        GLES20.glEnable(3042);
        this.mDownSampleProgram.setUniformi("CC_Texture0", this.mTextureBinder.bind(this.mDualBlurFrameBuffer1.getColorBufferTexture()));
        this.mDownSampleProgram.setUniformf("u_resolution", this.mWinWidth, this.mWinHeight);
        this.mBackground.draw(this.mDownSampleProgram);
        this.mDownSampleProgram.end();
        this.mDualBlurFrameBuffer2.end(0, 0, this.mWinWidth, this.mWinHeight);
        this.mDualBlurFrameBuffer1.begin();
        GLES20.glClear(16384);
        this.mUpSampleProgram.begin();
        GLES20.glEnable(3042);
        this.mUpSampleProgram.setUniformi("CC_Texture0", this.mTextureBinder.bind(this.mDualBlurFrameBuffer2.getColorBufferTexture()));
        this.mUpSampleProgram.setUniformf("u_resolution", this.mWinWidth, this.mWinHeight);
        this.mBackground.draw(this.mUpSampleProgram);
        this.mUpSampleProgram.end();
        this.mDualBlurFrameBuffer1.end(0, 0, this.mWinWidth, this.mWinHeight);
        this.mDualBlurFrameBuffer2.begin();
        GLES20.glClear(16384);
        this.mUpSampleProgram.begin();
        GLES20.glEnable(3042);
        this.mUpSampleProgram.setUniformi("CC_Texture0", this.mTextureBinder.bind(this.mDualBlurFrameBuffer1.getColorBufferTexture()));
        this.mUpSampleProgram.setUniformf("u_resolution", this.mWinWidth, this.mWinHeight);
        this.mBackground.draw(this.mUpSampleProgram);
        this.mUpSampleProgram.end();
        this.mDualBlurFrameBuffer2.end(0, 0, this.mWinWidth, this.mWinHeight);
        this.mLightningBaseProgram.begin();
        GLES20.glEnable(3042);
        this.mLightningBaseProgram.setUniformi("u_tex0", this.mTextureBinder.bind(this.mDualBlurFrameBuffer2.getColorBufferTexture()));
        this.mBackground.draw(this.mLightningBaseProgram);
        this.mLightningBaseProgram.end();
    }

    public int updateNGeneration(Vector2 vector2, Vector2 vector22) {
        float len = new Vector2(vector22).sub(vector2).len() * 2.0f;
        float f = this.mKOffset;
        float sqrt = len * ((float) Math.sqrt((f * f) + 0.25f));
        int i = 0;
        while (sqrt > 8.0f) {
            sqrt /= 2.0f;
            i++;
        }
        return i;
    }

    public Vector genSegesFromBranchSeg(LineSeg lineSeg, int i) {
        if (i <= 0) {
            return new Vector();
        }
        Vector vector = new Vector();
        vector.add(lineSeg);
        int i2 = lineSeg.branchStartGenerationID;
        int i3 = i2 + 1;
        while (i3 < i2 + i + 1) {
            Vector vector2 = new Vector();
            int size = vector.size();
            for (int i4 = 0; i4 < size; i4++) {
                Vector splitSeg = splitSeg((LineSeg) vector.elementAt(i4), i3, true, true);
                int size2 = splitSeg.size();
                for (int i5 = 0; i5 < size2; i5++) {
                    vector2.add((LineSeg) splitSeg.elementAt(i5));
                }
            }
            vector.clear();
            i3++;
            vector = vector2;
        }
        return vector;
    }

    public void genLighting() {
        genSeges();
    }

    public final void initOtherLightnings() {
        Vector vector = new Vector();
        this.mFindStarts = vector;
        vector.add(Boolean.FALSE);
        this.mStartPoints = new Vector();
        this.mEndPoints = new Vector();
        initStartEndPoints();
        Vector vector2 = new Vector();
        this.mFadeOutFlag = vector2;
        vector2.add(Boolean.TRUE);
        Vector vector3 = new Vector();
        this.mOpacityAndSlimRatio = vector3;
        vector3.add(Float.valueOf(1.0f));
        this.mOpacityAndSlimRatio.add(Float.valueOf(0.8f));
    }

    public final void initStartEndPoints() {
        this.mStartPoints.clear();
        this.mEndPoints.clear();
        this.mStartPoints.add(new Vector2(0.0f, this.mStartPoint.y - 180.0f));
        Vector vector = this.mEndPoints;
        Vector2 vector2 = this.mStartPoint;
        vector.add(new Vector2(vector2.x - 100.0f, vector2.y - 500.0f));
    }

    public final boolean checkWhethermainBranchReasonable(float f, float f2, float f3, boolean z) {
        Vector2 vector2 = new Vector2(f, f2);
        if (findPoint(vector2, z)) {
            if (z && Math.abs(vector2.x - f) < f3) {
                return true;
            }
            if (!z) {
                float f4 = vector2.y;
                if (f4 < f2 && Math.abs(f4 - f2) > f3 && Math.abs(vector2.y - f2) < this.mThresholdY) {
                    return true;
                }
            }
        }
        return false;
    }

    public final LineSeg createLineSeg(Vector2 vector2, Vector2 vector22, int i, int i2, int i3, Vector2 vector23, boolean z, float f, float f2, boolean z2, int i4, float f3, float f4, boolean z3) {
        LineSeg lineSeg = new LineSeg(vector2, vector22);
        lineSeg.branchID = i;
        lineSeg.branchStartGenerationID = i2;
        lineSeg.generationID = i3;
        lineSeg.branchEndPoint = new Vector2(vector23);
        lineSeg.mIsBranchHead = z;
        lineSeg.mSlim = f;
        lineSeg.mOpacity = f2;
        lineSeg.mFadeOut = z2;
        lineSeg.mLightningID = i4;
        lineSeg.mStartOpacity = f4;
        lineSeg.mStartSlim = f3;
        lineSeg.mResetFlag = z3;
        if (this.mIsVertical) {
            lineSeg.length = lineSeg.endPoint.y - lineSeg.startPoint.y;
            return lineSeg;
        }
        lineSeg.length = Math.abs(lineSeg.endPoint.x - lineSeg.startPoint.x);
        return lineSeg;
    }

    public final boolean findPoint(Vector2 vector2, boolean z) {
        boolean z2;
        LineSeg lineSeg = null;
        for (int i = 0; i < this.mMainLightningSegList.size(); i++) {
            lineSeg = (LineSeg) this.mMainLightningSegList.elementAt(i);
            if (z) {
                if (Math.abs(lineSeg.startPoint.y - vector2.y) < 16.0f) {
                    z2 = true;
                    break;
                }
            } else {
                if (Math.abs(lineSeg.startPoint.x - vector2.x) < 16.0f) {
                    z2 = true;
                    break;
                }
            }
        }
        z2 = false;
        if (lineSeg == null || !z2) {
            return false;
        }
        Vector2 vector22 = lineSeg.startPoint;
        vector2.x = vector22.x;
        vector2.y = vector22.y;
        return true;
    }

    public final void genSegesForMainLightning() {
        Vector2 vector2 = this.mStartPoint;
        Vector2 vector22 = this.mEndPoint;
        float f = this.mStartSlim;
        float f2 = this.mStartOpacity;
        LineSeg createLineSeg = createLineSeg(vector2, vector22, 0, 0, 0, vector22, true, f, f2, false, 0, f, f2, false);
        int i = this.mNGeneration;
        if (i == 0) {
            this.mMainLightningSegList.add(createLineSeg);
            return;
        }
        Vector genSegesFromBranchSeg = genSegesFromBranchSeg(createLineSeg, i);
        this.mMainLightningSegList = genSegesFromBranchSeg;
        calculateChildCount(genSegesFromBranchSeg);
    }

    public final boolean findPointByY(Vector2 vector2) {
        if (this.mIsVertical) {
            for (int i = 0; i < this.mMainLightningSegList.size(); i++) {
                LineSeg lineSeg = (LineSeg) this.mMainLightningSegList.elementAt(i);
                if (Math.abs(lineSeg.startPoint.y - vector2.y) < 16.0f) {
                    Vector2 vector22 = lineSeg.startPoint;
                    vector2.x = vector22.x;
                    vector2.y = vector22.y;
                    return true;
                }
            }
        }
        return false;
    }

    public final void calculateChildCount(Vector vector) {
        for (int i = 0; i < vector.size(); i++) {
            LineSeg lineSeg = (LineSeg) vector.elementAt(i);
            this.mSegList.add(lineSeg);
            if (lineSeg.mIsBranchHead) {
                LineSeg findChildren = findChildren(lineSeg);
                while (findChildren != null) {
                    lineSeg.branchChildCount++;
                    findChildren = findChildren(findChildren);
                }
            }
        }
    }

    public final void genSegesForOtherLightning() {
        initStartEndPoints();
        new Vector();
        for (int i = 0; i < this.mEndPoints.size(); i++) {
            ((Boolean) this.mFadeOutFlag.elementAt(i)).getClass();
            if (!((Boolean) this.mFindStarts.elementAt(i)).booleanValue() && findPointByY((Vector2) this.mStartPoints.elementAt(i))) {
                Vector2 vector2 = new Vector2((Vector2) this.mEndPoints.elementAt(i));
                if (findPointByY(vector2) && Math.abs(vector2.x - ((Vector2) this.mEndPoints.elementAt(i)).x) > 90.0f) {
                    if (vector2.x > this.mStartPoint.x) {
                        ((Vector2) this.mEndPoints.elementAt(i)).x = vector2.x - 90.0f;
                    } else {
                        ((Vector2) this.mEndPoints.elementAt(i)).x = vector2.x + 90.0f;
                    }
                }
                int i2 = i + 1;
                float floatValue = this.mStartSlim * ((Float) this.mOpacityAndSlimRatio.elementAt(i2)).floatValue();
                float floatValue2 = this.mStartOpacity * ((Float) this.mOpacityAndSlimRatio.elementAt(i2)).floatValue();
                LineSeg createLineSeg = createLineSeg((Vector2) this.mStartPoints.elementAt(i), (Vector2) this.mEndPoints.elementAt(i), 0, 0, 0, (Vector2) this.mEndPoints.elementAt(i), true, floatValue, floatValue2, true, i2, floatValue, floatValue2, false);
                int updateNGeneration = updateNGeneration(createLineSeg.startPoint, createLineSeg.endPoint);
                if (updateNGeneration == 0) {
                    this.mSegList.add(createLineSeg);
                } else {
                    calculateChildCount(genSegesFromBranchSeg(createLineSeg, updateNGeneration));
                }
            }
        }
    }

    public void genSeges() {
        this.mSegList.clear();
        this.mMainLightningSegList.clear();
        this.mTotalSegsCount = 0;
        while (true) {
            genSegesForMainLightning();
            if (checkWhethermainBranchReasonable(this.mFlagPointX, this.mFlagPointY, this.mThreshold, this.mFindByY)) {
                break;
            }
            this.mMainLightningSegList.clear();
            this.mSegList.clear();
        }
        if (this.mIsVertical) {
            genSegesForOtherLightning();
        }
        this.mTotalSegsCount = this.mSegList.size();
        setSegMinOpacityAndSlim();
    }

    public final void setSegMinOpacityAndSlim() {
        int i;
        float f;
        float f2;
        float f3;
        float f4;
        float calculateOpacity;
        float calculateSlim;
        for (int i2 = 0; i2 < this.mTotalSegsCount; i2++) {
            LineSeg lineSeg = (LineSeg) this.mSegList.elementAt(i2);
            if (lineSeg.mIsBranchHead && lineSeg.branchChildCount > 1 && (((i = lineSeg.branchID) == 0 || i == 1) && lineSeg.mLightningID == 0)) {
                float f5 = 1.0f;
                if (this.mIsVertical) {
                    float f6 = this.mStartPoint.y;
                    f5 = 1.2f * ((float) Math.sqrt(1.0f - ((f6 - lineSeg.startPoint.y) / (f6 - this.mEndPoint.y))));
                }
                if (lineSeg.mFadeOut) {
                    lineSeg.mMinOpacity = 0.0f;
                    lineSeg.mMinSlim = 0.0f;
                    f = 0.0f;
                    f2 = 0.0f;
                    f3 = 0.0f;
                    f4 = 0.0f;
                } else if (lineSeg.branchID == 0) {
                    ValueInfo valueInfo = this.mMainMinOpacity;
                    f2 = valueInfo.startValue;
                    ValueInfo valueInfo2 = this.mMainMinSlim;
                    f4 = valueInfo2.startValue;
                    float f7 = valueInfo.span;
                    int i3 = lineSeg.branchChildCount;
                    f = f7 / i3;
                    f3 = valueInfo2.span / i3;
                    lineSeg.mMinOpacity = f2;
                    lineSeg.mMinSlim = f4;
                } else {
                    ValueInfo valueInfo3 = this.mBranchMinOpacity;
                    float f8 = valueInfo3.startValue;
                    ValueInfo valueInfo4 = this.mBranchMinSlim;
                    float f9 = valueInfo4.startValue;
                    float f10 = f9 * f5;
                    float f11 = valueInfo3.span * f5;
                    int i4 = lineSeg.branchChildCount;
                    f = f11 / i4;
                    float f12 = (valueInfo4.span * f5) / i4;
                    lineSeg.mMinOpacity = f8 * f5;
                    lineSeg.mMinSlim = f9 * f5;
                    f2 = f8 * f5;
                    f3 = f12;
                    f4 = f10;
                }
                LineSeg findChildren = findChildren(lineSeg);
                int i5 = 0;
                while (findChildren != null) {
                    i5++;
                    if (findChildren.mFadeOut) {
                        calculateOpacity = 0.0f;
                        calculateSlim = 0.0f;
                    } else {
                        calculateOpacity = calculateOpacity(f2, f, i5);
                        calculateSlim = calculateSlim(f4, f3, i5);
                    }
                    findChildren.mMinOpacity = calculateOpacity;
                    findChildren.mMinSlim = calculateSlim;
                    findChildren = findChildren(findChildren);
                }
            }
        }
    }

    public final boolean checkWhetherSegBelongTop(LineSeg lineSeg) {
        if (lineSeg.branchID == 0) {
            return this.mIsVertical ? lineSeg.endPoint.y > this.mPosition : this.mIsFromLeft ? lineSeg.endPoint.x < this.mPosition : lineSeg.endPoint.x > this.mPosition;
        }
        return false;
    }

    public final LineSeg findChildren(LineSeg lineSeg) {
        Vector vector = lineSeg.childList;
        if (vector.size() == 0) {
            return null;
        }
        int i = 0;
        while (i < vector.size() && lineSeg.branchID != ((LineSeg) vector.elementAt(i)).branchID) {
            i++;
        }
        return (LineSeg) vector.elementAt(i);
    }

    public final Vector2 findMidPoint(LineSeg lineSeg, int i, float f) {
        float len = lineSeg.getLen() * this.mKOffset * f;
        if (checkWhetherSegBelongTop(lineSeg)) {
            len /= 1.2f;
        }
        if (lineSeg.mFadeOut && lineSeg.mLightningID > 0) {
            len /= 1.5f;
        }
        return lineSeg.getMidPoint().add(lineSeg.getRightNormal().scl(MathUtils.random(-len, len)));
    }

    /* JADX WARN: Code restructure failed: missing block: B:26:0x00a3, code lost:
    
        return r18.getMidPoint();
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
    */
    public final Vector2 findReasonableMidPoint(LineSeg lineSeg, int i, float f) {
        Vector2 findMidPoint = findMidPoint(lineSeg, i, 1.0f);
        int i2 = 0;
        while (true) {
            i2++;
            if (findMidPoint.y < this.mWinHeight && checkWhetherSplitReasonable(lineSeg.startPoint, findMidPoint, lineSeg.endPoint, f)) {
                return findMidPoint;
            }
            float f2 = findMidPoint.y;
            Vector2 vector2 = lineSeg.startPoint;
            float abs = (float) Math.abs((Math.atan2(f2 - vector2.y, findMidPoint.x - vector2.x) * 180.0d) / 3.1415927410125732d);
            Vector2 vector22 = lineSeg.endPoint;
            Math.abs((Math.atan2(vector22.y - findMidPoint.y, vector22.x - findMidPoint.x) * 180.0d) / 3.1415927410125732d);
            float f3 = abs - 90.0f;
            float abs2 = Math.abs(f3);
            float abs3 = Math.abs(f3);
            if (abs2 <= 5.0f || abs3 <= 5.0f) {
                break;
            }
            if (i2 > 0 && i2 <= 10) {
                findMidPoint = findMidPoint(lineSeg, i, 1.0f);
            } else if (10 < i2 && i2 <= 25) {
                findMidPoint = findMidPoint(lineSeg, i, 1.5f);
            } else {
                if (25 >= i2 || i2 > 50) {
                    break;
                }
                findMidPoint = findMidPoint(lineSeg, i, 3.0f);
            }
        }
        return lineSeg.getMidPoint();
    }

    public final Vector2 findSplitEnd(LineSeg lineSeg, Vector2 vector2, int i) {
        return lineSeg.getVec().rotate(MathUtils.random(-3.0f, 3.0f)).scl(((float) Math.pow(1.2000000476837158d, lineSeg.branchID)) * 0.8f).add(vector2);
    }

    public final Vector2 findReasonableSplitEnd(LineSeg lineSeg, Vector2 vector2, int i) {
        Vector2 findSplitEnd = findSplitEnd(lineSeg, vector2, i);
        if (checkWhetherSeg2Reasonable(vector2, findSplitEnd, 15.0f)) {
            return findSplitEnd;
        }
        float atan2 = (((float) Math.atan2(findSplitEnd.y - vector2.y, findSplitEnd.x - vector2.x)) * 180.0f) / 3.1415927f;
        if (this.mIsFromLeft) {
            if (0.0f >= atan2 || atan2 >= 90.0f) {
                return (-90.0f >= atan2 || atan2 >= 0.0f) ? findSplitEnd : findSplitEnd.rotate((-60.0f) - atan2);
            }
            return findSplitEnd.rotate(-(atan2 - 60.0f));
        }
        if (-180.0f >= atan2 || atan2 >= -90.0f) {
            return (90.0f >= atan2 || atan2 >= 180.0f) ? findSplitEnd : findSplitEnd.rotate(120.0f - atan2);
        }
        return findSplitEnd.rotate(-(atan2 - (-120.0f)));
    }

    public Vector splitSeg(LineSeg lineSeg, int i, boolean z, boolean z2) {
        Vector2 midPoint;
        float pow;
        double pow2;
        float f;
        LineSeg lineSeg2;
        int i2;
        Vector vector;
        LineSeg lineSeg3;
        double pow3;
        Vector vector2 = new Vector();
        if (z2) {
            if (this.mIsVertical || lineSeg.getLen() < 30.0f) {
                Vector2 findMidPoint = findMidPoint(lineSeg, i, 1.0f);
                if (this.mIsVertical) {
                    while (lineSeg.mLightningID == 0 && lineSeg.branchID == 0) {
                        float f2 = findMidPoint.x;
                        if (f2 > 0.0f && f2 < this.mWinWidth) {
                            break;
                        }
                        findMidPoint = findMidPoint(lineSeg, i, 1.0f);
                    }
                }
                midPoint = findMidPoint;
            } else if (lineSeg.getLen() > 300.0f) {
                midPoint = findReasonableMidPoint(lineSeg, i, 45.0f);
            } else if (lineSeg.getLen() > 150.0f) {
                midPoint = findReasonableMidPoint(lineSeg, i, 30.0f);
            } else {
                midPoint = findReasonableMidPoint(lineSeg, i, 20.0f);
            }
        } else {
            midPoint = lineSeg.getMidPoint();
        }
        if (this.mIsDaytime) {
            if (this.mIsVertical) {
                pow = (float) Math.sqrt(lineSeg.startPoint.y / this.mStartPoint.y);
                pow3 = Math.sqrt(midPoint.y / this.mStartPoint.y);
            } else {
                float f3 = this.mEndPoint.x;
                pow = (float) Math.pow((f3 - lineSeg.startPoint.x) / (f3 - this.mStartPoint.x), 0.09000000357627869d);
                float f4 = this.mEndPoint.x;
                pow3 = Math.pow((f4 - midPoint.x) / (f4 - this.mStartPoint.x), 0.09000000357627869d);
            }
            f = (float) pow3;
            float f5 = midPoint.y;
            if (f5 <= this.mTrickY0) {
                float f6 = f5 > this.mTrickY1 ? 0.98f : f5 > this.mTrickY2 ? 0.93f : f5 > this.mTrickY3 ? 0.9f : f5 > this.mTrickY4 ? 0.85f : 0.83f;
                pow *= f6;
                f *= f6;
            }
        } else {
            if (this.mIsVertical) {
                pow = (float) Math.pow(lineSeg.startPoint.y / this.mStartPoint.y, 0.05000000074505806d);
                pow2 = Math.pow(midPoint.y / this.mStartPoint.y, 0.05000000074505806d);
            } else {
                float f7 = this.mEndPoint.x;
                pow = (float) Math.pow((f7 - lineSeg.startPoint.x) / (f7 - this.mStartPoint.x), 0.09000000357627869d);
                float f8 = this.mEndPoint.x;
                pow2 = Math.pow((f8 - midPoint.x) / (f8 - this.mStartPoint.x), 0.09000000357627869d);
            }
            f = (float) pow2;
        }
        float f9 = f;
        float f10 = this.mStartSlim;
        float f11 = this.mStartOpacity;
        if (this.mIsVertical) {
            f10 = ((Float) this.mOpacityAndSlimRatio.elementAt(lineSeg.mLightningID)).floatValue() * this.mStartSlim;
            f11 = ((Float) this.mOpacityAndSlimRatio.elementAt(lineSeg.mLightningID)).floatValue() * this.mStartOpacity;
        }
        float f12 = f10;
        float f13 = f11;
        Vector2 vector22 = midPoint;
        float f14 = pow;
        float f15 = f14 * f12;
        float f16 = f14 * f13;
        LineSeg createLineSeg = createLineSeg(lineSeg.startPoint, vector22, lineSeg.branchID, lineSeg.branchStartGenerationID, lineSeg.generationID + 1, lineSeg.branchEndPoint, false, f15, f16, lineSeg.mFadeOut, lineSeg.mLightningID, f15, f16, false);
        float f17 = f9 * f12;
        float f18 = f9 * f13;
        LineSeg createLineSeg2 = createLineSeg(vector22, lineSeg.endPoint, lineSeg.branchID, lineSeg.branchStartGenerationID, lineSeg.generationID + 1, lineSeg.branchEndPoint, false, f17, f18, lineSeg.mFadeOut, lineSeg.mLightningID, f17, f18, false);
        if (lineSeg.mIsBranchHead) {
            lineSeg2 = createLineSeg;
            i2 = 1;
            lineSeg2.mIsBranchHead = true;
            lineSeg2.length = lineSeg.length;
        } else {
            lineSeg2 = createLineSeg;
            i2 = 1;
            lineSeg2.mIsBranchHead = false;
        }
        lineSeg2.father = lineSeg.father;
        lineSeg2.addChild(createLineSeg2);
        createLineSeg2.father = lineSeg2;
        createLineSeg2.childList = lineSeg.childList;
        LineSeg lineSeg4 = lineSeg.father;
        if (lineSeg4 != null) {
            lineSeg4.addChild(lineSeg2);
            lineSeg.father.removeChild(lineSeg);
        }
        for (int i3 = 0; i3 < lineSeg.childList.size(); i3++) {
            ((LineSeg) lineSeg.childList.elementAt(i3)).father = createLineSeg2;
        }
        vector2.add(lineSeg2);
        if (z && checkWhetherSplitSeg2(lineSeg, i)) {
            boolean z3 = this.mIsVertical;
            if (!z3 || (z3 && vector22.y < this.mPosition - 100.0f)) {
                Vector2 add = lineSeg2.getVec().rotate(MathUtils.random(-3.0f, 3.0f)).scl(((float) Math.pow(1.2000000476837158d, lineSeg.branchID)) * 0.8f).add(vector22);
                if (!this.mIsVertical) {
                    add = findReasonableSplitEnd(lineSeg2, vector22, i);
                }
                int i4 = lineSeg.branchID + i2;
                int i5 = lineSeg.generationID + i2;
                float f19 = this.mStartSlim;
                Vector2 vector23 = add;
                float f20 = this.mStartOpacity;
                LineSeg lineSeg5 = lineSeg2;
                LineSeg createLineSeg3 = createLineSeg(vector22, vector23, i4, i, i5, vector23, true, f9 * f19, f9 * f20, lineSeg.mFadeOut, lineSeg.mLightningID, f19 * f9, f9 * f20, false);
                createLineSeg3.father = lineSeg5;
                lineSeg5.addChild(createLineSeg3);
                if (this.mIsVertical) {
                    createLineSeg3.length = createLineSeg3.endPoint.y - createLineSeg3.startPoint.y;
                } else {
                    createLineSeg3.length = Math.abs(createLineSeg3.endPoint.x - createLineSeg3.startPoint.x);
                }
                vector = vector2;
                vector.add(createLineSeg3);
                lineSeg3 = createLineSeg2;
            } else {
                lineSeg3 = createLineSeg2;
                vector = vector2;
            }
        } else {
            vector = vector2;
            lineSeg3 = createLineSeg2;
        }
        vector.add(lineSeg3);
        return vector;
    }

    public final boolean checkWhetherSplitReasonable(Vector2 vector2, Vector2 vector22, Vector2 vector23, float f) {
        return Math.abs(90.0f - Math.abs((((float) Math.atan2((double) (vector22.y - vector2.y), (double) (vector22.x - vector2.x))) * 180.0f) / 3.1415927f)) > f && Math.abs(90.0f - Math.abs((((float) Math.atan2((double) (vector23.y - vector22.y), (double) (vector23.x - vector22.x))) * 180.0f) / 3.1415927f)) > f;
    }

    public final boolean checkWhetherSeg2Reasonable(Vector2 vector2, Vector2 vector22, float f) {
        return Math.abs(90.0f - Math.abs((((float) Math.atan2((double) (vector22.y - vector2.y), (double) (vector22.x - vector2.x))) * 180.0f) / 3.1415927f)) > f;
    }

    public final boolean catchProbability(float f) {
        return MathUtils.random() < f;
    }

    public boolean checkWhetherSplitSeg2(LineSeg lineSeg, int i) {
        double pow;
        Vector2 vector2;
        float abs;
        float f = 0.0f;
        if (lineSeg.mFadeOut || lineSeg.mLightningID > 0) {
            if (i < 2) {
                pow = Math.pow(0.800000011920929d, i - 1);
                f = (float) pow;
            }
        } else if (lineSeg.getLen() >= 150.0f && (vector2 = lineSeg.branchEndPoint) != null) {
            if (this.mIsVertical) {
                abs = Math.abs(lineSeg.startPoint.y - vector2.y);
            } else {
                abs = Math.abs(lineSeg.startPoint.x - vector2.x);
            }
            if (abs > 160.0f) {
                pow = Math.pow(0.699999988079071d, i - 1);
                f = (float) pow;
            }
        }
        return catchProbability(f);
    }

    public void genMesh() {
        int i;
        int i2;
        OnCompletionListener onCompletionListener;
        this.mStep = 0.5f;
        this.mNextSeg = 0;
        int i3 = 1;
        if (this.mCurrentSegesCount == this.mTotalSegsCount) {
            if (this.mFirstFinish) {
                long elapsedRealtime = SystemClock.elapsedRealtime() - this.mCountDownTime;
                this.mCountTime = elapsedRealtime;
                if (elapsedRealtime > 2400 && !this.mFadeOutStartFlag) {
                    this.mFadeOutStartTime = this.mDeltaTime;
                    this.mFadeOutStartFlag = true;
                }
            } else {
                this.mCountDownTime = SystemClock.elapsedRealtime();
                this.mFirstFinish = true;
            }
        } else {
            this.mCurrentSegesCount = 0;
        }
        if (this.mFadeOutDeltaTime >= this.mFadeOutTime && (onCompletionListener = this.mOnCompletionListener) != null) {
            onCompletionListener.onCompletion(this);
            return;
        }
        if (!this.mFirstDraw) {
            this.mStartTime = SystemClock.elapsedRealtime();
            this.mDeltaTime = 0L;
            this.mFirstDraw = true;
        } else {
            this.mDeltaTime = SystemClock.elapsedRealtime() - this.mStartTime;
        }
        updateStep();
        if (!this.mFadeOutStartFlag) {
            if (this.mIsVertical) {
                this.mCurrentEnd -= this.mStep;
            } else if (this.mIsFromLeft) {
                this.mCurrentEnd += this.mStep;
            } else {
                this.mCurrentEnd -= this.mStep;
            }
        }
        int size = this.mSegList.size();
        int i4 = 0;
        while (i4 < size) {
            LineSeg lineSeg = (LineSeg) this.mSegList.elementAt(i4);
            if (!this.mIsVertical ? !(!this.mIsFromLeft ? lineSeg.startPoint.x < this.mCurrentEnd : lineSeg.startPoint.x > this.mCurrentEnd) : lineSeg.startPoint.y < this.mCurrentEnd) {
                this.mCurrentSegesCount += i3;
                calculateOpacityAndSlim(lineSeg);
                calculatePointPosition(lineSeg);
                VertexInfo vertexInfo = this.mVertexInfo;
                Color color = vertexInfo.mSegColor;
                float f = lineSeg.mOpacity * 0.35f;
                color.a = f;
                int i5 = this.mNextSeg;
                int i6 = i5 * 32;
                int i7 = i5 * 6;
                short s = (short) (i5 * 4);
                float[] fArr = this.particles;
                Vector2 vector2 = vertexInfo.mSegP0;
                fArr[i6] = vector2.x;
                fArr[i6 + 1] = vector2.y;
                Vector2 vector22 = vertexInfo.texCoord0;
                i = i3;
                fArr[i6 + 2] = vector22.x;
                fArr[i6 + 3] = vector22.y;
                float f2 = color.r;
                fArr[i6 + 4] = f2;
                float f3 = color.g;
                fArr[i6 + 5] = f3;
                float f4 = color.b;
                fArr[i6 + 6] = f4;
                fArr[i6 + 7] = f;
                short s2 = (short) (s + 1);
                Vector2 vector23 = vertexInfo.mSegP1;
                i2 = size;
                fArr[i6 + 8] = vector23.x;
                fArr[i6 + 9] = vector23.y;
                Vector2 vector24 = vertexInfo.texCoord1;
                fArr[i6 + 10] = vector24.x;
                fArr[i6 + 11] = vector24.y;
                fArr[i6 + 12] = f2;
                fArr[i6 + 13] = f3;
                fArr[i6 + 14] = f4;
                fArr[i6 + 15] = f;
                short s3 = (short) (s2 + 1);
                Vector2 vector25 = vertexInfo.mSegP2;
                fArr[i6 + 16] = vector25.x;
                fArr[i6 + 17] = vector25.y;
                Vector2 vector26 = vertexInfo.texCoord2;
                fArr[i6 + 18] = vector26.x;
                fArr[i6 + 19] = vector26.y;
                fArr[i6 + 20] = f2;
                fArr[i6 + 21] = f3;
                fArr[i6 + 22] = f4;
                fArr[i6 + 23] = f;
                Vector2 vector27 = vertexInfo.mSegP3;
                fArr[i6 + 24] = vector27.x;
                fArr[i6 + 25] = vector27.y;
                Vector2 vector28 = vertexInfo.texCoord3;
                fArr[i6 + 26] = vector28.x;
                fArr[i6 + 27] = vector28.y;
                fArr[i6 + 28] = f2;
                fArr[i6 + 29] = f3;
                fArr[i6 + 30] = f4;
                fArr[i6 + 31] = f;
                short[] sArr = this.indices;
                sArr[i7] = s;
                sArr[i7 + 1] = s2;
                sArr[i7 + 2] = s3;
                sArr[i7 + 3] = s;
                sArr[i7 + 4] = s3;
                sArr[i7 + 5] = (short) (s3 + 1);
                this.mNextSeg = i5 + 1;
            } else {
                i2 = size;
                i = i3;
            }
            i4++;
            i3 = i;
            size = i2;
        }
        this.mMesh.setVertices(this.particles, 0, this.mNextSeg * 32);
        this.mMesh.setIndices(this.indices, 0, this.mNextSeg * 6);
    }

    public final void updateStep() {
        long j = this.mDeltaTime;
        if (0 < j && j <= 500) {
            this.mStep = 2.5f;
            return;
        }
        if (500 < j && j <= 1000) {
            this.mStep = 2.0f;
            return;
        }
        if (1000 < j && j <= 2000) {
            this.mStep = 1.5f;
            return;
        }
        if (2000 < j && j <= 3500) {
            this.mStep = 2.8f;
            return;
        }
        if (3500 < j && j <= 5000) {
            this.mStep = 4.0f;
            return;
        }
        if (5000 < j && j <= 5500) {
            this.mStep = 6.0f;
        } else if (j > 5500) {
            this.mStep = 7.0f;
        }
    }

    public final void calculateFadeOut(LineSeg lineSeg) {
        float f = this.mDeltaTime - this.mFadeOutStartTime;
        this.mFadeOutDeltaTime = f;
        float f2 = lineSeg.mOpacity;
        if (f2 <= 0.8f) {
            return;
        }
        if (0.0f < f && f < 1000.0f) {
            lineSeg.mOpacity = calculateValue(f2, 0.3f, this.mFadeOutDeltaOpacity);
            lineSeg.mSlim = calculateValue(lineSeg.mSlim, 0.0f, 0.05f);
        } else {
            lineSeg.mOpacity = calculateValue(f2, 0.0f, 1.0f);
            lineSeg.mSlim = calculateValue(lineSeg.mSlim, 0.0f, 0.5f);
        }
    }

    public void fadeOut() {
        this.mFadeOutStartFlag = true;
        this.mFadeOutStartTime = this.mDeltaTime;
        this.mFadeOutTime = 150.0f;
        this.mFadeOutDeltaOpacity = 0.15f;
    }

    public final void calculateOpacityAndSlim(LineSeg lineSeg) {
        if (!this.mFadeOutStartFlag) {
            calculateGlow(lineSeg);
        } else {
            if (lineSeg.mOpacity <= 0.0f || lineSeg.mSlim <= 0.0f) {
                return;
            }
            calculateFadeOut(lineSeg);
        }
    }

    public final void calculateGlow(LineSeg lineSeg) {
        float f;
        float f2;
        float f3;
        float f4;
        float f5;
        float f6;
        float f7;
        float f8;
        float f9;
        int i;
        int i2;
        if (lineSeg.isDrawedBefore) {
            lineSeg.draw_count++;
            boolean checkWhetherSegBelongTop = checkWhetherSegBelongTop(lineSeg);
            if (checkWhetherSegBelongTop) {
                int i3 = lineSeg.draw_count;
                if (i3 > 5 && i3 <= 8) {
                    lineSeg.mOpacity += 0.25f;
                    lineSeg.mSlim += 1.5f;
                } else if (i3 > 8 && i3 < 12) {
                    lineSeg.mOpacity += 0.005f;
                    lineSeg.mSlim += 0.05f;
                }
            }
            if (lineSeg.branchID == 0 && lineSeg.mLightningID == 0) {
                f2 = this.mMainGlowOpacity.startValue;
                f4 = this.mMainGlowSlim.startValue;
            } else {
                if (lineSeg.mLightningID > 0) {
                    f = 0.6f;
                    f2 = this.mBranchGlowOpacity.startValue * 0.6f;
                    f3 = this.mBranchGlowSlim.startValue;
                } else {
                    f = 0.9f;
                    f2 = this.mBranchGlowOpacity.startValue * 0.9f;
                    f3 = this.mBranchGlowSlim.startValue;
                }
                f4 = f * f3;
            }
            boolean z = this.mIsVertical;
            if (z) {
                float f10 = this.mStartPoint.y;
                f5 = 1.0f - ((f10 - lineSeg.startPoint.y) / (f10 - this.mEndPoint.y));
            } else {
                float f11 = this.mEndPoint.x;
                f5 = (f11 - lineSeg.startPoint.x) / (f11 - this.mStartPoint.x);
            }
            float f12 = f2 * f5;
            float f13 = f5 * f4;
            if (z) {
                float f14 = lineSeg.endPoint.y;
                f6 = this.mStartPoint.y;
                f7 = f14 - f6;
                f8 = this.mEndPoint.y;
            } else {
                float f15 = lineSeg.endPoint.x;
                f6 = this.mStartPoint.x;
                f7 = f15 - f6;
                f8 = this.mEndPoint.x;
            }
            float f16 = (f7 / (f8 - f6)) + 1.0f;
            int i4 = (int) (this.mGlowDrawCountInfo2.mUpStart / f16);
            int i5 = (int) (this.mGlowDrawCountInfo2.mUpEnd / f16);
            int i6 = lineSeg.branchID;
            if (i6 < 20) {
                f9 = this.mSpeedRatio[i6];
            } else {
                f9 = this.mSpeedRatio[0];
            }
            int i7 = (int) (f5 * f9);
            int i8 = (int) (f6 * f9);
            int i9 = (int) (i4 * f9);
            int i10 = (int) (i5 * f9);
            int i11 = (i7 + i8) / 2;
            int i12 = (i9 + i10) / 2;
            if (!checkWhetherSegBelongTop && (i2 = lineSeg.draw_count) > i7 && i2 <= i8) {
                lineSeg.mOpacity += f12 / f9;
                lineSeg.mSlim += f13 / f9;
            }
            if (!checkWhetherSegBelongTop && (i = lineSeg.draw_count) > i9 && i <= i10) {
                if (lineSeg.mResetFlag) {
                    lineSeg.mOpacity += (f12 * f16) / f9;
                    lineSeg.mSlim += (f13 * f16) / f9;
                } else {
                    lineSeg.mOpacity = lineSeg.mStartOpacity;
                    lineSeg.mSlim = lineSeg.mStartSlim;
                    lineSeg.mResetFlag = true;
                }
            }
            int i13 = lineSeg.draw_count;
            if ((i13 <= i11 || i13 >= i9) && i13 <= i12) {
                return;
            }
            if (checkWhetherSegBelongTop) {
                lineSeg.mOpacity = calculateValue(lineSeg.mOpacity, lineSeg.mMinOpacity, 0.03f);
            } else {
                lineSeg.mOpacity = calculateValue(lineSeg.mOpacity, lineSeg.mMinOpacity, 0.1f);
            }
            float f17 = lineSeg.mSlim;
            float f18 = lineSeg.mMinSlim;
            if (f17 > f18) {
                lineSeg.mSlim = calculateValue(f17, f18, 0.05f);
                return;
            }
            return;
        }
        lineSeg.isDrawedBefore = true;
        lineSeg.draw_count = 1;
    }

    public final void calculatePointPosition(LineSeg lineSeg) {
        Vector2 vector2 = lineSeg.endPoint;
        float f = vector2.x;
        Vector2 vector22 = lineSeg.startPoint;
        float f2 = f - vector22.x;
        float f3 = vector2.y - vector22.y;
        float sqrt = (float) Math.sqrt((f2 * f2) + (f3 * f3));
        float f4 = f2 / sqrt;
        float f5 = f3 / sqrt;
        VertexInfo vertexInfo = this.mVertexInfo;
        Vector2 vector23 = vertexInfo.mSegLeft;
        float f6 = lineSeg.mSlim;
        vector23.x = ((-f6) / 2.0f) * f5;
        float f7 = -f4;
        vector23.y = ((-f6) / 2.0f) * f7;
        Vector2 vector24 = vertexInfo.mSegRight;
        float f8 = f5 * (f6 / 2.0f);
        vector24.x = f8;
        float f9 = f7 * (f6 / 2.0f);
        vector24.y = f9;
        Vector2 vector25 = vertexInfo.mSegP0;
        Vector2 vector26 = lineSeg.endPoint;
        vector25.x = vector26.x + f8;
        vector25.y = vector26.y + f9;
        Vector2 vector27 = vertexInfo.mSegP1;
        vector27.x = vector26.x + vector23.x;
        vector27.y = vector26.y + vector23.y;
        Vector2 vector28 = vertexInfo.mSegP2;
        Vector2 vector29 = lineSeg.startPoint;
        vector28.x = vector29.x + vector23.x;
        vector28.y = vector29.y + vector23.y;
        Vector2 vector210 = vertexInfo.mSegP3;
        vector210.x = vector29.x + vector24.x;
        vector210.y = vector29.y + vector24.y;
        Vector2 vector211 = vertexInfo.mMid;
        float f10 = (vector29.x + vector26.x) / 2.0f;
        vector211.x = f10;
        float f11 = (vector29.y + vector26.y) / 2.0f;
        vector211.y = f11;
        Vector2 vector212 = vertexInfo.mScaleSegP0;
        vector212.x = (vector25.x - f10) * 10.0f;
        vector212.y = (vector25.y - f11) * 10.0f;
        Vector2 vector213 = vertexInfo.mScaleSegP1;
        vector213.x = (vector27.x - vector211.x) * 10.0f;
        vector213.y = (vector27.y - vector211.y) * 10.0f;
        Vector2 vector214 = vertexInfo.mScaleSegP2;
        vector214.x = (vector28.x - vector211.x) * 10.0f;
        vector214.y = (vector28.y - vector211.y) * 10.0f;
        Vector2 vector215 = vertexInfo.mScaleSegP3;
        vector215.x = (vector210.x - vector211.x) * 10.0f;
        vector215.y = (vector210.y - vector211.y) * 10.0f;
        vector25.x = vector211.x + vector212.x;
        vector25.y = vector211.y + vector212.y;
        vector27.x = vector211.x + vector213.x;
        vector27.y = vector211.y + vector213.y;
        vector28.x = vector211.x + vector214.x;
        vector28.y = vector211.y + vector214.y;
        vector210.x = vector211.x + vector215.x;
        vector210.y = vector211.y + vector215.y;
    }

    public void setStartAndEnd(Vector2 vector2, Vector2 vector22) {
        this.mStartPoint = new Vector2(vector2);
        this.mEndPoint = new Vector2(vector22);
        LightningType lightningType = this.mLightningType;
        if (lightningType == LightningType.LeftVertical || lightningType == LightningType.RightVertical) {
            this.mIsVertical = true;
            Vector2 vector23 = this.mStartPoint;
            float f = vector23.y;
            this.mCurrentEnd = f;
            this.mPosition = f - 130.0f;
            this.mThreshold = 30.0f;
            this.mFlagPointX = vector23.x;
            this.mFlagPointY = f - 200.0f;
            this.mFindByY = true;
        } else {
            this.mIsVertical = false;
            Vector2 vector24 = this.mStartPoint;
            float f2 = vector24.x;
            this.mCurrentEnd = f2;
            this.mThreshold = 30.0f;
            this.mThresholdY = 100.0f;
            this.mFlagPointY = vector24.y;
            this.mFindByY = false;
            if (lightningType == LightningType.LeftHorizontal || lightningType == LightningType.TopLeftHorizontal) {
                this.mIsFromLeft = true;
                this.mFlagPointX = 100.0f + f2;
                this.mPosition = f2 + 70.0f;
            } else {
                this.mIsFromLeft = false;
                this.mFlagPointX = f2 - 100.0f;
                this.mPosition = f2 - 70.0f;
            }
        }
        boolean z = this.mIsVertical;
        if (z != this.mIsVerticalBefore) {
            this.mIsVerticalBefore = z;
            if (z) {
                initParaForVerticalLightning();
            } else {
                initParaForHorizentalLightning();
            }
        }
        this.mNGeneration = updateNGeneration(this.mStartPoint, this.mEndPoint);
    }

    public void setIsDaytime(boolean z) {
        this.mIsDaytime = z;
    }

    @Override // com.oplusos.gdxlite.utils.Disposable
    public void dispose() {
        Dispose.dispose(this.mProgram);
        Dispose.dispose(this.mLightningBaseProgram);
        Dispose.dispose(this.mProgramDual);
        Dispose.dispose(this.mTexture);
        Dispose.dispose(this.mTextureDual);
        Dispose.dispose(this.mMesh);
        Dispose.dispose(this.mBackground);
        Dispose.dispose(this.mFrameBuffer);
        this.mFrameBuffer = null;
        Dispose.dispose(this.mDualBlurFrameBuffer1);
        this.mDualBlurFrameBuffer1 = null;
        Dispose.dispose(this.mDualBlurFrameBuffer2);
        this.mDualBlurFrameBuffer2 = null;
        Vector vector = this.mSegList;
        if (vector != null) {
            vector.clear();
            this.mSegList = null;
        }
        Vector vector2 = this.mMainLightningSegList;
        if (vector2 != null) {
            vector2.clear();
            this.mMainLightningSegList = null;
        }
    }

    public void setOnCompletionListener(OnCompletionListener onCompletionListener) {
        this.mOnCompletionListener = onCompletionListener;
    }

    public class VertexInfo {
        public Color mSegColor = new Color(1.0f, 1.0f, 1.0f, 1.0f);
        public Vector2 mSegP0 = new Vector2(0.0f, 0.0f);
        public Vector2 mSegP1 = new Vector2(0.0f, 0.0f);
        public Vector2 mSegP2 = new Vector2(0.0f, 0.0f);
        public Vector2 mSegP3 = new Vector2(0.0f, 0.0f);
        public Vector2 mScaleSegP0 = new Vector2(0.0f, 0.0f);
        public Vector2 mScaleSegP1 = new Vector2(0.0f, 0.0f);
        public Vector2 mScaleSegP2 = new Vector2(0.0f, 0.0f);
        public Vector2 mScaleSegP3 = new Vector2(0.0f, 0.0f);
        public Vector2 mMid = new Vector2(0.0f, 0.0f);
        public Vector2 mSegRight = new Vector2(0.0f, 0.0f);
        public Vector2 mSegLeft = new Vector2(0.0f, 0.0f);
        public Vector2 texCoord0 = new Vector2(0.0f, 0.0f);
        public Vector2 texCoord1 = new Vector2(0.0f, 1.0f);
        public Vector2 texCoord2 = new Vector2(1.0f, 1.0f);
        public Vector2 texCoord3 = new Vector2(1.0f, 0.0f);

        public VertexInfo() {
        }
    }

    public class ValueInfo {
        public float endValue;
        public float span;
        public float startValue;

        public ValueInfo(float f, float f2) {
            this.startValue = f;
            this.endValue = f2;
            this.span = f2 - f;
        }
    }

    public class GlowDrawCountInfo {
        public int mDownStart;
        public int mUpEnd;
        public int mUpStart;

        public GlowDrawCountInfo(int i, int i2) {
            this.mUpStart = i;
            this.mUpEnd = i2;
            this.mDownStart = (i + i2) / 2;
        }
    }
}

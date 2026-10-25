package com.oplus.vfxsdk.common;
import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Intrinsics;

import android.animation.TimeInterpolator;
import android.view.Choreographer;
import android.view.animation.PathInterpolator;
import com.heytap.log.consts.BusinessType;
import com.oplus.channel.client.data.Action;
import com.oplus.smartenginehelper.ParserTag;
import com.oplus.smartenginehelper.entity.ClickApiEntity;
import com.oplus.smartenginehelper.entity.TextEntity;
import com.oplus.vfxsdk.common.api.ILinkProxy;
import com.oplus.vfxsdk.common.api.IPlayer;
import com.oplus.vfxsdk.common.parameter.IPop;
import com.oplus.vfxsdk.common.parameter.IUpdate;
import defpackage.COUISpringAnimation;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.concurrent.CopyOnWriteArrayList;
import kotlin.NoWhenBranchMatchedException;
import kotlin.collections.ArraysKt;
import kotlin.collections.ArraysKt;
import kotlin.comparisons.ComparisonsKt;
import kotlin.enums.EnumEntries;
import kotlin.enums.EnumEntriesKt;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
/* loaded from: classes.dex */
public final class Animator implements IPlayer {
    public static final String TAG = "VFX:Animator";
    private final COEExpressions coeExpressions;
    private final AnimatorValue data;
    private final FrameCallbackWrapper frameCb;
    private ILinkProxy iLinkProxy;
    private boolean isAnimEnd;
    private boolean isPlayMainLooper;
    private Function0 mAnimEndListener;
    private CopyOnWriteArrayList<AnimEndListener> mAnimEndListenerList;
    private ArrayList<AnimatorLine> mAnimLines;
    private AnimMode mAnimMode;
    private float mAnimSpeed;
    private Function0 mAnimStartListener;
    private AnimaStatus mAnimStatus;
    private boolean mAnimStatusChanged;
    private Function1 mAnimUpdateListener;
    private double mCurrTime;
    private int mDirection;
    private double mEndTime;
    private boolean mPlayToDirty;
    private double mPlayToTime;
    private double mStartTime;
    private double mSyncPreTime;

    private final double clampValue(double value, double start, double end) {
        return value > end ? end : value < start ? start : value;
    }

    public Animator(AnimatorValue data, COEExpressions coeExpressions, ILinkProxy iLinkProxy) {
        Intrinsics.checkNotNullParameter(data, "data");
        Intrinsics.checkNotNullParameter(coeExpressions, "coeExpressions");
        this.data = data;
        this.coeExpressions = coeExpressions;
        this.iLinkProxy = iLinkProxy;
        this.mStartTime = Double.MAX_VALUE;
        this.mEndTime = Double.MIN_VALUE;
        this.mAnimLines = new ArrayList<>();
        this.mAnimSpeed = 1.0f;
        this.mSyncPreTime = -1.0d;
        this.mDirection = 1;
        this.mAnimMode = AnimMode.ONCE;
        this.mAnimStatus = AnimaStatus.Pause;
        this.isPlayMainLooper = true;
        this.frameCb = new FrameCallbackWrapper(this);
        this.mAnimEndListenerList = new CopyOnWriteArrayList<>();
    }

    public /* synthetic */ Animator(AnimatorValue animatorValue, COEExpressions cOEExpressions, ILinkProxy iLinkProxy, int i, DefaultConstructorMarker defaultConstructorMarker) {
        this(animatorValue, cOEExpressions, (i & 4) != 0 ? null : iLinkProxy);
    }

    public final COEExpressions getCoeExpressions() {
        return this.coeExpressions;
    }

    public final AnimatorValue getData() {
        return this.data;
    }

    public final ILinkProxy getILinkProxy() {
        return this.iLinkProxy;
    }

    public final void setILinkProxy(ILinkProxy iLinkProxy) {
        this.iLinkProxy = iLinkProxy;
    }

        public static enum AnimMode {
        LOOP, REVERSE_LOOP, ONCE;
    }

        public static enum AnimaStatus {
        Play, Pause, Stop;
    }

    public final AnimMode getMAnimMode() {
        return this.mAnimMode;
    }

    public final void setMAnimMode(AnimMode animMode) {
        Intrinsics.checkNotNullParameter(animMode, "<set-?>");
        this.mAnimMode = animMode;
    }

    public final AnimaStatus getMAnimStatus() {
        return this.mAnimStatus;
    }

    public final void setMAnimStatus(AnimaStatus animaStatus) {
        Intrinsics.checkNotNullParameter(animaStatus, "<set-?>");
        this.mAnimStatus = animaStatus;
    }

    /* renamed from: isPlayMainLooper, reason: from getter */
    public final boolean getIsPlayMainLooper() {
        return this.isPlayMainLooper;
    }

    public final void setPlayMainLooper(boolean z) {
        this.isPlayMainLooper = z;
    }

    /* loaded from: classes.dex */
    public final class AnimatorLine {
        public float currentTime;
        public float lastUpdateTime;
        public IKey[] mAnimKeys;
        public final AnimLine mAnimLine;
        public float mCurrentValue;
        public float mEndTime;
        public String mName;
        public Object mOrigin;
        public IPop mPop;
        public float mStartTime;
        public IUpdate mUpdate;
        public final /* synthetic */ Animator this$0;

        public AnimatorLine(Animator animator, AnimLine mAnimLine) {
            Intrinsics.checkNotNullParameter(mAnimLine, "mAnimLine");
            this.this$0 = animator;
            this.mAnimLine = mAnimLine;
            this.currentTime = -1.0f;
            this.lastUpdateTime = -1.0f;
            this.mName = mAnimLine.getName();
            this.mUpdate = mAnimLine.getUpdate();
            this.mPop = mAnimLine.getPop();
            IKey[] animKeys = mAnimLine.getAnimKeys();
            this.mAnimKeys = animKeys;
            if (animKeys.length > 1) {
                ArraysKt.sortWith(animKeys, new Comparator() { // from class: com.oplus.vfxsdk.common.Animator$AnimatorLine$special$$inlined$sortBy$1
                    @Override // java.util.Comparator
                    public final int compare(Object obj, Object obj2) {
                        return ComparisonsKt.compareValues(Float.valueOf(((IKey) obj).getTime()), Float.valueOf(((IKey) obj2).getTime()));
                    }
                });
            }
            this.mStartTime = ((IKey) ArraysKt.first(this.mAnimKeys)).getTime();
            this.mEndTime = ((IKey) ArraysKt.last(this.mAnimKeys)).getTime();
            this.mCurrentValue = ((IKey) ArraysKt.first(this.mAnimKeys)).getValue();
        }

        public final AnimLine getMAnimLine() {
            return this.mAnimLine;
        }

        public final float getMStartTime() {
            return this.mStartTime;
        }

        public final float getMEndTime() {
            return this.mEndTime;
        }

        public static /* synthetic */ void seekTo$default(AnimatorLine animatorLine, double d2, boolean z, int i, Object obj) {
            if ((i & 2) != 0) {
                z = false;
            }
            animatorLine.seekTo(d2, z);
        }

        public final void seekTo(double d2, boolean z) {
            float f = (float) d2;
            if (this.currentTime != f || z || d2 == 0.0d) {
                this.currentTime = f;
                seekOnce(z);
            }
        }

        public final float getAnimKeyValue(IKey animKey) {
            AnimKey animKey2;
            String expr;
            float f;
            Intrinsics.checkNotNullParameter(animKey, "animKey");
            if ((animKey instanceof AnimKey) && (expr = (animKey2 = (AnimKey) animKey).getExpr()) != null && expr.length() != 0) {
                Object obj = this.mOrigin;
                if (obj == null || !(obj instanceof Float)) {
                    f = 0.0f;
                } else {
                    Intrinsics.checkNotNull(obj, "null cannot be cast to non-null type kotlin.Float");
                    f = ((Float) obj).floatValue();
                }
                COEExpressions coeExpressions = this.this$0.getCoeExpressions();
                String expr2 = animKey2.getExpr();
                Intrinsics.checkNotNull(expr2);
                return coeExpressions.getValue(expr2, animKey.getValue(), f).floatValue();
            }
            return animKey.getValue();
        }

        public final void animAction(EventKey eventKey) {
            String custom;
            String custom2;
            ArrayList arrayList = new ArrayList();
            if (this.this$0.getILinkProxy() == null) {
                return;
            }
            Integer[] linkIds = eventKey.getLinkIds();
            int i = 0;
            if (linkIds != null) {
                Animator animator = this.this$0;
                for (Integer num : linkIds) {
                    int intValue = num.intValue();
                    ILinkProxy iLinkProxy = animator.getILinkProxy();
                    Intrinsics.checkNotNull(iLinkProxy);
                    IPlayer byId = iLinkProxy.getById(intValue);
                    if (byId != null) {
                        arrayList.add(byId);
                    }
                }
            }
            int size = arrayList.size();
            while (i < size) {
                Object obj = arrayList.get(i);
                i++;
                IPlayer iPlayer = (IPlayer) obj;
                String action = eventKey.getAction();
                if (action != null) {
                    switch (action.hashCode()) {
                        case -906224877:
                            if (action.equals("seekTo") && (custom = eventKey.getCustom()) != null && custom.length() != 0) {
                                iPlayer.seekTo(Double.parseDouble(eventKey.getCustom()));
                                break;
                            }
                            break;
                        case 3443508:
                            if (action.equals(BusinessType.PLAY)) {
                                iPlayer.play();
                                break;
                            } else {
                                break;
                            }
                        case 3540994:
                            if (action.equals(Action.LIFE_CIRCLE_VALUE_STOP)) {
                                iPlayer.stop();
                                break;
                            } else {
                                break;
                            }
                        case 106440182:
                            if (action.equals("pause")) {
                                iPlayer.pause();
                                break;
                            } else {
                                break;
                            }
                        case 109641799:
                            if (action.equals(ClickApiEntity.SPEED) && (custom2 = eventKey.getCustom()) != null && custom2.length() != 0) {
                                iPlayer.setSpeed(Float.parseFloat(eventKey.getCustom()));
                                break;
                            }
                            break;
                    }
                }
            }
        }

        public final void cacheExprValue(float f) {
            this.mOrigin = Float.valueOf(f);
            for (IKey iKey : this.mAnimKeys) {
                iKey.setCacheValue(getAnimKeyValue(iKey));
            }
        }

        public final void seekOnce(boolean z) {
            ILinkProxy iLinkProxy;
            IKey[] iKeyArr = this.mAnimKeys;
            int binarySearchByKey = AnimatorKt.binarySearchByKey(iKeyArr, Float.valueOf(this.currentTime), new Function1<IKey, Float>() { // from class: com.oplus.vfxsdk.common.Animator$AnimatorLine$seekOnce$index$1
                @Override // kotlin.jvm.functions.Function1
                public final Float invoke(IKey it) {
                    Intrinsics.checkNotNullParameter(it, "it");
                    return Float.valueOf(it.getTime());
                }
            });
            float f = 0.0f;
            if (this.currentTime == 0.0f) {
                this.lastUpdateTime = 0.0f;
            }
            IPop iPop = this.mPop;
            Object popValue = iPop != null ? iPop.popValue(this.mAnimLine.getChannelData(), this.mName, this.mAnimLine.getIndex()) : null;
            if ((z || binarySearchByKey <= 0) && (popValue instanceof Float)) {
                cacheExprValue(((Number) popValue).floatValue());
            }
            if (this.mAnimLine.getType() == UniformType.Event) {
                if (binarySearchByKey > 0) {
                    IKey iKey = iKeyArr[binarySearchByKey - 1];
                    if ((iKey instanceof EventKey) && iKey.getTime() >= this.lastUpdateTime && iKey.getTime() <= this.currentTime) {
                        EventKey eventKey = (EventKey) iKey;
                        if (Intrinsics.areEqual(eventKey.getEventType(), ParserTag.TAG_ANIM)) {
                            animAction(eventKey);
                        } else if (Intrinsics.areEqual(eventKey.getEventType(), "notify") && eventKey.getAction() != null && (iLinkProxy = this.this$0.getILinkProxy()) != null) {
                            iLinkProxy.notify(eventKey.getAction(), eventKey.getCustom());
                        }
                    }
                }
                this.lastUpdateTime = this.currentTime;
                return;
            }
            if (binarySearchByKey >= iKeyArr.length) {
                IKey iKey2 = (IKey) ArraysKt.last(iKeyArr);
                if (iKey2 instanceof AnimKey) {
                    this.mCurrentValue = iKey2.getCacheValue();
                    IUpdate iUpdate = this.mUpdate;
                    if (iUpdate != null) {
                        iUpdate.updateValueIndexKey(this.mAnimLine.getChannelData(), this.mName, Float.valueOf(this.mCurrentValue), this.mAnimLine.getIndex(), this.this$0.getData().getName());
                        return;
                    }
                    return;
                }
                return;
            }
            IKey iKey3 = iKeyArr[binarySearchByKey];
            if (binarySearchByKey == 0) {
                this.mCurrentValue = iKeyArr[0].getCacheValue();
                IUpdate iUpdate2 = this.mUpdate;
                if (iUpdate2 != null) {
                    iUpdate2.updateValueIndexKey(this.mAnimLine.getChannelData(), this.mName, Float.valueOf(this.mCurrentValue), this.mAnimLine.getIndex(), this.this$0.getData().getName());
                    return;
                }
                return;
            }
            if ((iKey3 instanceof AnimKey) && Intrinsics.areEqual(((AnimKey) iKey3).getExpr(), "origin") && this.mOrigin != null && !Intrinsics.areEqual(Float.valueOf(iKey3.getValue()), this.mOrigin)) {
                Object obj = this.mOrigin;
                Intrinsics.checkNotNull(obj, "null cannot be cast to non-null type kotlin.Float");
                iKey3.setValue(((Float) obj).floatValue());
            }
            float cacheValue = iKey3.getCacheValue();
            IKey iKey4 = iKeyArr[binarySearchByKey - 1];
            Intrinsics.checkNotNull(iKey4, "null cannot be cast to non-null type com.oplus.vfxsdk.common.AnimKey");
            AnimKey animKey = (AnimKey) iKey4;
            float time = animKey.getTime();
            float cacheValue2 = animKey.getCacheValue();
            if (cacheValue == cacheValue2) {
                return;
            }
            float time2 = iKey3.getTime() - time;
            String ipol = animKey.getIpol();
            if (Intrinsics.areEqual(ipol, "bezier")) {
                if (animKey.getInterpolator() == null) {
                    animKey.setInterpolator(new PathInterpolator(animKey.getBezier()[0], animKey.getBezier()[1], animKey.getBezier()[2], animKey.getBezier()[3]));
                }
                TimeInterpolator interpolator = animKey.getInterpolator();
                Intrinsics.checkNotNull(interpolator);
                f = interpolator.getInterpolation((this.currentTime - time) / time2);
            } else if (Intrinsics.areEqual(ipol, "spring")) {
                if (animKey.getInterpolator() == null) {
                    animKey.setInterpolator(AbsAnimatorKt.createSpringAnimation(animKey.getSpring()[0], animKey.getSpring()[1], animKey.getSpring()[2]));
                }
                TimeInterpolator interpolator2 = animKey.getInterpolator();
                Intrinsics.checkNotNull(interpolator2, "null cannot be cast to non-null type <root>.COUISpringAnimation");
                COUISpringAnimation cOUISpringAnimation = (COUISpringAnimation) interpolator2;
                if (cOUISpringAnimation.getValue() == 100.0f) {
                    cOUISpringAnimation.reStart();
                }
                float time3 = this.currentTime - animKey.getTime();
                TimeInterpolator interpolator3 = animKey.getInterpolator();
                Intrinsics.checkNotNull(interpolator3);
                f = interpolator3.getInterpolation(time3 * 1000.0f);
            }
            this.mCurrentValue = cacheValue2 + (f * (cacheValue - cacheValue2));
            IUpdate iUpdate3 = this.mUpdate;
            if (iUpdate3 != null) {
                iUpdate3.updateValueIndexKey(this.mAnimLine.getChannelData(), this.mName, Float.valueOf(this.mCurrentValue), this.mAnimLine.getIndex(), this.this$0.getData().getName());
            }
        }

        public final void setAnimKeyValue(int i, float f) {
            this.mAnimKeys[i].setValue(f);
        }

        public final void setAnimLineUpdate(IUpdate iUpdate) {
            this.mUpdate = iUpdate;
        }

        public final void setAnimLinePop(IPop iPop) {
            this.mPop = iPop;
        }
    }

    private final void addAnimLine(AnimLine line) {
        if (line.getAnimKeys().length == 0) {
            return;
        }
        AnimatorLine animatorLine = new AnimatorLine(this, line);
        if (animatorLine.getMStartTime() < this.mStartTime) {
            this.mStartTime = animatorLine.getMStartTime();
        }
        if (animatorLine.getMEndTime() > this.mEndTime) {
            this.mEndTime = animatorLine.getMEndTime();
        }
        this.mAnimLines.add(animatorLine);
    }

    public final void init() {
        for (AnimLine animLine : this.data.getAnimLines()) {
            addAnimLine(animLine);
        }
        AnimLine eventLine = this.data.getEventLine();
        if (eventLine != null) {
            addAnimLine(eventLine);
        }
        this.mCurrTime = 0.0d;
    }

    public final void changeAnimNode(String nodeId) {
        Intrinsics.checkNotNullParameter(nodeId, "nodeId");
        for (AnimLine animLine : this.data.getAnimLines()) {
            animLine.setNodeId(nodeId);
        }
    }

    @Override // com.oplus.vfxsdk.common.api.IPlayer
    public void seekTo(double time) {
        this.mAnimStatus = AnimaStatus.Play;
        this.mCurrTime = time;
        ArrayList<AnimatorLine> arrayList = this.mAnimLines;
        int size = arrayList.size();
        int i = 0;
        while (i < size) {
            AnimatorLine animatorLine = arrayList.get(i);
            i++;
            animatorLine.seekTo(time, true);
        }
        pause();
    }

    public final void seekToEnd() {
        ArrayList<AnimatorLine> arrayList = this.mAnimLines;
        int size = arrayList.size();
        float f = 0.0f;
        int i = 0;
        while (i < size) {
            AnimatorLine animatorLine = arrayList.get(i);
            i++;
            f = Math.max(f, animatorLine.getMEndTime());
        }
        seekTo(f);
    }

    public final void seekNext() {
        pause();
        double d2 = this.mCurrTime + 0.016666666666666666d;
        this.mCurrTime = d2;
        if (d2 > this.mEndTime) {
            this.mCurrTime = 0.0d;
        }
        ArrayList<AnimatorLine> arrayList = this.mAnimLines;
        int size = arrayList.size();
        int i = 0;
        while (i < size) {
            AnimatorLine animatorLine = arrayList.get(i);
            i++;
            animatorLine.seekTo(this.mCurrTime, true);
        }
    }

    public final void playTo(double time) {
        double clampValue = clampValue(time, 0.0d, this.mEndTime);
        play(this.isPlayMainLooper);
        this.mDirection = this.mCurrTime < clampValue ? 1 : -1;
        this.mPlayToDirty = true;
        this.mPlayToTime = clampValue;
    }

    public final void restart(boolean isMainLooper) {
        reset();
        play(isMainLooper);
    }

    @Override // com.oplus.vfxsdk.common.api.IPlayer
    public void play() {
        AnimaStatus animaStatus = this.mAnimStatus;
        AnimaStatus animaStatus2 = AnimaStatus.Play;
        if (animaStatus != animaStatus2) {
            Choreographer.getInstance().postFrameCallback(this.frameCb);
            this.mAnimStatusChanged = true;
        }
        this.mAnimStatus = animaStatus2;
    }

    public final void play(boolean isMainLooper) {
        AnimaStatus animaStatus = this.mAnimStatus;
        AnimaStatus animaStatus2 = AnimaStatus.Play;
        if (animaStatus != animaStatus2) {
            if (isMainLooper) {
                Choreographer.getInstance().postFrameCallback(this.frameCb);
            }
            this.isPlayMainLooper = isMainLooper;
            this.mAnimStatusChanged = true;
        }
        this.mAnimStatus = animaStatus2;
    }

    @Override // com.oplus.vfxsdk.common.api.IPlayer
    public void stop() {
        this.mAnimStatus = AnimaStatus.Stop;
        reset();
    }

    @Override // com.oplus.vfxsdk.common.api.IPlayer
    public void pause() {
        this.mAnimStatus = AnimaStatus.Pause;
    }

    public void setLoop(boolean loop) {
        AnimMode animMode;
        if (loop) {
            animMode = AnimMode.LOOP;
        } else {
            animMode = AnimMode.ONCE;
        }
        this.mAnimMode = animMode;
    }

    @Override // com.oplus.vfxsdk.common.api.IPlayer
    public void setSpeed(float speed) {
        this.mAnimSpeed = speed;
    }

    private final void reset() {
        this.mCurrTime = 0.0d;
        this.mDirection = 1;
        this.mPlayToDirty = false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public final void frameUpdate(double time) {
        AnimaStatus animaStatus;
        Function1 function1;
        AnimaStatus animaStatus2 = this.mAnimStatus;
        if (animaStatus2 == AnimaStatus.Stop) {
            return;
        }
        if (this.mSyncPreTime < 0.0d) {
            this.mSyncPreTime = time;
        }
        if (time - this.mSyncPreTime > 0.1d) {
            this.mSyncPreTime = time;
        }
        if (this.mAnimStatusChanged && animaStatus2 == AnimaStatus.Play) {
            this.mAnimStatusChanged = false;
            Function0 function0 = this.mAnimStartListener;
            if (function0 != null) {
            }
        }
        ArrayList<AnimatorLine> arrayList = this.mAnimLines;
        int size = arrayList.size();
        int i = 0;
        while (i < size) {
            AnimatorLine animatorLine = arrayList.get(i);
            i++;
            AnimatorLine animatorLine2 = animatorLine;
            Intrinsics.checkNotNull(animatorLine2);
            AnimatorLine.seekTo$default(animatorLine2, this.mCurrTime, false, 2, null);
        }
        AnimaStatus animaStatus3 = this.mAnimStatus;
        AnimaStatus animaStatus4 = AnimaStatus.Play;
        if (animaStatus3 == animaStatus4 && (function1 = this.mAnimUpdateListener) != null) {
        }
        double d2 = this.mAnimStatus == animaStatus4 ? time - this.mSyncPreTime : 0.0d;
        int i2 = this.mDirection;
        double d3 = this.mCurrTime + (this.mAnimSpeed * d2 * i2);
        this.mCurrTime = d3;
        double d4 = this.mEndTime;
        if (d3 > d4 || d3 < 0.0d) {
            AnimMode animMode = this.mAnimMode;
            if (animMode == AnimMode.LOOP) {
                this.mCurrTime = 0.0d;
            } else if (animMode == AnimMode.REVERSE_LOOP) {
                this.mDirection = -i2;
            } else if (animMode == AnimMode.ONCE) {
                this.mCurrTime = d3 > d4 ? d4 : 0.0d;
                boolean z = this.mPlayToDirty;
                if (z) {
                    animaStatus = AnimaStatus.Pause;
                } else if (!z) {
                    animaStatus = AnimaStatus.Stop;
                } else {
                    throw new NoWhenBranchMatchedException();
                }
                this.mAnimStatus = animaStatus;
                this.isAnimEnd = true;
            }
        }
        if (this.mPlayToDirty && Math.abs(this.mCurrTime - this.mPlayToTime) < d2 * this.mAnimSpeed * 2.0d) {
            this.mPlayToDirty = false;
            this.mDirection = 1;
            this.mAnimStatus = AnimaStatus.Pause;
            this.mCurrTime = this.mPlayToTime;
            this.isAnimEnd = true;
        }
        if (this.isAnimEnd) {
            ArrayList<AnimatorLine> arrayList2 = this.mAnimLines;
            int size2 = arrayList2.size();
            int i3 = 0;
            while (i3 < size2) {
                AnimatorLine animatorLine3 = arrayList2.get(i3);
                i3++;
                AnimatorLine animatorLine4 = animatorLine3;
                Intrinsics.checkNotNull(animatorLine4);
                AnimatorLine.seekTo$default(animatorLine4, this.mCurrTime, false, 2, null);
            }
            Function0 function02 = this.mAnimEndListener;
            if (function02 != null) {
            }
            Iterator<AnimEndListener> it = this.mAnimEndListenerList.iterator();
            while (it.hasNext()) {
                it.next().onEnd();
            }
            this.isAnimEnd = false;
            if (this.mAnimMode == AnimMode.ONCE && this.mAnimStatus == AnimaStatus.Stop) {
                reset();
            }
        }
        this.mSyncPreTime = time;
    }

    /* loaded from: classes.dex */
    public static final class FrameCallbackWrapper implements Choreographer.FrameCallback {
        public final WeakReference weakAnimator;

        public FrameCallbackWrapper(Animator animator) {
            Intrinsics.checkNotNullParameter(animator, "animator");
            this.weakAnimator = new WeakReference(animator);
        }

        @Override // android.view.Choreographer.FrameCallback
        public void doFrame(long j) {
            Animator animator = (Animator) this.weakAnimator.get();
            if (animator == null) {
                return;
            }
            animator.frameUpdate(j / 1.0E9d);
            if (animator.isPlay()) {
                Choreographer.getInstance().postFrameCallback(this);
            }
        }
    }

    public final void setAnimStartListener(Function0 cb) {
        Intrinsics.checkNotNullParameter(cb, "cb");
        this.mAnimStartListener = cb;
    }

    public final void setAnimEndListener(Function0 cb) {
        Intrinsics.checkNotNullParameter(cb, "cb");
        this.mAnimEndListener = cb;
    }

    public final void addAnimEndListener(AnimEndListener cb) {
        Intrinsics.checkNotNullParameter(cb, "cb");
        this.mAnimEndListenerList.add(cb);
    }

    public final void removeAnimEndListener(AnimEndListener cb) {
        Intrinsics.checkNotNullParameter(cb, "cb");
        this.mAnimEndListenerList.remove(cb);
    }

    public final void setAnimUpdateListener(Function1 cb) {
        Intrinsics.checkNotNullParameter(cb, "cb");
        this.mAnimUpdateListener = cb;
    }

    public final boolean isPlay() {
        return this.mAnimStatus == AnimaStatus.Play;
    }

    public final boolean isPause() {
        return this.mAnimStatus == AnimaStatus.Pause;
    }

    public final void setAnimKeyValue(String lineName, int key, float value) {
        Intrinsics.checkNotNullParameter(lineName, "lineName");
        ArrayList<AnimatorLine> arrayList = this.mAnimLines;
        int size = arrayList.size();
        int i = 0;
        while (i < size) {
            AnimatorLine animatorLine = arrayList.get(i);
            i++;
            AnimatorLine animatorLine2 = animatorLine;
            if (Intrinsics.areEqual(animatorLine2.getMAnimLine().getName(), lineName)) {
                animatorLine2.setAnimKeyValue(key, value);
            }
        }
    }

    public final void setAnimLineUpdate(int hasCode, IUpdate update) {
        ArrayList<AnimatorLine> arrayList = this.mAnimLines;
        int size = arrayList.size();
        int i = 0;
        while (i < size) {
            AnimatorLine animatorLine = arrayList.get(i);
            i++;
            AnimatorLine animatorLine2 = animatorLine;
            if (animatorLine2.getMAnimLine().hashCode() == hasCode) {
                animatorLine2.setAnimLineUpdate(update);
            }
        }
    }

    public final void setAnimLinePop(int hasCode, IPop pop) {
        ArrayList<AnimatorLine> arrayList = this.mAnimLines;
        int size = arrayList.size();
        int i = 0;
        while (i < size) {
            AnimatorLine animatorLine = arrayList.get(i);
            i++;
            AnimatorLine animatorLine2 = animatorLine;
            if (animatorLine2.getMAnimLine().hashCode() == hasCode) {
                animatorLine2.setAnimLinePop(pop);
            }
        }
    }

    public void onUpdate(double time) {
        frameUpdate(time);
    }
}

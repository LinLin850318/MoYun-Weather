package com.oplus.vfxsdk.common;

import com.oplus.vfxsdk.common.Animator;
import java.util.HashMap;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.Intrinsics;

/* loaded from: classes.dex */
public interface IAnimator {
    AbsAnimator getAnimator();

    /* loaded from: classes4.dex */
    public static final class DefaultImpls {
        public static void playAnim(IAnimator iAnimator, String key) {
            Intrinsics.checkNotNullParameter(key, "key");
            AbsAnimator animator = iAnimator.getAnimator();
            if (animator != null) {
                animator.playAnim(key);
            }
        }

        public static void pauseAnim(IAnimator iAnimator, String key) {
            Intrinsics.checkNotNullParameter(key, "key");
            AbsAnimator animator = iAnimator.getAnimator();
            if (animator != null) {
                animator.pauseAnim(key);
            }
        }

        public static void restartAnim(IAnimator iAnimator, String key) {
            Intrinsics.checkNotNullParameter(key, "key");
            AbsAnimator animator = iAnimator.getAnimator();
            if (animator != null) {
                animator.restartAnim(key);
            }
        }

        public static void playAnimTo(IAnimator iAnimator, String key, float f) {
            Intrinsics.checkNotNullParameter(key, "key");
            AbsAnimator animator = iAnimator.getAnimator();
            if (animator != null) {
                animator.playAnimTo(key, f);
            }
        }

        public static void seekAnimTo(IAnimator iAnimator, String key, float f) {
            Intrinsics.checkNotNullParameter(key, "key");
            AbsAnimator animator = iAnimator.getAnimator();
            if (animator != null) {
                animator.seekAnimTo(key, f);
            }
        }

        public static void seekAnimNext(IAnimator iAnimator, String key) {
            Intrinsics.checkNotNullParameter(key, "key");
            AbsAnimator animator = iAnimator.getAnimator();
            if (animator != null) {
                animator.seekAnimNext(key);
            }
        }

        public static void setAnimMode(IAnimator iAnimator, String key, Animator.AnimMode mode) {
            Intrinsics.checkNotNullParameter(key, "key");
            Intrinsics.checkNotNullParameter(mode, "mode");
            AbsAnimator animator = iAnimator.getAnimator();
            if (animator != null) {
                animator.setAnimMode(key, mode);
            }
        }

        public static void setAnimEndListener(IAnimator iAnimator, String key, Function0 cb) {
            Intrinsics.checkNotNullParameter(key, "key");
            Intrinsics.checkNotNullParameter(cb, "cb");
            AbsAnimator animator = iAnimator.getAnimator();
            if (animator != null) {
                animator.setAnimEndListener(key, cb);
            }
        }

        public static void setAnimUpdateListener(IAnimator iAnimator, String key, Function1 cb) {
            Intrinsics.checkNotNullParameter(key, "key");
            Intrinsics.checkNotNullParameter(cb, "cb");
            AbsAnimator animator = iAnimator.getAnimator();
            if (animator != null) {
                animator.setAnimUpdateListener(key, cb);
            }
        }

        public static HashMap getAnimators(IAnimator iAnimator) {
            AbsAnimator animator = iAnimator.getAnimator();
            if (animator != null) {
                return animator.getAnimators();
            }
            return null;
        }

        public static HashMap getAllTrigers(IAnimator iAnimator) {
            AbsAnimator animator = iAnimator.getAnimator();
            if (animator != null) {
                return animator.getAllTrigers();
            }
            return null;
        }

        public static PassParams[] getTriger(IAnimator iAnimator, String stateKey) {
            Intrinsics.checkNotNullParameter(stateKey, "stateKey");
            AbsAnimator animator = iAnimator.getAnimator();
            if (animator != null) {
                return animator.getTriger(stateKey);
            }
            return null;
        }

        public static void onTriger(IAnimator iAnimator, String stateKey, boolean z, Function0 function0) {
            Intrinsics.checkNotNullParameter(stateKey, "stateKey");
            AbsAnimator animator = iAnimator.getAnimator();
            if (animator != null) {
                animator.onTriger(stateKey, z, function0);
            }
        }
    }
}

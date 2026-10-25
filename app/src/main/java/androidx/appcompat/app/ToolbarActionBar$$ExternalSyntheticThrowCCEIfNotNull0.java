package androidx.appcompat.app;

/** D8 合成桩：Kotlin 强转空检查（原反编译坏代码 throw null 已修复为遍历） */
public final class ToolbarActionBar$$ExternalSyntheticThrowCCEIfNotNull0 {
    private ToolbarActionBar$$ExternalSyntheticThrowCCEIfNotNull0() {}
    public static void m(Object value) {
        if (value != null) {
            throw new ClassCastException("null cannot be cast to non-null type");
        }
    }
}

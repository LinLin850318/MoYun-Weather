package com.oplusos.gdxlite.utils;

import com.oplusos.gdxlite.math.MathUtils;
import java.util.Iterator;
import java.util.NoSuchElementException;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public class ObjectIntMap implements Iterable {
    public int capacity;
    public Entries entries1;
    public Entries entries2;
    public int hashShift;
    public Object[] keyTable;
    public float loadFactor;
    public int mask;
    public int pushIterations;
    public int size;
    public int stashCapacity;
    public int stashSize;
    public int threshold;
    public int[] valueTable;

    public ObjectIntMap() {
        this(51, 0.8f);
    }

    public ObjectIntMap(int i, float f) {
        if (i < 0) {
            throw new IllegalArgumentException("initialCapacity must be >= 0: " + i);
        }
        int nextPowerOfTwo = MathUtils.nextPowerOfTwo((int) Math.ceil(i / f));
        if (nextPowerOfTwo > 1073741824) {
            throw new IllegalArgumentException("initialCapacity is too large: " + nextPowerOfTwo);
        }
        this.capacity = nextPowerOfTwo;
        if (f <= 0.0f) {
            throw new IllegalArgumentException("loadFactor must be > 0: " + f);
        }
        this.loadFactor = f;
        this.threshold = (int) (nextPowerOfTwo * f);
        this.mask = nextPowerOfTwo - 1;
        this.hashShift = 31 - Integer.numberOfTrailingZeros(nextPowerOfTwo);
        this.stashCapacity = Math.max(3, ((int) Math.ceil(Math.log(this.capacity))) * 2);
        this.pushIterations = Math.max(Math.min(this.capacity, 8), ((int) Math.sqrt(this.capacity)) / 8);
        Object[] objArr = new Object[this.capacity + this.stashCapacity];
        this.keyTable = objArr;
        this.valueTable = new int[objArr.length];
    }

    public void put(Object obj, int i) {
        if (obj == null) {
            throw new IllegalArgumentException("key cannot be null.");
        }
        Object[] objArr = this.keyTable;
        int hashCode = obj.hashCode();
        int i2 = hashCode & this.mask;
        Object obj2 = objArr[i2];
        if (obj.equals(obj2)) {
            this.valueTable[i2] = i;
            return;
        }
        int hash2 = hash2(hashCode);
        Object obj3 = objArr[hash2];
        if (obj.equals(obj3)) {
            this.valueTable[hash2] = i;
            return;
        }
        int hash3 = hash3(hashCode);
        Object obj4 = objArr[hash3];
        if (obj.equals(obj4)) {
            this.valueTable[hash3] = i;
            return;
        }
        int i3 = this.capacity;
        int i4 = this.stashSize + i3;
        while (i3 < i4) {
            if (obj.equals(objArr[i3])) {
                this.valueTable[i3] = i;
                return;
            }
            i3++;
        }
        if (obj2 == null) {
            objArr[i2] = obj;
            this.valueTable[i2] = i;
            int i5 = this.size;
            this.size = i5 + 1;
            if (i5 >= this.threshold) {
                resize(this.capacity << 1);
                return;
            }
            return;
        }
        if (obj3 == null) {
            objArr[hash2] = obj;
            this.valueTable[hash2] = i;
            int i6 = this.size;
            this.size = i6 + 1;
            if (i6 >= this.threshold) {
                resize(this.capacity << 1);
                return;
            }
            return;
        }
        if (obj4 == null) {
            objArr[hash3] = obj;
            this.valueTable[hash3] = i;
            int i7 = this.size;
            this.size = i7 + 1;
            if (i7 >= this.threshold) {
                resize(this.capacity << 1);
                return;
            }
            return;
        }
        push(obj, i, i2, obj2, hash2, obj3, hash3, obj4);
    }

    public final void putResize(Object obj, int i) {
        int hashCode = obj.hashCode();
        int i2 = hashCode & this.mask;
        Object[] objArr = this.keyTable;
        Object obj2 = objArr[i2];
        if (obj2 == null) {
            objArr[i2] = obj;
            this.valueTable[i2] = i;
            int i3 = this.size;
            this.size = i3 + 1;
            if (i3 >= this.threshold) {
                resize(this.capacity << 1);
                return;
            }
            return;
        }
        int hash2 = hash2(hashCode);
        Object[] objArr2 = this.keyTable;
        Object obj3 = objArr2[hash2];
        if (obj3 == null) {
            objArr2[hash2] = obj;
            this.valueTable[hash2] = i;
            int i4 = this.size;
            this.size = i4 + 1;
            if (i4 >= this.threshold) {
                resize(this.capacity << 1);
                return;
            }
            return;
        }
        int hash3 = hash3(hashCode);
        Object[] objArr3 = this.keyTable;
        Object obj4 = objArr3[hash3];
        if (obj4 == null) {
            objArr3[hash3] = obj;
            this.valueTable[hash3] = i;
            int i5 = this.size;
            this.size = i5 + 1;
            if (i5 >= this.threshold) {
                resize(this.capacity << 1);
                return;
            }
            return;
        }
        push(obj, i, i2, obj2, hash2, obj3, hash3, obj4);
    }

    public final void push(Object obj, int i, int i2, Object obj2, int i3, Object obj3, int i4, Object obj4) {
        Object[] objArr = this.keyTable;
        int[] iArr = this.valueTable;
        int i5 = this.mask;
        int i6 = this.pushIterations;
        int i7 = i;
        int i8 = i2;
        Object obj5 = obj2;
        int i9 = i3;
        Object obj6 = obj3;
        int i10 = i4;
        Object obj7 = obj4;
        int i11 = 0;
        Object obj8 = obj;
        while (true) {
            int random = MathUtils.random(2);
            if (random == 0) {
                int i12 = iArr[i8];
                objArr[i8] = obj8;
                iArr[i8] = i7;
                obj8 = obj5;
                i7 = i12;
            } else if (random == 1) {
                int i13 = iArr[i9];
                objArr[i9] = obj8;
                iArr[i9] = i7;
                i7 = i13;
                obj8 = obj6;
            } else {
                int i14 = iArr[i10];
                objArr[i10] = obj8;
                iArr[i10] = i7;
                i7 = i14;
                obj8 = obj7;
            }
            int hashCode = obj8.hashCode();
            int i15 = hashCode & i5;
            Object obj9 = objArr[i15];
            if (obj9 == null) {
                objArr[i15] = obj8;
                iArr[i15] = i7;
                int i16 = this.size;
                this.size = i16 + 1;
                if (i16 >= this.threshold) {
                    resize(this.capacity << 1);
                    return;
                }
                return;
            }
            int hash2 = hash2(hashCode);
            Object obj10 = objArr[hash2];
            if (obj10 == null) {
                objArr[hash2] = obj8;
                iArr[hash2] = i7;
                int i17 = this.size;
                this.size = i17 + 1;
                if (i17 >= this.threshold) {
                    resize(this.capacity << 1);
                    return;
                }
                return;
            }
            int hash3 = hash3(hashCode);
            obj7 = objArr[hash3];
            if (obj7 == null) {
                objArr[hash3] = obj8;
                iArr[hash3] = i7;
                int i18 = this.size;
                this.size = i18 + 1;
                if (i18 >= this.threshold) {
                    resize(this.capacity << 1);
                    return;
                }
                return;
            }
            i11++;
            if (i11 == i6) {
                putStash(obj8, i7);
                return;
            }
            i10 = hash3;
            i8 = i15;
            obj5 = obj9;
            i9 = hash2;
            obj6 = obj10;
        }
    }

    public final void putStash(Object obj, int i) {
        int i2 = this.stashSize;
        if (i2 == this.stashCapacity) {
            resize(this.capacity << 1);
            putResize(obj, i);
            return;
        }
        int i3 = this.capacity + i2;
        this.keyTable[i3] = obj;
        this.valueTable[i3] = i;
        this.stashSize = i2 + 1;
        this.size++;
    }

    public int get(Object obj, int i) {
        int hashCode = obj.hashCode();
        int i2 = this.mask & hashCode;
        if (!obj.equals(this.keyTable[i2])) {
            i2 = hash2(hashCode);
            if (!obj.equals(this.keyTable[i2])) {
                i2 = hash3(hashCode);
                if (!obj.equals(this.keyTable[i2])) {
                    return getStash(obj, i);
                }
            }
        }
        return this.valueTable[i2];
    }

    public final int getStash(Object obj, int i) {
        Object[] objArr = this.keyTable;
        int i2 = this.capacity;
        int i3 = this.stashSize + i2;
        while (i2 < i3) {
            if (obj.equals(objArr[i2])) {
                return this.valueTable[i2];
            }
            i2++;
        }
        return i;
    }

    public void removeStashIndex(int i) {
        int i2 = this.stashSize - 1;
        this.stashSize = i2;
        int i3 = this.capacity + i2;
        if (i < i3) {
            Object[] objArr = this.keyTable;
            objArr[i] = objArr[i3];
            int[] iArr = this.valueTable;
            iArr[i] = iArr[i3];
            objArr[i3] = null;
        }
    }

    public boolean containsKey(Object obj) {
        int hashCode = obj.hashCode();
        if (obj.equals(this.keyTable[this.mask & hashCode])) {
            return true;
        }
        if (obj.equals(this.keyTable[hash2(hashCode)])) {
            return true;
        }
        if (obj.equals(this.keyTable[hash3(hashCode)])) {
            return true;
        }
        return containsKeyStash(obj);
    }

    public final boolean containsKeyStash(Object obj) {
        Object[] objArr = this.keyTable;
        int i = this.capacity;
        int i2 = this.stashSize + i;
        while (i < i2) {
            if (obj.equals(objArr[i])) {
                return true;
            }
            i++;
        }
        return false;
    }

    public final void resize(int i) {
        int i2 = this.capacity + this.stashSize;
        this.capacity = i;
        this.threshold = (int) (i * this.loadFactor);
        this.mask = i - 1;
        this.hashShift = 31 - Integer.numberOfTrailingZeros(i);
        double d2 = i;
        this.stashCapacity = Math.max(3, ((int) Math.ceil(Math.log(d2))) * 2);
        this.pushIterations = Math.max(Math.min(i, 8), ((int) Math.sqrt(d2)) / 8);
        Object[] objArr = this.keyTable;
        int[] iArr = this.valueTable;
        int i3 = this.stashCapacity;
        this.keyTable = new Object[i + i3];
        this.valueTable = new int[i + i3];
        int i4 = this.size;
        this.size = 0;
        this.stashSize = 0;
        if (i4 > 0) {
            for (int i5 = 0; i5 < i2; i5++) {
                Object obj = objArr[i5];
                if (obj != null) {
                    putResize(obj, iArr[i5]);
                }
            }
        }
    }

    public final int hash2(int i) {
        int i2 = i * (-1262997959);
        return (i2 ^ (i2 >>> this.hashShift)) & this.mask;
    }

    public final int hash3(int i) {
        int i2 = i * (-825114047);
        return (i2 ^ (i2 >>> this.hashShift)) & this.mask;
    }

    public int hashCode() {
        Object[] objArr = this.keyTable;
        int[] iArr = this.valueTable;
        int i = this.capacity + this.stashSize;
        int i2 = 0;
        for (int i3 = 0; i3 < i; i3++) {
            Object obj = objArr[i3];
            if (obj != null) {
                i2 = i2 + (obj.hashCode() * 31) + iArr[i3];
            }
        }
        return i2;
    }

    public boolean equals(Object obj) {
        int i;
        if (obj == this) {
            return true;
        }
        if (!(obj instanceof ObjectIntMap)) {
            return false;
        }
        ObjectIntMap objectIntMap = (ObjectIntMap) obj;
        if (objectIntMap.size != this.size) {
            return false;
        }
        Object[] objArr = this.keyTable;
        int[] iArr = this.valueTable;
        int i2 = this.capacity + this.stashSize;
        for (int i3 = 0; i3 < i2; i3++) {
            Object obj2 = objArr[i3];
            if (obj2 != null && (((i = objectIntMap.get(obj2, 0)) == 0 && !objectIntMap.containsKey(obj2)) || i != iArr[i3])) {
                return false;
            }
        }
        return true;
    }

    public String toString() {
        int i;
        if (this.size == 0) {
            return "{}";
        }
        StringBuilder sb = new StringBuilder(32);
        sb.append('{');
        Object[] objArr = this.keyTable;
        int[] iArr = this.valueTable;
        int length = objArr.length;
        while (true) {
            i = length - 1;
            if (length > 0) {
                Object obj = objArr[i];
                if (obj != null) {
                    sb.append(obj);
                    sb.append('=');
                    sb.append(iArr[i]);
                    break;
                }
                length = i;
            } else {
                break;
            }
        }
        while (true) {
            int i2 = i - 1;
            if (i > 0) {
                Object obj2 = objArr[i2];
                if (obj2 != null) {
                    sb.append(", ");
                    sb.append(obj2);
                    sb.append('=');
                    sb.append(iArr[i2]);
                }
                i = i2;
            } else {
                sb.append('}');
                return sb.toString();
            }
        }
    }

    @Override // java.lang.Iterable
    public Entries iterator() {
        return entries();
    }

    public Entries entries() {
        if (this.entries1 == null) {
            this.entries1 = new Entries(this);
            this.entries2 = new Entries(this);
        }
        Entries entries = this.entries1;
        if (!entries.valid) {
            entries.reset();
            Entries entries2 = this.entries1;
            entries2.valid = true;
            this.entries2.valid = false;
            return entries2;
        }
        this.entries2.reset();
        Entries entries3 = this.entries2;
        entries3.valid = true;
        this.entries1.valid = false;
        return entries3;
    }

    public static class Entry {
        public Object key;
        public int value;

        public String toString() {
            return this.key + "=" + this.value;
        }
    }

    public static class MapIterator {
        public int currentIndex;
        public boolean hasNext;
        public final ObjectIntMap map;
        public int nextIndex;
        public boolean valid = true;

        public MapIterator(ObjectIntMap objectIntMap) {
            this.map = objectIntMap;
            reset();
        }

        public void reset() {
            this.currentIndex = -1;
            this.nextIndex = -1;
            findNextIndex();
        }

        public void findNextIndex() {
            int i;
            this.hasNext = false;
            ObjectIntMap objectIntMap = this.map;
            Object[] objArr = objectIntMap.keyTable;
            int i2 = objectIntMap.capacity + objectIntMap.stashSize;
            do {
                i = this.nextIndex + 1;
                this.nextIndex = i;
                if (i >= i2) {
                    return;
                }
            } while (objArr[i] == null);
            this.hasNext = true;
        }

        public void remove() {
            int i = this.currentIndex;
            if (i < 0) {
                throw new IllegalStateException("next must be called before remove.");
            }
            ObjectIntMap objectIntMap = this.map;
            if (i >= objectIntMap.capacity) {
                objectIntMap.removeStashIndex(i);
                this.nextIndex = this.currentIndex - 1;
                findNextIndex();
            } else {
                objectIntMap.keyTable[i] = null;
            }
            this.currentIndex = -1;
            ObjectIntMap objectIntMap2 = this.map;
            objectIntMap2.size--;
        }
    }

    public static class Entries extends MapIterator implements Iterable, Iterator {
        public Entry entry;

        @Override // java.lang.Iterable
        public Entries iterator() {
            return this;
        }

        @Override // com.oplusos.gdxlite.utils.ObjectIntMap.MapIterator
        public /* bridge */ /* synthetic */ void reset() {
            super.reset();
        }

        public Entries(ObjectIntMap objectIntMap) {
            super(objectIntMap);
            this.entry = new Entry();
        }

        @Override // java.util.Iterator
        public Entry next() {
            if (!this.hasNext) {
                throw new NoSuchElementException();
            }
            if (!this.valid) {
                throw new GdxRuntimeException("#iterator() cannot be used nested.");
            }
            ObjectIntMap objectIntMap = this.map;
            Object[] objArr = objectIntMap.keyTable;
            Entry entry = this.entry;
            int i = this.nextIndex;
            entry.key = objArr[i];
            entry.value = objectIntMap.valueTable[i];
            this.currentIndex = i;
            findNextIndex();
            return this.entry;
        }

        @Override // java.util.Iterator
        public boolean hasNext() {
            if (!this.valid) {
                throw new GdxRuntimeException("#iterator() cannot be used nested.");
            }
            return this.hasNext;
        }

        @Override // com.oplusos.gdxlite.utils.ObjectIntMap.MapIterator, java.util.Iterator
        public void remove() {
            super.remove();
        }
    }
}

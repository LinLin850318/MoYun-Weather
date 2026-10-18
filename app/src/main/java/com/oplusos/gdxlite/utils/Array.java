package com.oplusos.gdxlite.utils;

import java.util.Iterator;
import java.util.NoSuchElementException;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public class Array implements Iterable {
    public Object[] items;
    public ArrayIterable iterable;
    public boolean ordered;
    public int size;

    public Array() {
        this(true, 16);
    }

    public Array(boolean z, int i) {
        this.ordered = z;
        this.items = new Object[i];
    }

    public void add(Object obj) {
        Object[] objArr = this.items;
        int i = this.size;
        if (i == objArr.length) {
            objArr = resize(Math.max(8, (int) (i * 1.75f)));
        }
        int i2 = this.size;
        this.size = i2 + 1;
        objArr[i2] = obj;
    }

    public Object removeIndex(int i) {
        int i2 = this.size;
        if (i >= i2) {
            throw new IndexOutOfBoundsException("index can't be >= size: " + i + " >= " + this.size);
        }
        Object[] objArr = this.items;
        Object obj = objArr[i];
        int i3 = i2 - 1;
        this.size = i3;
        if (this.ordered) {
            System.arraycopy(objArr, i + 1, objArr, i, i3 - i);
        } else {
            objArr[i] = objArr[i3];
        }
        objArr[this.size] = null;
        return obj;
    }

    public Object first() {
        if (this.size == 0) {
            throw new IllegalStateException("Array is empty.");
        }
        return this.items[0];
    }

    public Object[] resize(int i) {
        Object[] objArr = this.items;
        Object[] objArr2 = (Object[]) ArrayReflection.newInstance(objArr.getClass().getComponentType(), i);
        System.arraycopy(objArr, 0, objArr2, 0, Math.min(this.size, objArr2.length));
        this.items = objArr2;
        return objArr2;
    }

    @Override // java.lang.Iterable
    public Iterator iterator() {
        if (this.iterable == null) {
            this.iterable = new ArrayIterable(this);
        }
        return this.iterable.iterator();
    }

    public int hashCode() {
        if (!this.ordered) {
            return super.hashCode();
        }
        Object[] objArr = this.items;
        int i = this.size;
        int i2 = 1;
        for (int i3 = 0; i3 < i; i3++) {
            i2 *= 31;
            Object obj = objArr[i3];
            if (obj != null) {
                i2 += obj.hashCode();
            }
        }
        return i2;
    }

    public boolean equals(Object obj) {
        int i;
        if (obj == this) {
            return true;
        }
        if (!this.ordered || !(obj instanceof Array)) {
            return false;
        }
        Array array = (Array) obj;
        if (!array.ordered || (i = this.size) != array.size) {
            return false;
        }
        Object[] objArr = this.items;
        Object[] objArr2 = array.items;
        for (int i2 = 0; i2 < i; i2++) {
            Object obj2 = objArr[i2];
            Object obj3 = objArr2[i2];
            if (obj2 == null) {
                if (obj3 != null) {
                    return false;
                }
            } else {
                if (!obj2.equals(obj3)) {
                    return false;
                }
            }
        }
        return true;
    }

    public String toString() {
        if (this.size == 0) {
            return "[]";
        }
        Object[] objArr = this.items;
        StringBuilder sb = new StringBuilder(32);
        sb.append('[');
        sb.append(objArr[0]);
        for (int i = 1; i < this.size; i++) {
            sb.append(", ");
            sb.append(objArr[i]);
        }
        sb.append(']');
        return sb.toString();
    }

    public static class ArrayIterator implements Iterator, Iterable {
        public final boolean allowRemove;
        public final Array array;
        public int index;
        public boolean valid = true;

        @Override // java.lang.Iterable
        public Iterator iterator() {
            return this;
        }

        public ArrayIterator(Array array, boolean z) {
            this.array = array;
            this.allowRemove = z;
        }

        @Override // java.util.Iterator
        public boolean hasNext() {
            if (this.valid) {
                return this.index < this.array.size;
            }
            throw new GdxRuntimeException("#iterator() cannot be used nested.");
        }

        @Override // java.util.Iterator
        public Object next() {
            int i = this.index;
            Array array = this.array;
            if (i >= array.size) {
                throw new NoSuchElementException(String.valueOf(this.index));
            }
            if (!this.valid) {
                throw new GdxRuntimeException("#iterator() cannot be used nested.");
            }
            Object[] objArr = array.items;
            this.index = i + 1;
            return objArr[i];
        }

        @Override // java.util.Iterator
        public void remove() {
            if (!this.allowRemove) {
                throw new GdxRuntimeException("Remove not allowed.");
            }
            int i = this.index - 1;
            this.index = i;
            this.array.removeIndex(i);
        }
    }

    public static class ArrayIterable implements Iterable {
        public final boolean allowRemove;
        public final Array array;
        public ArrayIterator iterator1;
        public ArrayIterator iterator2;

        public ArrayIterable(Array array) {
            this(array, true);
        }

        public ArrayIterable(Array array, boolean z) {
            this.array = array;
            this.allowRemove = z;
        }

        @Override // java.lang.Iterable
        public Iterator iterator() {
            if (this.iterator1 == null) {
                this.iterator1 = new ArrayIterator(this.array, this.allowRemove);
                this.iterator2 = new ArrayIterator(this.array, this.allowRemove);
            }
            ArrayIterator arrayIterator = this.iterator1;
            if (!arrayIterator.valid) {
                arrayIterator.index = 0;
                arrayIterator.valid = true;
                this.iterator2.valid = false;
                return arrayIterator;
            }
            ArrayIterator arrayIterator2 = this.iterator2;
            arrayIterator2.index = 0;
            arrayIterator2.valid = true;
            arrayIterator.valid = false;
            return arrayIterator2;
        }
    }
}

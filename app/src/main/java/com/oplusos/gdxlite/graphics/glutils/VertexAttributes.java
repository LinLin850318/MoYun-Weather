package com.oplusos.gdxlite.graphics.glutils;

import com.oplusos.gdxlite.utils.GdxRuntimeException;
import java.util.Iterator;
import java.util.NoSuchElementException;

/* loaded from: /home/user/Doubao/chats/38446150607730434/.tmp_work/oppo_dex/classes5.dex */
public final class VertexAttributes implements Iterable {
    public ReadonlyIterable iterable;
    public final VertexAttribute[] mAttributes;
    public final int mVertexSize;

    public VertexAttributes(VertexAttribute... vertexAttributeArr) {
        if (vertexAttributeArr.length == 0) {
            throw new IllegalArgumentException("attributes must be >= 1");
        }
        VertexAttribute[] vertexAttributeArr2 = new VertexAttribute[vertexAttributeArr.length];
        for (int i = 0; i < vertexAttributeArr.length; i++) {
            vertexAttributeArr2[i] = vertexAttributeArr[i];
        }
        this.mAttributes = vertexAttributeArr2;
        this.mVertexSize = calculateOffsets();
    }

    public final int calculateOffsets() {
        int i = 0;
        int i2 = 0;
        while (true) {
            VertexAttribute[] vertexAttributeArr = this.mAttributes;
            if (i >= vertexAttributeArr.length) {
                return i2;
            }
            VertexAttribute vertexAttribute = vertexAttributeArr[i];
            vertexAttribute.mOffset = i2;
            i2 += vertexAttribute.getSizeInBytes();
            i++;
        }
    }

    public int size() {
        return this.mAttributes.length;
    }

    public VertexAttribute get(int i) {
        return this.mAttributes[i];
    }

    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("[");
        for (int i = 0; i < this.mAttributes.length; i++) {
            sb.append("(");
            sb.append(this.mAttributes[i].mAlias);
            sb.append(", ");
            sb.append(this.mAttributes[i].mNumComponents);
            sb.append(", ");
            sb.append(this.mAttributes[i].mOffset);
            sb.append(")");
            sb.append(',');
        }
        sb.append("]");
        return sb.toString();
    }

    public boolean equals(Object obj) {
        if (obj == this) {
            return true;
        }
        if (!(obj instanceof VertexAttributes)) {
            return false;
        }
        VertexAttributes vertexAttributes = (VertexAttributes) obj;
        if (this.mAttributes.length != vertexAttributes.mAttributes.length) {
            return false;
        }
        int i = 0;
        while (true) {
            VertexAttribute[] vertexAttributeArr = this.mAttributes;
            if (i >= vertexAttributeArr.length) {
                return true;
            }
            if (!vertexAttributeArr[i].equals(vertexAttributes.mAttributes[i])) {
                return false;
            }
            i++;
        }
    }

    public int hashCode() {
        long length = this.mAttributes.length * 61;
        int i = 0;
        while (true) {
            if (i >= this.mAttributes.length) {
                return (int) (length ^ (length >> 32));
            }
            length = (length * 61) + this.mAttributes[i].hashCode();
            i++;
        }
    }

    @Override // java.lang.Iterable
    public Iterator iterator() {
        if (this.iterable == null) {
            this.iterable = new ReadonlyIterable(this.mAttributes);
        }
        return this.iterable.iterator();
    }

    public static class ReadonlyIterator implements Iterator, Iterable {
        public final Object[] array;
        public int index;
        public boolean valid = true;

        @Override // java.lang.Iterable
        public Iterator iterator() {
            return this;
        }

        public ReadonlyIterator(Object[] objArr) {
            this.array = objArr;
        }

        @Override // java.util.Iterator
        public boolean hasNext() {
            if (this.valid) {
                return this.index < this.array.length;
            }
            throw new GdxRuntimeException("#iterator() cannot be used nested.");
        }

        @Override // java.util.Iterator
        public Object next() {
            int i = this.index;
            Object[] objArr = this.array;
            if (i >= objArr.length) {
                throw new NoSuchElementException(String.valueOf(this.index));
            }
            if (!this.valid) {
                throw new GdxRuntimeException("#iterator() cannot be used nested.");
            }
            this.index = i + 1;
            return objArr[i];
        }

        @Override // java.util.Iterator
        public void remove() {
            throw new GdxRuntimeException("Remove not allowed.");
        }
    }

    public static class ReadonlyIterable implements Iterable {
        public final Object[] array;
        public ReadonlyIterator iterator1;
        public ReadonlyIterator iterator2;

        public ReadonlyIterable(Object[] objArr) {
            this.array = objArr;
        }

        @Override // java.lang.Iterable
        public Iterator iterator() {
            if (this.iterator1 == null) {
                this.iterator1 = new ReadonlyIterator(this.array);
                this.iterator2 = new ReadonlyIterator(this.array);
            }
            ReadonlyIterator readonlyIterator = this.iterator1;
            if (!readonlyIterator.valid) {
                readonlyIterator.index = 0;
                readonlyIterator.valid = true;
                this.iterator2.valid = false;
                return readonlyIterator;
            }
            ReadonlyIterator readonlyIterator2 = this.iterator2;
            readonlyIterator2.index = 0;
            readonlyIterator2.valid = true;
            readonlyIterator.valid = false;
            return readonlyIterator2;
        }
    }
}

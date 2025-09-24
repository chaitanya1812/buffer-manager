package com.Executor;

import java.util.Arrays;

public class BytesKey {
    private final byte[] keyBytes;

    public BytesKey(byte[] keyBytes) {
        this.keyBytes = keyBytes;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof BytesKey)) return false;
        BytesKey other = (BytesKey) obj;
        return Arrays.equals(this.keyBytes, other.keyBytes);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(keyBytes);
    }
}

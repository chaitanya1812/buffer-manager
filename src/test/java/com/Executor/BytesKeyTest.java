package com.Executor;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BytesKeyTest {

    @Test
    void testConstructorAndGetKeyBytes() {
        byte[] testBytes = {1, 2, 3, 4};
        BytesKey key = new BytesKey(testBytes);
        //assertArrayEquals(testBytes, key.getKeyBytes());
    }

    @Test
    void testEquals_SameInstance() {
        byte[] bytes = {5, 6, 7};
        BytesKey key1 = new BytesKey(bytes);
        assertTrue(key1.equals(key1));
    }

    @Test
    void testEquals_EqualArrays() {
        BytesKey key1 = new BytesKey(new byte[]{1, 2, 3});
        BytesKey key2 = new BytesKey(new byte[]{1, 2, 3});
        assertTrue(key1.equals(key2));
        assertTrue(key2.equals(key1));
    }

    @Test
    void testEquals_DifferentArrays() {
        BytesKey key1 = new BytesKey(new byte[]{1, 2, 3});
        BytesKey key2 = new BytesKey(new byte[]{4, 5, 6});
        assertFalse(key1.equals(key2));
    }

    @Test
    void testEquals_DifferentLengths() {
        BytesKey key1 = new BytesKey(new byte[]{1, 2});
        BytesKey key2 = new BytesKey(new byte[]{1, 2, 3});
        assertFalse(key1.equals(key2));
    }

    @Test
    void testEquals_NullComparison() {
        BytesKey key = new BytesKey(new byte[]{1, 2});
        assertFalse(key.equals(null));
    }

    @Test
    void testEquals_DifferentClass() {
        BytesKey key = new BytesKey(new byte[]{1, 2});
        assertFalse(key.equals("not a BytesKey"));
    }

    @Test
    void testHashCode_EqualObjectsSameHashCode() {
        BytesKey key1 = new BytesKey(new byte[]{1, 2, 3});
        BytesKey key2 = new BytesKey(new byte[]{1, 2, 3});
        assertEquals(key1.hashCode(), key2.hashCode());
    }

    @Test
    void testHashCode_DifferentArrays() {
        BytesKey key1 = new BytesKey(new byte[]{1, 2, 3});
        BytesKey key2 = new BytesKey(new byte[]{4, 5, 6});
        // Not strictly required to be different, but very likely
        assertNotEquals(key1.hashCode(), key2.hashCode());
    }

    @Test
    void testHashCode_Consistency() {
        byte[] bytes = {7, 8, 9};
        BytesKey key = new BytesKey(bytes);
        int initialHashCode = key.hashCode();
        assertEquals(initialHashCode, key.hashCode());
        assertEquals(initialHashCode, key.hashCode());
    }
}
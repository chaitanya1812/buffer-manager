package com.BTree;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.buffermanager.BufferManager;
import com.buffermanager.BufferManagerImpl;
import java.util.Iterator;
// import com.BTree.BTreeImpl;

import java.io.File;
// import java.io.RandomAccessFile;
// import java.nio.ByteBuffer;
import static org.junit.jupiter.api.Assertions.*;

public class BTreeImplTest {
    private static final String testDataFile = "test_pages.db";
    private static final String testIndexFile = "test_index.idx";
    private BufferManager bufferManager;
    private int bufferSize=20;
    private BTree<String, Rid> bTree;
    private int maxKeys = 4;

    @BeforeEach
    void setup() {
        File file1 = new File(testDataFile);
        if (file1.exists()) file1.delete(); // Cleanup before test
        File file2 = new File(testIndexFile);
        if(file2.exists()) file2.delete(); // Cleanup before test
        bufferManager = new BufferManagerImpl(bufferSize);
        bTree = new BTreeImpl<>(testIndexFile,"movieId",bufferManager);
    }

    @AfterAll
    static void tearDown() {
        // Clean up test files
        File file1 = new File(testDataFile);
        if (file1.exists()) file1.delete(); // Cleanup After all tests

        File file2 = new File(testIndexFile);
        if (file2.exists()) file2.delete(); // Cleanup After all tests
    }
    @Test
    void testInsertAndSearchSingleKey() {
        String key = "tt0000001";
        Rid rid = new Rid(0, 0);
        
        // Insert test
        bTree.insert(key, rid);
        
        // Search test
        Iterator<Rid> results = bTree.search(key);
        assertTrue(results.hasNext(), "Should find inserted key");
        assertEquals(rid, results.next(), "Should return correct RID");
        assertFalse(results.hasNext(), "Should only find one result");
    }
    @Test
    void testInsertMultipleKeys() {
        Rid[] rids = {
            new Rid(0, 0),
            new Rid(0, 1),
            new Rid(1, 0),
            new Rid(1, 1)
        };
        
        String[] keys = {
            "tt0000001",
            "tt0000002",
            "tt0000003",
            "tt0000004"
        };
        
        // Insert all keys
        for (int i = 0; i < keys.length; i++) {
            bTree.insert(keys[i], rids[i]);
        }
        
        // Verify all can be found
        for (int i = 0; i < keys.length; i++) {
            Iterator<Rid> results = bTree.search(keys[i]);
            assertTrue(results.hasNext(), "Should find key " + keys[i]);
            assertEquals(rids[i], results.next(), "Should return correct RID for " + keys[i]);
        }
    }
    @Test
    void testSearchNonExistentKey() {
        Iterator<Rid> results = bTree.search("tt9999999");
        assertFalse(results.hasNext(), "Should not find non-existent key");
    }

    @Test
    void testBasicInsertAndSearch() {
        // Insert test data
        Rid rid1 = new Rid(0,0);
        Rid rid2 = new Rid(0, 1);
        bTree.insert("key1", rid1);
        bTree.insert("key2", rid2);

        // Verify searches - existing keys
        Iterator<Rid> results = bTree.search("key1");
        assertTrue(results.hasNext());
        assertEquals(rid1, results.next());
        assertFalse(results.hasNext());

        // Verify search - non-existing key
        assertFalse(bTree.search("key3").hasNext());
    }

    @Test
    void testDuplicateKeyInsertion() {
        Rid rid1 = new Rid(1, 1);
        Rid rid2 = new Rid(1, 2);

        // duplicate keys inserted to bTree
        bTree.insert("key1", rid1);
        bTree.insert("key1", rid2);

        Iterator<Rid> results = bTree.search("key1");
        assertTrue(results.hasNext());
        assertEquals(rid1, results.next());
        assertTrue(results.hasNext());
        assertEquals(rid2, results.next());
        assertFalse(results.hasNext());
    }
    @Test
    void testRangeSearch() {
        // Insert test data
        bTree.insert("tt0000001", new Rid(0, 0));
        bTree.insert("tt0000002", new Rid(0, 1));
        bTree.insert("tt0000003", new Rid(1, 0));
        bTree.insert("tt0000004", new Rid(1, 1));
        bTree.insert("tt0000005", new Rid(2, 0));
        
        // Test range search
        Iterator<Rid> results = bTree.rangeSearch("tt0000002", "tt0000004");
        
        // Verify results
        assertTrue(results.hasNext(), "Should find first result");
        assertEquals(new Rid(0, 1), results.next(), "First result should be tt0000002");
        assertEquals(new Rid(1, 0), results.next(), "Second result should be tt0000003");
        assertEquals(new Rid(1, 1), results.next(), "Third result should be tt0000004");
        assertFalse(results.hasNext(), "Should only find 3 results");
    }
    @Test
    void testEmptyRangeSearch() {
        Iterator<Rid> results = bTree.rangeSearch("tt0000001", "tt0000002");
        assertFalse(results.hasNext(), "Should not find anything in empty tree");
    }
    @Test
    void testInsertDuplicateKeys() {
        String key = "tt0000001";
        Rid rid1 = new Rid(0, 0);
        Rid rid2 = new Rid(0, 1);
        
        bTree.insert(key, rid1);
        bTree.insert(key, rid2);
        
        Iterator<Rid> results = bTree.search(key);
        assertTrue(results.hasNext(), "Should find first RID");
        assertEquals(rid1, results.next(), "First result should be first RID");
        assertTrue(results.hasNext(), "Should find second RID");
        assertEquals(rid2, results.next(), "Second result should be second RID");
        assertFalse(results.hasNext(), "Should only find two results");
    }

    @Test
    void testLeafNodeSplit() {
        // Inserting 4 keys to force split
        
    }

}
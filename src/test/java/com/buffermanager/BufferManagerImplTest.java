package com.buffermanager;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import static org.junit.jupiter.api.Assertions.*;

class BufferManagerImplTest {

    private BufferManagerImpl bufferManager;
    private static final String testFilePath = "test_pages.db";
    private int bufferSize=3;

    @BeforeEach
    void setUp() {
        File file = new File(testFilePath);
        if (file.exists()) file.delete(); // Cleanup before test
        // int bufferSize = 3;
        bufferManager = new BufferManagerImpl(bufferSize);
    }

    @AfterAll
    static void tearDown() {
        File file = new File(testFilePath);
        if (file.exists()) file.delete(); //Remove test_file after test
    }

    @Test
    // Test create page
    void testCreatePage() {
        Page page = bufferManager.createPage(testFilePath);
        assertNotNull(page, "Page is not created, page should be created.");
        assertEquals(0, page.getPid(), "First page ID is not 0, page ID should have ID 0.");
        assertEquals(1, ((PageImpl) page).getPinCount(), "New page not pinned, new page should be pinned.");
    }

    @Test
    // Test get page
    void testGetPage() {
        Page page1 = bufferManager.createPage(testFilePath);
        bufferManager.unpinPage(page1.getPid(),testFilePath);
        Page page2 = bufferManager.getPage(page1.getPid(),testFilePath);
        assertEquals(page1.getPid(), page2.getPid(), "Same page ID should be returned.");
    }

    @Test
    // Test get page with multiple pages
    void testGetPageMultiplePage() {
        Page page1 = bufferManager.createPage(testFilePath);
        Page page2 = bufferManager.createPage(testFilePath);
        
        // Get both pages and verify they have correct IDs
        Page retrievedPage1 = bufferManager.getPage(page1.getPid(),testFilePath);
        Page retrievedPage2 = bufferManager.getPage(page2.getPid(),testFilePath);
        
        assertEquals(page1.getPid(), retrievedPage1.getPid(), "Retrieved page should have same ID as original");
        assertEquals(page2.getPid(), retrievedPage2.getPid(), "Retrieved page should have same ID as original");
    }

    @Test
    // Test mark dirty
    void testMarkDirty() {
        Page page = bufferManager.createPage(testFilePath);
        bufferManager.markDirty(page.getPid(),testFilePath);
        assertTrue(((PageImpl) page).isDirty(), "Page is not marked as dirty, page should be marked as dirty.");
    }

    @Test
    // Test mark dirty fail case
    void testMarkDirtyFail() {
        for(int i=0; i<bufferSize; i++) {
            bufferManager.createPage(testFilePath);
        }

        bufferManager.unpinPage(0,testFilePath);
        
        bufferManager.createPage(testFilePath); // evict page 0 from buffer as per LRU
        
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            bufferManager.markDirty(0,testFilePath);
        });
        String pageKey = bufferManager.createKey(0, testFilePath);

        assertEquals("Page not in buffer: " + pageKey, exception.getMessage(), "Page with page ID 0 not in buffer.");
    }

    @Test
    // Test unpin page
    void testUnpinPage() {
        Page page = bufferManager.createPage(testFilePath);
        bufferManager.unpinPage(page.getPid(),testFilePath);
        assertEquals(0, ((PageImpl) page).getPinCount(), "Pin count should be zero after unpinning.");
    }

    @Test
    // Test unpin page fail case
    void testUnpingPageFail() {
        for(int i=0; i<bufferSize; i++) {
            bufferManager.createPage(testFilePath);
        }

        bufferManager.unpinPage(0,testFilePath);
        
        bufferManager.createPage(testFilePath); // evict page 0 from buffer as per LRU
        
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            bufferManager.unpinPage(0,testFilePath);
        });
        String pageKey = bufferManager.createKey(0, testFilePath); // create page key for pageId 0

        assertEquals("Page not in buffer: " + pageKey, exception.getMessage(), "Page p1 not in buffer");
    }

    @Test
    // Test evict page
    void testEvictPage() {
        Page p1 = bufferManager.createPage(testFilePath);
        Page p2 = bufferManager.createPage(testFilePath);
        Page p3 = bufferManager.createPage(testFilePath);
        bufferManager.unpinPage(p1.getPid(),testFilePath);
        bufferManager.unpinPage(p2.getPid(),testFilePath);
        bufferManager.unpinPage(p3.getPid(),testFilePath);
        Page p4 = bufferManager.createPage(testFilePath); // Should evict LRU page
        
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            bufferManager.unpinPage(p1.getPid(),testFilePath);
        });
        String p1PageKey = bufferManager.createKey(p1.getPid(), testFilePath); // create page key for page p1
        assertEquals("Page not in buffer: " + p1PageKey, exception.getMessage(), "Page p1 not in buffer");   
        
        assertTrue(((PageImpl) bufferManager.getPage(p4.getPid(),testFilePath)).isDirty(), "Page p4 should be in buffer"); // p4 is dirty from createPage and still is in buffer.
    }

    @Test
    // Test evict page fail case
    void testEvictPageFail() {

        //Create pages to fill buffer completely
        for(int i=0; i<bufferSize; i++){
            bufferManager.createPage(testFilePath);
        }
        
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            bufferManager.createPage(testFilePath);
        });

        assertEquals("Buffer is full: Cannot create a new page", exception.getMessage());
    }

    @Test
    // Test multiple page pins
    void testMultiPagePin() {
        Page page = bufferManager.createPage(testFilePath);

        assertEquals(1, ((PageImpl) page).getPinCount(), "Pin count should be one.");
        
        bufferManager.getPage(page.getPid(),testFilePath);
        assertEquals(2, ((PageImpl) page).getPinCount(), "Pin count should be two after pinning again.");        
        
        bufferManager.unpinPage(page.getPid(),testFilePath);
        assertEquals(1, ((PageImpl) page).getPinCount(), "Pin count should be one after unpinning once.");
    }

    @Test
    // Test page loading from disk
    void testLoadPageFromDisk() throws Exception {
        // Create a test page directly on disk
        try (RandomAccessFile file = new RandomAccessFile(testFilePath, "rw")) {
            byte[] data = new byte[4096];
            ByteBuffer buffer = ByteBuffer.wrap(data);
            buffer.putInt(10); // Set row count to 10
            file.write(data);
        }
        
        // Try to get page 0 (should load from disk)
        Page page = bufferManager.getPage(0,testFilePath);
        assertEquals(0, page.getPid(), "Page ID should be 0");
        assertEquals(10, ((PageImpl)page).getRowCount(), "Row count should be 10");
    }
}
package com.buffermanager;

public abstract class BufferManager {
    // Configurable size of the buffer cache
    public final int bufferSize;
    public int numberOfPageAccesses; // Number of page accesses
    public int numberOfCreatedPages;

    public BufferManager(int bufferSize) {
        this.bufferSize = bufferSize;
        this.numberOfPageAccesses = 0;
        this.numberOfCreatedPages = 0;
    }

    /**
     * Fetches a page from memory if available; otherwise, loads it from disk.
     * The page is immediately pinned.
     * @param pageId The ID of the page to fetch.
     * @return The Page object whose content is stored in a frame of the buffer pool manager.
     */
    public abstract Page getPage(int pageId, String filePath);

    /**
     * Creates a new page.
     * The page is immediately pinned.
     * @return The Page object whose content is stored in a frame of the buffer pool manager.
     */
    public abstract Page createPage(String filePath);

    /**
     * Marks a page as dirty, indicating it needs to be written to disk before eviction.
     * @param pageId The ID of the page to mark as dirty.
     */
    public abstract void markDirty(int pageId, String filePath);

    /**
     * Unpins a page in the buffer pool, allowing it to be evicted if necessary.
     * @param pageId The ID of the page to unpin.
     */
    public abstract void unpinPage(int pageId, String filePath);

    // getter for appendPage. tracks the current append page in which the rows can be inserted (if page is not full). 
    public abstract Page getAppendPage(String filePath); 

    // write all dirty pages to disk.
    public abstract void force();

    // clear 
    public abstract void clearBufferManager();
}
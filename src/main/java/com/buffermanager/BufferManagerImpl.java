package com.buffermanager;

import java.io.RandomAccessFile;
import java.util.HashMap;

public class BufferManagerImpl extends BufferManager {
    private HashMap<String, Page> pageTable; // Maps pageKey to Page
    private HashMap<String, Node> lruMap;   // Maps pageKey to Node in LRU list
    private Node lruHead;                    // Most recently used unpinned page
    private Node lruTail;                    // Least recently used unpinned page
    // private int nextpageKey = 0;              // Tracks the next page ID to assign
    private String filePath;                 // Path to the binary file storing pages
    private Page appendPage;                 // tracks the current append page in which the rows can be inserted (if page is not full).
    private HashMap<String, Integer> nextPageIdMap; 
    private HashMap<String, Page> appendPageMap;



    


    public BufferManagerImpl(int bufferSize) {
        super(bufferSize);
        this.pageTable = new HashMap<>();
        this.lruMap = new HashMap<>();
        // this.filePath = filePath;

        // Initialize LRU list for unpinned pages
        this.lruHead = new Node(""); // Dummy head
        this.lruTail = new Node(""); // Dummy tail
        lruHead.next = lruTail;
        lruTail.prev = lruHead;

        // store append page
        this.appendPage = null;

        this.appendPageMap = new HashMap<>();
        this.nextPageIdMap = new HashMap<>();
    }

    String separator = "#@#@";

    public String createKey(int pageId, String fileName) {
        return pageId + separator + fileName;
    }

    public int getpageId(String key) {
        String[] parts = key.split(separator);
        return Integer.parseInt(parts[0]);
    }

    public  String getFileName(String key) {
        String[] parts = key.split(separator);
        return parts[1];
    }

    public int getNumberOfPageAccesses() {
        return numberOfPageAccesses;
    }
    public int getNumberOfCreatedPages() {
        return numberOfCreatedPages;
    }
    public int getIOCount() {
        return numberOfCreatedPages + numberOfPageAccesses;
    }

    @Override
    public Page getPage(int pageId, String filePath) {
        this.filePath = filePath;
        // Check if the page is already in memory

        String pageKey = createKey(pageId, filePath);
        
        if (pageTable.containsKey(pageKey)) {
            // Increment the pin count
            PageImpl page = (PageImpl) pageTable.get(pageKey);
            page.incrementPinCount();

            // Remove from LRU list if pin count > 0
            if (page.getPinCount() > 0) {
                removeFromLRUList(pageKey);
            }
            this.numberOfPageAccesses++;
            return page;
        }

        // If the page is not in memory, load it from disk
        Page page = loadPageFromDisk(pageKey);
        if (page == null) {
            throw new RuntimeException("Page not found on disk: " + pageKey);
        }

        // If the buffer is full, evict a page using LRU
        if (pageTable.size() >= bufferSize) {
            evictPage();
        }

        // Add the page to the buffer pool
        pageTable.put(pageKey, page);

        // Increment the pin count (since the page is being accessed)
        ((PageImpl) page).incrementPinCount();
        this.numberOfPageAccesses++;
        return page;
    }

    @Override
    public Page createPage(String fileName) {
        // Check if the buffer is full
        if (pageTable.size() >= bufferSize) {
            // Try to evict a page to make space
            try {
                evictPage(); // Evict the least recently used unpinned page
            } catch (RuntimeException e) {
                // If eviction fails (all pages are pinned), throw an error
                throw new RuntimeException("Buffer is full: Cannot create a new page");
            }
        }

        int nextPageId = 0;
        if (nextPageIdMap.containsKey(fileName)) {
            nextPageId = nextPageIdMap.get(fileName);
        } else{
            nextPageIdMap.put(fileName, nextPageId);
        }

        String pageKey = createKey(nextPageId, fileName);

        // Create a new page with the next available pageKey
        Page page = new PageImpl(nextPageId, fileName);
        pageTable.put(pageKey, page);

        // Increment the pin count (since the page is being created and pinned)
        ((PageImpl) page).incrementPinCount();
        
        // store the current append page
        // this.appendPage = page;
         appendPageMap.put(fileName, page);

        // Increment the nextPageId for the next page
        nextPageId++;

        // update map
        nextPageIdMap.put(fileName, nextPageId);


        // Mark the page as dirty since it's newly created
        markDirty(page.getPid(), fileName);
        this.numberOfCreatedPages++;
        return page;
    }

    @Override
    public void markDirty(int pageId, String filePath) {
        String pageKey = createKey(pageId, filePath);
        if (!pageTable.containsKey(pageKey)) {
            throw new RuntimeException("Page not in buffer: " + pageKey);
        }
        // Mark the page as dirty (implementation in PageImpl)
        ((PageImpl) pageTable.get(pageKey)).setDirty(true);
    }

    @Override
    public void unpinPage(int pageId, String filePath) {
        String pageKey = createKey(pageId, filePath);
        if (!pageTable.containsKey(pageKey)) {
            throw new RuntimeException("Page not in buffer: " + pageKey);
        }
        // Unpin the page (implementation in PageImpl)
        PageImpl page = (PageImpl) pageTable.get(pageKey);
        page.decrementPinCount();

        // If the pin count reaches zero, add it to the LRU list
        if (page.getPinCount() == 0) {
            addToLRUList(pageKey);
        }
    }

    private Page loadPageFromDisk(String pageKey) {

        int pageId = getpageId(pageKey);
        String fileName = getFileName(pageKey);
        try (RandomAccessFile file = new RandomAccessFile(fileName, "rw")) {
            long offset = pageId * 4096L; // 4 KB per page
            if (offset >= file.length()) {
                // System.err.println("Page does not exist on disk");
                return null; // Page does not exist on disk
            }
            
            // Read the page data from disk
            byte[] data = new byte[4096];
            file.seek(offset);
            file.read(data);


            // Create a new Page object with the loaded data
            Page page = new PageImpl(pageId, fileName);
            ((PageImpl) page).setData(data);
            // ((PageImpl) page).setRowCount(rowCount);
            return page;
        } catch (Exception e) {
            throw new RuntimeException("Failed to load page from disk: " + e.getMessage());
        }
    }

    private void evictPage() {
        // Evict the least recently used unpinned page
        if (lruHead.next == lruTail) {
            throw new RuntimeException("Buffer full: All pages are pinned");
        }

        Node node = lruTail.prev;
        PageImpl page = (PageImpl) pageTable.get(node.pageKey);

        // If the page is dirty, write it back to disk
        if (page.isDirty()) {
            writePageToDisk(page);
        }

        // Remove the page from the buffer pool and LRU list
        pageTable.remove(node.pageKey);
        removeFromLRUList(node.pageKey);
    }

    private void writePageToDisk(PageImpl page) {
        String filePath = page.getFilePath();
        if (filePath.endsWith("join_temp.tbl")){return;}
        try (RandomAccessFile file = new RandomAccessFile(page.getFilePath(), "rw")) {
            long offset = page.getPid() * 4096L; // 4 KB per page
            file.seek(offset);
            file.write(page.getData());
        } catch (Exception e) {
            throw new RuntimeException("Failed to write page to disk: " + e.getMessage());
        }
    }

    // Helper methods for LRU list
    private void addToLRUList(String pageKey) {
        Node node = new Node(pageKey);
        node.next = lruHead.next;
        node.prev = lruHead;
        lruHead.next.prev = node;
        lruHead.next = node;

        // Add the node to the LRU map
        lruMap.put(pageKey, node);
    }

    private void removeFromLRUList(String pageKey) {
        // Get the node from the LRU map
        Node node = lruMap.get(pageKey);
        if (node != null) {
            // Remove the node from the LRU list
            node.prev.next = node.next;
            node.next.prev = node.prev;

            // Remove the node from the LRU map
            lruMap.remove(pageKey);
        }
    }

    // Node class for doubly linked list
    private static class Node {
        String pageKey;
        Node prev;
        Node next;

        Node(String pageKey) {
            this.pageKey = pageKey;
        }
    }

    
    @Override // getter for append page.
    public Page getAppendPage(String filePath) {
       return this.appendPageMap.get(filePath);
    }

    @Override
    public void force(){
        for (String i : pageTable.keySet()) {
            PageImpl page = (PageImpl) pageTable.get(i);
            if (page.isDirty()) {
                writePageToDisk(page);
                page.setDirty(false);  
            }
        }
    }

    // Utitlity function to remove all the pages from cache
    @Override
    public void clearBufferManager() {
        for (String i: pageTable.keySet()) {
            PageImpl page = (PageImpl) pageTable.get(i);
            if (page.isDirty()) {
                writePageToDisk(page);
                page.setDirty(false);
            }
        }

        pageTable.clear();

        lruMap.clear();
        lruHead.next = lruTail;
        lruTail.prev = lruHead;

        appendPageMap.clear();
        nextPageIdMap.clear();
    }
}
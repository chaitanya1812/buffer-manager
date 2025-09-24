package com.buffermanager;

import java.text.SimpleDateFormat;
import java.util.Date;

public class BufferManagerTest {
    public static void main(String[] args) {
        
        String fileName = "test_output/datafile.db";
        // Get the current timestamp
        Date now = new Date();
        // Format the timestamp
        SimpleDateFormat formatter = new SimpleDateFormat("dd-MM-yyyy_HH_mm_ss");
        String formattedTimestamp = formatter.format(now);
        // Append the timestamp to the string
        String finalName = fileName + "_" + formattedTimestamp;
        my_test(finalName);
    }
    public static void my_test(String finalName) {
        // Initialize the buffer manager with a buffer size of 3 pages
        BufferManager bf = new BufferManagerImpl(3);        
        RowFactory rowFactory = RowFactory.getRfFromFileName(finalName);

        // Test Case 1: Create pages 1, 2, and 3
        System.out.println("=== Test Case 1: Create Pages ===");
        Page page1 = bf.createPage(finalName); // Page 1
        Page page2 = bf.createPage(finalName); // Page 2
        Page page3 = bf.createPage(finalName); // Page 3
        System.out.println("Created pages 1, 2, and 3.");

        byte[] movieId = "tt0000001".getBytes();
        byte[] title = "The First Movie".getBytes();
        CommonRow row1 = new MovieRow(movieId, title);
        try{
        page2.insertRow(row1);
        }
        catch (Exception e){
            System.out.println("Error inserting row into page 2: " + e.getMessage());
        }


        // Test Case 2: Pin and Unpin Pages
        System.out.println("\n=== Test Case 2: Pin and Unpin Pages ===");
        System.out.println("Unpinning page 1...");
        bf.unpinPage(page1.getPid(),finalName); // Unpin page 1
        System.out.println("Unpinning page 2...");
        bf.unpinPage(page2.getPid(),finalName); // Unpin page 2
        System.out.println("Page 3 remains pinned.");

        // Test Case 3: GetPage Calls
        System.out.println("\n=== Test Case 3: GetPage Calls ===");
        System.out.println("Fetching page 1 (unpinned)...");
        Page fetchedPage1 = bf.getPage(page1.getPid(),finalName); // Fetch page 1 (unpinned)
        System.out.println("Page 1 pin count: " + ((PageImpl) fetchedPage1).getPinCount());

        System.out.println("Fetching page 3 (pinned)...");
        Page fetchedPage3 = bf.getPage(page3.getPid(),finalName); // Fetch page 3 (pinned)
        System.out.println("Page 3 pin count: " + ((PageImpl) fetchedPage3).getPinCount());

        // Test Case 4: Evictions
        System.out.println("\n=== Test Case 4: Evictions ===");
        System.out.println("Creating page 4 (buffer is full)...");
        Page page4 = bf.createPage(finalName); // Create page 4 (should evict page 2)
        System.out.println("Page 4 created. Page 2 should have been evicted.");

        // Test Case 5: Verify Pin Counts
        System.out.println("\n=== Test Case 5: Verify Pin Counts ===");
        System.out.println("Page 1 pin count: " + ((PageImpl) page1).getPinCount());
        System.out.println("Page 2 pin count: " + ((PageImpl) page2).getPinCount());
        System.out.println("Page 3 pin count: " + ((PageImpl) page3).getPinCount());
        System.out.println("Page 4 pin count: " + ((PageImpl) page4).getPinCount());

        // Test Case 6: Loading from Disk (Error Case)
        System.out.println("\n=== Test Case 6: Loading from Disk (Error Case) ===");
        try {
            System.out.println("Fetching page 2 (evicted, all pages are pinned)...");
            Page fetchedPage2 = bf.getPage(page2.getPid(),finalName); // Fetch page 2 (should fail)
            System.out.println("Page 2 pin count: " + ((PageImpl) fetchedPage2).getPinCount());
        } catch (RuntimeException e) {
            System.out.println("Error: " + e.getMessage()); // Expected error
        }

        // Test Case 7: Unpin a Page to Accommodate Space
        System.out.println("\n=== Test Case 7: Unpin a Page to Accommodate Space ===");
        System.out.println("Unpinning page 1 to make space...");
        bf.unpinPage(page1.getPid(),finalName); // Unpin page 1

        // Test Case 8: Fetch Page 2 Again (Should Succeed)
        System.out.println("\n=== Test Case 8: Fetch Page 2 Again (Should Succeed) ===");
        System.out.println("Fetching page 2 (should load from disk)...");
        Page fetchedPage2 = bf.getPage(page2.getPid(),finalName); // Fetch page 2 (should succeed)
        System.out.println("Page 2 pin count: " + ((PageImpl) fetchedPage2).getPinCount());

        // Test Case 9: Verify Final State
        System.out.println("\n=== Test Case 9: Verify Final State ===");
        System.out.println("Page 1 pin count: " + ((PageImpl) page1).getPinCount());
        System.out.println("Page 2 pin count: " + ((PageImpl) page2).getPinCount());
        System.out.println("Page 3 pin count: " + ((PageImpl) page3).getPinCount());
        System.out.println("Page 4 pin count: " + ((PageImpl) page4).getPinCount());
    }
}
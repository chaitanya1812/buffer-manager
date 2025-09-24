package com.buffermanager;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.Arrays;

public class Caller {
    // private static final String MOVIES_DB = "output/test_datafile.db";

    private static final String MOVIES_DB = "data_files/movies.db";
    private static final String WORKEDON_DB = "data_files/workedon.db";
    private static final String PEOPLE_DB = "data_files/people.db";

    public static void main(String[] args) {
        System.out.println("Starting BufferManager Test Cases...\n");

        // Step 1: Execute Main class to load the dataset and initialize the buffer manager
        ExecuteLoadDataset(args);

        //testPageInsertionAndRetrieval();  // Running the page insertion and retrieval test
        testWorkedOnDatasetOperations();
        testGetPage();
        testEvictionWhenBufferIsFull();
        testInvalidPageRetrieval();
        testRowInsertionWithPadding();
        testRowInsertionWhenPageFull();
        testWritetoDisk();
        testPinCountAndLRURemoval();
        testNumberofRows();
        testMarkDirty();
        testRowCountIncrement();
        System.out.println("\nAll test cases executed!");
    }

    private static void ExecuteLoadDataset(String[] args) {
        System.out.println("Loading Dataset...\n");

        // Capture output
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        PrintStream originalOut = System.out;
        System.setOut(new PrintStream(outputStream));
        

        try {
            // Call the Utilities class to load data set
            Utilities.main(args);
        } catch (Exception e) {
            System.out.println("Exception occurred while executing Main: " + e.getMessage());
        } finally {
            System.setOut(originalOut); // Restore original System.out
        }

        // Display captured output
        String output = outputStream.toString();
        System.out.println("Utilities Execution Output:\n" + output);
        System.out.println("------------------------------------------------\n");
    }


    public static void testWorkedOnDatasetOperations() {
        System.out.println("\n=== Testing WorkedOn Dataset Operations ===");
        BufferManager bf = new BufferManagerImpl(10);
        
        try {
            RowFactory factory = RowFactory.getRfFromFileName(WORKEDON_DB);
            Page page = bf.getPage(0, WORKEDON_DB);
            CommonRow row = (WorkedOnRow)page.getRow(0, factory);
            
            if (row instanceof WorkedOnRow) {
                WorkedOnRow workedOnRow = (WorkedOnRow) row;
                System.out.println("First worked_on record: " + 
                    workedOnRow.getMovieIdString().trim() + " - " + 
                    workedOnRow.getPersonIdString().trim() + " - " +
                    workedOnRow.getCategoryString().trim());
            }
                
            bf.unpinPage(page.getPid(), WORKEDON_DB);
        } catch (Exception e) {
            System.out.println("Error testing worked_on dataset: " + e.getMessage());
        }
        System.out.println("------------------------------------------------\n"); }
    
    // New test for getPage method
    public static void testGetPage() {
        System.out.println("\n=== Test Case 1: GetPage Calls ===");
        BufferManager bf = new BufferManagerImpl(2);
        RowFactory rowFactory = RowFactory.getRfFromFileName(MOVIES_DB);
        boolean testPassed = true;
    
        try {
            // Create and insert test data
            Page page1 = bf.createPage(MOVIES_DB);
            System.out.println("Created page 1 with PID: " + page1.getPid());
            
            // Create row with properly padded data
            String movieId = "tt0000001";
            String title = "The First Movie";
            MovieRow row1 = new MovieRow(
                String.format("%-9s", movieId).getBytes(), 
                String.format("%-30s", title).getBytes()
            );
            page1.insertRow(row1);
    
            // Retrieve and verify
            Page retrievedPage = bf.getPage(page1.getPid(), MOVIES_DB);
            CommonRow commonRow = retrievedPage.getRow(0, rowFactory);
            bf.unpinPage(page1.getPid(), MOVIES_DB);
    
            if (commonRow instanceof MovieRow) {
                MovieRow retrievedMovie = (MovieRow) commonRow;
                System.out.println("Retrieved Movie: " + 
                    retrievedMovie.getMovieIdString().trim() + " - " + 
                    retrievedMovie.getMovieTitleString().trim());
    
                // Compare trimmed values
                if (!retrievedMovie.getMovieIdString().trim().equals("tt0000001") ||
                    !retrievedMovie.getMovieTitleString().trim().equals("The First Movie")) {
                    testPassed = false;
                    System.out.println("Data verification failed");
                }
            } else {
                testPassed = false;
                System.out.println("Type casting failed - not a MovieRow");
            }
        } catch (Exception e) {
            testPassed = false;
            System.out.println("Test failed with exception: " + e.getMessage());
            e.printStackTrace();
        }
    
        System.out.println("\n=== Test Case " + (testPassed ? "PASSED" : "FAILED") + " ===");
    }

    public static void testEvictionWhenBufferIsFull() {
        System.out.println("\n=== Test Case 2: Testing Eviction when buffer is full ===");

        // Initialize BufferManager with a buffer pool size of 2 page
        BufferManager bf = new BufferManagerImpl(2);
        RowFactory rowFactory = RowFactory.getRfFromFileName(MOVIES_DB);
        // Insert a row into the first page

        Row row1 = new Row("tt0000001".getBytes(), "The First Movie".getBytes());
        Page page1 = bf.createPage(MOVIES_DB);
        System.out.println("Created page 1 ");
        MovieRow movie1 = new MovieRow(
                "tt0000001".getBytes(), 
                "First Movie".getBytes()
            );
        page1.insertRow(movie1);
        System.out.println("Inserted row 1 in page 1 ");

        bf.unpinPage(page1.getPid(),MOVIES_DB);
        System.out.println("Unpinned page 1 ");

        // Insert another row 
        MovieRow row2 = new MovieRow(
                "tt0000002".getBytes(), 
                "The Second Movie".getBytes()
            );
        Page page2 = bf.createPage(MOVIES_DB);
        System.out.println("Created page 2 ");
        page2.insertRow(row2);
        System.out.println("Inserted row 2 in page 2 ");

        MovieRow row3 = new MovieRow("tt0000003".getBytes(), 
                "The Third Movie".getBytes());
        Page page3 = bf.createPage(MOVIES_DB);
        System.out.println("Created page 3 ");
        page3.insertRow(row3);
        System.out.println("Inserted row 3 in page 3 ");
      
        try {
            bf.getPage(page1.getPid(),MOVIES_DB);
            System.out.println("Test failed: Page should be evicted.");
        } catch (RuntimeException e) {
            System.out.println("Cannot fetch page 1: " + e.getMessage());
            System.out.println("Test passed: Page eviction handled correctly.");
        }
        System.out.println("------------------------------------------------\n");
    }
    // Test retrieving an invalid page
    public static void testInvalidPageRetrieval() {
        System.out.println("\n=== Test Case 3: Retrieving Invalid Page ===");

        BufferManager bf = new BufferManagerImpl(2);
        boolean testPassed = false; // Track test status

        try {
            System.out.println("Attempting to retrieve an invalid page (PID: 99)...");
            bf.getPage(99,MOVIES_DB); // Assuming 99 is an invalid page number
            System.out.println("\n=== Test failed: Retrieved an invalid page ===");
        } catch (RuntimeException e) {
            System.out.println("Expected failure: " + e.getMessage());
            testPassed = true;
        }
        // Final test result
    System.out.println("\n=== Test Case 3 " + (testPassed ? "PASSED" : "FAILED") + " ===");
    System.out.println("------------------------------------------------\n");
    }
    
    public static void testRowInsertionWithPadding() {
        System.out.println("\n=== Test Case 4: Row Insertion with Padding ===");
        
        BufferManager bf = new BufferManagerImpl(2);
        RowFactory rowFactory = RowFactory.getRfFromFileName(MOVIES_DB);
        boolean testPassed = true;
        
        try {
            // Create a page to insert rows
            Page page = bf.createPage(MOVIES_DB);
        
            // Row 1 with a valid movieId (<= 9 characters)
            MovieRow row1 = new MovieRow("tt1234567".getBytes(), "Short Movie".getBytes());
            page.insertRow(row1); // Insert the first row
        
            // Row 2 with an invalid movieId (> 9 characters)
            MovieRow row2 = new MovieRow("tt123456789".getBytes(), "Long Movie".getBytes());
            try {
                int result = page.insertRow(row2);
                testPassed = false;
                System.out.println("Test failed: Should have thrown exception for invalid movie ID");
            } catch (IllegalArgumentException e) {
                System.out.println("Correctly rejected invalid movie ID: " + e.getMessage());
            }
            
            // Verify the first row was inserted correctly
            Page retrievedPage = bf.getPage(page.getPid(), MOVIES_DB);
            CommonRow commonRow = retrievedPage.getRow(0, rowFactory);
        
            if (commonRow instanceof MovieRow) {
                MovieRow retrievedRow = (MovieRow) commonRow;
                System.out.println("Valid Row movieId: " + retrievedRow.getMovieIdString().trim());
            
                // Verify padding was applied correctly
                if (!retrievedRow.getMovieIdString().trim().equals("tt1234567")) {
                    testPassed = false;
                    System.out.println("Padding verification failed");
                }
            } else {
                testPassed = false;
                System.out.println("Type casting failed");
            }
    
    
    
        } catch (Exception e) {
            testPassed = false;
            System.out.println("Unexpected error: " + e.getMessage());
            e.printStackTrace();
        }
    
        System.out.println("\n=== Test Case 4 " + (testPassed ? "PASSED" : "FAILED") + " ===");
        System.out.println("------------------------------------------------\n");
    }
    public static void testRowInsertionWhenPageFull() {
        System.out.println("\n=== Test Case 5: Row Insertion when Page is full ===");
    
        BufferManager bf = new BufferManagerImpl(2);
        RowFactory rowFactory = RowFactory.getRfFromFileName(MOVIES_DB);
        boolean testPassed = true;
        Page currentPage = null;
        try {
            // Create the first page to insert rows
            currentPage = bf.createPage(MOVIES_DB);
            System.out.println("Created Page 1: " + currentPage.getPid());
    
            // Insert 110 rows, which will fill the first page with 104 rows 
            for (int i = 0; i < 110; i++) {
                String movieId = "tt" + String.format("%07d", i); // Generate movieId like tt0000001, tt0000002, etc.
                String movieName = "Movie " + (i + 1); // Movie names
                MovieRow row = new MovieRow(movieId.getBytes(), movieName.getBytes());
                

                int result = currentPage.insertRow(row); // Insert row
                try {
                    currentPage.insertRow(row); // Attempt to insert row
                } catch (RuntimeException e) { // Catch the expected error when the page is full
                    if (e.getMessage().contains("Page is full")) {
                        System.out.println("Page " + currentPage.getPid() + " is full. Creating a new page...");
                        currentPage = bf.createPage(MOVIES_DB);
                        System.out.println("Created Page: " + currentPage.getPid());

                        try {
                            currentPage.insertRow(row);
                        } catch (RuntimeException ex) {
                            System.out.println("Failed to insert row even after creating a new page!");
                            testPassed = false;
                            break;
                        }
                    } else {
                        System.out.println("Unexpected error: " + e.getMessage());
                        testPassed = false;
                        break;
                    }
                }
        }


            // Retrieve and validate pages
            for (int pageId = 0; pageId <= 1; pageId++) {
                try {
                    Page retrievedPage = bf.getPage(pageId,MOVIES_DB);
                    int rowCount = ((PageImpl) retrievedPage).getRowCount();
                    System.out.println("Page " + retrievedPage.getPid() + " contains " + rowCount + " rows.");
                } catch (Exception e) {
                    System.out.println("Page " + pageId + " does not exist.");
                }

            }
            
    
        } catch (Exception e) {
            testPassed = true;
            System.out.println("Failed to insert row: " + e.getMessage());
            e.printStackTrace();
        
    
        // Print the final result
        System.out.println("\n=== Test Case 5 " + (testPassed ? "PASSED" : "FAILED") + " ===");
        System.out.println("------------------------------------------------\n");
    }
}
public static void testWritetoDisk() {
    try {
        System.out.println("\n=== Test Case 6: Writing to Disk ===");
        BufferManager bf = new BufferManagerImpl(2);
        RowFactory rowFactory = RowFactory.getRfFromFileName(MOVIES_DB);
        
        // Create a new page and insert rows
        Page page = bf.createPage(MOVIES_DB);
        System.out.println("Created Page with ID: " + page.getPid());

        // Insert a row with proper padding
        String movieId = "tt0000001";
        String title = "Test Movie";
        MovieRow row = new MovieRow(
            String.format("%-9s", movieId).getBytes(),
            String.format("%-30s", title).getBytes()
        );
        
        int rowId = page.insertRow(row);
        System.out.println("Inserted row with ID: " + rowId + " into Page " + page.getPid());

        // Unpin the page to allow writing to disk
        bf.unpinPage(page.getPid(), MOVIES_DB);
        System.out.println("Unpinned Page " + page.getPid());

        // Force eviction by filling buffer
        Page newPage1 = bf.createPage(MOVIES_DB);
        Page newPage2 = bf.createPage(MOVIES_DB);
        bf.unpinPage(newPage1.getPid(), MOVIES_DB);
        bf.unpinPage(newPage2.getPid(), MOVIES_DB);

        // Retrieve the original page from disk
        Page retrievedPage = bf.getPage(page.getPid(), MOVIES_DB);
        System.out.println("Retrieved Page " + retrievedPage.getPid() + " from disk");

        // Verify data
        CommonRow commonRow = retrievedPage.getRow(rowId, rowFactory);
        if (!(commonRow instanceof MovieRow)) {
            throw new RuntimeException("Retrieved row is not a MovieRow");
        }

        MovieRow retrievedRow = (MovieRow) commonRow;
        System.out.println("Retrieved Movie: " + 
            retrievedRow.getMovieIdString().trim() + ", " + 
            retrievedRow.getMovieTitleString().trim());

        // Compare trimmed values to ignore padding
        if (!retrievedRow.getMovieIdString().trim().equals(movieId) || 
            !retrievedRow.getMovieTitleString().trim().equals(title)) {
            throw new RuntimeException("Data mismatch after disk write/read");
        }

        System.out.println("Test Passed: Data matches after disk roundtrip!");
    } catch (Exception e) {
        System.out.println("Test Failed: " + e.getMessage());
        e.printStackTrace();
    }
    System.out.println("------------------------------------------------\n");
}

    public static void testPinCountAndLRURemoval() {
        System.out.println("\n=== Test Case 7: Check Pin Count and LRU Removal ===");
    
        BufferManager bf = new BufferManagerImpl(3);
        // Create 3 pages
        Page p1 = bf.createPage(MOVIES_DB);
        int pid1 = p1.getPid();
        Page p2 = bf.createPage(MOVIES_DB);
        int pid2 = p2.getPid();
        Page p3 = bf.createPage(MOVIES_DB);
        int pid3 = p3.getPid();
        System.out.println("Created Pages with IDs: " + pid1 + ", " + pid2 + ", " + pid3);
    
        // Unpin the pages after inserting rows to simulate the buffer manager managing pages
        bf.unpinPage(pid1,MOVIES_DB);
        bf.unpinPage(pid2,MOVIES_DB);
        bf.unpinPage(pid3,MOVIES_DB);
        System.out.println("Unpinned Pages " + pid1 + ", " + pid2 + ", " + pid3);
    
        // Check if pid1's pin count has increased
        int pinCountBefore = ((PageImpl) p1).getPinCount();
        if (pinCountBefore == 0) {
            System.out.println("Pin count for PID " + pid1 + " decreased to " + (pinCountBefore ) + " as expected.");
        } else {
            System.out.println("Test Failed: Pin count for PID " + pid1 + " didn't decrease as expected.");
        }
        // Access pid1 to increase its pin count and move it to the front of the LRU list
         bf.getPage(pid1,MOVIES_DB); 

        // Check that pid1's pin count is now 1 (since it was accessed and pinned again)
        if (((PageImpl) p1).getPinCount()== 1) {
            System.out.println("Test Passed: Pin count for PID " + pid1 + " is correctly 1 after access.");
        } else {
            System.out.println("Test Failed: Pin count for PID " + pid1 + " is incorrect after access.");
        }

        System.out.println("------------------------------------------------\n");
    }
    
        public static void testNumberofRows(){

        System.out.println("\n=== Test Case 8: Number of Rows ===");

        BufferManager bf = new BufferManagerImpl(3);
        // Create a new page and insert 102 rows
        Page p1 = bf.createPage(MOVIES_DB);
        System.out.println("Created Page with ID: " + p1.getPid());

        for (int i = 0; i < 102; i++) {
            MovieRow row = new MovieRow(("tt000" + i).getBytes(), ("Test Movie " + i).getBytes());
            p1.insertRow(row);
        }
        System.out.println("Inserted 102 rows into Page " + p1.getPid());
        // Check if the page contains the correct number of rows
        int no_rows = ((PageImpl) p1).getRowCount();
        if ( no_rows == 102) {
            
            System.out.println("Test Passed: Page contains the correct number of rows:" + no_rows);
        } 
        else {
            System.out.println(no_rows);
            System.out.println("Test Failed: Incorrect number of rows in the page." + no_rows);
        }
        System.out.println("------------------------------------------------\n");
    }

        public static void testMarkDirty() {

        System.out.println("\n=== Test Case 9: Mark Dirty ===");
        BufferManager bf = new BufferManagerImpl(3);

        Page p1 = bf.createPage(MOVIES_DB);
        int pid1 = p1.getPid();
        System.out.println("Created Page with ID: " + pid1);
    
        // Insert a row to modify p1
        MovieRow row = new MovieRow("tt0000001".getBytes(), "Test Movie".getBytes());
        p1.insertRow(row);
    
        // Unpin p1 so it can be considered for eviction
        bf.unpinPage(pid1,MOVIES_DB);
        System.out.println("Unpinned Page " + pid1);
    
        // Create additional pages to fill the buffer
        Page p2 = bf.createPage(MOVIES_DB);
        int pid2 = p2.getPid();
        System.out.println("Created Page with ID: " + pid2);
    
        Page p3 = bf.createPage(MOVIES_DB);
        int pid3 = p3.getPid();
        System.out.println("Created Page with ID: " + pid3);
    
        Page p4 = bf.createPage(MOVIES_DB); // This causes p1 to be evicted
        int pid4 = p4.getPid();
        System.out.println("Created Page with ID: " + pid4);
    
        // Unpin another page to allow further eviction
        bf.unpinPage(pid2,MOVIES_DB);
        System.out.println("Unpinned Page " + pid2);
    
        // Fetch p1 again (it should be reloaded)
        Page p1_fetched = bf.getPage(pid1,MOVIES_DB);
        System.out.println("Fetched Page " + pid1);
    
        // Check if p1 is still dirty after fetching
        boolean b1 = ((PageImpl) p1_fetched).isDirty();
        System.out.println("Page " + pid1 + " dirty status after fetch: " + b1);
    
        // Ensure the page was written back before eviction
        if (!b1) {
            System.out.println("Test Passed: Page " + pid1 + " was written back before eviction.");
        } else {
            System.out.println("Test Failed: Page " + pid1 + " was not written back properly.");
        }
    
      
        System.out.println("------------------------------------------------\n");

    }

    public static void testRowCountIncrement()
        {
            System.out.println("\n=== Test Case 10: Row Count Increment ===");
            BufferManager bf = new BufferManagerImpl(3);
            Page p1 = bf.createPage(MOVIES_DB);
            System.out.println("Created Page with ID: " + p1.getPid());
        
            // Insert 4 rows first
            for (int i = 1; i <= 4; i++) {
                MovieRow row = new MovieRow(("tt000" + i).getBytes(), ("Test Movie " + i).getBytes());
                p1.insertRow(row);
                System.out.println("Inserted row " + i + " into Page " + p1.getPid());
            }
            System.out.println("Row Count after insertion: " + ((PageImpl) p1).getRowCount());
        
            // Verify row count after first 4 inserts
            if (((PageImpl) p1).getRowCount() == 4) {
                System.out.println("Test Passed: Row count after 4 inserts is correct.");
            } else {
                System.out.println("Test Failed: Row count after 4 inserts is incorrect.");
            }
        
            // Insert a few more rows (3 additional rows)
            for (int i = 5; i <= 7; i++) {
                MovieRow row = new MovieRow(("tt000" + i).getBytes(), ("Test Movie " + i).getBytes());
                p1.insertRow(row);
                System.out.println("Inserted row " + i + " into Page " + p1.getPid());
            }
            System.out.println("Row Count after insertion: " + ((PageImpl) p1).getRowCount());

            // Final verification after 7 total inserts
            if (((PageImpl) p1).getRowCount() == 7) {
                System.out.println("Test Passed: Row count after all inserts is correct.");
            } else {
                System.out.println("Test Failed: Row count after all inserts is incorrect.");
            }
        
            // Unpin the page after testing
            bf.unpinPage(p1.getPid(),MOVIES_DB);
            System.out.println("Unpinned Page " + p1.getPid());
        }


}





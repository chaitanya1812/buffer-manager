package com.BTree;

import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Iterator;

import com.buffermanager.BufferManager;
import com.buffermanager.BufferManagerImpl;
import com.buffermanager.CommonRow;
import com.buffermanager.MovieRow;
import com.buffermanager.Page;
import com.buffermanager.Row;
import com.buffermanager.RowFactory;
import com.buffermanager.Utilities;

public class create_movieid_index_test {
    private static final int PAGE_SIZE = 4096;
    private static final int MOVIE_ID_SIZE = 9;
    private static final int TITLE_SIZE = 30;
    private static final int ROW_SIZE = MOVIE_ID_SIZE + TITLE_SIZE;
    private static final int PAGE_HEADER_SIZE = 4; // First 4 bytes store row count

    public static void testBuildMovieIdIndex() {
        // provide the data set path here, index will be created on this data set
        String dataSetFile = "data/title.basics_medium_25000.tsv";

        // output dataFile will be created with this name(path) with additional timestamp suffix. 
        String outputFile = "output/datafile";

       
        // Initialize buffer manager and file handles
        int bufferSize = 200; // buffer pool size


    
        // Get the current timestamp
        Date now = new Date();
        
        // Format the timestamp
        SimpleDateFormat formatter = new SimpleDateFormat("dd-MM-yyyy_HH_mm_ss");
        String formattedTimestamp = formatter.format(now);
    
        // Append the timestamp to the string
        String opFileName = outputFile + "_" + formattedTimestamp;
        String dataFile = opFileName;

        try {
        BufferManager bufferManager;
        bufferManager = new BufferManagerImpl(bufferSize);
        // load dataset
        Utilities.loadMoviesDataset(bufferManager, dataSetFile, opFileName);
       
           
            // Create B+ tree index on title
            BTree<String, Rid> movieIdIndex = new BTreeImpl("", "movieId", bufferManager);
            
            // // Scan the entire Movies table

            bufferManager.force();

            RandomAccessFile raf = new RandomAccessFile(opFileName, "r");
            long length = raf.length();
            raf.close();
            int totalPages = (int)(length / PAGE_SIZE);
            System.out.println("Scanning " + totalPages + " pages to build movie id index...");
            
            for (int pageId = 0; pageId < totalPages; pageId++) {
                // bufferManager.getPage(pageId)
                Page page = bufferManager.getPage(pageId, dataFile);
                byte[] pageData = page.getData();
                
                // Read row count from page header (first 4 bytes)
                int rowCount = ByteBuffer.wrap(pageData, 0, 4).getInt();
                
                // Process each row in the page
                for (int slotId = 0; slotId < rowCount; slotId++) {
                    int rowOffset = PAGE_HEADER_SIZE + (slotId * ROW_SIZE);
                    
                    // Extract movieId (9 bytes) - not needed for this index
                    byte[] movieIdBytes = new byte[MOVIE_ID_SIZE];
                    System.arraycopy(pageData, rowOffset, movieIdBytes, 0, MOVIE_ID_SIZE);
                    String movieID = new String(movieIdBytes);
                    
                    
                    // Create Rid (pageId, slotId) and insert into index
                    Rid rid = new Rid(pageId, slotId);
                    movieIdIndex.insert(movieID, rid);
                    
                    // System.out.println("Indexed: " + movieID + " -> " + rid);
                }
                System.out.println("Processed: " + pageId);
                
                // Unpin the page after processing
                bufferManager.unpinPage(pageId, opFileName);
            }
            
            System.out.println("MovieId index built successfully!");
            
            // Verify some basic operations
            testBasicIndexOperations(movieIdIndex, bufferManager, dataFile);

            // test pinning first levels
            movieIdIndex.pinFirstNLevels(2);
            
            // Force all changes to disk
            bufferManager.force();
        } catch (Exception e) {
            System.err.println("Error building MovieId index: " + e.getMessage());
            e.printStackTrace();
        }
        
        
    }
    
    private static void testBasicIndexOperations(BTree<String, Rid> titleIndex, BufferManager bm, String dataFile) {
        // Test point query
        System.out.println("\nTesting point query...");
        Iterator<Rid> results = titleIndex.search("tt0000025");
        while (results.hasNext()) {
            Rid res = results.next();
            // System.out.println("Found at: " + res);
            Page rp = bm.getPage(res.getPageId(), dataFile);
            bm.unpinPage(res.getPageId(), dataFile);
            RowFactory rf = RowFactory.getRfFromFileName(dataFile);
            CommonRow commonRow = rp.getRow(res.getSlotId(), rf);
            MovieRow rr = (MovieRow) commonRow;
            String mid = rr.getMovieIdString();
            String mtitle =rr.getMovieTitleString();
            System.out.println("row result: " + mid + mtitle);
        }


        
        // Test range query
        System.out.println("\nTesting range query...");
        Iterator<Rid> rangeResults = titleIndex.rangeSearch("tt0000025", "tt0000039");
        int count = 0;
        while (rangeResults.hasNext()) {
            Rid res = rangeResults.next();
            // System.out.println("Found at: " + res);
            Page rp = bm.getPage(res.getPageId(), dataFile);
            bm.unpinPage(res.getPageId(), dataFile);
            RowFactory rf = RowFactory.getRfFromFileName(dataFile);
            CommonRow commonRow = rp.getRow(res.getSlotId(), rf);
            MovieRow rr = (MovieRow) commonRow;
            String mid = rr.getMovieIdString();
            String mtitle =rr.getMovieTitleString();
            // System.out.println("row result: " + mid + mtitle);
            count++;
        }
        System.out.println("Found " + count + " movies in the range");
    }

    public static void main(String[] args) {
        testBuildMovieIdIndex();
    }
}
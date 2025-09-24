package com.BTreeTest;

import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.List;

import com.BTree.BTree;
import com.BTree.BTreeImpl;
import com.BTree.Rid;
import com.buffermanager.BufferManager;
import com.buffermanager.BufferManagerImpl;
import com.buffermanager.Page;
import com.buffermanager.Row;
import com.buffermanager.Utilities;

public class TestC2_IdIndexTest {
    private static final int PAGE_SIZE = 4096;
    private static final int MOVIE_ID_SIZE = 9;
    private static final int TITLE_SIZE = 30;
    private static final int ROW_SIZE = MOVIE_ID_SIZE + TITLE_SIZE;
    private static final int PAGE_HEADER_SIZE = 4; // First 4 bytes store row count

    public static BTree<String, Rid> buildMovieIdIndex(String dataSetFile, String indexFileMovieId, String dataFile, int bufferSize, String opFileName) {
        try {
            System.out.println("Starting index build process...");
        BufferManager bufferManager;
        bufferManager = new BufferManagerImpl(bufferSize);
        // load dataset
        Utilities.loadMoviesDataset(bufferManager, dataSetFile, opFileName);
       
           
            // Create B+ tree index on title
            BTree<String, Rid> movieIdIndex = new BTreeImpl(indexFileMovieId, "movieId", bufferManager);

            bufferManager.force();

            RandomAccessFile raf = new RandomAccessFile(opFileName, "r");
            long length = raf.length();
            raf.close();
            int totalPages = (int)(length / PAGE_SIZE);
            System.out.println("Scanning " + totalPages + " pages to build movieId index...");

            for (int pageId = 0; pageId < totalPages; pageId++) {
                // bufferManager.getPage(pageId)
                Page page = bufferManager.getPage(pageId, dataFile);
                byte[] pageData = page.getData();
                
                // Read row count from page header (first 4 bytes)
                int rowCount = ByteBuffer.wrap(pageData, 0, 4).getInt();
                
                // Process each row in the page
                for (int slotId = 0; slotId < rowCount; slotId++) {
                    int rowOffset = PAGE_HEADER_SIZE + (slotId * ROW_SIZE);
                    
                    byte[] movieIdBytes = new byte[MOVIE_ID_SIZE];
                    System.arraycopy(pageData, rowOffset, movieIdBytes, 0, MOVIE_ID_SIZE);
                    String movieID = new String(movieIdBytes).trim();
    
                    // Create Rid (pageId, slotId) and insert into index
                    Rid rid = new Rid(pageId, slotId);
                    movieIdIndex.insert(movieID, rid);

                    System.out.println("Indexed Movie ID: " + movieID + " -> " + rid);
                }
                
                // Unpin the page after processing
                bufferManager.unpinPage(pageId, opFileName);
            }
            
            System.out.println("MovieId index built successfully!");
            // Force all changes to disk
            bufferManager.force();
            return movieIdIndex;
        } catch (Exception e) {
            System.err.println("Error building movieId index: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }

    public static void main(String[] args) {
        String dataSetFile = "data/title.basics_small.tsv";
        String indexFileMovieId = "output/indexfile_movieId";
        String outputFile = "output/datafile";
        Date now = new Date();
        // Format the timestamp
        SimpleDateFormat formatter = new SimpleDateFormat("dd-MM-yyyy_HH_mm_ss");
        String formattedTimestamp = formatter.format(now);

        // Append the timestamp to the string
        String opFileName = outputFile + "_" + formattedTimestamp;
        indexFileMovieId = indexFileMovieId+"_"+formattedTimestamp+".idx";
        String dataFile = opFileName;

        int bufferSize = 20;
        buildMovieIdIndex(dataSetFile, indexFileMovieId, dataFile, bufferSize,opFileName);
    }
}
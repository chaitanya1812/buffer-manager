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
import com.buffermanager.CommonRow;
import com.buffermanager.MovieRow;
import com.buffermanager.Page;
import com.buffermanager.Row;
import com.buffermanager.RowFactory;
import com.buffermanager.Utilities;
import com.buffermanager.RowFactory;

public class TestC3_SearchIndexTest {
    public static void testSearchUsingIndex(BTree<String, Rid> titleIndex, BTree<String, Rid> movieIdIndex, BufferManager bm, String dataFile, String searchKey, boolean isTitleSearch) {
        if (isTitleSearch) {
            // Test point query on Title Index
            System.out.println("\nTesting search using Title Index for key: " + searchKey);
            Iterator<Rid> titleResults = titleIndex.search(searchKey);
            while (titleResults.hasNext()) {
                Rid titleRes = titleResults.next();
                System.out.println("Found in Title Index at: " + titleRes);
                Page rp = bm.getPage(titleRes.getPageId(), dataFile);
                RowFactory rf = RowFactory.getRfFromFileName(dataFile);
                CommonRow commonRow = rp.getRow(titleRes.getSlotId(), rf);
                MovieRow rr = (MovieRow) commonRow; 
                String mid = rr.getMovieIdString();
                String mtitle = rr.getMovieTitleString();

                // Verify if the movie title matches the search key
                if (mtitle.equals(searchKey)) {
                    System.out.println("Title Index: Search Key matched! Movie Title = " + mtitle + ", Movie ID = " + mid);
                } else {
                    System.err.println("Title Index: Search Key mismatch! Expected: " + searchKey + ", Found: " + mtitle);
                }
            }
        } else {
            // Test point query on Movie ID Index
            System.out.println("\nTesting search using Movie ID Index for key: " + searchKey);
            Iterator<Rid> movieIdResults = movieIdIndex.search(searchKey);
            while (movieIdResults.hasNext()) {
                Rid movieIdRes = movieIdResults.next();
                System.out.println("Found in Movie ID Index at: " + movieIdRes);
                Page rp = bm.getPage(movieIdRes.getPageId(), dataFile);
                RowFactory rf = RowFactory.getRfFromFileName(dataFile);
                CommonRow commonRow = rp.getRow(movieIdRes.getSlotId(), rf);
                MovieRow rr = (MovieRow) commonRow; 
                String mid = rr.getMovieIdString();
                String mtitle = rr.getMovieTitleString();

                // Verify if the movie ID matches the search key
                if (mid.equals(searchKey)) {
                    System.out.println("Movie ID Index: Search Key matched! Movie ID = " + mid + ", Movie Title = " + mtitle);
                } else {
                    System.err.println("Movie ID Index: Search Key mismatch! Expected: " + searchKey + ", Found: " + mid);
                }
            }
        }
    }

    public static void main(String[] args) {
        // File names for dataset and indexes
        String dataSetFile = "data/title.basics_small.tsv";
        String outputFile = "output/datafile";
        Date now = new Date();
        SimpleDateFormat formatter = new SimpleDateFormat("dd-MM-yyyy_HH_mm_ss");
        String formattedTimestamp = formatter.format(now);

        String opFileName = outputFile + "_" + formattedTimestamp;
        String indexFileTitle = "output/indexfile_title_" + formattedTimestamp + ".idx";
        String indexFileMovieId = "output/indexfile_movieId_" + formattedTimestamp + ".idx";
        String dataFile = opFileName;

        int bufferSize = 20;

        // Build the Title Index and Movie ID Index (calling TestC1 and TestC2 to build these)
        BTree<String, Rid> titleIndex = TestC1_TitleIndexTest.buildTitleIndex(dataSetFile, indexFileTitle, dataFile, bufferSize, opFileName);
        BTree<String, Rid> movieIdIndex = TestC2_IdIndexTest.buildMovieIdIndex(dataSetFile, indexFileMovieId, dataFile, bufferSize, opFileName);

        // Create BufferManager instance
        BufferManager bm = new BufferManagerImpl(bufferSize);

        // Define the search keys for Title and Movie ID
        String titleSearchKey = "Danse serpentine              ";  // Example search key for title
        String movieIdSearchKey = "tt0000025";    // Example search key for movie ID

        // Perform the search and verify results for Title
        testSearchUsingIndex(titleIndex, movieIdIndex, bm, dataFile, titleSearchKey, true);

        // Perform the search and verify results for Movie ID
        testSearchUsingIndex(titleIndex, movieIdIndex, bm, dataFile, movieIdSearchKey, false);
    }
}
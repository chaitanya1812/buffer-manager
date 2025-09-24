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

public class TestC4_SearchRangeTest {
    public static void testSearchUsingRange(BTree<String, Rid> titleIndex, BTree<String, Rid> movieIdIndex, BufferManager bm, String dataFile, String startKey, String endKey, boolean isTitleSearch) {
        if (isTitleSearch) {
            // Test range query on Title Index
            System.out.println("\nTesting range search using Title Index from " + startKey + " to " + endKey);
            Iterator<Rid> titleResults = titleIndex.rangeSearch(startKey, endKey);
            while (titleResults.hasNext()) {
                Rid titleRes = titleResults.next();
                System.out.println("Found in Title Index at: " + titleRes);
                Page rp = bm.getPage(titleRes.getPageId(), dataFile);
                RowFactory rf = RowFactory.getRfFromFileName(dataFile);
                CommonRow commonRow = rp.getRow(titleRes.getSlotId(), rf);
                MovieRow rr = (MovieRow) commonRow;
                String mid = rr.getMovieIdString();
                String mtitle = rr.getMovieTitleString();

                // Verify if the movie title matches the search range
                if (mtitle.compareTo(startKey) >= 0 && mtitle.compareTo(endKey) <= 0) {
                    System.out.println("Title Index: Movie Title = " + mtitle + ", Movie ID = " + mid);
                } else {
                    System.err.println("Title Index: Movie Title does not fall within the search range.");
                }
            }
        } else {
            // Test range query on Movie ID Index
            System.out.println("\nTesting range search using Movie ID Index from " + startKey + " to " + endKey);
            Iterator<Rid> movieIdResults = movieIdIndex.rangeSearch(startKey, endKey);
            while (movieIdResults.hasNext()) {
                Rid movieIdRes = movieIdResults.next();
                System.out.println("Found in Movie ID Index at: " + movieIdRes);
                Page rp = bm.getPage(movieIdRes.getPageId(), dataFile);
                RowFactory rf = RowFactory.getRfFromFileName(dataFile);
                CommonRow commonRow = rp.getRow(movieIdRes.getSlotId(), rf);
                MovieRow rr = (MovieRow) commonRow;
                String mid = rr.getMovieIdString();
                String mtitle = rr.getMovieTitleString();

                // Verify if the movie ID matches the search range
                if (mid.compareTo(startKey) >= 0 && mid.compareTo(endKey) <= 0) {
                    System.out.println("Movie ID Index: Movie ID = " + mid + ", Movie Title = " + mtitle);
                } else {
                    System.err.println("Movie ID Index: Movie ID does not fall within the search range.");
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

        // Define the search range for Title and Movie ID
        String titleStartKey = "Danse serpentine              ";  // Example start key for title
        String titleEndKey = "Gavotte directoire            ";    // Example end key for title
        String movieIdStartKey = "tt0000025";  // Example start key for movie ID
        String movieIdEndKey = "tt0000029";    // Example end key for movie ID

        // Perform the search and verify results for Title Range
        testSearchUsingRange(titleIndex, movieIdIndex, bm, dataFile, titleStartKey, titleEndKey, true);

        // Perform the search and verify results for Movie ID Range
        testSearchUsingRange(titleIndex, movieIdIndex, bm, dataFile, movieIdStartKey, movieIdEndKey, false);
    }
}
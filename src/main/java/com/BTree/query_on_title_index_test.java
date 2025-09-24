package com.BTree;

import java.util.Iterator;

import com.buffermanager.BufferManager;
import com.buffermanager.BufferManagerImpl;
import com.buffermanager.CommonRow;
import com.buffermanager.MovieRow;
import com.buffermanager.Page;
import com.buffermanager.Row;
import com.buffermanager.RowFactory;
import com.catalog.Catalog;


public class query_on_title_index_test {

    public static void testQueryOnMovieTitleIndexFile() {


        String moviesTableName = "movies";
        String ColumnName = "title";
        Catalog.Table table = Catalog.getInstance().getTable(moviesTableName);

        int bufferSize = 200; // adjust buffer pool size

        // Make sure to update the catalog with the file paths of index file aginst the column and data output file accordingly.

        // Note: Make sure to update this index file as required (you will get the file when you run the create index test file in this directory).
        String indexFile =  table.getIndex(ColumnName).indexFile; // "output/btree_sample_indexfile_movieId_test.idx";
        // Also make sure to use same data file for which you built the index and the below queries can be changes according to the data set used.
        String outputDataFile = table.getOutputDataFile(); //"output/btree_sample_datafile_test.db";

        try {
            BufferManager bufferManager;
            bufferManager = new BufferManagerImpl(bufferSize);
            
            BTree<String, Rid> movieIdIndex = new BTreeImpl(indexFile, ColumnName, bufferManager);
            
            bufferManager.force();
            
            System.out.println("Using index file at "+ indexFile);
            
            // Verify some basic operations
            testBasicIndexOperations(movieIdIndex, bufferManager, outputDataFile);
            
            // Force all changes to disk
            bufferManager.force();
            
        } catch (Exception e) {
            System.err.println("Error while testing title index: " + e.getMessage());
            e.printStackTrace();
        }
        
        
    }
    
    private static void testBasicIndexOperations(BTree<String, Rid> titleIndex, BufferManager bm, String dataFile) {
        // Test point query
        System.out.println("\nTesting point query...");
        String key = "Danse serpentine              ";
        Iterator<Rid> results = titleIndex.search(key);
        int count = 0;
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
            // System.out.println("row result: " + mid + mtitle);
            count++;
        }
        System.out.println("Found " + count + " with key" +"`"+key+"`" );



        
        // Test range query
        System.out.println("\nTesting range query...");
        Iterator<Rid> rangeResults = titleIndex.rangeSearch("Danse serpentine              ", "Gavotte directoire            ");
        count = 0;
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
        System.out.println("Found " + count + " movies between in the given range");
    }


    public static void main(String[] args) {
        testQueryOnMovieTitleIndexFile();
    }
}
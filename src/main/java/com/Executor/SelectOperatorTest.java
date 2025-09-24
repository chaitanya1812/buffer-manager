package com.Executor;

import java.util.function.Predicate;

import com.buffermanager.BufferManager;
import com.buffermanager.BufferManagerImpl;
import com.buffermanager.CommonRow;
import com.buffermanager.MovieRow;

public class SelectOperatorTest {
    

    public static void SelectOperatorTest() {


        BufferManager bufferManager = new BufferManagerImpl(100); 


        String datasetPath =  "data/title.basics_small.tsv";
        // String filePath = "output/curr_datafile.db";
        String filePath = "output/datafile_30-03-2025_18_10_27";

        // Utilities.loadDataset(bufferManager, datasetPath, filePath);

        Operator scan = new ScanOperator(bufferManager, filePath);

        // Create a Predicate: title starts with 'A'
        Predicate<CommonRow> titleStartsWithA = row -> {
            String title = ((MovieRow) row).getMovieTitleString();
            return title.startsWith("A");
        };

        // Setup: SelectOperator that uses above predicate
        Operator select = new SelectOperator(scan, titleStartsWithA);

        // Run the operator
        select.open();
        CommonRow row;
        while ((row = select.next()) != null) {
            String title = ((MovieRow) row).getMovieTitleString();
            System.err.println(title + title.startsWith("A"));
        }
        select.close();
    }

    public static void main(String[] args) {
        SelectOperatorTest();
    }
}

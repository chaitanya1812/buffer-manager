package com.Executor;
import java.util.ArrayList;
import java.util.List;

import com.buffermanager.BufferManager;
import com.buffermanager.BufferManagerImpl;
import com.buffermanager.CommonRow;
import com.buffermanager.MovieRow;

public class ScanOperatorTest {
    public static void main(String[] args) {
        BufferManager bufferManager = new BufferManagerImpl(100); 


        String datasetPath =  "data/title.basics_small.tsv";
        // String filePath = "output/curr_datafile.db";
        String filePath = "output/datafile_30-03-2025_18_10_27";

        // Utilities.loadDataset(bufferManager, datasetPath, filePath);

        Operator scan = new ScanOperator(bufferManager, filePath);
        
        scan.open();
        CommonRow rec;
        while ((rec = scan.next()) != null) {
            MovieRow record = (MovieRow) rec;
            // if (rec instanceof MovieRow) {
            List<String> fields = new ArrayList<>();
            fields.add(record.getMovieIdString());
            fields.add(record.getMovieTitleString());
            for (String field : fields) {
                System.out.print(field + "\t");
            }
            System.out.println();
        }
        scan.close();
    }
   

}

package com.Executor;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.buffermanager.BufferManager;
import com.buffermanager.BufferManagerImpl;
import com.buffermanager.CommonRow;
import com.buffermanager.MovieRow;

public class ProjectOperatorTest {
    public static void main(String[] args) {
        BufferManager bufferManager = new BufferManagerImpl(100);

        // String datasetPath =  "data/title.basics_small.tsv";
        // String filePath = "output/curr_datafile.db";
        String filePath = "output/datafile_30-03-2025_18_10_27";
        
        // Utilities.loadDataset(bufferManager, datasetPath, filePath);


        Operator scan = new ScanOperator(bufferManager, filePath);

        // We want to project only movieId (0) and movieTitle (1) columns
        List<Integer> columnsToProject = Arrays.asList(1);

        // columnsToProject
        Operator project = new ProjectOperator(scan, columnsToProject);

        project.open();
        CommonRow rec;
        while ((rec = project.next()) != null) {
            MovieRow record = (MovieRow) rec;
            List<String> fields = new ArrayList<>();
            fields.add(record.getMovieIdString());    // 0th field
            fields.add(record.getMovieTitleString()); // 1st field
            for (String field : fields) {
                System.out.print(field + "\t");
            }
            System.out.println();
        }
        project.close();
    }
}

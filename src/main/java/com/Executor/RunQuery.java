package com.Executor;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.util.List;

import com.buffermanager.BufferManager;
import com.buffermanager.BufferManagerImpl;
import com.buffermanager.CommonRow;
import com.buffermanager.RowFactory;
import com.Executor.psql.psqlExec;

public class RunQuery {
    public static void main(String[] args) {
        if (args.length == 0){  
            args = new String[] {"A", "V", "1000"};
        }
        String startRange = args[0];
        String endRange = args[1];
        int bufferSize = Integer.parseInt(args[2]);

        //int k = psqlExec.psqlExe(startRange, endRange);
        //System.out.println("Total rows in the PostgreSQL join result: " + k);


        // Initialize buffer manager with 1000 buffer frames
        BufferManager bufferManager = new BufferManagerImpl(bufferSize);
        

        String dataFolder = "data_files";
        String movieDBfile = dataFolder + "/movies.db";
        String workedOnDbFilePath = dataFolder + "/workedon.db";
        String peopleDbFilePath = dataFolder + "/people.db";

        // 1. Movies Selection (pipelined)
        Operator moviesScan = new ScanOperator(bufferManager, movieDBfile);
        Operator moviesSelect = new SelectOperator(moviesScan, row -> {
            String title = new String(row.getColumnBytesByIndex(1));
            return title.compareTo(startRange) >= 0 && title.compareTo(endRange) <= 0;
        });

        // 2. WorkedOn Materialized Projection
        Operator workedOnScan = new ScanOperator(bufferManager, workedOnDbFilePath);

        Operator workedOnSelect = new SelectOperator(workedOnScan, row -> {
            String catStr = (new String(row.getColumnBytesByIndex(2))).trim(); // idx 1: category
            return "director".equals(catStr);
        });
        
        // materialize
        Operator workedOnProject = new MaterializeProjectionOperator(
            new ProjectOperator(workedOnSelect, List.of(0, 1)), // movieId, personId
            List.of(0, 1),
            bufferManager
        );

        // 3. First BNL Join (Movies ⋈ WorkedOn)
        Operator join1 = new BNLJoin(
            moviesSelect,
            workedOnProject,
            0, // Movies.movieId
            0, // WorkedOn.movieId
            bufferManager,
            RowFactory.getMovieRowFactory(),
            RowFactory.getWorkedOnRowFactory(),
            "1_join_temp.tbl" // Outer block temp file
        );

        // 4. Second BNL Join ((Movies ⋈ WorkedOn) ⋈ People)
        Operator peopleScan = new ScanOperator(bufferManager, peopleDbFilePath);
        Operator join2 = new BNLJoin(
            join1,
            peopleScan,
            3, // personId from joined result
            0, // personId in People
            bufferManager,
            RowFactory.getJoinedRowFactory(),
            RowFactory.getPeopleRowFactory(),
            "2_join_temp.tbl" // Outer block temp file
        );

        // 5. Final Projection
        Operator finalProject = new ProjectOperator(join2, List.of(1, 6)); // title, name

        // 6. Execute
        finalProject.open();

        int resCount = 0;
        try (PrintWriter writer = new PrintWriter(new FileWriter("output/query_result.csv"))) {
            writer.println("title,name"); // header
            System.out.println("\n===== Query Results =====");
            System.out.println("Title,name");
            //System.out.println("=".repeat(85));

            CommonRow row;
            while ((row = finalProject.next()) != null) {
                String title = new String(row.getColumnBytesByIndex(0)).trim().replaceAll(",", " ");
                String name = new String(row.getColumnBytesByIndex(1)).trim().replaceAll(",", " ");
                writer.println(title + "," + name);
                System.out.println(title.replaceAll(" ", "") + "," + name.replaceAll(" ", ""));

                resCount++;
            }
            System.out.println("=".repeat(85));

            //System.out.println("Results written to output/query_result.csv");
            //System.out.println("Total rows in the join result: " + resCount);

        } catch (Exception e) {
            System.err.println("Error writing to CSV: " + e.getMessage());
            e.printStackTrace();
        } finally {
            finalProject.close();
        }
    }
}
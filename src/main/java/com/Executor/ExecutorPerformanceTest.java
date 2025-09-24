package com.Executor;


import com.buffermanager.BufferManager;
import com.buffermanager.BufferManagerImpl;
import com.buffermanager.CommonRow;
import com.buffermanager.RowFactory;
import com.Executor.psql.psqlExec;

import java.io.FileWriter;
import java.io.PrintWriter;
import java.util.List;


public class ExecutorPerformanceTest {

    public static final String dataFolder = "data_files";
    public static final String movieDBfile = dataFolder + "/movies.db";
    public static final String workedOnDbFile = dataFolder + "/workedon.db";
    public static final String peopleDbFile = dataFolder + "/people.db";

    public static void main(String[] args) {
        String[][] queries = {
            {"A", "C", "500"},
            {"D", "F", "500"},
            {"G", "M", "500"},
            {"N", "Z", "500"},
            {"A", "Z", "500"},
            {"A", "F", "500"},
            {"G", "Z", "500"}
        };

        try (PrintWriter writer = new PrintWriter(new FileWriter("output/io_comparison.csv"))) {
            writer.println("selectivity,measuredIO,estimatedIO");

            for (String[] query : queries) {
                String startRange = query[0];
                String endRange = query[1];
                int bufferSize = Integer.parseInt(query[2]);

                BufferManagerImpl bufferManager = new BufferManagerImpl(bufferSize);
                bufferManager.clearBufferManager(); // reset buffer

                int postgresResultCount = psqlExec.psqlExe(startRange, endRange);
    

                System.out.println("IOCount: " + bufferManager.getIOCount());
                // --- Query Plan ---
                Operator moviesScan = new ScanOperator(bufferManager, movieDBfile);

                Operator moviesSelect = new SelectOperator(moviesScan, row -> {
                    String title = new String(row.getColumnBytesByIndex(1)).trim();
                    return title.compareTo(startRange) >= 0 && title.compareTo(endRange) <= 0;
                });
                Operator workedOnScan = new ScanOperator(bufferManager, workedOnDbFile);
                Operator workedOnSelect = new SelectOperator(workedOnScan, row -> {
                    String cat = new String(row.getColumnBytesByIndex(2)).trim();
                    return "director".equals(cat);
                });

                Operator workedOnProject = new MaterializeProjectionOperator(
                    new ProjectOperator(workedOnSelect, List.of(0, 1)),
                    List.of(0, 1),
                    bufferManager
                );
                Operator join1 = new BNLJoin(
                    moviesSelect,
                    workedOnProject,
                    0, 0,
                    bufferManager,
                    RowFactory.getMovieRowFactory(),
                    RowFactory.getWorkedOnRowFactory(),
                    "1_join_temp.tbl"
                );
                Operator peopleScan = new ScanOperator(bufferManager, peopleDbFile);
                Operator join2 = new BNLJoin(
                    join1,
                    peopleScan,
                    3, 0,
                    bufferManager,
                    RowFactory.getJoinedRowFactory(),
                    RowFactory.getPeopleRowFactory(),
                    "2_join_temp.tbl"
                );
                Operator finalProject = new ProjectOperator(join2, List.of(1, 6));

                finalProject.open();
                int resultCount = 0;
                while (finalProject.next() != null) resultCount++;
                finalProject.close();
                int measuredIO = bufferManager.getIOCount();
                double queryRF = (double) postgresResultCount / getTotalMoviesCount();

                int matchingMovies = psqlExec.countMoviesInRange(startRange, endRange);
                System.out.println("Matching movies: " + matchingMovies);
                double selectivityMovies = (double) matchingMovies / psqlExec.countMoviesInRange("A", "Z");
                double estimatedIO = estimateIO(selectivityMovies, bufferSize);

                System.out.printf("Query [%s - %s]: selectivity=%.3f, measuredIO=%d, estimatedIO=%.2f%n",
                        startRange, endRange, selectivityMovies, measuredIO, estimatedIO);

                writer.printf("%.4f,%d,%.2f%n", selectivityMovies, measuredIO, estimatedIO);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }



    private static int getTotalMoviesCount() {
        return psqlExec.psqlExe("A", "Z");
    }

    private static double estimateIO(double movieSel, int bufferSize) {
        // Constants for table sizes
        int PAGES_MOVIES = 241;
        int PAGES_WORKEDON = 962;
        int PAGES_PEOPLE = 14286;
        double SEL_WORKEDON = 0.1116;
    
        int B = bufferSize;
        int Bprime = (B - 2)/2;
        if (Bprime <= 0) {
            throw new IllegalArgumentException("Buffer size too small for BNLJ");
        }
        // Filtered pages after select
        double pagesMoviesSel = Math.ceil(movieSel * PAGES_MOVIES);
        double pagesWorkedSel = Math.ceil(SEL_WORKEDON * PAGES_WORKEDON);
        double tuplesMoviesSel = Math.ceil(movieSel * 103);
        // Cost for scanning base tables
        double scanCost = PAGES_MOVIES + PAGES_WORKEDON ;
    
        // Cost for materializing workedOn projection (write + read)
        double matWorkedOn = 2 * pagesWorkedSel;
    
        // Join 1: Movies ⋈ WorkedOn
        
        double join1Cost =   Math.ceil(pagesMoviesSel / Bprime) * pagesWorkedSel;
        double join1OutputPages = pagesMoviesSel * 103 / 59; // * pagesWorkedSel * (1/tuplesMoviesSel); // assume 1 director per movie
    
        System.out.println("join1OutputPage: " + join1OutputPages);
        
        // Join 2: (Movies ⋈ WorkedOn) ⋈ People
        double join2Cost =   Math.ceil(join1OutputPages / Bprime) * PAGES_PEOPLE;
    
        // Total estimated cost
        System.out.println("Scan: " + scanCost + ", matWordkenOn: " + matWorkedOn + ", join1cost: " + join1Cost + ", join2ccost: " + join2Cost);
        return scanCost + matWorkedOn + join1Cost + join2Cost;
    }
    

    
}

package com.ExecutorTest;


import com.Executor.RunQueryIndex;
import com.Executor.SortedCSVComparator;
import com.Executor.psql.psqlExec;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;

public class IndexCorrectnessTest {

    public static void runCorrectnessTests(List<String[]> testCases, int bufferSize) {
        for (String[] range : testCases) {
            String start = range[0];
            String end = range[1];
            String label = start + "_" + end;
            System.out.println("Running test for range: " + start + " to " + end);

            // Step 1: Generate PostgreSQL result
            int k = psqlExec.psqlExe(start, end);  // Assumes psqlExec.psqlExe can run the query and return the row count
            System.out.println("PostgreSQL result row count: " + k);

            // Rename PostgreSQL result
            String psqlFile = "psql_result.csv";
            String renamedPsql = "output/psql_result_" + label + ".csv";
            try {
                Files.move(
                    Paths.get(psqlFile),
                    Paths.get(renamedPsql),
                    StandardCopyOption.REPLACE_EXISTING
                );
            } catch (IOException e) {
                System.err.println("Error renaming PostgreSQL result: " + e.getMessage());
                continue;
            }

            // Step 2: Run custom query using RunQueryIndex
            RunQueryIndex.main(new String[] { start, end, String.valueOf(bufferSize) });

            // Rename custom query output
            String actualOutput = "output/query_result_index.csv";
            String renamedActual = "output/query_result_index_" + label + ".csv";
            try {
                Files.move(
                    Paths.get(actualOutput),
                    Paths.get(renamedActual),
                    StandardCopyOption.REPLACE_EXISTING
                );
            } catch (IOException e) {
                System.err.println("Error renaming custom result: " + e.getMessage());
                continue;
            }

            // Step 3: Compare the results from PostgreSQL and custom query
            System.out.println("Comparing results for range: " + label);
            try {
                SortedCSVComparator.compareCSVFiles(renamedActual, renamedPsql);
            } catch (IOException e) {
                System.err.println("Comparison failed for " + label + ": " + e.getMessage());
            }

            System.out.println("\n--------------------------------------------\n");
        }
    }

    public static void main(String[] args) {
        // Define test cases with start and end ranges
        List<String[]> testCases = List.of(
            new String[] { "A", "Z" },  // Example test case 1: A to C
            new String[] { "D", "F" },  // Example test case 2: D to F
            new String[] { "M", "P" },  // Example test case 3: M to P
            new String[] { "R", "T" }   // Example test case 4: R to T
        );
        int bufferSize = 1000;  // Buffer size for query execution

        // Run correctness tests for all defined test cases
        runCorrectnessTests(testCases, bufferSize);
    }
}
 

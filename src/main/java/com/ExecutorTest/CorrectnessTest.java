package com.ExecutorTest;

import com.Executor.RunQuery;
import com.Executor.SortedCSVComparator;
import com.Executor.psql.psqlExec;

import java.io.IOException;
import java.util.List;

public class CorrectnessTest {

    public static void runCorrectnessTests(List<String[]> testCases, int bufferSize) {
        for (String[] range : testCases) {
            String start = range[0];
            String end = range[1];
            String label = start + "_" + end;

            System.out.println("Running test for range: " + start + " to " + end);

            // Step 1: Run PostgreSQL query and save to psql_result.csv
            int postgresCount = psqlExec.psqlExe(start, end);
            System.out.println("PostgreSQL result row count: " + postgresCount);

            // Step 2: Run custom query directly using RunQuery.main
            try {
                RunQuery.main(new String[]{start, end, String.valueOf(bufferSize)});
            } catch (Exception e) {
                System.err.println("Error running custom query: " + e.getMessage());
                continue;
            }

            // Step 3: Compare the two output CSVs
            System.out.println("Comparing outputs for: " + label);
            try {
                SortedCSVComparator.compareCSVFiles("output/query_result.csv", "psql_result.csv");
            } catch (IOException e) {
                System.err.println("CSV comparison failed for " + label + ": " + e.getMessage());
            }

            System.out.println("\n--------------------------------------------\n");
        }
    }

    public static void main(String[] args) {
        List<String[]> testCases = List.of(
            new String[]{"A", "C"},
            new String[]{"C", "M"},
            new String[]{"1", "Z"},
            new String[]{"K", "zz"}
        );
        int bufferSize = 1000;

        runCorrectnessTests(testCases, bufferSize);
    }
}

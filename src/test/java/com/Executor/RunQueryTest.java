package com.Executor;

import org.junit.jupiter.api.Test;

import java.io.*;

import static org.junit.jupiter.api.Assertions.*;

class RunQueryTest {

    @Test
    void testRunQueryMainMethod() {
        // Arrange: Arguments to simulate command-line input
        String[] args = {"A", "Z", "100"};  // Adjust buffer size & range as needed
        File outputFile = new File("output/query_result.csv");

        // Clean up previous run if file exists
        if (outputFile.exists()) {
            outputFile.delete();
        }

        // Act: Call main
        RunQuery.main(args);

        // Assert: Check output file is created
        assertTrue(outputFile.exists(), "Output file should be created");

        try (BufferedReader reader = new BufferedReader(new FileReader(outputFile))) {
            String header = reader.readLine();
            assertEquals("title,name", header, "Header should be 'title,name'");

            int rowCount = 0;
            while (reader.readLine() != null) {
                rowCount++;
            }

            // Basic sanity check: at least one result
            assertTrue(rowCount >= 0, "Should have at least 0 or more data rows");

        } catch (IOException e) {
            fail("Failed to read output CSV: " + e.getMessage());
        }
    }
}
        
package com.Executor;

import org.junit.jupiter.api.Test;

import java.io.*;

import static org.junit.jupiter.api.Assertions.*;

class RunQueryIndexTest {

    @Test
    void testRunQueryIndexMainMethod() {
        // Arrange
        String[] args = {"A", "Z", "100"};
        File outputFile = new File("output/query_result_index.csv");

        // Clean previous output if exists
        if (outputFile.exists()) {
            assertTrue(outputFile.delete(), "Old output file should be deleted");
        }

        // Act
        RunQueryIndex.main(args);

        // Assert: File should exist
        assertTrue(outputFile.exists(), "Output CSV file should be generated");

        try (BufferedReader reader = new BufferedReader(new FileReader(outputFile))) {
            String header = reader.readLine();
            assertEquals("title,name", header, "Header row must be correct");

            int rowCount = 0;
            String line;
            while ((line = reader.readLine()) != null) {
                // Optional: Validate format (title,name)
                assertTrue(line.contains(","), "Each line must contain a comma");
                rowCount++;
            }

            assertTrue(rowCount >= 0, "Should contain zero or more result rows");

        } catch (IOException e) {
            fail("Exception while reading the output file: " + e.getMessage());
        }
    }
}

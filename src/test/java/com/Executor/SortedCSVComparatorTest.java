package com.Executor;

import org.junit.jupiter.api.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class SortedCSVComparatorTest {

    private Path file1;
    private Path file2;

    @BeforeEach
    void setUp() throws IOException {
        file1 = Files.createTempFile("testfile1", ".csv");
        file2 = Files.createTempFile("testfile2", ".csv");
    }

    @AfterEach
    void tearDown() throws IOException {
        Files.deleteIfExists(file1);
        Files.deleteIfExists(file2);
    }

    @Test
    void testLoadAndNormalize_basic() throws IOException {
        Files.write(file1, Arrays.asList(" A$$$B$$$C  ", " D$$$E$$$F "));
        List<String> result = SortedCSVComparator.loadAndNormalize(file1.toString());
        assertEquals(2, result.size());
        assertTrue(result.contains("A,,B,,C"));
        assertTrue(result.contains("D,,E,,F"));
    }

    @Test
    void testCompareCSVFiles_withDifferences() throws IOException {
        List<String> content1 = Arrays.asList(" A$$$B$$$C  ", " X$$$Y$$$Z ");
        List<String> content2 = Arrays.asList(" A$$$B$$$C  ", " D$$$E$$$F ");

        Files.write(file1, content1);
        Files.write(file2, content2);

        ByteArrayOutputStream outContent = new ByteArrayOutputStream();
        PrintStream originalOut = System.out;
        System.setOut(new PrintStream(outContent));

        SortedCSVComparator.compareCSVFiles(file1.toString(), file2.toString());

        System.setOut(originalOut);
        String output = outContent.toString();

        assertTrue(output.contains("X,,Y,,Z"));
        assertTrue(output.contains("D,,E,,F"));
        assertFalse(output.contains("A,,B,,C"));  // Common line
    }

    @Test
    void testCompareCSVFiles_identicalFiles() throws IOException {
        List<String> content = Arrays.asList("A$$$B$$$C", "D$$$E$$$F");
        Files.write(file1, content);
        Files.write(file2, content);

        ByteArrayOutputStream outContent = new ByteArrayOutputStream();
        PrintStream originalOut = System.out;
        System.setOut(new PrintStream(outContent));

        SortedCSVComparator.compareCSVFiles(file1.toString(), file2.toString());

        System.setOut(originalOut);
        String output = outContent.toString();

        assertTrue(output.contains("Rows only in"));
        assertTrue(output.contains("Rows only in"));
        assertFalse(output.contains("A,,B,,C"));
        assertFalse(output.contains("D,,E,,F"));
    }
}

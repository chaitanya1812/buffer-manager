package com.buffermanager;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;

import org.junit.jupiter.api.AfterAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class UtilitiesTest {

    private BufferManagerImpl bufferManager;
    private static final String testdatasetPath = "test_dataset.tsv";
    private final String testFilePath = "test_pages_movies.db";
    private int bufferSize=3;
    RowFactory rowFactory = RowFactory.getRfFromFileName(testFilePath);

    @BeforeEach
    void setUp() {
        File file = new File(testFilePath);
        if (file.exists()) file.delete(); // Cleanup before test
        // int bufferSize = 3;
        bufferManager = new BufferManagerImpl(bufferSize);
    }

    @AfterAll
    static void tearDown() {
        File file = new File(testdatasetPath);
        if (file.exists()) file.delete(); //Remove test_file after test
    }

    @Test
    // Test loadDataset with valid data
    void testLoadDatasetWithValidData() throws IOException {
        // Create a test file with valid data
        try (FileWriter writer = new FileWriter(testdatasetPath)) {
            writer.write("tconst\ttitleType\tprimaryTitle\n"); // Header
            writer.write("tt0000001\tmovie\tTest Movie 1\n");
            writer.write("tt0000002\tmovie\tTest Movie 2\n");
            writer.write("tt0000003\tmovie\tTest Movie 3\n");
        }

        Utilities.loadMoviesDataset(bufferManager, testdatasetPath, testFilePath);

        assertEquals(3, ((PageImpl)bufferManager.getPage(0, testFilePath)).getRowCount());
    }

    @Test
    // Test loadDataset with invalid data
    void testLoadDatasetWithInvalidLines() throws IOException {
        try (FileWriter writer = new FileWriter(testdatasetPath)) {
            writer.write("tconst\ttitleType\tprimaryTitle\n"); // Header
            writer.write("tt0000001\tmovie\tTest Movie 1\n"); // Valid
            writer.write("invalid_line\n"); // Invalid (not enough columns)
            writer.write("tt0000002\tmovie\tTest Movie 2\n"); // Valid
        }

        Utilities.loadMoviesDataset(bufferManager, testdatasetPath, testFilePath);

        assertEquals(2, ((PageImpl)bufferManager.getPage(0, testFilePath)).getRowCount());
    }

    @Test
    // Test loadDataset with long movie id
    void testLoadDatasetWithLongMovieId() throws IOException {
        try (FileWriter writer = new FileWriter(testdatasetPath)) {
            writer.write("tconst\ttitleType\tprimaryTitle\n"); // Header
            writer.write("tt0000001\tmovie\tTest Movie 1\n"); // Valid
            writer.write("tt00000001234\tmovie\tTest Movie Long ID\n"); // Too long movieId
            writer.write("tt0000002\tmovie\tTest Movie 2\n"); // Valid
        }

        Utilities.loadMoviesDataset(bufferManager, testdatasetPath, testFilePath);

        // // Should only have 2 rows (skipping the one with long movieId)
        // assertEquals(2, ((PageImpl)bufferManager.getPage(0, testFilePath)).getRowCount());

        // Should have 3 rows (not skipping the one with long movieId)
        assertEquals(2, ((PageImpl)bufferManager.getPage(0, testFilePath)).getRowCount());
        
        // Check first row
        CommonRow row1 = bufferManager.getPage(0, testFilePath).getRow(0, rowFactory);
        MovieRow mrow1 = (MovieRow) row1;
        // Row row1 = bufferManager.getPage(0, testFilePath).getRow(0);
        assertEquals("tt0000001", new String(mrow1.getMovieIdString()));
        
        // Check second row
        CommonRow row2 = bufferManager.getPage(0, testFilePath).getRow(1, rowFactory);
        MovieRow mrow2 = (MovieRow) row2;
        assertEquals("tt0000002", new String(mrow2.getMovieIdString()));

        // // Check second row
        // CommonRow row3 = bufferManager.getPage(0, testFilePath).getRow(2, rowFactory);
        // MovieRow mrow3 = (MovieRow) row3;
        // // Row row2 = bufferManager.getPage(0, testFilePath).getRow(1);
        // assertEquals("tt0000002", new String(mrow3.getMovieIdString()).trim());
    }

    @Test
    // Test loadDataset with short movie id
    void testLoadDatasetWithShortMovieId() throws IOException {
        try (FileWriter writer = new FileWriter(testdatasetPath)) {
            writer.write("tconst\ttitleType\tprimaryTitle\n"); // Header
            writer.write("tt1\tmovie\tTest Movie Short ID\n"); // Short movieId
        }

        Utilities.loadMoviesDataset(bufferManager, testdatasetPath, testFilePath);

        // Check the row has padded movieId
        CommonRow row = bufferManager.getPage(0, testFilePath).getRow(0, rowFactory);
        MovieRow mrow = (MovieRow) row;
        // Row row = bufferManager.getPage(0, testFilePath).getRow(0);
        assertEquals("tt1      ", new String(mrow.getMovieIdString()));
    }

    @Test
    // Test loadDataset with long title
    void testLoadDatasetWithLongTitle() throws IOException {
        try (FileWriter writer = new FileWriter(testdatasetPath)) {
            writer.write("tconst\ttitleType\tprimaryTitle\n"); // Header
            writer.write("tt0000001\tmovie\tThis is a very long movie title that should be truncated because it exceeds thirty characters\n");
        }

        Utilities.loadMoviesDataset(bufferManager, testdatasetPath, testFilePath);

        // Check the row has truncated title
        CommonRow row = bufferManager.getPage(0, testFilePath).getRow(0, rowFactory);
        MovieRow mrow = (MovieRow) row;
        // Row row = bufferManager.getPage(0, testFilePath).getRow(0);
        assertEquals("This is a very long movie titl", new String(mrow.getMovieTitleString()));
    }

    @Test
    // Test loadDataset with short title
    void testLoadDatasetWithShortTitle() throws IOException {
        try (FileWriter writer = new FileWriter(testdatasetPath)) {
            writer.write("tconst\ttitleType\tprimaryTitle\n"); // Header
            writer.write("tt0000001\tmovie\tShort Title\n");
        }

        Utilities.loadMoviesDataset(bufferManager, testdatasetPath, testFilePath);

        // Check the row has padded title
        CommonRow row = bufferManager.getPage(0, testFilePath).getRow(0, rowFactory);
        MovieRow mrow = (MovieRow) row;
        // Row row = bufferManager.getPage(0, testFilePath).getRow(0);
        assertEquals("Short Title                   ", new String(mrow.getMovieTitleString()));
    }

    @Test
    // Test loadDataset with multiple pages
    void testLoadDatasetWithMultiplePages() throws IOException {
        // Create a dataset with many rows to force multiple pages
        try (FileWriter writer = new FileWriter(testdatasetPath)) {
            writer.write("tconst\ttitleType\tprimaryTitle\n"); // Header
            
            // Calculate how many rows fit in a page
            int rowsPerPage = (PageImpl.DEFAULT_PAGE_SIZE - 4) / 39; // Account for 4-byte header
            
            // Write enough rows to fill more than one page
            int totalRows = rowsPerPage + 5;
            for (int i = 1; i <= totalRows; i++) {
                writer.write(String.format("tt%07d\tmovie\tTest Movie %d\n", i, i));
            }
        }

        Utilities.loadMoviesDataset(bufferManager, testdatasetPath, testFilePath);

        // First page should be full
        int rowsPerPage = (PageImpl.DEFAULT_PAGE_SIZE - 4) / 39;
        assertEquals(rowsPerPage, ((PageImpl)bufferManager.getPage(0, testFilePath)).getRowCount());
        
        // Second page should have the remaining rows
        assertEquals(5, ((PageImpl)bufferManager.getPage(1, testFilePath)).getRowCount());
    }

    @Test
    // Test loadDataset, file not found case
    void testLoadDatasetWithFileNotFound() {
        Exception exception = assertThrows(RuntimeException.class, () -> {
            Utilities.loadMoviesDataset(bufferManager, "non_existent_file.tsv", testFilePath);
        });
        
        assertTrue(exception.getMessage().contains("Failed to load dataset"));
    }

    @Test
    void testLoadDatasetWithEmptyFile() throws IOException {
        try (FileWriter writer = new FileWriter(testdatasetPath)) {
            writer.write("tconst\ttitleType\tprimaryTitle\n"); // Header only
        }

        Utilities.loadMoviesDataset(bufferManager, testdatasetPath, testFilePath);

        Exception exception = assertThrows(RuntimeException.class, ()-> {
            bufferManager.getPage(0, testFilePath);
        });

        assertTrue(exception.getMessage().contains("Page not found on disk: "));
    }
}
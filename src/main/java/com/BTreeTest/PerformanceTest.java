package com.BTreeTest;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.*;

import com.BTree.BTree;
import com.BTree.BTreeImpl;
import com.BTree.Rid;
import com.FileHandle.FileHandle;
import com.buffermanager.*;

import org.knowm.xchart.*;
import org.knowm.xchart.style.Styler.LegendPosition;
import org.knowm.xchart.style.markers.SeriesMarkers;

public class PerformanceTest {
    private static final int PAGE_SIZE = 4096;
    private static final int MOVIE_ID_SIZE = 9;
    private static final int TITLE_SIZE = 30;
    private static final int ROW_SIZE = MOVIE_ID_SIZE + TITLE_SIZE;
    private static final int PAGE_HEADER_SIZE = 4; // First 4 bytes store row count
    private static final int BUFFERSIZE = 400;

    private static final double[] TARGET_SELECTIVITIES = {0.01, 0.03, 0.05, 0.07, 0.10, 0.15, 0.25, 0.5, 0.75};//, 1.0};
    public static void performanceTest1() {
        // Input file
        String dataFile1 = "data/title.basics_large.tsv";
        // Title index file
        String indexFileTitle = "output/perf_test/title_perf_index";
        // Datafile
        String outputFile = "output/perf_test/btree_perf_db";
        int bufferSize = BUFFERSIZE; 

        try {
            BufferManager bufferManager = new BufferManagerImpl(bufferSize);

            // Load dataset
            Utilities.loadMoviesDataset(bufferManager, dataFile1, outputFile);

            // Create B+ tree index on title
            BTree<String, Rid> titleIndex = new BTreeImpl<>(indexFileTitle, "title", bufferManager);
            bufferManager.force();

            // Building index using the outputFile (not dataFile1)
            buildTitleIndex(bufferManager, outputFile, titleIndex);

            // trying to run a rangeSearch on complete database
            titleIndex.rangeSearch("!", "|");
            directScanRange(bufferManager, outputFile, "!", "|", false);
            // bufferManager.clearBufferManager();

            // Analyzing dataset to create range queries
            Map<Double, String[]> selectivityRanges = analyzeAndGenerateRanges(bufferManager, outputFile);

            // Run performance tests without pinning
            System.out.println("\nTest P1 - Without pinning B+ tree levels:");
            runPerformanceTests(bufferManager, outputFile, titleIndex, selectivityRanges, false, false);

            // Run performance tests with pinning
            System.out.println("\n Test P3 - With pinning B+ tree First level - title:");
            runPerformanceTests(bufferManager, outputFile, titleIndex, selectivityRanges, true, false);
            
        } catch (Exception e) {
            System.err.println("Error in performance test: " + e.getMessage());
            e.printStackTrace();
        }

    }

    public static void performanceTest2() {
        // Input file
        String dataFile1 = "data/title.basics_large.tsv";
        // MovieId index file
        String indexFileMovieId = "output/perf_test/movieId_perf_index";
        // Datafile
        String outputFile = "output/perf_test/btree_perf_db";
        int bufferSize = BUFFERSIZE;

        try {
            // Create buffer manager
            BufferManager bufferManager = new BufferManagerImpl(bufferSize);

            // Load dataset if not already loaded
            if (!new java.io.File(outputFile).exists()) {
                Utilities.loadMoviesDataset(bufferManager, dataFile1, outputFile);
            }

            // Create B+ tree index on movieId
            BTree<String, Rid> movieIdIndex = new BTreeImpl<>(indexFileMovieId, "movieId", bufferManager);
            bufferManager.force();

            // building movieId index using the outputFile (not dataFile1)
            buildMovieIdIndex(bufferManager, outputFile, movieIdIndex);

            // trying to run a rangeSearch on complete database
            movieIdIndex.rangeSearch("ts", "tu");
            directScanRange(bufferManager, outputFile, "ts", "tu", true);

            // creating range queries for movieId
            Map<Double, String[]> selectivityRanges = analyzeAndGenerateMovieIdRanges(bufferManager, outputFile);

            // Run performance tests without pinning
            System.out.println("\nTest P2 - Without pinning B+ tree levels:");
            runPerformanceTests(bufferManager, outputFile, movieIdIndex, selectivityRanges, false, true);

            // bufferManager.clearBufferManager(); // not clearing buffer manager here to have some pages in cache that index traversal can use
            // Run performance tests with pinning
            System.out.println("\n Test P3 - With pinning B+ tree First level - movieId:");
            runPerformanceTests(bufferManager, outputFile, movieIdIndex, selectivityRanges, true, true);
            
        } catch (Exception e) {
            System.err.println("Error in performance test: " + e.getMessage());
            e.printStackTrace();
        }

    }

    private static void buildTitleIndex(BufferManager bufferManager, String dbFile, BTree<String, Rid> titleIndex) throws Exception {
        FileHandle dataFile = new FileHandle(dbFile);
        int totalPages = (int) (dataFile.getFile().length() / PAGE_SIZE);
        System.out.println("Scanning " + totalPages + " pages to build title index...");

        // Scan through the pages and build the index
        for (int pageId = 0; pageId < totalPages; pageId++) {
            Page page = bufferManager.getPage(pageId, dbFile);
            byte[] pageData = page.getData();
            int rowCount = ByteBuffer.wrap(pageData, 0, 4).getInt();

            // Iterate through each row in the page
            for (int slotId = 0; slotId < rowCount; slotId++) {
                int rowOffset = PAGE_HEADER_SIZE + (slotId * ROW_SIZE);
                
                byte[] titleBytes = new byte[TITLE_SIZE];
                System.arraycopy(pageData, rowOffset + MOVIE_ID_SIZE, titleBytes, 0, TITLE_SIZE);
                String title = new String(titleBytes).trim();
                
                Rid rid = new Rid(pageId, slotId);
                titleIndex.insert(title, rid);
            }
            bufferManager.unpinPage(pageId, dbFile);
        }
    }

    private static void buildMovieIdIndex(BufferManager bufferManager, String dbFile, BTree<String, Rid> movieIdIndex) throws Exception {
        FileHandle dataFile = new FileHandle(dbFile);
        int totalPages = (int) (dataFile.getFile().length() / PAGE_SIZE);
        System.out.println("Scanning " + totalPages + " pages to build movieId index...");

        // Scan through the pages and build the index
        for (int pageId = 0; pageId < totalPages; pageId++) {
            Page page = bufferManager.getPage(pageId, dbFile);
            byte[] pageData = page.getData();
            int rowCount = ByteBuffer.wrap(pageData, 0, 4).getInt();

            // Iterate through each row in the page
            for (int slotId = 0; slotId < rowCount; slotId++) {
                int rowOffset = PAGE_HEADER_SIZE + (slotId * ROW_SIZE);
                
                byte[] movieIdBytes = new byte[MOVIE_ID_SIZE];
                System.arraycopy(pageData, rowOffset, movieIdBytes, 0, MOVIE_ID_SIZE);
                String movieId = new String(movieIdBytes).trim();
                
                Rid rid = new Rid(pageId, slotId);
                movieIdIndex.insert(movieId, rid);
            }
            bufferManager.unpinPage(pageId, dbFile);
        }
    }

    // generate ranges for selectivities for title field
    private static Map<Double, String[]> analyzeAndGenerateRanges(BufferManager bufferManager, String dbFile) throws Exception {
        List<String> allTitles = new ArrayList<>();
        FileHandle dataFile = new FileHandle(dbFile);
        int totalPages = (int) (dataFile.getFile().length() / PAGE_SIZE);

        // Iterate through all pages to collect all titles
        for (int pageId = 0; pageId < totalPages; pageId++) {
            Page page = bufferManager.getPage(pageId, dbFile);
            byte[] pageData = page.getData();
            int rowCount = ByteBuffer.wrap(pageData, 0, 4).getInt();

            // Iterate through each row in the page
            for (int slotId = 0; slotId < rowCount; slotId++) {
                int rowOffset = PAGE_HEADER_SIZE + (slotId * ROW_SIZE);
                byte[] titleBytes = new byte[TITLE_SIZE];
                System.arraycopy(pageData, rowOffset + MOVIE_ID_SIZE, titleBytes, 0, TITLE_SIZE);
                String title = new String(titleBytes).trim();
                allTitles.add(title);
            }
            bufferManager.unpinPage(pageId, dbFile);
        }

        Collections.sort(allTitles);
        Map<Double, String[]> ranges = new HashMap<>();
        int totalRecords = allTitles.size();
        Random random = new Random();

        // ranges for each selectivity
        for (double selectivity : TARGET_SELECTIVITIES) {
            int recordsNeeded = Math.max(1, (int)(totalRecords * selectivity));
            int maxStartIndex = totalRecords - recordsNeeded;

            int randomStartIndex = maxStartIndex <= 0 ? 0 : random.nextInt(maxStartIndex + 1);

            String lowerBound = allTitles.get(randomStartIndex);

            int upperIndex = randomStartIndex + recordsNeeded - 1;

            String upperBound = upperIndex < totalRecords - 1 ?
                                allTitles.get(upperIndex) :
                                allTitles.get(totalRecords - 1);

            ranges.put(selectivity, new String []{lowerBound, upperBound}); 
            
            System.out.printf("Title Range for Selectivity %.2f: [%s] to [%s]\n", 
                             selectivity, lowerBound, upperBound);
        }

        return ranges;
    }

    private static Map<Double, String[]> analyzeAndGenerateMovieIdRanges(BufferManager bufferManager, String dbFile) throws Exception {
        List<String> allMovieIds = new ArrayList<>();
        FileHandle dataFile = new FileHandle(dbFile);
        int totalPages = (int) (dataFile.getFile().length() / PAGE_SIZE);

        // Iterate through all pages to collect all movieIds
        for (int pageId = 0; pageId < totalPages; pageId++) {
            Page page = bufferManager.getPage(pageId, dbFile);
            byte[] pageData = page.getData();
            int rowCount = ByteBuffer.wrap(pageData, 0, 4).getInt();

            // Iterate through each row in the page
            for (int slotId = 0; slotId < rowCount; slotId++) {
                int rowOffset = PAGE_HEADER_SIZE + (slotId * ROW_SIZE);
                byte[] movieIdBytes = new byte[MOVIE_ID_SIZE];
                System.arraycopy(pageData, rowOffset, movieIdBytes, 0, MOVIE_ID_SIZE);
                String movieId = new String(movieIdBytes).trim();
                allMovieIds.add(movieId);
            }
            bufferManager.unpinPage(pageId, dbFile);
        }

        Collections.sort(allMovieIds);
        Map<Double, String[]> ranges = new HashMap<>();
        int totalRecords = allMovieIds.size();

        Random random = new Random();

        // ranges for each selectivity
        for (double selectivity : TARGET_SELECTIVITIES) {

            int recordsNeeded = Math.max(1, (int) (totalRecords * selectivity));

            int maxStartIndex = totalRecords - recordsNeeded;

            int randomStartIndex = maxStartIndex <=0 ? 0 : random.nextInt(maxStartIndex + 1);

            String lowerBound = allMovieIds.get(randomStartIndex);

            int upperIndex = randomStartIndex + recordsNeeded - 1;

            String upperBound = upperIndex < totalRecords - 1 ? 
                               allMovieIds.get(upperIndex) : 
                               allMovieIds.get(totalRecords - 1);
                               
            ranges.put(selectivity, new String[]{lowerBound, upperBound});
            
            System.out.printf("MovieId Range for Selectivity %.2f: [%s] to [%s]\n", 
                             selectivity, lowerBound, upperBound);
        }

        return ranges;
    }

    private static void runPerformanceTests(BufferManager bufferManager, String dbFile, 
                                            BTree<String, Rid> index, 
                                            Map<Double, String[]> selectivityRanges,
                                            boolean pinFirstLevels,boolean isMovieIdRange) throws Exception {
        // Pin first levels of B+ tree
        if (pinFirstLevels && index instanceof BTreeImpl) {
            index.pinFirstNLevels(2); // Pins first non-root level
        }    

        // Results for plotting
        List<Double> selectivities = new ArrayList<>();
        List<Long> directScanTimes = new ArrayList<>();
        List<Long> indexScanTimes = new ArrayList<>();
        List<Double> ratios = new ArrayList<>();

        // Iterate through each selectivity range
        for (double targetSelectivity : TARGET_SELECTIVITIES) {
            String[] range = selectivityRanges.get(targetSelectivity);
            String lowerBound = range[0];
            String upperBound = range[1];

            // Direct scan
            long startTime = System.nanoTime();
            List<Row> directResults = directScanRange(bufferManager, dbFile, lowerBound, upperBound, isMovieIdRange);
            long directScanTime = System.nanoTime() - startTime;


            // Index scan
            startTime = System.nanoTime();
            List<Row> indexResults = indexScanRange(index, bufferManager, dbFile, lowerBound, upperBound);
            long indexScanTime = System.nanoTime() - startTime;


            // actual selectivity
            double actualSelectivity = (double) directResults.size() / getTotalRecordCount(bufferManager, dbFile);
            
            System.out.printf("directScan: %d, indexScan: %d\n", directResults.size(), indexResults.size());

            // results for plotting
            selectivities.add(actualSelectivity);
            directScanTimes.add(directScanTime / 1_000_000); // Convert to ms
            indexScanTimes.add(indexScanTime / 1_000_000);   // Convert to ms
            ratios.add((double) directScanTime / indexScanTime);

            System.out.printf("Selectivity: %.2f, Direct: %d ms, Index: %d ms, Ratio: %.2f\n",
                    actualSelectivity, directScanTime / 1_000_000, indexScanTime / 1_000_000,
                    (double) directScanTime / indexScanTime);
        }
        
        // Print data for plotting
        System.out.println("\nData for plotting:");
        System.out.println("Selectivities: " + selectivities);
        System.out.println("Direct Scan Times (ms): " + directScanTimes);
        System.out.println("Index Scan Times (ms): " + indexScanTimes);
        System.out.println("Ratios (Direct/Index): " + ratios);

        // Create Chart
        String tail = (isMovieIdRange ? "movieId_Index": "title_Index");
        if(pinFirstLevels) tail += " with First Level Pinned";
        String title ="Performance Metrics vs Selectives - " + tail;
        XYChart chart = new XYChartBuilder()
                        .width(800)
                        .height(600)
                        .title(title)
                        .xAxisTitle("Selectivities")
                        .yAxisTitle("Execution time (ms)")
                        .build();
        
        // Chart
        chart.getStyler().setLegendPosition(LegendPosition.OutsideE);

        chart.getStyler().setDefaultSeriesRenderStyle(XYSeries.XYSeriesRenderStyle.Line);
        chart.getStyler().setMarkerSize(8);

        // Add Series
        chart.addSeries("Direct Scan Times", selectivities, directScanTimes).setMarker(SeriesMarkers.CIRCLE);
        chart.addSeries("Index Scan Times", selectivities, indexScanTimes).setMarker(SeriesMarkers.SQUARE);
        // chart.addSeries("Ratios", selectivities, ratios).setMarker(SeriesMarkers.TRIANGLE_UP);

        // Show plot
        new SwingWrapper<>(chart).displayChart();

        try {
            BitmapEncoder.saveBitmap(chart, "output/perf_test/Performance_Metrics_" + tail, BitmapEncoder.BitmapFormat.PNG);
        } catch (IOException e) {
            e.printStackTrace();
        }

        // Chart just for ratios
        String title_ratio ="Performance Metrics - Ratios vs Selectives - " + tail;
        XYChart ratioChart = new XYChartBuilder()
                                .width(800)
                                .height(600)
                                .title(title_ratio)
                                .xAxisTitle("Selectivities")
                                .yAxisTitle("Ratios")
                                .build();

        // Style the ratio chart
        ratioChart.getStyler().setLegendPosition(LegendPosition.OutsideE);
        ratioChart.getStyler().setDefaultSeriesRenderStyle(XYSeries.XYSeriesRenderStyle.Line);
        ratioChart.getStyler().setMarkerSize(8);
        ratioChart.getStyler().setYAxisMin(0.0);

        // Add only the ratios series
        ratioChart.addSeries("Ratios", selectivities, ratios).setMarker(SeriesMarkers.CIRCLE);

        // Display the ratio chart
        new SwingWrapper<>(ratioChart).displayChart();

        // Save the ratio chart
        try {
        BitmapEncoder.saveBitmap(ratioChart, "output/perf_test/Performance_Metrics_Ratios_" + tail, BitmapEncoder.BitmapFormat.PNG);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    
    private static List<Row> directScanRange(BufferManager bufferManager, String dbFile, 
                                        String lowerBound, String upperBound, 
                                        boolean isMovieIdRange) throws Exception {
        List<Row> results = new ArrayList<>();
        FileHandle dataFile = new FileHandle(dbFile);
        int totalPages = (int) (dataFile.getFile().length() / PAGE_SIZE);

        // Scan through the pages
        for (int pageId = 0; pageId < totalPages; pageId++) {
            Page page = bufferManager.getPage(pageId, dbFile);
            byte[] pageData = page.getData();
            int rowCount = ByteBuffer.wrap(pageData, 0, 4).getInt();

            // Iterate through each row in the page
            for (int slotId = 0; slotId < rowCount; slotId++) {

                int rowOffset = PAGE_HEADER_SIZE + (slotId * ROW_SIZE);
                
                byte[] movieIdBytes = new byte[MOVIE_ID_SIZE];
                System.arraycopy(pageData, rowOffset, movieIdBytes, 0, MOVIE_ID_SIZE);
                
                byte[] titleBytes = new byte[TITLE_SIZE];
                System.arraycopy(pageData, rowOffset + MOVIE_ID_SIZE, titleBytes, 0, TITLE_SIZE);
                
                String title = new String(titleBytes).trim();
                String movieId = new String(movieIdBytes).trim();
                
                // Check if the movieId or title is within the range
                if (isMovieIdRange) {
                    if (movieId.compareTo(lowerBound) >= 0 && movieId.compareTo(upperBound) <= 0) {
                        results.add(new Row(movieIdBytes, titleBytes));
                    }
                } else {
                    if (title.compareTo(lowerBound) >= 0 && title.compareTo(upperBound) <= 0) {
                        results.add(new Row(movieIdBytes, titleBytes));
                    }
                }
            }
            
            bufferManager.unpinPage(pageId, dbFile);
        }
        
        return results;
    }

    private static List<Row> indexScanRange(BTree<String, Rid> index, BufferManager bufferManager, 
                                           String dbFile, String lowerBound, String upperBound) throws Exception {
        
        List<Row> results = new ArrayList<>();
        
        // Get iterator for range search
        Iterator<Rid> ridIterator = index.rangeSearch(lowerBound, upperBound);
        
        // Fetch records for each RID
        while (ridIterator.hasNext()) {
            Rid rid = ridIterator.next();
            
            Page page = bufferManager.getPage(rid.getPageId(), dbFile);
            byte[] pageData = page.getData();
            
            int rowOffset = PAGE_HEADER_SIZE + (rid.getSlotId() * ROW_SIZE);
            
            byte[] movieIdBytes = new byte[MOVIE_ID_SIZE];
            System.arraycopy(pageData, rowOffset, movieIdBytes, 0, MOVIE_ID_SIZE);
            
            byte[] titleBytes = new byte[TITLE_SIZE];
            System.arraycopy(pageData, rowOffset + MOVIE_ID_SIZE, titleBytes, 0, TITLE_SIZE);
            
            results.add(new Row(movieIdBytes, titleBytes));
            
            bufferManager.unpinPage(rid.getPageId(), dbFile);
        }
        
        return results;
    }

    private static int getTotalRecordCount(BufferManager bufferManager, String dbFile) throws Exception {
        // To calculate actual selectivity

        int totalRecords = 0;
        
        FileHandle dataFile = new FileHandle(dbFile);
        int totalPages = (int) (dataFile.getFile().length() / PAGE_SIZE);
        
        for (int pageId = 0; pageId < totalPages; pageId++) {
            Page page = bufferManager.getPage(pageId, dbFile);
            byte[] pageData = page.getData();
            
            int rowCount = ByteBuffer.wrap(pageData, 0, 4).getInt();
            totalRecords += rowCount;
            
            bufferManager.unpinPage(pageId, dbFile);
        }
        
        return totalRecords;
    }

    public static void main(String[] args) {
        performanceTest1(); // performance test 1: Direct scan vs index scan on title, also with pinned first level
        performanceTest2(); // performance test 2: Direct scan vs index scan on movieId, also with pinned first level
    }
}

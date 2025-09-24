package com.ExecutorTest;

import com.buffermanager.BufferManagerImpl;
import com.Executor.RunQueryIndex;
import com.Executor.psql;
import com.Executor.psql.psqlExec;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.data.xy.XYSeries;
import org.jfree.data.xy.XYSeriesCollection;

import javax.swing.*;
import java.io.FileWriter;
import java.io.PrintWriter;

public class ExecutorIndexPerformanceTest {

    public static void main(String[] args) {
        String[][] queries = {
            {"A", "B", "400"},
            {"A", "D", "400"},
            {"A", "E", "400"},
            {"A", "F", "400"},
            {"A", "G", "400"},
            {"A", "I", "400"},
            {"A", "J", "400"},
            {"A", "K", "400"},
            {"A", "L", "400"},
            {"A", "N", "400"},
            {"A", "O", "400"},
            {"A", "Q", "400"},
            {"A", "H", "400"},
            {"A", "M", "400"},
            {"A", "T", "400"},
            {"A", "W", "400"},
            {"A", "X", "400"},
            {"A", "P", "400"},
            {"A", "R", "400"},
            {"A", "U", "400"},
        };

        XYSeries measuredSeries = new XYSeries("Measured I/O");
        XYSeries estimatedSeries = new XYSeries("Estimated I/O");

        String outputCsv = "output/io_comparison_index.csv";

        try (PrintWriter writer = new PrintWriter(new FileWriter(outputCsv))) {
            writer.println("selectivity,measuredIO,estimatedIO");

            for (String[] query : queries) {
                String startRange = query[0];
                String endRange = query[1];
                int bufferSize = Integer.parseInt(query[2]);

                // Prepare buffer manager
                RunQueryIndex.bufferManager = new BufferManagerImpl(bufferSize);
                RunQueryIndex.bufferManager.clearBufferManager();

                // Run query
                RunQueryIndex.main(new String[]{startRange, endRange, String.valueOf(bufferSize)});

                int measuredIO = RunQueryIndex.bufferManager.getIOCount();
                double selectivity = (double) psqlExec.countMoviesInRange(startRange, endRange) /
                                     psqlExec.countMoviesInRange("A", "Z");

                double estimatedIO = estimateIO(selectivity, bufferSize);

                // Save to chart series
                measuredSeries.add(selectivity, measuredIO);
                estimatedSeries.add(selectivity, estimatedIO);

                // Save to CSV
                writer.printf("%.4f,%d,%.2f%n", selectivity, measuredIO, estimatedIO);

                System.out.printf("Index Query [%s - %s]: selectivity=%.4f, measuredIO=%d, estimatedIO=%.2f%n",
                        startRange, endRange, selectivity, measuredIO, estimatedIO);
            }

            plotIOComparisonChart(measuredSeries, estimatedSeries);

            System.out.println("Results saved to: " + outputCsv);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static double estimateIO(double movieSel, int bufferSize) {
        int TOTAL_MOVIE_ROWS = 34400;
        int PAGES_MOVIES = 361, PAGES_WORKEDON = 962, PAGES_PEOPLE = 14286;
        double SEL_WORKEDON = 0.1116;
        int MAX_LEAF_KEYS = 97, MAX_NON_LEAF_KEYS = 107;

        int leafPages = (int) Math.ceil((double) TOTAL_MOVIE_ROWS / MAX_LEAF_KEYS);
        int nonLeafPages = (int) Math.ceil((double) leafPages / MAX_NON_LEAF_KEYS);
        int rootPages = 1;
        int totalIndexPages = leafPages + nonLeafPages + rootPages;

        double indexCost = 2 + (movieSel * leafPages);
        double ridFetches = Math.min(TOTAL_MOVIE_ROWS * movieSel, PAGES_MOVIES);

        double workedSelRows = 100000 * SEL_WORKEDON;
        double pagesWorkedSel = Math.ceil(workedSelRows / 104);
        double matWorkedOn = pagesWorkedSel + Math.ceil((TOTAL_MOVIE_ROWS * movieSel / 104) / ((bufferSize - 2) / 2)) * pagesWorkedSel;

        double join1OutputPages = Math.ceil((TOTAL_MOVIE_ROWS * movieSel) / 52);
        double join2Cost = Math.ceil(join1OutputPages / ((bufferSize - 2) / 2)) * PAGES_PEOPLE;

        return indexCost + ridFetches + PAGES_WORKEDON + matWorkedOn + join2Cost;
    }

    public static void plotIOComparisonChart(XYSeries measured, XYSeries estimated) {
        XYSeriesCollection dataset = new XYSeriesCollection();
        dataset.addSeries(measured);
        dataset.addSeries(estimated);

        JFreeChart chart = ChartFactory.createXYLineChart(
                "Selectivity vs I/O (Index Scan)",
                "Selectivity",
                "I/O Cost",
                dataset,
                PlotOrientation.VERTICAL,
                true, true, false
        );

        JFrame frame = new JFrame("I/O Comparison (Index)");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.add(new ChartPanel(chart));
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }
}

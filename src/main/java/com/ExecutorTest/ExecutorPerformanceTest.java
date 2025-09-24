package com.ExecutorTest;

import com.buffermanager.BufferManagerImpl;
import com.buffermanager.RowFactory;
import com.Executor.BNLJoin;
import com.Executor.MaterializeProjectionOperator;
import com.Executor.Operator;
import com.Executor.ProjectOperator;
import com.Executor.ScanOperator;
import com.Executor.SelectOperator;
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
import java.util.List;

public class ExecutorPerformanceTest {

    public static final String dataFolder = "data_files";
    public static final String movieDBfile = dataFolder + "/movies.db";
    public static final String workedOnDbFile = dataFolder + "/workedon.db";
    public static final String peopleDbFile = dataFolder + "/people.db";

    public static void main(String[] args) {
        String[][] queries = {
            {"A", "B", "200"}, {"A", "D", "200"}, {"A", "E", "200"}, {"A", "F", "200"}, {"A", "G", "200"},
            {"A", "I", "200"}, {"A", "J", "200"}, {"A", "K", "200"}, {"A", "L", "200"}, {"A", "N", "200"},
            {"A", "O", "200"}, {"A", "Q", "200"}, {"A", "H", "200"}, {"A", "M", "200"}, {"A", "T", "200"},
            {"A", "W", "200"}, {"A", "X", "200"}, {"A", "Y", "200"}, {"A", "P", "200"}, {"A", "R", "200"},
            {"A", "U", "200"}, {"A", "Z", "200"}
        };

        XYSeries measuredSeries = new XYSeries("Measured I/O");
        XYSeries estimatedSeries = new XYSeries("Estimated I/O");

        String outputCsv = "output/io_comparison.csv";

        try (PrintWriter writer = new PrintWriter(new FileWriter(outputCsv))) {
            writer.println("selectivity,measuredIO,estimatedIO");

            for (String[] query : queries) {
                String startRange = query[0];
                String endRange = query[1];
                int bufferSize = Integer.parseInt(query[2]);

                BufferManagerImpl bufferManager = new BufferManagerImpl(bufferSize);
                bufferManager.clearBufferManager();

                int postgresResultCount = psqlExec.psqlExe(startRange, endRange);

                Operator moviesScan = new ScanOperator(bufferManager, movieDBfile);
                Operator moviesSelect = new SelectOperator(moviesScan, row -> {
                    String title = new String(row.getColumnBytesByIndex(1)).trim();
                    return title.compareTo(startRange) >= 0 && title.compareTo(endRange) <= 0;
                });

                Operator workedOnScan = new ScanOperator(bufferManager, workedOnDbFile);
                Operator workedOnSelect = new SelectOperator(workedOnScan, row ->
                        "director".equals(new String(row.getColumnBytesByIndex(2)).trim()));

                Operator workedOnProject = new MaterializeProjectionOperator(
                    new ProjectOperator(workedOnSelect, List.of(0, 1)),
                    List.of(0, 1), bufferManager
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
                double selectivity = (double) psqlExec.countMoviesInRange(startRange, endRange) /
                                     psqlExec.countMoviesInRange("A", "Z");
                double estimatedIO = estimateIO(selectivity, bufferSize);

                System.out.printf("Query [%s - %s]: selectivity=%.3f, measuredIO=%d, estimatedIO=%.2f%n",
                        startRange, endRange, selectivity, measuredIO, estimatedIO);

                // Store to CSV
                writer.printf("%.4f,%d,%.2f%n", selectivity, measuredIO, estimatedIO);

                // Store in-memory for plotting
                measuredSeries.add(selectivity, measuredIO);
                estimatedSeries.add(selectivity, estimatedIO);
            }

            // Plot the graph using in-memory series
            plotIOComparisonChart(measuredSeries, estimatedSeries);
            System.out.println("Results written to " + outputCsv);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void plotIOComparisonChart(XYSeries measured, XYSeries estimated) {
        XYSeriesCollection dataset = new XYSeriesCollection();
        dataset.addSeries(measured);
        dataset.addSeries(estimated);

        JFreeChart chart = ChartFactory.createXYLineChart(
                "Selectivity vs I/O Cost",
                "Selectivity",
                "I/O Count",
                dataset,
                PlotOrientation.VERTICAL,
                true,
                true,
                false
        );

        JFrame frame = new JFrame("I/O Cost Comparison");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.add(new ChartPanel(chart));
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private static int getTotalMoviesCount() {
        return psqlExec.psqlExe("A", "Z");
    }

    private static double estimateIO(double movieSel, int bufferSize) {
        int PAGES_MOVIES = 361, PAGES_WORKEDON = 962, PAGES_PEOPLE = 12882;
        double SEL_WORKEDON = 0.1116;
        int Bprime = (bufferSize - 2) / 2;

        int moviesRowsPerPage = (4096 - 4) / 39;  // 104
        int workedProjRowsPerPage = (4096 - 4) / 39;
        int join1RowsPerPage = (4096 - 28) / 78;  // 52

        double moviesSelRows = 20000 * movieSel;
        double pagesMoviesSel = Math.ceil(moviesSelRows / moviesRowsPerPage);
        double workedSelRows = 200000 * SEL_WORKEDON;
        double pagesWorkedSel = Math.ceil(workedSelRows / workedProjRowsPerPage);

        double join1OutputRows = moviesSelRows;  // assume 1 director/movie
        double join1OutputPages = Math.ceil(join1OutputRows / join1RowsPerPage);
        double outerBlocksJoin1 = Math.ceil(pagesMoviesSel / Bprime);
        double join1Cost = outerBlocksJoin1 * pagesWorkedSel;

        double outerBlocksJoin2 = Math.ceil(join1OutputPages / Bprime);
        double join2Cost = outerBlocksJoin2 * PAGES_PEOPLE;

        double scanCost = PAGES_MOVIES + PAGES_WORKEDON;
        double matWorkedOn = pagesWorkedSel + outerBlocksJoin1 * pagesWorkedSel;

        return scanCost + matWorkedOn + join1Cost + join2Cost;
    }
}

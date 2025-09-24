package com.buffermanager;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

public class Utilities {
    public static final String MOVIES_FILE_PATH = "data/title.basics_large.tsv";
    public static final String WORKED_ON_FILE_PATH = "data/title.principals_medium_100000.tsv";
    public static final String PEOPLE_FILE_PATH = "data/name.basics_medium_500000_copy.tsv";

    public static void loadAllDatasets(BufferManager bm, String outputPrefix) {
        loadMoviesDataset(bm, MOVIES_FILE_PATH, outputPrefix + "/movies.db");
        loadWorkedOnDataset(bm, WORKED_ON_FILE_PATH, outputPrefix + "/workedon.db");
        loadPeopleDataset(bm, PEOPLE_FILE_PATH, outputPrefix + "/people.db");

      //  verifyLoad(bm, outputPrefix + "/movies.db", RowFactory.getMovieRowFactory(), "Movies");
       // verifyLoad(bm, outputPrefix + "/workedon.db", RowFactory.getWorkedOnRowFactory(), "WorkedOn");
      //  verifyLoad(bm, outputPrefix + "/people.db", RowFactory.getPeopleRowFactory(), "People");

     //   verifyPeople(bm, outputPrefix + "/people.db");
    }

    public static void verifyPeople(BufferManager bm, String filepath) {
        System.out.println("\n--- Sample rows from People ---");
        try {
            Page page = bm.getPage(0, filepath);
            if (page == null) {
                System.out.println("No data found in People table.");
                return;
            }

            int rowCount = ((PageImpl) page).getRowCount();
            RowFactoryPeople factory = new RowFactoryPeople();

            for (int i = 0; i < Math.min(5, rowCount); i++) {
                CommonRow row = page.getRow(i, factory);
                if (row != null) {
                    String personId = new String(row.getColumnBytesByIndex(0)).trim();
                    String name = new String(row.getColumnBytesByIndex(1)).trim();
                    System.out.println("PersonId: " + personId + ", Name: " + name);
                }
            }

            bm.unpinPage(0, filepath);
        } catch (Exception e) {
            System.err.println("Error verifying People table: " + e.getMessage());
        }
    }

    public static void verifyLoad(BufferManager bm, String filepath, RowFactory rowFactory, String tableName) {
        System.out.println("\n--- Sample rows from " + tableName + " ---");
        try {
            Page page = bm.getPage(0, filepath);
            if (page == null) {
                System.out.println("No data found in " + tableName);
                return;
            }

            int rowCount = ((PageImpl) page).getRowCount();
            for (int i = 0; i < Math.min(5, rowCount); i++) {
                CommonRow row = page.getRow(i, rowFactory);
                if (row != null) {
                    StringBuilder sb = new StringBuilder();
                    for (byte[] column : row.getColumns()) {
                        sb.append(new String(column)).append("\t");
                    }
                    System.out.println(sb.toString().trim());
                } else {
                    System.out.println("Row " + i + " is null.");
                }
            }

            bm.unpinPage(0, filepath);
        } catch (Exception e) {
            System.err.println("Error verifying load for " + tableName + ": " + e.getMessage());
        }
    }

    public static void loadMoviesDataset(BufferManager bm, String datasetPath, String filepath) {
        int currentPageAccesses = bm.numberOfPageAccesses;
        int currentCreatedPages = bm.numberOfCreatedPages;
        int rowCount = loadTable(bm, datasetPath, filepath, filepath.replace(".db", ".csv"), filepath.replace(".db", ".rejected.csv"), (parts) -> {
            String movieId = parts[0];
            String title = parts[2];

            if (containsInvalidCharacters(movieId) || containsInvalidCharacters(title)) return null;

            movieId = movieId.length() < 9 ? String.format("%-9s", movieId) : movieId.substring(0, Math.min(movieId.length(), 9));
            title = title.length() < 30 ? String.format("%-30s", title) : title.substring(0, 30);

            return new MovieRow(movieId.getBytes(), title.getBytes());
        });
        System.out.println("Loaded Movies dataset successfully! Row: " + rowCount + ", Page Accesses: " + (bm.numberOfPageAccesses - currentPageAccesses) + ", Created Pages: " + (bm.numberOfCreatedPages - currentCreatedPages));
    }

    public static void loadWorkedOnDataset(BufferManager bm, String datasetPath, String filepath) {
        int currentPageAccesses = bm.numberOfPageAccesses;
        int currentCreatedPages = bm.numberOfCreatedPages;
        int rowCount = loadTable(bm, datasetPath, filepath, filepath.replace(".db", ".csv"), filepath.replace(".db", ".rejected.csv"), (parts) -> {
            String movieId = parts[0];
            String personId = parts[2];
            String category = parts[3];

            if (containsInvalidCharacters(movieId) || containsInvalidCharacters(personId) || containsInvalidCharacters(category)) return null;

            movieId = movieId.length() < 9 ? String.format("%-9s", movieId) : movieId.substring(0, 9);
            personId = personId.length() < 10 ? String.format("%-10s", personId) : personId.substring(0, 10);
            category = category.length() < 20 ? String.format("%-20s", category) : category.substring(0, 20);

            return new WorkedOnRow(movieId.getBytes(), personId.getBytes(), category.getBytes());
        });
        System.out.println("Loaded WorkedOn dataset successfully! Rows: " + rowCount + ", Page Accesses: " + (bm.numberOfPageAccesses - currentPageAccesses) + ", Created Pages: " + (bm.numberOfCreatedPages - currentCreatedPages));
    }

    public static void loadPeopleDataset(BufferManager bm, String datasetPath, String filepath) {
        int currentPageAccesses = bm.numberOfPageAccesses;
        int currentCreatedPages = bm.numberOfCreatedPages;
        int rowCount = loadTable(bm, datasetPath, filepath, filepath.replace(".db", ".csv"), filepath.replace(".db", ".rejected.csv"), (parts) -> {
            String personId = parts[0];
            String name = parts[1];

            if (containsInvalidCharacters(personId) || containsInvalidCharacters(name)) return null;

            personId = personId.length() < 10 ? String.format("%-10s", personId) : personId.substring(0, 10);
            name = name.length() < 105 ? String.format("%-105s", name) : name.substring(0, 105);

            return new PeopleRow(personId.getBytes(), name.getBytes());
        });
        System.out.println("Loaded People dataset successfully! Rows: " + rowCount + ", Page Accesses: " + (bm.numberOfPageAccesses - currentPageAccesses) + ", Created Pages: " + (bm.numberOfCreatedPages - currentCreatedPages));
    }

    private static int loadTable(BufferManager bm, String datasetPath, String dbFilepath, String csvFilePath, String rejectedFilePath, RowCreator creator) {
        int rowCount = 0;
        try (
            BufferedReader reader = new BufferedReader(new FileReader(datasetPath));
            BufferedWriter csvWriter = new BufferedWriter(new FileWriter(csvFilePath));
            BufferedWriter rejectedWriter = new BufferedWriter(new FileWriter(rejectedFilePath))
        ) {
            String line;
            Page appendPage = bm.getAppendPage(dbFilepath);
            boolean isHeader = true;

            while ((line = reader.readLine()) != null) {
                if (isHeader) {
                    isHeader = false;
                    continue;
                }

                String[] parts = line.split("\t");
                if (parts.length < 2) continue;

                CommonRow row = creator.create(parts);

                if (row == null) {
                    rejectedWriter.write(String.join(",", parts).replaceAll(",", " ") + "\n");
                    continue;
                }

                if (appendPage != null && appendPage.isFull(row)) {
                    bm.unpinPage(appendPage.getPid(), dbFilepath);
                    appendPage = null;
                }

                if (appendPage == null) {
                    appendPage = bm.createPage(dbFilepath);
                }

                appendPage.insertRow(row);
                rowCount++;

                writeToCSV(csvWriter, row);
            }

            if (appendPage != null) {
                bm.unpinPage(appendPage.getPid(), dbFilepath);
            }

        } catch (IOException e) {
            throw new RuntimeException("Failed to load dataset: " + e.getMessage());
        }
        return rowCount;
    }

    private static void writeToCSV(BufferedWriter csvWriter, CommonRow row) throws IOException {
        StringBuilder sb = new StringBuilder();
        for (byte[] column : row.getColumns()) {
            sb.append(new String(column).trim().replaceAll(",", " ")).append(",");
        }
        if (sb.length() > 0) sb.setLength(sb.length() - 1); // remove trailing comma
        csvWriter.write(sb.toString());
        csvWriter.newLine();
    }

    private static boolean containsInvalidCharacters(String input) {
        if (input == null) return true;
        return !input.matches("[a-zA-Z0-9 .,;:\"()\\_/]*");
    }

    @FunctionalInterface
    private interface RowCreator {
        CommonRow create(String[] parts);
    }

    public static void main(String[] args) {
        int bufferSize = args.length > 0 ? Integer.parseInt(args[0]) : 10;
        String outputPrefix = "data_files";

        try {
            BufferManager bm = new BufferManagerImpl(bufferSize);
            loadAllDatasets(bm, outputPrefix);
            // loadMoviesDataset(bm, MOVIES_FILE_PATH, outputPrefix+"/movies.db");
            System.out.println("All datasets loaded successfully!");
        } catch (Exception e) {
            System.err.println("Error loading datasets: " + e.getMessage());
            e.printStackTrace();
        }
    }
}

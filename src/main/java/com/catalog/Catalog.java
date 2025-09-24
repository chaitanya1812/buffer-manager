package com.catalog;

import java.util.*;

public class Catalog {
    public static Catalog instance = new Catalog();
    public Map<String, Table> tables = new HashMap<>();

    // Private constructor for singleton
    private Catalog() {
        initializeHardcodedCatalog();
    }

    public static Catalog getInstance() {
        return instance;
    }

    private void initializeHardcodedCatalog() {
        String moviesTable = "movies";
        String movidId = "movieId";
        String title = "title";

        // Create Movies table
        Table movies = new Table(moviesTable, "data/title.basics_small.tsv", "");

        
        // Add columns
        movies.addColumn(new Column(movidId, String.class, 9));
        movies.addColumn(new Column(title, String.class, 30));
        
        // Add indexes
        movies.addIndex(new Index( movidId, ""));
        movies.addIndex(new Index( title, ""));
        
        // Register table
        tables.put(moviesTable, movies);
    }

    // Table metadata class
    public static class Table {
        private String name;
        private String dataSetFilePath;
        private String outputDataFilePath;
        private Map<String, Column> columns = new LinkedHashMap<>(); // Preserve insertion order
        private Map<String, Index> indexes = new HashMap<>();

        public Table(String name, String dataSetFilePath, String outputDataFilePath) {
            this.name = name;
            this.dataSetFilePath = dataSetFilePath;
            this.outputDataFilePath = outputDataFilePath;
        }

        public void addColumn(Column column) {
            columns.put(column.name, column);
        }

        public void addIndex(Index index) {
            indexes.put(index.column, index);
        }

        // Getters
        public String getOutputDataFile() { return outputDataFilePath; }
        public Column getColumn(String name) { return columns.get(name); }
        public Collection<Column> getColumns() { return columns.values(); }
        public Index getIndex(String name) { return indexes.get(name); }
    }

    // Column metadata class
    public static class Column {
        public final String name;
        public final Class<?> type;
        public final int size; // Fixed size in bytes

        public Column(String name, Class<?> type, int size) {
            this.name = name;
            this.type = type;
            this.size = size;
        }
    }

    // Index metadata class
    public static class Index {
        public final String column;
        public final String indexFile;

        public Index(String column, String indexFile) {
            this.column = column;
            this.indexFile = indexFile;
        }
    }

    // Public API methods
    public Table getTable(String name) {
        return tables.get(name);
    }

    public Index getIndex(String tableName, String indexName) {
        Table table = tables.get(tableName);
        return table != null ? table.getIndex(indexName) : null;
    }

    public void addNewTable(Table table) {
        tables.put(table.name, table);
    }

    public int getColumnSize (String tableName, String colName){
        Table table = tables.get(tableName);
        return table != null ? table.getColumn(colName).size : null;
    }
}
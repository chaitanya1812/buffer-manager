package com.Executor;

import com.buffermanager.BufferManager;
import com.buffermanager.BufferManagerImpl;
import com.buffermanager.Utilities;
import com.BTree.create_title_index_test;

public class pre_process {

    private BufferManager bufferManager;
    private String outputPrefix;

    public pre_process(int bufferSize, String outputPrefix) {
        this.bufferManager = new BufferManagerImpl(bufferSize);
        this.outputPrefix = outputPrefix;
    }

    public void loadAllDatasets() {
        System.out.println("Loading datasets...");
        Utilities.loadAllDatasets(bufferManager, outputPrefix);
        bufferManager.force(); // Ensure all pages are flushed to disk
        System.out.println("Finished loading all datasets.");
    }

    public void buildMovieTitleIndex() {
        System.out.println("Building movieTitle index...");
        create_title_index_test.testBuildTitleIndex();
        System.out.println("Finished building movieTitle index.");
    }

    public BufferManager getBufferManager() {
        return this.bufferManager;
    }

    public String getOutputPrefix() {
        return this.outputPrefix;
    }

    public static void main(String[] args) {
        int bufferSize = args.length > 0 ? Integer.parseInt(args[0]) : 200;
        String outputPrefix = args.length > 1 ? args[1] : "data_files";

        try {
            pre_process preProcess = new pre_process(bufferSize, outputPrefix);
            preProcess.loadAllDatasets();

            // Call the method to build the B+ Tree index on movieId
            preProcess.buildMovieTitleIndex();

        } catch (Exception e) {
            System.err.println("Error during preprocessing: " + e.getMessage());
            e.printStackTrace();
        }
    }
}

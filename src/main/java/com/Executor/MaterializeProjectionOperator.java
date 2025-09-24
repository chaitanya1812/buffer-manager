package com.Executor;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import com.buffermanager.BufferManager;
import com.buffermanager.CommonRow;
import com.buffermanager.Page;

public class MaterializeProjectionOperator implements Operator {
    private final Operator child;
    private final List<Integer> columns;
    private final BufferManager bufferManager;
    private final String tempFile;
    private Iterator<CommonRow> iterator;

    public MaterializeProjectionOperator(Operator child, List<Integer> columns,
                                         BufferManager bufferManager) {
        this.child = child;
        this.columns = columns;
        this.bufferManager = bufferManager;
        this.tempFile = "3_join_temp.tbl"; // Special ID for materialized data
    }

    @Override
    public void open() {
        child.open();
        materialize();
    }

    private void materialize() {
        List<CommonRow> rows = new ArrayList<>();
        Page currentPage = bufferManager.createPage(tempFile);
        // currentPage.setDirty(false);
        
        CommonRow row;
        while ((row = child.next()) != null) {
            CommonRow projected = row.project(columns);
            
            if (currentPage.isFull(projected)) {
                bufferManager.unpinPage(currentPage.getPid(), tempFile);
                currentPage = bufferManager.createPage(tempFile);
                // currentPage.markDirty(false);
            }
            currentPage.insertRow(projected);
            rows.add(projected);
        }
        bufferManager.unpinPage(currentPage.getPid(), tempFile);
        iterator = rows.iterator();
    }

    @Override
    public CommonRow next() {
        return iterator.hasNext() ? iterator.next() : null;
    }

    @Override
    public void close() {
        child.close();
        bufferManager.clearBufferManager();
    }
}
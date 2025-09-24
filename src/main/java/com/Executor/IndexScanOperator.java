package com.Executor;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import com.BTree.BTree;
import com.BTree.Rid;
import com.buffermanager.BufferManager;
import com.buffermanager.CommonRow;
import com.buffermanager.Page;
import com.buffermanager.RowFactory;

public class IndexScanOperator implements Operator {
    private final BufferManager bufferManager;
    private final String tableFile;
    private final RowFactory rowFactory;
    private final BTree<String, Rid> index;
    private Iterator<Rid> ridIterator;
    private Iterator<CommonRow> rowIterator;

    public IndexScanOperator(BufferManager bufferManager, 
                           String tableFile, 
                           RowFactory rowFactory,
                           BTree<String, Rid> index,
                           String startKey, 
                           String endKey) {
        this.bufferManager = bufferManager;
        this.tableFile = tableFile;
        this.rowFactory = rowFactory;
        this.index = index;
        this.ridIterator = index.rangeSearch(startKey, endKey);
    }

    @Override
    public void open() {
        // Pre-fetch the first batch of RIDs
        fetchNextBatch();
    }

    private void fetchNextBatch() {
        List<CommonRow> rows = new ArrayList<>();
        while (ridIterator.hasNext() && rows.size() < 100) { // Batch size = 100
            Rid rid = ridIterator.next();
            Page page = bufferManager.getPage(rid.getPageId(), tableFile);
            CommonRow row = page.getRow(rid.getSlotId(), rowFactory);
            bufferManager.unpinPage(rid.getPageId(), tableFile);
            rows.add(row);
        }
        rowIterator = rows.iterator();
    }

    @Override
    public CommonRow next() {
        if (rowIterator == null || !rowIterator.hasNext()) {
            if (!ridIterator.hasNext()) return null;
            fetchNextBatch();
        }
        return rowIterator.next();
    }

    @Override
    public void close() {
        ridIterator = null;
        rowIterator = null;
    }
}
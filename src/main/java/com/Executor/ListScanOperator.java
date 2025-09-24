package com.Executor;

import java.util.Iterator;
import java.util.List;

import com.buffermanager.CommonRow;

public class ListScanOperator implements Operator {
    private final List<CommonRow> rows;
    private Iterator<CommonRow> iterator;

    public ListScanOperator(List<CommonRow> rows) {
        this.rows = rows;
    }

    @Override
    public void open() {
        iterator = rows.iterator();
    }

    @Override
    public CommonRow next() {
        return iterator.hasNext() ? iterator.next() : null;
    }

    @Override
    public void close() {
        // Nothing to close
    }
}

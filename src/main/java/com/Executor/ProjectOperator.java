package com.Executor;

import java.util.List;
import com.buffermanager.CommonRow;

public class ProjectOperator implements Operator {
    private final Operator child;
    private final List<Integer> columnIndices;

    public ProjectOperator(Operator child, List<Integer> columnIndices) {
        this.child = child;
        this.columnIndices = columnIndices;
    }

    @Override
    public void open() {
        child.open();
    }

    @Override
    public CommonRow next() {
        CommonRow row = child.next();
        if (row == null) {
            return null;
        }
        return row.project(columnIndices);
    }

    @Override
    public void close() {
        child.close();
    }
}

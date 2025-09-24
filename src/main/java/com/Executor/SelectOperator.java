package com.Executor;
import java.util.function.Predicate;

import com.buffermanager.CommonRow;

public class SelectOperator implements Operator {
    private final Operator child;
    private final Predicate<CommonRow> predicate;

    public SelectOperator(Operator child, Predicate<CommonRow> predicate) {
        this.child = child;
        this.predicate = predicate;
    }

    @Override
    public void open() {
        child.open();
    }

    @Override
    public CommonRow next() {
        CommonRow row;
        while ((row = child.next()) != null) {
            if (predicate.test(row)) {
                return row;
            }
        }
        return null; // No more rows satisfying predicate
    }

    @Override
    public void close() {
        child.close();
    }
}

package com.Executor;
import com.buffermanager.CommonRow;


public interface Operator {
    void open();
    CommonRow next();
    void close();
}

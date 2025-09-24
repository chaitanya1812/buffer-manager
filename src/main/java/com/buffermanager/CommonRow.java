package com.buffermanager;

import java.util.List;

public interface CommonRow {
    byte[] getBytes();

    byte[] insertRow(int rowCount, byte[] data);

    boolean isFull(int rowCount);

    CommonRow project(List<Integer> columnIndices);

    byte[] getColumnBytesByIndex(int idx);

    int getNumColumns();

    CommonRow concat(CommonRow other);

    List<byte[]> getColumns();
}

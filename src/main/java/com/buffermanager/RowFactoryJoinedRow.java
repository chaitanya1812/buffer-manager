package com.buffermanager;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

public class RowFactoryJoinedRow implements RowFactory {

    @Override
    public CommonRow createFromData(byte[] data, int rowId) {
        // Parse header
        int numRows = ByteBuffer.wrap(data, 0, 4).getInt();
        int numCols = ByteBuffer.wrap(data, 4, 4).getInt();

        // Get column lengths
        int[] colLens = new int[numCols];
        int headerSize = 8 + numCols * 4;
        for (int i = 0; i < numCols; i++) {
            colLens[i] = ByteBuffer.wrap(data, 8 + i * 4, 4).getInt();
        }

        // Calculate row size
        int rowSize = 0;
        for (int len : colLens) rowSize += len;

        // Calculate offset for the requested row
        // Rows start after header
        int rowIndex = rowId ; 

        if (rowIndex < 0 || rowIndex >= numRows) {
            throw new IllegalArgumentException("Invalid rowId: " + rowId);
        }
        int rowOffset = headerSize + rowIndex * rowSize;

        // Extract each column's bytes for this row
        List<byte[]> columns = new ArrayList<>();
        int colOffset = rowOffset;
        for (int len : colLens) {
            byte[] colData = new byte[len];
            System.arraycopy(data, colOffset, colData, 0, len);
            columns.add(colData);
            colOffset += len;
        }

        return new JoinedRow(columns);
    }
}
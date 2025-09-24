package com.buffermanager;


import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

public class JoinedRow implements CommonRow {
    private List<byte[]> columns;
    private int rowSize;
    private List<Integer> colsLens; // columns length
    private int totalColsLength;
    private int headerSize;
    int PAGE_SIZE = 4096;

    public JoinedRow(List<byte[]> columns) {
        this.columns = columns;
        int rowSize = 0;

        this.colsLens = new ArrayList<>();
        this.totalColsLength = 0;
        for (byte[] col : columns) {
            rowSize += col.length;
            this.colsLens.add(col.length);
            this.totalColsLength += col.length;
        }
        this.headerSize = 8 + (this.columns.size() * 4);
        this.rowSize = rowSize;
    }

    @Override
    public byte[] getBytes() {
        // concatenate all bytes into a single byte[] if needed
        return null; 
    }

    @Override
    public byte[] insertRow(int rowCount, byte[] data) {

        if (rowCount == 0) {
            byte[] colCountBytes = ByteBuffer.allocate(4).putInt(this.columns.size()).array();
            System.arraycopy(colCountBytes, 0, data, 4,4);
            int offset = 8;
            for (int colLen : this.colsLens) {
                byte[] colLenBytes = ByteBuffer.allocate(4).putInt(colLen).array();
                System.arraycopy(colLenBytes, 0, data, offset, 4);
                offset += 4;
            } 

        }

        // Serialize the row and store it in the page
        int offset = rowCount * (this.rowSize); // ignore previous rows
        offset += this.headerSize; // ignore first few bytes to store the header


        for (byte[] col : columns) {
            System.arraycopy(col, 0, data, offset, col.length);
            offset += col.length;
        } 

        byte[] rowCountBytes = ByteBuffer.allocate(4).putInt((rowCount+1)).array();
        System.arraycopy(rowCountBytes, 0, data, 0, 4);
        return data;
    }

    @Override
    public boolean isFull(int rowCount) {
        int count = (PAGE_SIZE-this.headerSize)/(this.rowSize); // 4 bytes to store the row count
        return rowCount >= count; // count: max # rows per page
    }

    @Override
    public CommonRow project(List<Integer> columnIndices) {
        List<byte[]> projected = new ArrayList<>();
        for (Integer idx : columnIndices) {
            projected.add(columns.get(idx));
        }
        return new JoinedRow(projected);
    }

    @Override
    public byte[] getColumnBytesByIndex(int idx) {
        return columns.get(idx);
    }

    @Override
    public CommonRow concat(CommonRow other) {
        List<byte[]> combined = new ArrayList<>(this.columns);
        for (int i = 0; i < other.getNumColumns(); i++) {
            combined.add(other.getColumnBytesByIndex(i));
        }
        return new JoinedRow(combined);
    }

    @Override
    public int getNumColumns() {
        return columns.size();
    }

    @Override
    public List<byte[]> getColumns() {
        return columns;
    }

}



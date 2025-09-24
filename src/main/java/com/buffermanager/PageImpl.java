package com.buffermanager;
import java.nio.ByteBuffer;
public class PageImpl implements Page { // Must implement Page
    public static final int DEFAULT_PAGE_SIZE = 4096; //256;
    private int pageId;
    private byte[] data; // Serialized page data (4 KB)
    private int rowCount;
    private boolean dirty; // Indicates if the page is dirty
    private int pinCount;  // Tracks the number of pins on the page
    private String filePath;

    public PageImpl(int pageId, String filePath) {
        this.pageId = pageId;
        // this.data = new byte[4096]; // 4 KB page size
        this.data = new byte[DEFAULT_PAGE_SIZE]; // 4 KB page size
        this.rowCount = 0;
        this.dirty = false;
        this.pinCount = 0; // Pages are pinned when created or fetched
        this.filePath = filePath;
    }

    @Override
    public CommonRow getRow(int rowId,  RowFactory rf) {
        return rf.createFromData(data, rowId);
    }

    @Override
    public int insertRow(CommonRow row) {
        if (isFull(row)) {
            throw new RuntimeException("Insert Row Failed: Page is full. Try inserting in a new page");
        }

        this.data = row.insertRow(rowCount, data);
        this.rowCount += 1;
        this.dirty = true;
        return this.rowCount - 1; // Return the row ID
    }


    @Override
    public boolean isFull(CommonRow cr) {
        return cr.isFull(this.rowCount);
    }

    @Override
    public int getPid() { 
        return pageId;
    }

    // Getters and setters for internal use
    @Override
    public byte[] getData() {
        return data;
    }

    @Override
    public void setData(byte[] data) {
        this.data = data;
    }

    public String getFilePath() {
        return filePath;
    }

    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    public boolean isDirty() {
        return dirty;
    }

    public void setDirty(boolean dirty) {
        this.dirty = dirty;
    }

    public int getPinCount() {
        return pinCount;
    }

    public void incrementPinCount() {
        pinCount++;
    }

    public void decrementPinCount() {
        pinCount--;
        if (pinCount < 0){ pinCount = 0;}
    }

    public int getRowCount() {
        if (data != null && data.length >=4){
            this.rowCount = ByteBuffer.wrap(data, 0, 4).getInt();
        }
        return this.rowCount;
    }
    
    public void setRowCount(int rowCount) {
        this.rowCount = rowCount;
    }

    public void updateDataWithHeaders() {
        if (filePath.endsWith(".idx") == true) {
            return;
        }
        // Store the rowCount in the first 4 bytes of the data array
        byte[] rowCountBytes = ByteBuffer.allocate(4).putInt(getRowCount()).array();
        System.arraycopy(rowCountBytes, 0, this.getData(), 0, 4);
    }
}
package com.buffermanager;

public interface Page {
    CommonRow getRow(int rowId, RowFactory rf); // Method signature
    int insertRow(CommonRow row);
    boolean isFull(CommonRow row);
    int getPid(); 
    byte[] getData();
    void setData(byte[] data);
}

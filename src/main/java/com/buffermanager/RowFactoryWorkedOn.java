package com.buffermanager;

public class RowFactoryWorkedOn implements RowFactory {

    public CommonRow createFromData(byte[] data, int rowId) {

        int offset = rowId * 39; // Each row is 39 bytes (9 + 30)
        offset += 4; // ignore first 4 to store the rowCount
        if (offset + 39 > data.length) {
            throw new RuntimeException("Invalid row ID: " + rowId);
        }

        // Extract movieId ,personId and Category from the serialized data
        byte[] movieId = new byte[9];
        byte[] personId = new byte[10];
        byte[] category = new byte[20];
        System.arraycopy(data, offset, movieId, 0, 9);
        System.arraycopy(data, offset + 9, personId, 0, 10);
        System.arraycopy(data, offset + 19, category, 0, 20);

        String movieIdStr = new String(movieId).trim();
        String personIdStr = new String(personId).trim();
        String categoryStr = new String(category).trim();

        // Ensure that we do not return empty rows
        if (movieIdStr.isEmpty() && personIdStr.isEmpty() && categoryStr.isEmpty()) {
        // throw new RuntimeException("Empty row found at row ID: " + rowId);
            return null;
         }

        return new WorkedOnRow(movieId, personId, category);

    }
}

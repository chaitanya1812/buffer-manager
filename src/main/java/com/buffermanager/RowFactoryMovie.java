package com.buffermanager;


public class RowFactoryMovie implements RowFactory {
    @Override
    public CommonRow createFromData(byte[] data, int rowId) {

        int offset = rowId * 39; // Each row is 39 bytes (9 + 30)
        offset += 4; // ignore first 4 to store the rowCount
        if (offset + 39 > data.length) {
            throw new RuntimeException("Invalid row ID: " + rowId);
        }

        // Extract movieId and title from the serialized data
        byte[] movieId = new byte[9];
        byte[] title = new byte[30];
        System.arraycopy(data, offset, movieId, 0, 9);
        System.arraycopy(data, offset + 9, title, 0, 30);

        String movieIdStr = new String(movieId).trim();
        String titleStr = new String(title).trim();

        // Ensure that we do not return empty rows
        if (movieIdStr.isEmpty() && titleStr.isEmpty()) {
            // throw new RuntimeException("Empty row found at row ID: " + rowId);
            return null;
        }

        return new MovieRow(movieId, title);

    }
}



package com.buffermanager;

public class RowFactoryPeople implements RowFactory {

    @Override
    public CommonRow createFromData(byte[] data, int rowId) {
        int offset = rowId * 115; // Each row is 39 bytes (9 + 30)
        offset += 4; // ignore first 4 to store the rowCount
        if (offset + 115 > data.length) {
            throw new RuntimeException("Invalid row ID: " + rowId);
        }

        // Extract personId and name from the serialized data
        byte[] personId = new byte[10];
        byte[] name = new byte[105];
        System.arraycopy(data, offset, personId, 0, 10);
        System.arraycopy(data, offset + 10, name, 0, 105);

        String personIdStr = new String(personId).trim();
        String nameStr = new String(name).trim();

        // Ensure that we do not return empty rows
        if (personIdStr.isEmpty() && nameStr.isEmpty()) {
            // throw new RuntimeException("Empty row found at row ID: " + rowId);
            return null;
        }

        return new PeopleRow(personId, name);
    }
    
}

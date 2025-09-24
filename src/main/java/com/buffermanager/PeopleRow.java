package com.buffermanager;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class PeopleRow implements CommonRow {
    public static final int PERSON_ID_LENGTH = 10;
    public static final int NAME_LENGTH = 105;
    public static final int ROW_SIZE = PERSON_ID_LENGTH + NAME_LENGTH;
    public static final int PAGE_SIZE = 4096;
    
    private byte[] personId;
    private byte[] name;

    public PeopleRow(byte[] personId, byte[] name) {
        this.personId = personId;
        this.name = name;
    }

    @Override
    public byte[] getBytes() {
        byte[] result = new byte[ROW_SIZE];
        System.arraycopy(personId, 0, result, 0, PERSON_ID_LENGTH);
        System.arraycopy(name, 0, result, PERSON_ID_LENGTH, NAME_LENGTH);
        return result;
    }

    @Override
    public byte[] insertRow(int rowCount, byte[] data) {
        String personIdStr = new String(personId).trim();
        String nameStr = new String(name).trim();
        
        // Normalize personId
        if (personIdStr.length() > PERSON_ID_LENGTH) {
            throw new IllegalArgumentException("PersonId too long");
        } else if (personIdStr.length() < PERSON_ID_LENGTH) {
            personIdStr = String.format("%-" + PERSON_ID_LENGTH + "s", personIdStr);
        }
        
        // Normalize title
        if (nameStr.length() > NAME_LENGTH) {
            nameStr = nameStr.substring(0, NAME_LENGTH);
        } else if (nameStr.length() < NAME_LENGTH) {
            nameStr = String.format("%-" + NAME_LENGTH + "s", nameStr);
        }
        
        this.personId = personIdStr.getBytes(StandardCharsets.UTF_8);
        this.name = nameStr.getBytes(StandardCharsets.UTF_8);


        // Serialize the row and store it in the page
        int offset = rowCount * ROW_SIZE; // Each row is 115 bytes (10 + 105)
        offset += 4; // ignore first 4 to store the rowCount
        System.arraycopy(this.personId, 0, data, offset, 10);
        System.arraycopy(this.name, 0, data, offset + 10, 105);

        byte[] rowCountBytes = ByteBuffer.allocate(4).putInt((rowCount+1)).array();
        System.arraycopy(rowCountBytes, 0, data, 0, 4);
        return data;
    }

    @Override
    public boolean isFull(int rowCount) {
        int count = (PAGE_SIZE-4)/ROW_SIZE; // 4 bytes to store the row count
        return rowCount >= count; // count: max # rows per page
    }
 
    @Override
    public int getNumColumns() {
        return 2; // personId, name for people 
    }


    @Override
    public CommonRow project(List<Integer> columnIndices) {
        byte[] newPersonId = null;
        byte[] newName = null;

        for (Integer idx : columnIndices) {
            if (idx == 0) {
                newPersonId = this.personId;
            } else if (idx == 1) {
                newName = this.name;
            }
        }

        return new PeopleRow(
            newPersonId != null ? newPersonId : new byte[PERSON_ID_LENGTH],
            newName != null ? newName : new byte[NAME_LENGTH]
        );
        // return new joinedrow
    }

    @Override
    public byte[] getColumnBytesByIndex(int idx) {
        switch (idx) {
            case 0:
                return personId;
            case 1:
                return name;
            default:
                throw new IllegalArgumentException("Invalid column index: " + idx);
        }
    }

    @Override
    public CommonRow concat(CommonRow other) {
            List<byte[]> combinedColumns = new ArrayList<>();

            for (int i = 0; i < this.getNumColumns(); i++) {
                combinedColumns.add(this.getColumnBytesByIndex(i));
            }

            for (int i = 0; i < other.getNumColumns(); i++) {
                combinedColumns.add(other.getColumnBytesByIndex(i));
            }

            return new JoinedRow(combinedColumns);
    }

    @Override
    public List<byte[]> getColumns() {
        return new ArrayList<>(Arrays.asList(personId, name));
    }

    public String getPersonIdString(){
        return new String(personId, StandardCharsets.UTF_8);
    }

    public String getNameString(){
        return new String(name, StandardCharsets.UTF_8);
    }

}

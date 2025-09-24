package com.buffermanager;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class WorkedOnRow implements CommonRow {
    public static final int MOVIE_ID_LENGTH = 9;
    public static final int PERSON_ID_LENGTH = 10;
    public static final int CATEGORY_LENGTH = 20;
    public static final int ROW_SIZE = MOVIE_ID_LENGTH + PERSON_ID_LENGTH + CATEGORY_LENGTH;
    public static final int PAGE_SIZE = 4096;
    
    private byte[] movieId;
    private byte[] personId;
    private byte[] category;

    public WorkedOnRow(byte[] movieId, byte[] personId, byte[] category) {
        this.movieId = movieId;
        this.personId = personId;
        this.category = category;
    }

    @Override
    public byte[] getBytes() {
        byte[] result = new byte[ROW_SIZE];
        System.arraycopy(movieId, 0, result, 0, MOVIE_ID_LENGTH);
        System.arraycopy(personId, 0, result, MOVIE_ID_LENGTH, PERSON_ID_LENGTH);
        System.arraycopy(category, 0, result, MOVIE_ID_LENGTH + PERSON_ID_LENGTH, CATEGORY_LENGTH);
        return result;
    }

    @Override
    public byte[] insertRow(int rowCount, byte[] data) {
        String movieIdStr = new String(movieId).trim();
        String personIdStr = new String(personId).trim();
        String categoryStr = new String(category).trim();
        
        // Normalize movieId
        if (movieIdStr.length() > MOVIE_ID_LENGTH) {
            throw new IllegalArgumentException("Movie ID too long");
        } else if (movieIdStr.length() < MOVIE_ID_LENGTH) {
            movieIdStr = String.format("%-" + MOVIE_ID_LENGTH + "s", movieIdStr);
        }
        
        // Normalize personId
        if (personIdStr.length() > PERSON_ID_LENGTH) {
            throw new IllegalArgumentException("Person ID too long");
        } else if (personIdStr.length() < PERSON_ID_LENGTH) {
            personIdStr = String.format("%-" + PERSON_ID_LENGTH + "s", personIdStr);
        }

        // Normalize category
        if (categoryStr.length() > CATEGORY_LENGTH) {
            categoryStr = categoryStr.substring(0, CATEGORY_LENGTH);
        } else if (categoryStr.length() < CATEGORY_LENGTH) {
            categoryStr = String.format("%-" + CATEGORY_LENGTH + "s", categoryStr);
        }
        
        this.movieId = movieIdStr.getBytes(StandardCharsets.UTF_8);
        this.personId = personIdStr.getBytes(StandardCharsets.UTF_8);
        this.category = categoryStr.getBytes(StandardCharsets.UTF_8);


        // Serialize the row and store it in the page
        int offset = rowCount * ROW_SIZE; // Each row is 39 bytes (9 + 30)
        offset += 4; // ignore first 4 to store the rowCount
        System.arraycopy(this.movieId, 0, data, offset, 9);
        System.arraycopy(this.personId, 0, data, offset + 9, 10);
        System.arraycopy(this.category, 0, data, offset + 19, 20);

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
        return 3; // personId, movieId, category for WorkedOnRow
    }


    @Override
    public CommonRow project(List<Integer> columnIndices) {
        byte[] newMovieId = null;
        byte[] newPersonId = null;
        byte[] newCategory = null;

        for (Integer idx : columnIndices) {
            if (idx == 0) {
                newMovieId = this.movieId;
            } else if (idx == 1) {
                newPersonId = this.personId;
            } else if (idx == 2){
                newCategory = this.category;
            }
        }

        return new WorkedOnRow(
            newMovieId != null ? newMovieId : new byte[MOVIE_ID_LENGTH],
            newPersonId != null ? newPersonId : new byte[PERSON_ID_LENGTH],
            newCategory != null ? newCategory : new byte[CATEGORY_LENGTH]
        );
    }

    @Override
    public byte[] getColumnBytesByIndex(int idx) {
        switch (idx) {
            case 0:
                return movieId;
            case 1:
                return personId;
            case 2:
            return category;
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
        return new ArrayList<>(Arrays.asList(movieId, personId, category));
    }


    

    public String getMovieIdString(){
        return new String(movieId, StandardCharsets.UTF_8);
    }

    public String getPersonIdString(){
        return new String(personId, StandardCharsets.UTF_8);
    }

    public String getCategoryString(){
        return new String(category, StandardCharsets.UTF_8);
    }

  
}
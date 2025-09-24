package com.buffermanager;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class MovieRow implements CommonRow {
    public static final int MOVIE_ID_LENGTH = 9;
    public static final int TITLE_LENGTH = 30;
    public static final int ROW_SIZE = MOVIE_ID_LENGTH + TITLE_LENGTH;
    public static final int PAGE_SIZE = 4096;
    
    private byte[] movieId;
    private byte[] title;

    public MovieRow(byte[] movieId, byte[] title) {
        this.movieId = movieId;
        this.title = title;
    }

    @Override
    public byte[] getBytes() {
        byte[] result = new byte[ROW_SIZE];
        System.arraycopy(movieId, 0, result, 0, MOVIE_ID_LENGTH);
        System.arraycopy(title, 0, result, MOVIE_ID_LENGTH, TITLE_LENGTH);
        return result;
    }

    @Override
    public byte[] insertRow(int rowCount, byte[] data) {
        String movieIdStr = new String(movieId).trim();
        String titleStr = new String(title).trim();
        
        // Normalize movieId
        if (movieIdStr.length() > MOVIE_ID_LENGTH) {
            throw new IllegalArgumentException("Movie ID too long");
        } else if (movieIdStr.length() < MOVIE_ID_LENGTH) {
            movieIdStr = String.format("%-" + MOVIE_ID_LENGTH + "s", movieIdStr);
        }
        
        // Normalize title
        if (titleStr.length() > TITLE_LENGTH) {
            titleStr = titleStr.substring(0, TITLE_LENGTH);
        } else if (titleStr.length() < TITLE_LENGTH) {
            titleStr = String.format("%-" + TITLE_LENGTH + "s", titleStr);
        }
        
        this.movieId = movieIdStr.getBytes(StandardCharsets.UTF_8);
        this.title = titleStr.getBytes(StandardCharsets.UTF_8);


        // Serialize the row and store it in the page
        int offset = rowCount * ROW_SIZE; // Each row is 39 bytes (9 + 30)
        offset += 4; // ignore first 4 to store the rowCount
        System.arraycopy(this.movieId, 0, data, offset, MOVIE_ID_LENGTH);
        System.arraycopy(this.title, 0, data, offset + MOVIE_ID_LENGTH , TITLE_LENGTH);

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
    public CommonRow project(List<Integer> columnIndices) {
        byte[] newMovieId = null;
        byte[] newTitle = null;

        for (Integer idx : columnIndices) {
            if (idx == 0) {
                newMovieId = this.movieId;
            } else if (idx == 1) {
                newTitle = this.title;
            }
        }

        return new MovieRow(
            newMovieId != null ? newMovieId : new byte[MOVIE_ID_LENGTH],
            newTitle != null ? newTitle : new byte[TITLE_LENGTH]
        );
    }

    @Override
    public byte[] getColumnBytesByIndex(int idx) {
        switch (idx) {
            case 0:
                return movieId;
            case 1:
                return title;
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
    public int getNumColumns() {
        return 2; // movieId and title for MoviesRow
    }


    @Override
    public List<byte[]> getColumns() {
        return new ArrayList<>(Arrays.asList(movieId, title));
    }

    public String getMovieIdString(){
        return new String(movieId, StandardCharsets.UTF_8);
    }

    public String getMovieTitleString(){
        return new String(title, StandardCharsets.UTF_8);
    }

  
}
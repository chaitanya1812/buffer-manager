package com.buffermanager;
import java.nio.charset.StandardCharsets;

public class Row {
    public byte[] movieId; // Fixed-length 9 bytes
    public byte[] title;   // Fixed-length 30 bytes

    public Row(byte[] movieId, byte[] title) {
        this.movieId = movieId;
        this.title = title;
    }
    public String getMovieIdString(){
        return new String(movieId, StandardCharsets.UTF_8);
    }

    public String getMovieTitleString(){
        return new String(title, StandardCharsets.UTF_8);
    }

}
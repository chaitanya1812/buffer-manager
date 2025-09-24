package com.FileHandle;
import java.io.IOException;
import java.io.RandomAccessFile;
public class FileHandle {
    private final String filePath;
    private RandomAccessFile file;
    
    public FileHandle(String filePath) throws IOException {
        this.filePath = filePath;
        this.file = new RandomAccessFile(filePath, "rw");
    }
    
    public void close() throws IOException {
        file.close();
    }
    
    public RandomAccessFile getFile() {
        return file;
    }
    
}
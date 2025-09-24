package com.Executor;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.text.Normalizer;

public class SortedCSVComparator {

    public static List<String> loadAndNormalize(String path) throws IOException {
        List<String> lines = Files.readAllLines(Paths.get(path));
        List<String> cleaned = new ArrayList<>();

        for (String line : lines) {
         
            String[] parts = line.split(",", -1);
            for (int i = 0; i < parts.length; i++) {
                // parts[i] = parts[i].trim();
                parts[i] = Normalizer.normalize(parts[i].trim(), Normalizer.Form.NFC);
            }
            cleaned.add(String.join(",", parts));
        }

        Collections.sort(cleaned); // Sort for consistent comparison
        return cleaned;
    }

    public static void compareCSVFiles(String file1, String file2) throws IOException {
        List<String> rows1 = loadAndNormalize(file1);
        List<String> rows2 = loadAndNormalize(file2);

        Set<String> set1 = new HashSet<>(rows1);
        Set<String> set2 = new HashSet<>(rows2);

        Set<String> onlyIn1 = new TreeSet<>(set1);
        onlyIn1.removeAll(set2);

        Set<String> onlyIn2 = new TreeSet<>(set2);
        onlyIn2.removeAll(set1);

        if (onlyIn1.isEmpty() && onlyIn2.isEmpty()) {
            System.out.println("Query result matches PostgreSQL result exactly.");
        } 
        else {
            System.out.println(" Differences found:");
    
            System.out.println("Rows only in " + file1 + ":");
            onlyIn1.forEach(System.out::println);
    
            System.out.println("\nRows only in " + file2 + ":");
            onlyIn2.forEach(System.out::println);
        }
    }

    public static void main(String[] args) throws IOException {
        String file1 = "output/query_result.csv";
        String file2 = "psql_result.csv";
        compareCSVFiles(file1, file2);
    }
}

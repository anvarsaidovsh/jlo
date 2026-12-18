package jlo;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class Main {
    public static void main(String[] args) {
        if (args.length == 0) {
            System.err.println("Error: Please enter an argument");
        }
        Path filePath = Path.of(args[0]);

        try {
            String content = Files.readString(filePath);
            System.out.println(content);
        } catch (IOException e) {
            System.err.println("Failed: " + e.getMessage());
        }
    }
}

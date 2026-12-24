package jlo;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class Main {
    public static void main(String[] args) {
        if (args.length == 0) {
            System.err.println("Error: Please enter an argument");
            System.exit(1);
        }
        Path filePath = Path.of(args[0]);

        try {
            String content = Files.readString(filePath);
            System.out.println(content);
        } catch (IOException e) {
            if (!Files.exists(filePath)) {
                System.err.println("Error: File does not exist" + filePath.toAbsolutePath());
            } else if (!Files.isReadable(filePath)) {
                System.err.println("Error: File is not readable" + filePath.toAbsolutePath());
            } else {
                System.err.println("Error: An unexpected error occurred while reading the file" + filePath.toAbsolutePath());
            }
            System.exit(1);
        }
    }
}

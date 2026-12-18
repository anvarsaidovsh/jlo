package jlo;

import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;
import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;

/**
 * Command line entry point.
 *
 * <pre>
 * java -cp out jlo.Main prog.jlo                 print the generated Java
 * java -cp out jlo.Main prog.jlo -o Prog.java    write the generated Java to a file
 * java -cp out jlo.Main run prog.jlo             transpile, compile and run
 * </pre>
 */
public final class Main {
    private static final String USAGE = """
            usage:
              jlo <file.jlo>                  print the generated Java
              jlo <file.jlo> -o <Out.java>    write the generated Java to a file
              jlo run <file.jlo>              transpile, compile and run""";

    public static void main(String[] args) {
        try {
            System.exit(dispatch(args));
        } catch (IOException e) {
            System.err.println("error: " + describe(e));
            System.exit(1);
        }
    }

    private static int dispatch(String[] args) throws IOException {
        if (args.length == 2 && args[0].equals("run")) {
            return run(Path.of(args[1]));
        }
        if (args.length == 1 && !args[0].startsWith("-")) {
            Path source = Path.of(args[0]);
            String java = transpile(source, classNameFor(source));
            if (java == null) return 1;
            System.out.print(java);
            return 0;
        }
        if (args.length == 3 && args[1].equals("-o")) {
            Path source = Path.of(args[0]);
            Path target = Path.of(args[2]);
            String java = transpile(source, classNameFor(target));
            if (java == null) return 1;
            Files.writeString(target, java, StandardCharsets.UTF_8);
            System.err.println("wrote " + target);
            return 0;
        }
        System.err.println(USAGE);
        return 2;
    }

    /** Returns the Java source, or null after printing the error if the Jlo program is invalid. */
    static String transpile(Path source, String className) throws IOException {
        String text = Files.readString(source, StandardCharsets.UTF_8);
        try {
            Ast.Program program = new Parser(new Lexer(text).tokenize()).parseProgram();
            return new JavaGenerator().generate(program, className, source.getFileName().toString());
        } catch (JloError e) {
            System.err.println(source + ":" + e.line + ":" + e.col + ": error: " + e.getMessage());
            return null;
        }
    }

    private static int run(Path source) throws IOException {
        String className = classNameFor(source);
        String java = transpile(source, className);
        if (java == null) return 1;

        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) {
            System.err.println("error: 'run' needs a JDK, not just a JRE");
            return 1;
        }
        Path dir = Files.createTempDirectory("jlo");
        try {
            Path javaFile = dir.resolve(className + ".java");
            Files.writeString(javaFile, java, StandardCharsets.UTF_8);
            if (compiler.run(null, null, null, "-d", dir.toString(), javaFile.toString()) != 0) {
                System.err.println("error: the generated Java did not compile (this is a bug in the transpiler)");
                return 1;
            }
            try (URLClassLoader loader = new URLClassLoader(new URL[] {dir.toUri().toURL()})) {
                Method mainMethod = loader.loadClass(className).getMethod("main", String[].class);
                mainMethod.invoke(null, (Object) new String[0]);
            } catch (InvocationTargetException e) {
                Throwable cause = e.getCause();
                if (cause instanceof StackOverflowError) {
                    System.err.println("runtime error: stack overflow (too much recursion?)");
                    return 1;
                }
                throw new IllegalStateException(cause);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
            return 0;
        } finally {
            deleteRecursively(dir);
        }
    }

    /** "hello-world.jlo" becomes "HelloWorld": a valid Java class name that matches the file. */
    static String classNameFor(Path file) {
        String base = file.getFileName().toString();
        int dot = base.lastIndexOf('.');
        if (dot > 0) base = base.substring(0, dot);
        StringBuilder name = new StringBuilder();
        boolean upper = true;
        for (char c : base.toCharArray()) {
            if (Character.isLetterOrDigit(c) && c < 128) {
                name.append(upper ? Character.toUpperCase(c) : c);
                upper = false;
            } else {
                upper = true;
            }
        }
        if (name.isEmpty() || Character.isDigit(name.charAt(0))) name.insert(0, "Jlo");
        return name.toString();
    }

    private static String describe(IOException e) {
        if (e instanceof NoSuchFileException) return "no such file: " + e.getMessage();
        return e.toString();
    }

    private static void deleteRecursively(Path dir) {
        try (Stream<Path> paths = Files.walk(dir)) {
            paths.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
        } catch (IOException ignored) {
            // it is only a temp directory
        }
    }
}

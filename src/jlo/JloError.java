package jlo;

/** A problem in the Jlo source, reported with the line and column where it was found. */
final class JloError extends RuntimeException {
    private static final long serialVersionUID = 1L;

    final int line;
    final int col;

    JloError(int line, int col, String message) {
        super(message);
        this.line = line;
        this.col = col;
    }

    JloError(Token at, String message) {
        this(at.line(), at.col(), message);
    }
}

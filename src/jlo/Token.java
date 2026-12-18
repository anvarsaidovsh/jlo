package jlo;

/** One lexical token: its kind, the exact source text, a literal value if any, and where it starts. */
record Token(Token.Type type, String lexeme, Object value, int line, int col) {

    enum Type {
        // punctuation
        LEFT_PAREN, RIGHT_PAREN, LEFT_BRACE, RIGHT_BRACE, COMMA, SEMICOLON, COLON,
        PLUS, MINUS, STAR, SLASH, PERCENT,
        BANG, BANG_EQUAL, EQUAL, EQUAL_EQUAL,
        LESS, LESS_EQUAL, GREATER, GREATER_EQUAL,
        // literals
        IDENTIFIER, NUMBER, STRING,
        // keywords
        LET, FN, IF, ELSE, WHILE, RETURN, PRINT, TRUE, FALSE, AND, OR,
        EOF
    }

    /** How the token is shown in error messages. */
    String describe() {
        return type == Type.EOF ? "end of file" : "'" + lexeme + "'";
    }
}

package jlo;

class Token {
    final  TokenType type;
    final  String lexeme;
    final Object literal;
    final int line;
    final int column;

    public Token(TokenType type, String lexeme, Object literal, int line, int column) {
        this.type = type;
        this.lexeme = lexeme;
        this.literal = literal;
        this.line = line;
        this.column = column;
    }

    @Override
    public String toString() {
        return line + ":" + column + " " + type + " " + lexeme + " " + literal;
    }
    
}

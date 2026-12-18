package jlo;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static jlo.Token.Type.AND;
import static jlo.Token.Type.BANG;
import static jlo.Token.Type.BANG_EQUAL;
import static jlo.Token.Type.COLON;
import static jlo.Token.Type.COMMA;
import static jlo.Token.Type.ELSE;
import static jlo.Token.Type.EOF;
import static jlo.Token.Type.EQUAL;
import static jlo.Token.Type.EQUAL_EQUAL;
import static jlo.Token.Type.FALSE;
import static jlo.Token.Type.FN;
import static jlo.Token.Type.GREATER;
import static jlo.Token.Type.GREATER_EQUAL;
import static jlo.Token.Type.IDENTIFIER;
import static jlo.Token.Type.IF;
import static jlo.Token.Type.LEFT_BRACE;
import static jlo.Token.Type.LEFT_PAREN;
import static jlo.Token.Type.LESS;
import static jlo.Token.Type.LESS_EQUAL;
import static jlo.Token.Type.LET;
import static jlo.Token.Type.MINUS;
import static jlo.Token.Type.NUMBER;
import static jlo.Token.Type.OR;
import static jlo.Token.Type.PERCENT;
import static jlo.Token.Type.PLUS;
import static jlo.Token.Type.PRINT;
import static jlo.Token.Type.RETURN;
import static jlo.Token.Type.RIGHT_BRACE;
import static jlo.Token.Type.RIGHT_PAREN;
import static jlo.Token.Type.SEMICOLON;
import static jlo.Token.Type.SLASH;
import static jlo.Token.Type.STAR;
import static jlo.Token.Type.STRING;
import static jlo.Token.Type.TRUE;
import static jlo.Token.Type.WHILE;
/** Turns Jlo source text into a list of tokens. */
final class Lexer {
    private static final Map<String, Token.Type> KEYWORDS = Map.ofEntries(
            Map.entry("let", LET), Map.entry("fn", FN), Map.entry("if", IF),
            Map.entry("else", ELSE), Map.entry("while", WHILE), Map.entry("return", RETURN),
            Map.entry("print", PRINT), Map.entry("true", TRUE), Map.entry("false", FALSE),
            Map.entry("and", AND), Map.entry("or", OR));

    private final String src;
    private final List<Token> tokens = new ArrayList<>();
    private int pos = 0;
    private int line = 1;
    private int col = 1;
    // where the token being scanned started
    private int start;
    private int startLine;
    private int startCol;

    Lexer(String src) {
        this.src = src;
    }

    List<Token> tokenize() {
        while (true) {
            skipWhitespaceAndComments();
            start = pos;
            startLine = line;
            startCol = col;
            if (atEnd()) {
                tokens.add(new Token(EOF, "", null, line, col));
                return tokens;
            }
            scanToken();
        }
    }

    private void scanToken() {
        char c = advance();
        switch (c) {
            case '(' -> add(LEFT_PAREN);
            case ')' -> add(RIGHT_PAREN);
            case '{' -> add(LEFT_BRACE);
            case '}' -> add(RIGHT_BRACE);
            case ',' -> add(COMMA);
            case ';' -> add(SEMICOLON);
            case ':' -> add(COLON);
            case '+' -> add(PLUS);
            case '-' -> add(MINUS);
            case '*' -> add(STAR);
            case '/' -> add(SLASH);
            case '%' -> add(PERCENT);
            case '!' -> add(match('=') ? BANG_EQUAL : BANG);
            case '=' -> add(match('=') ? EQUAL_EQUAL : EQUAL);
            case '<' -> add(match('=') ? LESS_EQUAL : LESS);
            case '>' -> add(match('=') ? GREATER_EQUAL : GREATER);
            case '"' -> string();
            default -> {
                if (isDigit(c)) {
                    number();
                } else if (isIdentStart(c)) {
                    identifier();
                } else {
                    throw new JloError(startLine, startCol, "unexpected character '" + c + "'");
                }
            }
        }
    }

    private void skipWhitespaceAndComments() {
        while (!atEnd()) {
            char c = peek();
            if (c == ' ' || c == '\t' || c == '\r' || c == '\n') {
                advance();
            } else if (c == '/' && peekNext() == '/') {
                while (!atEnd() && peek() != '\n') advance();
            } else {
                return;
            }
        }
    }

    /** "12" is an int (Integer value), "12.5" is a float (Double value). */
    private void number() {
        while (isDigit(peek())) advance();
        boolean isFloat = false;
        if (peek() == '.' && isDigit(peekNext())) {
            isFloat = true;
            advance();
            while (isDigit(peek())) advance();
        }
        String text = src.substring(start, pos);
        if (isFloat) {
            double value = Double.parseDouble(text);
            if (Double.isInfinite(value)) throw new JloError(startLine, startCol, "number is too large");
            add(NUMBER, value);
        } else {
            try {
                add(NUMBER, Integer.parseInt(text));
            } catch (NumberFormatException e) {
                throw new JloError(startLine, startCol,
                        "integer is too large (the largest int is " + Integer.MAX_VALUE + ")");
            }
        }
    }

    private void identifier() {
        while (isIdentPart(peek())) advance();
        String text = src.substring(start, pos);
        add(KEYWORDS.getOrDefault(text, IDENTIFIER));
    }

    private void string() {
        StringBuilder value = new StringBuilder();
        while (true) {
            if (atEnd() || peek() == '\n') {
                throw new JloError(startLine, startCol, "unterminated string");
            }
            char c = advance();
            if (c == '"') break;
            if (c == '\\') {
                if (atEnd()) throw new JloError(startLine, startCol, "unterminated string");
                char e = advance();
                switch (e) {
                    case 'n' -> value.append('\n');
                    case 't' -> value.append('\t');
                    case '"' -> value.append('"');
                    case '\\' -> value.append('\\');
                    default -> throw new JloError(line, col - 2, "unknown escape '\\" + e + "'");
                }
            } else {
                value.append(c);
            }
        }
        add(STRING, value.toString());
    }

    private void add(Token.Type type) {
        add(type, null);
    }

    private void add(Token.Type type, Object value) {
        tokens.add(new Token(type, src.substring(start, pos), value, startLine, startCol));
    }

    private char advance() {
        char c = src.charAt(pos++);
        if (c == '\n') {
            line++;
            col = 1;
        } else {
            col++;
        }
        return c;
    }

    private boolean match(char expected) {
        if (atEnd() || peek() != expected) return false;
        advance();
        return true;
    }

    private boolean atEnd() {
        return pos >= src.length();
    }

    private char peek() {
        return atEnd() ? '\0' : src.charAt(pos);
    }

    private char peekNext() {
        return pos + 1 >= src.length() ? '\0' : src.charAt(pos + 1);
    }

    private static boolean isDigit(char c) {
        return c >= '0' && c <= '9';
    }

    private static boolean isIdentStart(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || c == '_';
    }

    private static boolean isIdentPart(char c) {
        return isIdentStart(c) || isDigit(c);
    }
}

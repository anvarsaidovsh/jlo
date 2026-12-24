package jlo;

enum TokenType {
  // Single-character symbols
  LEFT_PAREN, RIGHT_PAREN,     // ( )
  LEFT_BRACE, RIGHT_BRACE,     // { }
  COMMA, SEMICOLON, COLON,     // , ; :
  PLUS, MINUS, STAR, SLASH, PERCENT, // + - * / %

  // One- or two-character symbols
  BANG, BANG_EQUAL,            // ! !=
  EQUAL, EQUAL_EQUAL,          // = ==
  LESS, LESS_EQUAL,            // < <=
  GREATER, GREATER_EQUAL,      // > >=

  // Literals
  IDENTIFIER,                  // x, fib, int (type names are checked by the parser)
  INT_LITERAL,                 // 42
  FLOAT_LITERAL,               // 2.5
  STRING_LITERAL,              // "hi\n"

  // Keywords
  VAR, FN, IF, ELSE, WHILE, RETURN, PRINT,
  TRUE, FALSE, AND, OR,

  // End of input
  EOF
}

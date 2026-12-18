package jlo;

import static jlo.Token.Type.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Recursive-descent parser. Grammar, lowest precedence first:
 *
 * <pre>
 * program    := (function | statement)* EOF
 * function   := "fn" IDENT "(" (param ("," param)*)? ")" (":" type)? block
 * param      := IDENT ":" type
 * type       := "int" | "float" | "bool" | "string"
 * statement  := let | print | if | while | return | block | assign | exprStmt
 * let        := "let" IDENT (":" type)? ("=" expr)? ";"     (type, value, or both)
 * print      := "print" expr ";"
 * if         := "if" expr block ("else" (if | block))?
 * while      := "while" expr block
 * return     := "return" expr? ";"
 * assign     := IDENT "=" expr ";"
 * exprStmt   := expr ";"
 * expr       := or
 * or         := and ("or" and)*
 * and        := equality ("and" equality)*
 * equality   := comparison (("==" | "!=") comparison)*
 * comparison := term (("<" | "<=" | ">" | ">=") term)*
 * term       := factor (("+" | "-") factor)*
 * factor     := unary (("*" | "/" | "%") unary)*
 * unary      := ("!" | "-") unary | call
 * call       := IDENT "(" (expr ("," expr)*)? ")" | primary
 * primary    := NUMBER | STRING | "true" | "false" | IDENT | "(" expr ")"
 * </pre>
 */
final class Parser {
    private final List<Token> tokens;
    private int pos = 0;

    Parser(List<Token> tokens) {
        this.tokens = tokens;
    }

    Ast.Program parseProgram() {
        List<Ast.Fn> functions = new ArrayList<>();
        List<Ast.Stmt> statements = new ArrayList<>();
        while (!check(EOF)) {
            if (match(FN)) {
                functions.add(function());
            } else {
                statements.add(statement());
            }
        }
        return new Ast.Program(functions, statements);
    }

    private Ast.Fn function() {
        Token name = expect(IDENTIFIER, "expected a function name after 'fn'");
        expect(LEFT_PAREN, "expected '(' after the function name");
        List<Ast.Param> params = new ArrayList<>();
        if (!check(RIGHT_PAREN)) {
            do {
                Token param = expect(IDENTIFIER, "expected a parameter name");
                expect(COLON, "expected ':' and a type after parameter '" + param.lexeme() + "'");
                params.add(new Ast.Param(param, type()));
            } while (match(COMMA));
        }
        expect(RIGHT_PAREN, "expected ')' after the parameters");
        Type returnType = match(COLON) ? type() : Type.VOID;
        return new Ast.Fn(name, params, returnType, block());
    }

    private Type type() {
        Token t = expect(IDENTIFIER, "expected a type (int, float, bool or string)");
        Type type = Type.named(t.lexeme());
        if (type == null) {
            throw new JloError(t, "unknown type '" + t.lexeme() + "', expected int, float, bool or string");
        }
        return type;
    }

    private Ast.Stmt statement() {
        if (match(LET)) return let();
        if (match(PRINT)) return print();
        if (match(IF)) return ifStatement();
        if (match(WHILE)) return whileStatement();
        if (match(RETURN)) return returnStatement();
        if (check(LEFT_BRACE)) return block();
        if (check(FN)) throw new JloError(peek(), "functions can only be declared at the top level");
        if (check(IDENTIFIER) && peekNext().type() == EQUAL) return assign();
        Token start = peek();
        Ast.Expr expr = expr();
        expect(SEMICOLON, "expected ';' after the expression");
        return new Ast.ExprStmt(start, expr);
    }

    private Ast.Stmt let() {
        Token name = expect(IDENTIFIER, "expected a variable name after 'let'");
        Type declaredType = match(COLON) ? type() : null;
        Ast.Expr init = match(EQUAL) ? expr() : null;
        if (declaredType == null && init == null) {
            throw new JloError(name, "'" + name.lexeme() + "' needs a type or a value, as in "
                    + "'let " + name.lexeme() + ": int;' or 'let " + name.lexeme() + " = 0;'");
        }
        expect(SEMICOLON, "expected ';' after the variable declaration");
        return new Ast.Let(name, declaredType, init);
    }

    private Ast.Stmt print() {
        Token keyword = previous();
        Ast.Expr value = expr();
        expect(SEMICOLON, "expected ';' after the value to print");
        return new Ast.Print(keyword, value);
    }

    private Ast.Stmt ifStatement() {
        Token keyword = previous();
        Ast.Expr condition = expr();
        Ast.Block then = block();
        Ast.Stmt otherwise = null;
        if (match(ELSE)) {
            otherwise = match(IF) ? ifStatement() : block();
        }
        return new Ast.If(keyword, condition, then, otherwise);
    }

    private Ast.Stmt whileStatement() {
        Token keyword = previous();
        Ast.Expr condition = expr();
        return new Ast.While(keyword, condition, block());
    }

    private Ast.Stmt returnStatement() {
        Token keyword = previous();
        Ast.Expr value = check(SEMICOLON) ? null : expr();
        expect(SEMICOLON, "expected ';' after the return value");
        return new Ast.Return(keyword, value);
    }

    private Ast.Stmt assign() {
        Token name = advance();
        advance(); // '='
        Ast.Expr value = expr();
        expect(SEMICOLON, "expected ';' after the assignment");
        return new Ast.Assign(name, value);
    }

    private Ast.Block block() {
        expect(LEFT_BRACE, "expected '{'");
        List<Ast.Stmt> statements = new ArrayList<>();
        while (!check(RIGHT_BRACE) && !check(EOF)) {
            statements.add(statement());
        }
        expect(RIGHT_BRACE, "expected '}' to close the block");
        return new Ast.Block(statements);
    }

    private Ast.Expr expr() {
        return or();
    }

    private Ast.Expr or() {
        Ast.Expr left = and();
        while (match(OR)) {
            Token op = previous();
            left = new Ast.Logical(left, op, and());
        }
        return left;
    }

    private Ast.Expr and() {
        Ast.Expr left = equality();
        while (match(AND)) {
            Token op = previous();
            left = new Ast.Logical(left, op, equality());
        }
        return left;
    }

    private Ast.Expr equality() {
        Ast.Expr left = comparison();
        while (match(EQUAL_EQUAL, BANG_EQUAL)) {
            Token op = previous();
            left = new Ast.Binary(left, op, comparison());
        }
        return left;
    }

    private Ast.Expr comparison() {
        Ast.Expr left = term();
        while (match(LESS, LESS_EQUAL, GREATER, GREATER_EQUAL)) {
            Token op = previous();
            left = new Ast.Binary(left, op, term());
        }
        return left;
    }

    private Ast.Expr term() {
        Ast.Expr left = factor();
        while (match(PLUS, MINUS)) {
            Token op = previous();
            left = new Ast.Binary(left, op, factor());
        }
        return left;
    }

    private Ast.Expr factor() {
        Ast.Expr left = unary();
        while (match(STAR, SLASH, PERCENT)) {
            Token op = previous();
            left = new Ast.Binary(left, op, unary());
        }
        return left;
    }

    private Ast.Expr unary() {
        if (match(BANG, MINUS)) {
            Token op = previous();
            return new Ast.Unary(op, unary());
        }
        return call();
    }

    private Ast.Expr call() {
        if (check(IDENTIFIER) && peekNext().type() == LEFT_PAREN) {
            Token name = advance();
            advance(); // '('
            List<Ast.Expr> args = new ArrayList<>();
            if (!check(RIGHT_PAREN)) {
                do {
                    args.add(expr());
                } while (match(COMMA));
            }
            expect(RIGHT_PAREN, "expected ')' after the arguments");
            return new Ast.Call(name, args);
        }
        return primary();
    }

    private Ast.Expr primary() {
        if (match(NUMBER, STRING)) return new Ast.Literal(previous().value());
        if (match(TRUE)) return new Ast.Literal(true);
        if (match(FALSE)) return new Ast.Literal(false);
        if (match(IDENTIFIER)) return new Ast.Variable(previous());
        if (match(LEFT_PAREN)) {
            Ast.Expr inner = expr();
            expect(RIGHT_PAREN, "expected ')' after the expression");
            return inner;
        }
        throw new JloError(peek(), "expected an expression, found " + peek().describe());
    }

    // ---- token helpers ----

    private boolean match(Token.Type... types) {
        for (Token.Type type : types) {
            if (check(type)) {
                advance();
                return true;
            }
        }
        return false;
    }

    private Token expect(Token.Type type, String message) {
        if (check(type)) return advance();
        throw new JloError(peek(), message + ", found " + peek().describe());
    }

    private boolean check(Token.Type type) {
        return peek().type() == type;
    }

    private Token advance() {
        Token t = peek();
        if (t.type() != EOF) pos++;
        return t;
    }

    private Token peek() {
        return tokens.get(pos);
    }

    private Token peekNext() {
        return tokens.get(Math.min(pos + 1, tokens.size() - 1));
    }

    private Token previous() {
        return tokens.get(pos - 1);
    }
}

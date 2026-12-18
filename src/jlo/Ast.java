package jlo;

import java.util.List;

/** The syntax tree the parser builds and the generator walks. */
final class Ast {
    private Ast() {}

    /** A whole source file: its functions, and the top-level statements that become main(). */
    record Program(List<Fn> functions, List<Stmt> statements) {}

    record Param(Token name, Type type) {}

    /** returnType is VOID when the function declares none. */
    record Fn(Token name, List<Param> params, Type returnType, Block body) {}

    sealed interface Stmt permits Let, Assign, Print, If, While, Return, Block, ExprStmt {}

    /** let name: type = init;  Either the type or the initializer may be left out (null), not both. */
    record Let(Token name, Type declaredType, Expr init) implements Stmt {}

    record Assign(Token name, Expr value) implements Stmt {}

    record Print(Token keyword, Expr value) implements Stmt {}

    /** otherwise is null, a Block, or another If (for "else if"). */
    record If(Token keyword, Expr condition, Block then, Stmt otherwise) implements Stmt {}

    record While(Token keyword, Expr condition, Block body) implements Stmt {}

    /** value is null for a bare "return;". */
    record Return(Token keyword, Expr value) implements Stmt {}

    record Block(List<Stmt> statements) implements Stmt {}

    /** An expression used as a statement; start is its first token, for error messages. */
    record ExprStmt(Token start, Expr expr) implements Stmt {}

    sealed interface Expr permits Literal, Variable, Unary, Binary, Logical, Call {}

    /** value is an Integer, Double, Boolean, or String. */
    record Literal(Object value) implements Expr {}

    record Variable(Token name) implements Expr {}

    record Unary(Token op, Expr right) implements Expr {}

    record Binary(Expr left, Token op, Expr right) implements Expr {}

    /** "and" / "or", kept apart from Binary because they short-circuit. */
    record Logical(Expr left, Token op, Expr right) implements Expr {}

    record Call(Token name, List<Expr> args) implements Expr {}
}

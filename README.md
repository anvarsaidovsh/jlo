# Jlo: a transpiler from a toy language to Java

Jlo is a small, statically typed language. The transpiler, written in plain Java, checks a
`.jlo` file for mistakes and turns it into one self-contained `.java` file that compiles with
`javac` and needs nothing else.

```
fn fib(n: int): int {
    if n < 2 {
        return n;
    }
    return fib(n - 1) + fib(n - 2);
}

var i = 0;
while i <= 10 {
    print "fib(" + i + ") = " + fib(i);
    i = i + 1;
}
```

## Build and run

Needs JDK 21 or newer.

```
javac -d out src/jlo/*.java                          # build the transpiler (PowerShell: see below)

java -cp out jlo.Main run examples/fib.jlo          # transpile, compile and run in one step
java -cp out jlo.Main examples/fib.jlo              # print the generated Java
java -cp out jlo.Main examples/fib.jlo -o Fib.java  # write it to a file...
javac Fib.java && java Fib                           # ...and compile and run it yourself
```

In PowerShell, `javac` does not expand `*.java`, so build with:

```
javac -d out (Get-ChildItem src\jlo\*.java).FullName
```

## The language

| Feature | Example |
|---|---|
| Variables | `var x: int = 10;`  `var x = 10;` (type taken from the value)  `var y: string;` (starts as `""`)  `x = x + 1;` |
| Types | `int` (`3`), `float` (`2.5`), `bool` (`true`, `false`), `string` (`"hi\n"`) |
| Arithmetic | `+ - * / %` on numbers; `+` joins text if either side is a string |
| Comparison | `< <= > >=` on numbers; `== !=` on two values of the same type |
| Logic | `and`, `or` (short-circuit), `!`, all on `bool` |
| Output | `print expr;` |
| Control flow | `if c { } else if d { } else { }`, `while c { }`; conditions must be `bool` |
| Functions | `fn add(a: int, b: int): int { return a + b; }`; leave out `: type` for a function that returns nothing |
| Comments | `// to end of line` |

### Type rules

- Every variable and parameter has one type for its whole life.
- An `int` can be used where a `float` is expected (`var f: float = 1;`), but not the other way.
- `int` with `int` gives an `int`, so `7 / 2` is `3`. Use `7.0 / 2` for `3.5`.
- A variable declared without a value starts at `0`, `0.0`, `false` or `""`. There is no `nil`.
- A function with a return type must `return` a value on every path. A `while true` loop
  counts as never ending, so a function can return from inside one.
- Only a function call can stand alone as a statement; `x + 1;` is an error.
- Functions are declared at the top level and can be called before their declaration.
  Variables are block scoped, and an inner block may declare a name again, even with another type.

Mistakes are reported before any Java is written, with the line and column:

```
prog.jlo:1:12: error: cannot assign a string to 'x', which is an int
prog.jlo:3:1: error: the condition after 'if' must be a bool, not an int
prog.jlo:5:4: error: function 'f' must return an int, but can reach its end without a 'return'
prog.jlo:7:17: error: argument 1 of 'f' ('a') must be an int, not a float
```

Only integer division by zero and runaway recursion are caught when the program runs.
Float division by zero gives `Infinity`, as in Java, and `int` arithmetic wraps around on
overflow, also as in Java.

## To-do

Work through these in order: each step builds on the one before. Every step has a **Done when**
so you know when to move on. The programs in [examples/](examples/) are your test cases.

### 1. Set up

- [x] Fix the package line in `src/jlo/AbstractSyntaxTree.java`: it must match the folder the file is in.
- [x] Get a `Main` class in package `jlo` that reads a file path from the command line and prints the file's text.
- [x] Make it print a clear message, not a stack trace, when the file does not exist.

**Done when** `java -cp out jlo.Main examples/hello.jlo` prints the program back to you.

### 2. Tokens

- [ ] List every kind of token Jlo has: punctuation (`( ) { } , ; :`), operators (watch the two-character ones: `== != <= >=`), keywords, names, numbers, strings, and end of file.
- [ ] Decide what one token holds. You will want its kind, its text, and where it starts (line and column) for error messages.

**Done when** you have a token type you can create and print.

### 3. Lexer (text to tokens)

- [ ] Walk the source one character at a time and produce a list of tokens.
- [ ] Skip spaces, newlines and `//` comments.
- [ ] Tell keywords (`var`, `fn`, `if`, ...) apart from ordinary names.
- [ ] Numbers: `12` is an `int`, `12.5` is a `float`. Reject an `int` that is too big for Java's `int`.
- [ ] Strings: handle the escapes `\n`, `\t`, `\"`, `\\`, and report a string with no closing quote.
- [ ] Keep track of line and column as you go.
- [ ] Report an unexpected character with its line and column, as in `prog.jlo:2:5: error: ...`.

**Done when** every example file turns into a sensible token list (print it to check), and
`var x = @;` gives an error pointing at the `@`.

### 4. Syntax tree

- [ ] In `AbstractSyntaxTree.java`, design one type per kind of **statement**: `var`, assignment, `print`, `if` (with an optional `else` or `else if`), `while`, `return`, block, and a function call used as a statement.
- [ ] Design one type per kind of **expression**: literal, variable, unary (`-x`, `!x`), binary (`a + b`), logical (`and`, `or`), and call.
- [ ] Design a function declaration (name, parameters with types, return type, body) and a program (functions plus top-level statements).
- [ ] Keep a token in the nodes you will want to point at in error messages.
- [ ] Hint: Java's `record` and `sealed interface` suit this well.

**Done when** you could write out by hand, as Java objects, the tree for `var x = 1 + 2 * 3;`.

### 5. Parser (tokens to tree)

- [ ] Write down the grammar first, in a comment: one rule per statement and expression kind.
- [ ] Parse statements, then expressions, with one method per precedence level, loosest first: `or`, `and`, `== !=`, `< <= > >=`, `+ -`, `* / %`, unary, call, then literals, names and `( )`.
- [ ] Parse type annotations: `var x: int`, `fn f(a: int): int`.
- [ ] Reject `var x;` with no type and no value, and `fn` anywhere but the top level.
- [ ] Give helpful errors: say what you expected and what you found, as in `expected ';' after the expression, found 'print'`.

**Done when** all five examples parse, `1 + 2 * 3` groups as `1 + (2 * 3)`, `10 - 3 - 2` groups
as `(10 - 3) - 2`, and a missing `;` is reported on the right line.

### 6. Types

- [ ] Model the types `int`, `float`, `bool`, `string`, plus "no value" for functions without a return type.
- [ ] For each type, know its Java name (`int`, `double`, `boolean`, `String`) and its default value.
- [ ] Write the rule for "can a value of type A go where type B is expected?". Remember that an `int` widens to a `float`.

**Done when** you can ask any pair of types that question and get the answers listed under Type rules above.

### 7. Names and scopes

- [ ] Collect all function names first, so a function can be called before its declaration.
- [ ] Track variables in nested scopes (a stack of maps works) so blocks can shadow outer names.
- [ ] Report an unknown variable, an unknown function, the wrong number of arguments, and a name declared twice in the same scope.
- [ ] Decide how top-level variables are seen from inside functions.

**Done when** [examples/scopes.jlo](examples/scopes.jlo) passes, and `print y;` reports `unknown variable 'y'`.

### 8. Type checker

- [ ] Work out the type of every expression, bottom up: `1 + 2.5` is a `float`, `"a" + 1` is a `string`, `1 < 2` is a `bool`.
- [ ] Reject the wrong operand types: `true + 1`, `"a" < "b"`, `1 == "1"`, `1 and true`.
- [ ] `if` and `while` conditions must be `bool`.
- [ ] Check assignments, arguments and `var x: type = value` against the declared types.
- [ ] Check `return`: a value in a function that has a return type, none in one that doesn't, and none outside a function.
- [ ] Hard one: a function with a return type must return on **every** path. Work out which statements "always return". Think about `if` with and without `else`, and about `while true`.
- [ ] Only a function call can stand alone as a statement.

**Done when** every error message in the Type rules section above can be produced, and all the examples pass.

### 9. Java generator

- [ ] Write a Java class: one static method per function, top-level variables as static fields, and the top-level statements in `main`.
- [ ] Rename things so a Jlo name can never clash with a Java keyword (try a variable called `class`).
- [ ] Java forbids an inner block redeclaring a local variable's name, but Jlo allows it. Give such variables different Java names.
- [ ] Add parentheses where precedence needs them, so `a - (b - c)` stays correct.
- [ ] Strings: Jlo `==` compares text, but Java `==` doesn't for strings. Translate it so it does.
- [ ] javac rejects code it can prove never runs (for example after a `return`). Make sure you never emit any.
- [ ] Turn integer division by zero and stack overflow into a short `runtime error:` message instead of a stack trace.

**Done when** for every example, the Java you generate compiles with `javac` with no errors, and prints
the right output.

### 10. Command line

- [ ] `jlo.Main file.jlo` prints the generated Java.
- [ ] `jlo.Main file.jlo -o Out.java` writes it to a file. The class name must match the file name.
- [ ] `jlo.Main run file.jlo` transpiles, compiles and runs in one step. Look at `javax.tools.ToolProvider`.
- [ ] Print usage help for anything else.

**Done when** every command under Build and run above works.

### 11. Testing

- [ ] For each example, save the expected output, and write a small script or test that checks it.
- [ ] Add one small `.jlo` file for each error message, and check that the message is right.

**Done when** one command tells you whether everything still works.

### Stretch goals

- [ ] `break` and `continue` (careful: they change which code javac thinks is reachable)
- [ ] Arrays: `var xs: [int] = [1, 2, 3]; print xs[0];`
- [ ] Built-in functions: `len`, `input`, `toInt`
- [ ] Line numbers in runtime errors
- [ ] Work out a function's return type from its `return` statements

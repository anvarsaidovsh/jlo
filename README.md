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

let i = 0;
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
| Variables | `let x: int = 10;`  `let x = 10;` (type taken from the value)  `let y: string;` (starts as `""`)  `x = x + 1;` |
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
- An `int` can be used where a `float` is expected (`let f: float = 1;`), but not the other way.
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

## How it works

| Stage | File | What it does |
|---|---|---|
| Lexing | [Lexer.java](src/jlo/Lexer.java) | text to tokens |
| Parsing | [Parser.java](src/jlo/Parser.java) | tokens to a syntax tree ([Ast.java](src/jlo/Ast.java)); the grammar is in the class comment |
| Type checking and code generation | [JavaGenerator.java](src/jlo/JavaGenerator.java) | checks names and types, then writes Java |
| Types | [Type.java](src/jlo/Type.java) | the four types, their Java names, and which may stand in for which |
| Command line | [Main.java](src/jlo/Main.java) | reads files, prints errors, runs programs |

Each Jlo type becomes a Java type (`int`, `double`, `boolean`, `String`), and most of the code
carries over directly: `fib(n - 1) + fib(n - 2)` becomes `f_fib(v_n - 1) + f_fib(v_n - 2)`.
String `==` becomes `.equals(...)`, because Java's `==` on strings compares objects, not text.
Names get a prefix (`f_` functions, `g_` top-level variables, `v_` locals) so a Jlo variable
called `class` or `new` still compiles.

Since every type error is caught first, the generated Java always compiles. The generator also
follows Java's rule against code that can never run: it checks such code for errors but leaves
it out of the output.

## Ideas for next steps

- `break` and `continue`
- arrays: `let xs: [int] = [1, 2, 3]; print xs[0];`
- built-in functions such as `len`, `input`, `toInt`
- line numbers in runtime errors
- type inference for function return types

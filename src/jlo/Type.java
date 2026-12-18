package jlo;

/** The types a Jlo value can have, and the Java type each one becomes. */
enum Type {
    INT("int", "int", "0"),
    FLOAT("float", "double", "0.0"),
    BOOL("bool", "boolean", "false"),
    STRING("string", "String", "\"\""),
    /** Only as a function's return type: the function returns no value. */
    VOID("void", "void", null);

    final String jloName;
    final String javaName;
    /** The Java value a variable declared without an initial value starts with. */
    final String defaultValue;

    Type(String jloName, String javaName, String defaultValue) {
        this.jloName = jloName;
        this.javaName = javaName;
        this.defaultValue = defaultValue;
    }

    /** The type a programmer can write, or null if there is no such type. */
    static Type named(String name) {
        for (Type t : values()) {
            if (t != VOID && t.jloName.equals(name)) return t;
        }
        return null;
    }

    boolean isNumeric() {
        return this == INT || this == FLOAT;
    }

    /** Whether a value of type {@code from} can be stored where this type is expected. An int widens to a float. */
    boolean accepts(Type from) {
        return this == from || (this == FLOAT && from == INT);
    }

    /** "an int", "a float": for error messages. */
    String withArticle() {
        return (this == INT ? "an " : "a ") + jloName;
    }

    @Override
    public String toString() {
        return jloName;
    }
}

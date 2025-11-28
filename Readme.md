# Lox Interpreter (Java) — Crafting Interpreters Part I

This project is my implementation of the **Lox tree-walk interpreter** described in *Crafting Interpreters* by Robert Nystrom.

The goal of this project was to deepen my understanding of language design,
scanning, parsing, AST construction, and interpretation by building a complete
programming language from the ground up. This repository contains my
implementation, following the structure and techniques presented in the book as well as the challenge problems.

More information about the book can be found at: https://craftinginterpreters.com

## Features Implemented

### Scanner / Tokenizer
- Lexes source code into tokens
- Handles identifiers, literals, operators, and keywords
- Error reporting with line tracking

### Parser (Recursive Descent)
- Implements the full grammar for Lox expressions and statements
- Handles precedence, associativity, and grouping
- Produces an Abstract Syntax Tree (AST)

### AST Representation
- Java class hierarchy representing expressions and statements
- Implements the **Visitor pattern** for clean expression evaluation

### Interpreter
- Tree-walk interpreter that evaluates the AST
- Supports:
    - Variables and scoping
    - Functions and closures
    - Control flow (`if`, `while`, `for`)
    - Logical operators
    - Runtime errors and stack traces

### Environment & Scoping Model
- Chain of environment scopes for lexical variable resolution
- Support for block scoping, function calls, and closures
package Nefarious.Ape;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static Nefarious.Ape.TokenType.*;

public class Parser {
    private final List<Token> tokens;
    private int current = 0;

    private static class ParseError extends RuntimeException {}

    Parser(List<Token> tokens){
        this.tokens = tokens;
    }

    List<Stmt> parse() {
        List<Stmt> statements = new ArrayList<>();
        while (!isAtEnd()) {
            List<Stmt> stmts = declaration();
            if (stmts != null) {
                statements.addAll(stmts);
            }

        }
        return statements;
    }

    private List<Stmt> declaration(){
        try{
            if(match(VAR)) {
                return varDeclaration();
            }
            if (match(FUN)) {
                return new ArrayList<>(Collections.singletonList(function("function")));
            }
            return new ArrayList<>(Collections.singletonList(statement()));
        } catch (ParseError err) {
            synchronize();
            return null;
        }
    }

    private Stmt.Function function(String kind) {

        Token name = consume(IDENTIFIER, "Expect " + kind +" name.");

        consume(LEFT_PAREN, "Expect '(' after " + kind + " name.");
        List<Token> parameters = new ArrayList<>();
        if (!check(RIGHT_PAREN)) {
            do {
                if (parameters.size() >= 255) {
                    error(peek(), "Can't have more than 255 parameters.");
                }

                parameters.add(consume(IDENTIFIER, "Expect paramter name."));
            } while (match(COMMA));
        }
        consume(RIGHT_PAREN, "Expect ')' after parameters");

        consume(LEFT_BRACE, "Expect '{' before " + kind + " body.");
        List<Stmt> body = block();
        return new Stmt.Function(name, parameters, body);


    }

    private List<Stmt> varDeclaration() {
        List<Stmt> stmts = new ArrayList<>();

        Token name = consume(IDENTIFIER, "Expect variable name.");
        Expr initial = null;
        if (match(EQUAL)) {
            initial = assignment();
        }
        stmts.add(new Stmt.Var(name, initial));

        while (match(COMMA)) {
            name = consume(IDENTIFIER, "Expect variable name.");
            initial = null;
            if (match(EQUAL)) {
                initial = assignment();
            }
            stmts.add(new Stmt.Var(name, initial));
        }

        consume(SEMICOLON, "Expect ';' after variable declaration.");
        return stmts;
    }

    private Stmt statement() {
        if (match(PRINT)) {
            return printStatement();
        }
        if (match(LEFT_BRACE)) {
            return new Stmt.Block(block());
        }
        if (match(IF)) {
            return ifStatement();
        }
        if (match(WHILE)) {
            return whileStatement();
        }
        if (match(FOR)) {
            return forStatement();
        }
        if (match(RETURN)) {
            return returnStatement();
        }
        if (match(BREAK)) {
            return breakStatement();
        }
        return expressionStatement();
    }

    private Stmt returnStatement() {
        Token keyword = previous();
        Expr value = null;
        if (!check(SEMICOLON)){
            value = expression();
        }

        consume(SEMICOLON, "Expect ';' after return value.");
        return new Stmt.Return(keyword, value);
    }
    private Stmt breakStatement() {
        Token keyword = previous();
        consume(SEMICOLON, "Expect ';' after return value.");
        return new Stmt.Break(keyword);
    }

    private Stmt forStatement() {
        consume(LEFT_PAREN, "'(' expected after 'for'.");
        Stmt initializer;
        if (match(SEMICOLON)) {
            initializer = null;
        } else if (match(VAR)) {
            initializer = varDeclaration().get(0);
        } else {
            initializer = expressionStatement();
        }

        Expr condition = null;
        if (!check(SEMICOLON)) {
            condition = expression();
        }
        consume(SEMICOLON, "Expect ';' after loop condition.");

        Expr increment = null;
        if (!check(RIGHT_PAREN)) {
            increment = expression();
        }
        consume(RIGHT_PAREN, "')' expected after for clause.");

        Stmt body = statement();
        if (increment != null) {
            body = new Stmt.Block(Arrays.asList(body, new Stmt.Expression(increment)));
        }
        if (condition == null) {
            condition = new Expr.Literal(true);
        }
        body = new Stmt.While(condition, body);
        if (initializer != null) {
            body = new Stmt.Block(Arrays.asList(initializer, body));
        }
        return body;
    }

    private Stmt whileStatement() {
        consume(LEFT_PAREN, "'(' expected after 'while'.");
        Expr condition = expression();
        consume(RIGHT_PAREN, "')' expected after while condition.");

        Stmt body = statement();
        return new Stmt.While(condition, body);
    }

    private Stmt ifStatement() {
        consume(LEFT_PAREN, "'(' expected after 'if.");
        Expr condition = expression();
        consume(RIGHT_PAREN, "')' expected after if condition");

        Stmt thenBranch = statement();
        Stmt elseBranch = null;
        if (match(ELSE)) {
            elseBranch = statement();
        }
        return new Stmt.If(condition, thenBranch, elseBranch);
    }

    private Stmt printStatement() {
        Expr value = expression();
        consume(SEMICOLON, "Expect ';' after value.");
        return new Stmt.Print(value);
    }

    private Stmt expressionStatement() {
        Expr expr = expression();
        consume(SEMICOLON, "Expect ';' after expression.");
        return new Stmt.Expression(expr);
    }

    private List<Stmt> block() {
        List<Stmt> statements = new ArrayList<>();

        while (!check(RIGHT_BRACE) && !isAtEnd()) {
            statements.add(declaration().get(0));
        }

        consume(RIGHT_BRACE, "Expect '}' after block.");
        return statements;
    }

    private Expr expression() {
        return assignment();
    }

//    private Expr comma() {
//        Expr expr = assignment();
//
////        while(match(COMMA)) {
////            Token operator = previous();
////            Expr right = assignment();
////            expr = new Expr.Binary(expr, operator, right);
////        }
//        return expr;
//    }

    private Expr assignment() {

        if (check(IDENTIFIER) && peekNext().type == EQUAL) {
            Token name = advance();
            consume(EQUAL, "Expect '=' after variable name.");
            Expr value = assignment();
            return new Expr.Assign(name, value);
        }


        return ternary();

    }

    private Expr ternary() {
        Expr expr = or();
        while(match(QUESTION)){
            Token operator = previous();
            Expr thenBranch = expression();
            consume(COLON, "Expected ':' after ternary branch");
            Expr elseBranch = expression();
            expr = new Expr.Ternary(expr, operator, thenBranch, elseBranch);
        }
        return expr;
    }

    private Expr or() {
        Expr expr = and();

        while(match(OR)) {
            Token operator = previous();
            Expr right = and();
            expr = new Expr.Logical(expr, operator, right);
        }
        return expr;
    }

    private Expr and() {
        Expr expr = equality();

        while(match(AND)) {
            Token operator = previous();
            Expr right = equality();
            expr = new Expr.Logical(expr, operator, right);
        }

        return expr;
    }

    private Expr equality() {
        Expr expr = comparison();

        while(match(BANG_EQUAL, EQUAL_EQUAL)) {
            // Grabs the != or ==
            Token operator = previous();
            Expr right = comparison();
            expr = new Expr.Binary(expr, operator, right);
        }

        return expr;
    }

    private Expr comparison() {
        Expr expr = term();

        while(match(LESS_EQUAL, LESS, GREATER_EQUAL, GREATER)){
            Token operator = previous();
            Expr right = comparison();
            expr = new Expr.Binary(expr, operator, right);
        }

        return expr;
    }

    private Expr term() {
        Expr expr = factor();

        while(match(PLUS, MINUS)){
            Token operator = previous();
            Expr right = term();
            expr = new Expr.Binary(expr, operator, right);
        }
        return expr;
    }

    private Expr factor(){
        Expr expr = unary();

        while(match(SLASH, STAR)){
            Token operator = previous();
            Expr right = factor();
            expr = new Expr.Binary(expr, operator, right);
        }

        return expr;
    }

    private Expr unary(){
        if(match(BANG, MINUS)){
            Token operator = previous();
            Expr right = unary();
            return new Expr.Unary(operator, right);
        }

        return call();
    }

    private Expr call() {
        Expr expr = primary();

        while(true) {
            if (match(LEFT_PAREN)) {
                expr = finishCall(expr);
            } else {
                break;
            }
        }

        return expr;
    }

    private Expr finishCall(Expr expr) {
        List<Expr> arguments = new ArrayList<>();
        if(!check(RIGHT_PAREN)) {
            do {
                if (arguments.size() >= 255) {
                    error(peek(), "Cant have more than 255 arguments");
                }
                arguments.add(expression());
            } while (match(COMMA));
        }

        Token paren = consume(RIGHT_PAREN, "Expect ')' after arguments.");

        return new Expr.Call(expr, paren, arguments);
    }

    private Expr primary(){
        if(match(FALSE)) {
            return new Expr.Literal(false);
        }
        if(match(TRUE)){
            return new Expr.Literal(true);
        }
        if(match(NIL)){
            return new Expr.Literal(null);
        }

        if (match(NUMBER, STRING)) {
            return new Expr.Literal(previous().literal);
        }

        if (match(LEFT_PAREN)){
            Expr expr = expression();
            consume(RIGHT_PAREN, "Expect ) after expression.");
            return new Expr.Grouping(expr);
        }

        if (match(IDENTIFIER)){
            return new Expr.Variable(previous());
        }

        if (match(FUN)) {
            return lambdaExpression();
        };

        throw error(peek(), "Expect expression.");
    }

    private Expr lambdaExpression() {
        // Already consumed 'fun'.

        consume(LEFT_PAREN, "Expect '(' after 'fun' for lambda.");

        List<Token> parameters = new ArrayList<>();
        if (!check(RIGHT_PAREN)) {
            do {
                if (parameters.size() >= 255) {
                    error(peek(), "Can't have more than 255 parameters.");
                }
                parameters.add(consume(IDENTIFIER, "Expect parameter name."));
            } while (match(COMMA));
        }

        consume(RIGHT_PAREN, "Expect ')' after parameters.");
        consume(LEFT_BRACE, "Expect '{' before lambda body.");

        List<Stmt> body = block();

        return new Expr.Lambda(parameters, body);
    }


    private Token consume(TokenType type, String message){
        if(check(type)){
            return advance();
        } else {
            throw error(peek(), message);
        }


    }

    private ParseError error(Token token, String message){
        Lox.error(token, message);
        return new ParseError();
    }

    private boolean match(TokenType... types){
        for (TokenType type : types){
            if(check(type)) {
                advance();
                return true;
            }
        }
        return false;
    }

    private boolean check(TokenType type) {
        if (isAtEnd()) {
            return false;
        }
        return peek().type == type;
    }

    private Token advance() {
        if (!isAtEnd()) {
            current++;
        }
        return previous();
    }

    private boolean isAtEnd() {
        return peek().type == EOF;
    }

    private Token peek() {
        return tokens.get(current);
    }
    private Token peekNext(){
        return tokens.get(current + 1);
    }
    private Token previous() {
        return tokens.get(current - 1);
    }

    private void synchronize(){
        advance();

        while(!isAtEnd()){
            if(previous().type == SEMICOLON){
                return;
            }
            switch(peek().type){
                case CLASS:
                case FUN:
                case VAR:
                case FOR:
                case IF:
                case WHILE:
                case PRINT:
                case RETURN:
                    return;
            }

            advance();
        }
    }
}

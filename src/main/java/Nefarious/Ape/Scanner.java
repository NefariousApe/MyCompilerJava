package Nefarious.Ape;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static Nefarious.Ape.TokenType.*;

public class Scanner {

    private static final Map<String, TokenType> keywords;

    static {
        keywords = new HashMap<>();
        keywords.put("and",    AND);
        keywords.put("class",  CLASS);
        keywords.put("else",   ELSE);
        keywords.put("false",  FALSE);
        keywords.put("for",    FOR);
        keywords.put("fun",    FUN);
        keywords.put("if",     IF);
        keywords.put("nil",    NIL);
        keywords.put("or",     OR);
        keywords.put("print",  PRINT);
        keywords.put("return", RETURN);
        keywords.put("super",  SUPER);
        keywords.put("this",   THIS);
        keywords.put("true",   TRUE);
        keywords.put("var",    VAR);
        keywords.put("while",  WHILE);
        keywords.put("break",  BREAK);
    }

    private final String source;
    private final List<Token> tokens = new ArrayList<>();

    private int start = 0;
    private int current = 0;
    private int line = 1;

    private int multiLineCommentCount = 0;


    Scanner(String source) {
        this.source = source;
    }

    List<Token> scanTokens() {
        while (!isAtEnd()) {
            start = current;
            scanToken();
        }
        tokens.add(new Token(EOF, "", null, line));
        return tokens;
    }

    private boolean isAtEnd() {
        return current >= source.length();
    }

    private void scanToken() {
        char c = advance();
        switch (c) {
            case '(': addToken(LEFT_PAREN); break;
            case ')': addToken(RIGHT_PAREN); break;
            case '{': addToken(LEFT_BRACE); break;
            case '}': addToken(RIGHT_BRACE); break;
            case ',': addToken(COMMA); break;
            case '.': addToken(DOT); break;
            case '-': addToken(MINUS); break;
            case '+': addToken(PLUS); break;
            case ';': addToken(SEMICOLON); break;
            case '*': {
                if(match('/')){
                    if (multiLineCommentCount == 0){
                        Lox.error(line, "terminated multiline comment without start");
                    }
                } else {
                    addToken(STAR);
                }

                break;
            }
            case '?': addToken(QUESTION); break;
            case ':': addToken(COLON); break;
            case '!':
                addToken(match('=') ? BANG_EQUAL : BANG);
                break;
            case '=':
                addToken((match('=') ? EQUAL_EQUAL : EQUAL));
                break;
            case '>':
                addToken((match('=') ? GREATER_EQUAL: GREATER));
                break;
            case '<':
                addToken((match('=') ? LESS_EQUAL : LESS));
                break;
            case '/':
                if(match('/')) {
                    // comment for entire line
                    while (peek() != '\n' && !isAtEnd()) {
                        advance();
                    }

                } else if (match('*')){
                    handleMultiLineQuotes();
                }else {
                    addToken(SLASH);
                }
                break;
            case ' ':
            case '\r':
            case '\t':
                break;
            case '\n':
                line++;
                break;
            case '"':
                string();
                break;
            default:
                if (isDigit(c)) {
                    number();
                } else if (isAlpha(c)){
                    identifier();
                }else {
                    Lox.error(line, "Unexpected Character");
                }

                break;
        }
    }

    private void handleMultiLineQuotes() {
        multiLineCommentCount = 1;
        advance();
        advance();
        while (!isAtEnd()) {
            if (peek() == '/' && peekNext() == '*'){
                multiLineCommentCount++;
                advance();
                advance();
            } else if (peek() == '*' && peekNext() == '/'){
                multiLineCommentCount--;
                advance();
                advance();
                if (multiLineCommentCount == 0) {
                    break;
                }
            } else {
                if (peek() == '\n'){
                    line++;

                }
                advance();
            }
        }
        if (multiLineCommentCount != 0) {
            Lox.error(line, "Missing closing comment");
        }
    }

    private void identifier(){
        while (isAlphaNumeric(peek())) {
            advance();
        }

        String text = source.substring(start, current);
        TokenType type = keywords.get(text);
        if (type == null) {
            type = IDENTIFIER;
        }
        addToken(type);
    }

    private boolean isAlpha(char c) {
        return (c >= 'a' && c <= 'z') ||
                (c >= 'A' && c <= 'Z') ||
                c == '_';
    }

    private boolean isAlphaNumeric(char c) {
        return isAlpha(c) || isDigit(c);
    }

    private boolean isDigit(char digit) {
        return digit >= '0' && digit <= '9';
    }

    private void number() {
        while(isDigit(peek())) {
            advance();
        }
        if (peek()== '.' && isDigit(peekNext())) {
            advance();

            while (isDigit(peek())) {
                advance();
            }
        }
        addToken(NUMBER, Double.parseDouble(source.substring(start, current)));
    }

    private char peekNext() {
        if (current + 1 >= source.length()) {
            return '\0';
        }
        return source.charAt(current+1);
    }

    private char peek(){
        if (isAtEnd()) return '\0';
        return source.charAt(current);
    }

    private void string(){
        while(peek() != '"' && !isAtEnd()){
            if (peek() == '\n') {
                line++;
            }
            advance();
        }

        if (isAtEnd()) {
            Lox.error(line, "Unterminated string");
            return;
        }

        advance();

        String value = source.substring(start+1, current-1);
        addToken(STRING, value);
    }



    private boolean match(char expected){
        if (isAtEnd()) {
            return false;
        }
        if (source.charAt(current) != expected) {
            return false;
        }

        current++;
        return true;
    }

    private char advance(){
        return source.charAt(current++);
    }

    private void addToken(TokenType type) {
        addToken(type, null);
    }

    private void addToken(TokenType type, Object literal) {
        String text = source.substring(start, current);
        tokens.add(new Token(type, text, literal, line));
    }
}

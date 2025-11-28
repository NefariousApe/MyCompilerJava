package Nefarious.Ape;

import java.util.ArrayList;
import java.util.List;
import static Nefarious.Ape.TokenType.*;

public class Interpreter implements Expr.Visitor<Object>, Stmt.Visitor<Void> {

    final Enviroment globals = new Enviroment();
    private Enviroment enviroment = globals;
    private int loopDepth = 0;

    Interpreter() {
        globals.define("clock", new Callable() {
            @Override
            public int arity() {
                return 0;
            }

            @Override
            public Object call(Interpreter interpreter, List<Object> arguments) {
                return (double)System.currentTimeMillis() / 1000.0;
            }

            @Override
            public String toString() {
                return "<native fn>";
            }
        });
    }

    void interpret(List<Stmt> statements){
        try{
            for (Stmt stmt : statements) {
                execute(stmt);
            }
        } catch (RuntimeError err){
            Lox.runtimeError(err);
        }
    }

    private void execute(Stmt stmt) {
        stmt.accept(this);
    }

    private String stringify(Object obj) {
        if (obj == null) {
            return "nil";
        }

        if (obj instanceof Double) {
            String text = obj.toString();
            if(text.endsWith(".0")) {
                text = text.substring(0, text.length() - 2);
            }
            return text;
        }

        return obj.toString();
    }

    @Override
    public Object visitAssignExpr(Expr.Assign expr) {
        Object value = evaluate(expr.value);
        enviroment.assign(expr.name, value);
        return value;
    }

    @Override
    public Object visitBinaryExpr(Expr.Binary expr) {
        Object left = evaluate(expr.left);
        Object right = evaluate(expr.right);

        switch (expr.operator.type) {
            case MINUS:
                checkNumberOperand(expr.operator, right);
                return (double) left - (double) right;

            case PLUS:
                if (left instanceof Double && right instanceof Double) {
                    return (double) left + (double) right;
                } else if (left instanceof String || right instanceof String) {
                    if (left instanceof Double) {
                        return Double.toString((Double) left) + right;
                    } else if (right instanceof Double) {
                        return left + Double.toString((Double) right);
                    }
                    if (left instanceof String && right instanceof String) {
                        return (String) left + (String) right;
                    }
                }
                throw new RuntimeError(expr.operator,
                        "Operands must be two numbers or two strings.");

            case SLASH:
                if ((double) right == 0) {
                    throw new RuntimeError(expr.operator, "Cannot divide by 0");
                }
                return (double) left / (double) right;

            case STAR:
                return (double) left * (double) right;

            case GREATER:
                checkNumberOperands(expr.operator, left, right);
                return (double) left > (double) right;

            case GREATER_EQUAL:
                checkNumberOperands(expr.operator, left, right);
                return (double) left >= (double) right;

            case LESS:
                checkNumberOperands(expr.operator, left, right);
                return (double) left < (double) right;

            case LESS_EQUAL:
                checkNumberOperands(expr.operator, left, right);
                return (double) left <= (double) right;

            case BANG_EQUAL:
                checkNumberOperands(expr.operator, left, right);
                return !isEqual(left, right);

            case EQUAL_EQUAL:
                checkNumberOperands(expr.operator, left, right);
                return isEqual(left, right);

            default:
                return null;
        }
    }


    private boolean isEqual(Object a, Object b){
        if (a == null && b == null) {
            return true;
        }
        if (a == null) {
            return false;
        }
        return a.equals(b);
    }

    private void checkNumberOperands(Token operator,
                                     Object left, Object right) {
        if (left instanceof Double && right instanceof Double) return;

        throw new RuntimeError(operator, "Operands must be numbers.");
    }

    private void checkNumberOperand(Token operator, Object operand){
        if (operand instanceof Double) {
            return;
        }
        throw new RuntimeError(operator, "Operand must be a number");
    }

    @Override
    public Object visitGroupingExpr(Expr.Grouping expr) {
        return evaluate(expr.expression);
    }

    @Override
    public Object visitLiteralExpr(Expr.Literal expr) {
        return expr.value;
    }

    @Override
    public Object visitUnaryExpr(Expr.Unary expr) {
        Object right = evaluate(expr.right);

        switch(expr.operator.type){
            case MINUS:
                return -(double)right;
            case BANG:
                return !isTruthy(right);
        }

        return null;
    }

    @Override
    public Object visitCallExpr(Expr.Call expr) {
        Object callee = evaluate(expr.callee);

        List<Object> arguments = new ArrayList<>();
        for (Expr argument : expr.arguments) {
            arguments.add(evaluate(argument));
        }

        if (!(callee instanceof Callable)) {
            throw new RuntimeError(expr.paren, "Can only call functions and classes");
        }

        Callable function = (Callable)callee;
        if (arguments.size() != function.arity()) {
            throw new RuntimeError(expr.paren, "Expected " + function.arity() +
                    " arguments but got " + arguments.size() + " instead.");
        }
        return function.call(this, arguments);
    }

    @Override
    public Object visitLambdaExpr(Expr.Lambda expr) {
        return new Lambda(expr, enviroment);
    }

    @Override
    public Object visitVariableExpr(Expr.Variable expr) {
        return enviroment.get(expr.name);
    }

    private boolean isTruthy(Object obj){
        if (obj == null){
            return false;
        } else if (obj instanceof Boolean){
            return (boolean) obj;
        }
        return true;
    }

    @Override
    public Object visitTernaryExpr(Expr.Ternary expr) {
        Object wasTernaryTrue = evaluate(expr.equality);
        if (wasTernaryTrue instanceof Boolean) {
            if ((boolean) wasTernaryTrue) {
                return evaluate(expr.thenBranch);
            } else {
                return evaluate(expr.elseBranch);
            }
        }
        throw new RuntimeError(expr.operator, "Equality must evaluate to true or false");
    }

    @Override
    public Object visitLogicalExpr(Expr.Logical expr) {
        Object left = evaluate(expr.left);

        if (expr.operator.type == OR) {
            if (isTruthy(left)) {
                return left;
            }
        } else {
            if (!isTruthy(left)) {
                return left;
            }
        }

        return evaluate(expr.right);
    }

    private Object evaluate(Expr expr) {
        return expr.accept(this);
    }

    @Override
    public Void visitExpressionStmt(Stmt.Expression stmt) {
        if (Lox.getConsoleMode()) {
            Object value = evaluate(stmt.expression);
            System.out.println(stringify(value));
            return null;
        }
        evaluate(stmt.expression);

        return null;
    }

    @Override
    public Void visitFunctionStmt(Stmt.Function stmt) {
        Function func = new Function(stmt, enviroment);
        enviroment.define(stmt.name.lexeme, func);
        return null;
    }

    @Override
    public Void visitPrintStmt(Stmt.Print stmt) {
        Object value = evaluate(stmt.expression);
        System.out.println(stringify(value));
        return null;
    }

    @Override
    public Void visitIfStmt(Stmt.If stmt) {
        if (isTruthy(evaluate(stmt.condition))) {
            execute(stmt.thenBranch);
        } else if (stmt.elseBranch != null) {
            execute(stmt.elseBranch);
        }
        return null;
    }

    @Override
    public Void visitWhileStmt(Stmt.While stmt) {

        try {
            loopDepth += 1;
            while(isTruthy(evaluate(stmt.condition))) {
                execute(stmt.body);
            }
        } catch (Break breakValue) {
            return null;
        } finally {
            loopDepth -= 1;
        }

        return null;
    }

    @Override
    public Void visitReturnStmt(Stmt.Return stmt) {
        Object value = null;
        if (stmt.value != null) {
            value = evaluate(stmt.value);
        }
        throw new Return(value);
    }

    @Override
    public Void visitBreakStmt(Stmt.Break stmt) {
        if (loopDepth == 0) {
            throw new RuntimeError(stmt.keyword, "Can only call 'break' in a loop");
        }
        throw new Break();
    }

    @Override
    public Void visitBlockStmt(Stmt.Block stmt) {
        executeBlock(stmt.statements, new Enviroment(enviroment));
        return null;
    }

    void executeBlock(List<Stmt> statements, Enviroment enviroment) {
        Enviroment previous = this.enviroment;
        try {
            this.enviroment = enviroment;

            for (Stmt statement : statements) {
                execute(statement);
            }
        } finally {
            this.enviroment = previous;
        }
    }

    @Override
    public Void visitVarStmt(Stmt.Var stmt) {
        Object value = null;
        if (stmt.initializer != null) {
            value = evaluate(stmt.initializer);
        }

        enviroment.define(stmt.name.lexeme, value);
        return null;
    }
}

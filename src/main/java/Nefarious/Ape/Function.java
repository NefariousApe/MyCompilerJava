package Nefarious.Ape;

import java.util.List;

public class Function implements Callable {
    private final Stmt.Function declaration;
    private final Enviroment closure;
    Function(Stmt.Function declaration, Enviroment closure) {
        this.declaration = declaration;
        this.closure = closure;
    }

    @Override
    public int arity() {
        return declaration.params.size();
    }

    @Override
    public Object call(Interpreter interpreter, List<Object> arguments) {
        Enviroment enviroment = new Enviroment(closure);

        for (int i = 0; i < declaration.params.size(); i++) {
            enviroment.define(declaration.params.get(i).lexeme, arguments.get(i));
        }

        try {
            interpreter.executeBlock(declaration.body, enviroment);
        } catch (Return returnValue) {
            return returnValue.value;
        }


        return null;
    }

    @Override
    public String toString() {
        return "<fn " + declaration.name.lexeme + ">";
    }
}

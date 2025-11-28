package Nefarious.Ape;

import java.util.HashMap;

public class Enviroment {
    final Enviroment parent;

    Enviroment() {
        parent = null;
    }

    Enviroment(Enviroment parent) {
        this.parent = parent;
    }

    private final HashMap<String, Object> values = new HashMap<>();

    void define(String name, Object value){
        values.put(name, value);
    }

    Object get(Token name){
        if (values.containsKey(name.lexeme)){
            return values.get(name.lexeme);
        }

        if (parent != null) {
            return parent.get(name);
        }

        throw new RuntimeError(name, "Undefined variable '"+ name.lexeme + "'.");
    }

    void assign(Token name, Object value) {
        if (values.containsKey(name.lexeme)){
            values.put(name.lexeme, value);
            return;
        }

        if (parent != null) {
            parent.assign(name, value);
            return;
        }

        throw new RuntimeError(name, "Undefined variable '"+name.lexeme+"'.");
    }
}

package tool;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

public class GenerateHelper {
    public static void main(String[] args) throws IOException {
        if (args.length != 1) {
            System.err.println("usage: generate_help <output directory>");
            System.exit(64);
        }
        String outputDir = args[0];
        String[] array = {
                "Assign   : Token name, Expr value",
                "Binary   : Expr left, Token operator, Expr right",
                "Ternary  : Expr equality, Token operator, Expr thenBranch, Expr elseBranch",
                "Logical  : Expr left, Token operator, Expr right",
                "Grouping : Expr expression",
                "Literal  : Object value",
                "Unary    : Token operator, Expr right",
                "Call     : Expr callee, Token paren, List<Expr> arguments",
                "Lambda   : List<Token> params, List<Stmt> body",
                "Variable : Token name"
        };
        defineAst(outputDir, "Expr", List.of(array));
        defineAst(outputDir, "Stmt", Arrays.asList(
                "Block      : List<Stmt> statements",
                "Expression : Expr expression",
                "Function   : Token name, List<Token> params, List<Stmt> body",
                "If         : Expr condition, Stmt thenBranch, Stmt elseBranch",
                "Print      : Expr expression",
                "Var        : Token name, Expr initializer",
                "While      : Expr condition, Stmt body",
                "Return     : Token keyword, Expr value",
                "Break      : Token keyword"
        ));
    }

    private static void defineAst(String outputDir, String baseName, List<String> types) throws IOException {
        String path = outputDir + "/" + baseName + ".java";
        PrintWriter writer = new PrintWriter(path, StandardCharsets.UTF_8);

        writer.println("package Nefarious.Ape;");
        writer.println();
        writer.println("import java.util.List;");
        writer.println();
        writer.println("abstract class "+ baseName + "{");

        // Generates the code for the visitor pattern
        defineVisitor(writer, baseName, types);

        // Generates all the non terminal shtuff
        for (String type : types) {
            String[] parts = type.split(":");
            String className = parts[0].trim();
            String fields = parts.length > 1 ? parts[1].trim() : "";
            defineType(writer, baseName, className, fields);
        }

        writer.println();
        writer.println(" abstract<R> R accept(Visitor<R> visitor);");

        writer.println("}");
        writer.close();
    }

    private static void defineVisitor(PrintWriter writer, String baseName, List<String> types) {
        writer.println("    interface Visitor<R> {");

        for (String type: types){
            String typeName = type.split(":")[0].trim();
            writer.println("    R visit" + typeName + baseName + "("+typeName + " " + baseName.toLowerCase() +");");
        }

        writer.println("    }");
    }

    private static void defineType(
            PrintWriter writer, String baseName,
            String className, String fieldList) {
        writer.println("  public static class " + className + " extends " +
                baseName + " {");

        // Constructor.
        writer.print("    " + className + "(");
        if (!fieldList.isEmpty()) writer.print(fieldList);
        writer.println(") {");

        if (!fieldList.isEmpty()) {
            // Store parameters in fields.
            String[] fields = fieldList.split(", ");
            for (String field : fields) {
                String name = field.split(" ")[1];
                writer.println("      this." + name + " = " + name + ";");
            }
        }
        writer.println("    }");

        writer.println();
        writer.println("    @Override");
        writer.println("    <R> R accept(Visitor<R> visitor) {");
        writer.println("      return visitor.visit" +
                className + baseName + "(this);");
        writer.println("    }");

        // Fields.
        writer.println();
        if (!fieldList.isEmpty()) {
            for (String field : fieldList.split(", ")) {
                writer.println("    final " + field + ";");
            }
            writer.println();
        }

        writer.println("  }");
    }
}


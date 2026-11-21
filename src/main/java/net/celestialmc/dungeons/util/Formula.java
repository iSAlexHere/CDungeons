package net.celestialmc.dungeons.util;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Small, dependency-free math expression evaluator used for every configurable formula
 * (enchant costs, xp curves, rebirth multipliers...).
 *
 * <p>Supports {@code + - * / % ^}, parentheses, named variables and the functions
 * {@code min, max, floor, ceil, round, sqrt, abs, log, log10, pow}. The expression is parsed
 * once into a tree of lambdas, so evaluating it on the hot path is cheap and thread-safe.</p>
 */
public final class Formula {

    @FunctionalInterface
    private interface Node {
        double eval(Map<String, Double> vars);
    }

    private final String source;
    private final Node root;

    private Formula(String source, Node root) {
        this.source = source;
        this.root = root;
    }

    /** @throws IllegalArgumentException if the expression is malformed */
    public static Formula parse(String expression) {
        if (expression == null || expression.isBlank()) throw new IllegalArgumentException("empty formula");
        Parser parser = new Parser(expression);
        Node node = parser.parseExpression();
        parser.skipSpaces();
        if (parser.pos < parser.src.length()) {
            throw new IllegalArgumentException("unexpected '" + parser.src.charAt(parser.pos) + "' at " + parser.pos + " in: " + expression);
        }
        return new Formula(expression, node);
    }

    public static Formula constant(double value) {
        return new Formula(String.valueOf(value), vars -> value);
    }

    public String source() {
        return source;
    }

    public double eval(Map<String, Double> vars) {
        double result = root.eval(vars);
        return Double.isNaN(result) ? 0 : result;
    }

    /** Convenience overload: {@code eval("level", 5, "base", 100)}. */
    public double eval(Object... keyValues) {
        Map<String, Double> vars = new HashMap<>(keyValues.length);
        for (int i = 0; i + 1 < keyValues.length; i += 2) {
            vars.put(String.valueOf(keyValues[i]), ((Number) keyValues[i + 1]).doubleValue());
        }
        return eval(vars);
    }

    @Override
    public String toString() {
        return source;
    }

    /** Recursive descent parser. Precedence: unary minus &lt; ^ (right assoc) &lt; * / % &lt; + -. */
    private static final class Parser {
        private final String src;
        private int pos;

        Parser(String src) {
            this.src = src;
        }

        void skipSpaces() {
            while (pos < src.length() && Character.isWhitespace(src.charAt(pos))) pos++;
        }

        boolean eat(char c) {
            skipSpaces();
            if (pos < src.length() && src.charAt(pos) == c) {
                pos++;
                return true;
            }
            return false;
        }

        Node parseExpression() {
            Node left = parseTerm();
            while (true) {
                if (eat('+')) {
                    Node a = left, b = parseTerm();
                    left = v -> a.eval(v) + b.eval(v);
                } else if (eat('-')) {
                    Node a = left, b = parseTerm();
                    left = v -> a.eval(v) - b.eval(v);
                } else {
                    return left;
                }
            }
        }

        Node parseTerm() {
            Node left = parseUnary();
            while (true) {
                if (eat('*')) {
                    Node a = left, b = parseUnary();
                    left = v -> a.eval(v) * b.eval(v);
                } else if (eat('/')) {
                    Node a = left, b = parseUnary();
                    left = v -> {
                        double d = b.eval(v);
                        return d == 0 ? 0 : a.eval(v) / d;
                    };
                } else if (eat('%')) {
                    Node a = left, b = parseUnary();
                    left = v -> {
                        double d = b.eval(v);
                        return d == 0 ? 0 : a.eval(v) % d;
                    };
                } else {
                    return left;
                }
            }
        }

        Node parseUnary() {
            if (eat('-')) {
                Node a = parseUnary();
                return v -> -a.eval(v);
            }
            if (eat('+')) return parseUnary();
            return parsePower();
        }

        Node parsePower() {
            Node base = parsePrimary();
            if (eat('^')) {
                Node exp = parseUnary();
                return v -> Math.pow(base.eval(v), exp.eval(v));
            }
            return base;
        }

        Node parsePrimary() {
            skipSpaces();
            if (pos >= src.length()) throw new IllegalArgumentException("unexpected end of formula: " + src);
            char c = src.charAt(pos);
            if (c == '(') {
                pos++;
                Node inner = parseExpression();
                if (!eat(')')) throw new IllegalArgumentException("missing ')' in: " + src);
                return inner;
            }
            if (Character.isDigit(c) || c == '.') {
                int start = pos;
                while (pos < src.length()) {
                    char ch = src.charAt(pos);
                    boolean exponentSign = (ch == '+' || ch == '-') && pos > start
                            && (src.charAt(pos - 1) == 'e' || src.charAt(pos - 1) == 'E');
                    boolean exponent = (ch == 'e' || ch == 'E') && pos + 1 < src.length()
                            && (Character.isDigit(src.charAt(pos + 1)) || src.charAt(pos + 1) == '-' || src.charAt(pos + 1) == '+');
                    if (Character.isDigit(ch) || ch == '.' || exponent || exponentSign) pos++;
                    else break;
                }
                double value;
                try {
                    value = Double.parseDouble(src.substring(start, pos));
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("bad number '" + src.substring(start, pos) + "' in: " + src);
                }
                return v -> value;
            }
            if (Character.isLetter(c) || c == '_') {
                int start = pos;
                while (pos < src.length() && (Character.isLetterOrDigit(src.charAt(pos)) || src.charAt(pos) == '_')) pos++;
                String name = src.substring(start, pos).toLowerCase();
                if (eat('(')) {
                    List<Node> args = new ArrayList<>();
                    if (!eat(')')) {
                        do {
                            args.add(parseExpression());
                        } while (eat(','));
                        if (!eat(')')) throw new IllegalArgumentException("missing ')' after " + name + " in: " + src);
                    }
                    return function(name, args);
                }
                return v -> {
                    Double value = v.get(name);
                    return value == null ? 0 : value;
                };
            }
            throw new IllegalArgumentException("unexpected '" + c + "' at " + pos + " in: " + src);
        }

        Node function(String name, List<Node> args) {
            int n = args.size();
            Node a = n > 0 ? args.get(0) : null;
            Node b = n > 1 ? args.get(1) : null;
            switch (name) {
                case "min", "max", "pow" -> {
                    if (n != 2) throw new IllegalArgumentException(name + "() needs 2 arguments in: " + src);
                }
                default -> {
                    if (n != 1) throw new IllegalArgumentException(name + "() needs 1 argument in: " + src);
                }
            }
            return switch (name) {
                case "min" -> v -> Math.min(a.eval(v), b.eval(v));
                case "max" -> v -> Math.max(a.eval(v), b.eval(v));
                case "pow" -> v -> Math.pow(a.eval(v), b.eval(v));
                case "floor" -> v -> Math.floor(a.eval(v));
                case "ceil" -> v -> Math.ceil(a.eval(v));
                case "round" -> v -> Math.rint(a.eval(v));
                case "sqrt" -> v -> Math.sqrt(Math.max(0, a.eval(v)));
                case "abs" -> v -> Math.abs(a.eval(v));
                case "log" -> v -> Math.log(Math.max(Double.MIN_VALUE, a.eval(v)));
                case "log10" -> v -> Math.log10(Math.max(Double.MIN_VALUE, a.eval(v)));
                default -> throw new IllegalArgumentException("unknown function " + name + "() in: " + src);
            };
        }
    }
}

package com.gym.algorithms;

import com.gym.ds.CustomStack;

/** Stack application: converts infix expressions to postfix. */
public class InfixToPostfix {

    private static int precedence(char op) {
        switch (op) {
            case '+': case '-': return 1;
            case '*': case '/': return 2;
            case '^': return 3;
            default: return -1;
        }
    }

    private static boolean isOperator(char c) {
        return c == '+' || c == '-' || c == '*' || c == '/' || c == '^';
    }

    public static String convert(String infix) {
        StringBuilder output = new StringBuilder();
        CustomStack<Character> ops = new CustomStack<>();

        for (char c : infix.toCharArray()) {
            if (Character.isWhitespace(c)) continue;

            if (Character.isLetterOrDigit(c)) {
                output.append(c);
            } else if (c == '(') {
                ops.push(c);
            } else if (c == ')') {
                while (!ops.isEmpty() && ops.peek() != '(') {
                    output.append(ops.pop());
                }
                if (!ops.isEmpty()) ops.pop();
            } else if (isOperator(c)) {
                while (!ops.isEmpty() && ops.peek() != '('
                        && precedence(ops.peek()) >= precedence(c)) {
                    output.append(ops.pop());
                }
                ops.push(c);
            }
        }
        while (!ops.isEmpty()) {
            output.append(ops.pop());
        }
        return output.toString();
    }
}

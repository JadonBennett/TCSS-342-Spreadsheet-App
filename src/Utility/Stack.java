package src.Utility;

import java.util.ArrayDeque;

/**
 * Stack implementation using an ArrayDeque.
 * @author Jadon Bennett
 */
public class Stack {

    /**
     * An internal data structure used to store elements
     * in the Stack implementation. Using an ArrayDeque.
     */
    private final ArrayDeque<Object> deque = new ArrayDeque<>();

    /**
     * Pushes an element onto the top of the stack.
     *
     * @param theElem the element to be added to the stack
     */
    public void push(Object theElem) {
        deque.push(theElem);
    }

    /**
     * Retrieves, but does not remove, the object at the top of the stack.
     * Throws a runtime exception if the stack is empty.
     *
     * @return the object at the top of the stack
     * @throws RuntimeException if the stack is empty
     */
    public Object top() {
        if (isEmpty()) {
            throw new RuntimeException("Stack underflow on top()");
        }
        return deque.peek();
    }

    /**
     * Removes the object at the top of the stack.
     *
     * @throws RuntimeException if the stack is empty
     */
    public void pop() {
        if (isEmpty()) {
            throw new RuntimeException("Stack underflow on pop()");
        }
        deque.pop();
    }

    /**
     * Retrieves and removes the object at the top of the stack.
     *
     * @return the object that was at the top of the stack
     * @throws RuntimeException if the stack is empty
     */
    public Object topAndPop() {
        if (isEmpty()) throw new RuntimeException("Stack underflow on topAndPop()");
        return deque.pop();
    }

    /**
     * Checks if the stack is empty.
     *
     * @return true if the stack is empty, false otherwise
     */
    public boolean isEmpty() {
        return deque.isEmpty();
    }

    /**
     * Removes all elements from the stack, leaving it empty.
     */
    public void makeEmpty() {
        deque.clear();
    }
}
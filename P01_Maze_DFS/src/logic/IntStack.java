package logic;

public class IntStack {
    private int[] data;
    private int top;

    public IntStack(int initialCapacity) {
        this.data = new int[Math.max(16, initialCapacity)];
        this.top = -1;
    }

    public void push(int value) {
        if (top + 1 == data.length) {
            grow();
        }
        data[++top] = value;
    }

    public int pop() {
        if (isEmpty()) {
            throw new IllegalStateException("Stack is empty");
        }
        return data[top--];
    }

    public int peek() {
        if (isEmpty()) {
            throw new IllegalStateException("Stack is empty");
        }
        return data[top];
    }

    public boolean isEmpty() {
        return top < 0;
    }

    public int size() {
        return top + 1;
    }

    private void grow() {
        int[] next = new int[data.length * 2];
        System.arraycopy(data, 0, next, 0, data.length);
        data = next;
    }
}
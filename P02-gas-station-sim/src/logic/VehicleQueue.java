package logic;

public class VehicleQueue {
    private Vehicle[] data;
    private int head;
    private int tail;
    private int size;

    public VehicleQueue(int initialCapacity) {
        this.data = new Vehicle[Math.max(16, initialCapacity)];
    }

    public void enqueue(Vehicle v) {
        if (size == data.length) {
            grow();
        }
        data[tail] = v;
        tail = (tail + 1) % data.length;
        size++;
    }

    public Vehicle dequeue() {
        if (isEmpty()) {
            throw new IllegalStateException("Queue is empty");
        }
        Vehicle v = data[head];
        data[head] = null;
        head = (head + 1) % data.length;
        size--;
        return v;
    }

    public Vehicle peek() {
        if (isEmpty()) {
            throw new IllegalStateException("Queue is empty");
        }
        return data[head];
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public int size() {
        return size;
    }

    public int capacity() {
        return data.length;
    }

    public int headIndex() {
        return head;
    }

    public int tailIndex() {
        return tail;
    }

    public Vehicle[] snapshot() {
        Vehicle[] copy = new Vehicle[size];
        for (int i = 0; i < size; i++) {
            copy[i] = data[(head + i) % data.length];
        }
        return copy;
    }

    private void grow() {
        Vehicle[] next = new Vehicle[data.length * 2];
        for (int i = 0; i < size; i++) {
            next[i] = data[(head + i) % data.length];
        }
        data = next;
        head = 0;
        tail = size;
    }
}
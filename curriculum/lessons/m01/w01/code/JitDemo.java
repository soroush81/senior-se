/**
 * Day 5: JIT. Watch the same work get faster as HotSpot compiles it,
 * then watch a speculative optimization get thrown away when a new type appears.
 *
 * java JitDemo
 * java -XX:+PrintCompilation JitDemo | grep -E "JitDemo::total|made not entrant"
 * java -Xint JitDemo        (interpreter only, for comparison)
 */
public class JitDemo {
    interface Shape { double area(); }
    record Square(double s) implements Shape { public double area() { return s * s; } }
    record Circle(double r) implements Shape { public double area() { return Math.PI * r * r; } }

    static double total(Shape[] shapes) {
        double sum = 0;
        for (Shape s : shapes) sum += s.area();   // call site: only Square seen at first
        return sum;
    }

    static long timeBatch(Shape[] shapes, int reps) {
        long start = System.nanoTime();
        double sink = 0;
        for (int i = 0; i < reps; i++) sink += total(shapes);
        if (sink == 42) System.out.println("unlikely");    // keep the result alive
        return (System.nanoTime() - start) / 1_000;        // microseconds
    }

    public static void main(String[] args) {
        Shape[] squares = new Shape[1_000];
        for (int i = 0; i < squares.length; i++) squares[i] = new Square(i);

        for (int batch = 0; batch < 8; batch++) {
            System.out.printf("batch %d (squares only): %,d us%n", batch, timeBatch(squares, 200));
        }

        Shape[] mixed = squares.clone();
        for (int i = 0; i < mixed.length; i += 2) mixed[i] = new Circle(i);
        System.out.println("--- a second Shape type appears at the call site ---");
        for (int batch = 0; batch < 4; batch++) {
            System.out.printf("batch %d (mixed): %,d us%n", batch, timeBatch(mixed, 200));
        }
    }
}

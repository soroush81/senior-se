import java.lang.management.ManagementFactory;

public class Escape {
    record Point(int x, int y) {}

    static long distanceSquared(int a, int b) {
        Point p = new Point(a, b);          // never leaves this method: a NoEscape candidate
        return (long) p.x() * p.x() + (long) p.y() * p.y();
    }

    public static void main(String[] args) {
        var bean = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
        long sum = 0;
        for (int round = 0; round < 5; round++) {
            long before = bean.getCurrentThreadAllocatedBytes();
            for (int i = 0; i < 10_000_000; i++) {
                sum += distanceSquared(i, i + 1);
            }
            long after = bean.getCurrentThreadAllocatedBytes();
            System.out.printf("round %d: allocated %,d bytes%n", round, after - before);
        }
        System.out.println(sum);
    }
}

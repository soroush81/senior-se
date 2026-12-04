public class JvmTour {
    static int depth = 0;

    static void recurse() {          // each call pushes a new frame on this thread's JVM stack
        depth++;
        recurse();
    }

    static int add(int a, int b) {   // locals a, b live in the frame's local variable array
        int sum = a + b;             // computed on the frame's operand stack
        return sum;
    }

    public static void main(String[] args) throws Exception {
        System.out.println("add = " + add(2, 3));

        Thread t = new Thread(() -> {
            try { recurse(); }
            catch (StackOverflowError e) { System.out.println("StackOverflowError at depth ~" + depth); }
        });
        t.start();
        t.join();

        Runtime rt = Runtime.getRuntime();
        System.out.printf("heap max = %d MB, total = %d MB, free = %d MB%n",
                rt.maxMemory() >> 20, rt.totalMemory() >> 20, rt.freeMemory() >> 20);
    }
}

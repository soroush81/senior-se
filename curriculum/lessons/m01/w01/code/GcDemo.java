import java.util.ArrayList;
import java.util.List;

/** Short-lived garbage plus a slowly growing set of long-lived objects. Run with -Xlog:gc. */
public class GcDemo {
    static final List<byte[]> longLived = new ArrayList<>();

    public static void main(String[] args) {
        long start = System.nanoTime();
        long checksum = 0;
        for (int i = 0; i < 2_000_000; i++) {
            byte[] temp = new byte[1024];          // dies young: most objects look like this
            temp[i % 1024] = (byte) i;
            checksum += temp[i % 1024];
            if (i % 1000 == 0) {
                longLived.add(new byte[16 * 1024]); // survives: ~2,000 x 16 KB ≈ 31 MB kept
            }
        }
        long ms = (System.nanoTime() - start) / 1_000_000;
        System.out.printf("done in %d ms, kept %d objects, checksum %d%n", ms, longLived.size(), checksum);
    }
}

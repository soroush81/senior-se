import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.infra.Blackhole;

import java.util.concurrent.TimeUnit;

/** Day 5: why naive benchmarks lie. The JIT removes work whose result is never used. */
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 3, time = 1)
@Measurement(iterations = 3, time = 1)
@Fork(1)
@State(Scope.Thread)
public class DeadCodeBenchmark {
    double x = Math.PI;

    @Benchmark
    public void baseline() {
        // empty: the cost of the benchmark harness itself
    }

    @Benchmark
    public void wrong() {
        Math.log(x);               // result unused: the JIT may eliminate it
    }

    @Benchmark
    public double right() {
        return Math.log(x);        // returned: JMH consumes it, so it can't be eliminated
    }

    @Benchmark
    public void rightBlackhole(Blackhole bh) {
        bh.consume(Math.log(x));   // explicit sink for several results
    }
}

package strategicfarming;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import strategicfarming.service.BenchmarkService;

@Component
public class BenchmarkRunner implements CommandLineRunner {

    private final BenchmarkService benchmarkService;

    public BenchmarkRunner(BenchmarkService benchmarkService) {
        this.benchmarkService = benchmarkService;
    }

    @Override
    public void run(String... args) {
        benchmarkService.runCyclicBenchmark();
    }
}

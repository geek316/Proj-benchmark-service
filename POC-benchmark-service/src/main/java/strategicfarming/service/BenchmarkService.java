package strategicfarming.service;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Service;
import strategicfarming.client.GrpcApiClient;
import strategicfarming.client.RestApiClient;
import strategicfarming.dto.ProductBatchRequestDTO;
import strategicfarming.dto.ProductCommandDTO;
import strategicfarming.grpc.Product;
import strategicfarming.grpc.ProductBatchRequest;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.IntStream;

@Service
public class BenchmarkService {

    private final RestApiClient restClient;
    private final GrpcApiClient grpcClient;
    private final MeterRegistry meterRegistry;

    public BenchmarkService(
            RestApiClient restClient,
            GrpcApiClient grpcClient,
            MeterRegistry meterRegistry) {
        this.restClient = restClient;
        this.grpcClient = grpcClient;
        this.meterRegistry = meterRegistry;
    }

    public void runBatchBenchmarks() {

        List<Integer> batchSizes =
                List.of(1, 5, 10, 50, 100, 500, 1000, 5000, 10000);

        System.out.println("Batch | REST(µs) | gRPC(µs) | Faster | Winner");
        System.out.println("---------------------------------------------");

        for (Integer size : batchSizes) {

            ProductBatchRequestDTO restReq =
                    buildRestBatchRequest(size);

            ProductBatchRequest grpcReq =
                    buildGrpcBatchRequest(size);

            warmup(restReq, grpcReq, size);

            long restTime = percentile95Rest(restReq, size);
            long grpcTime = percentile95Grpc(grpcReq, size);
            double ratio = grpcTime == 0 ? 0 : (double) restTime / grpcTime;
            String winner = restTime < grpcTime ? "REST" : "gRPC";

            System.out.printf("%5d | %8d | %8d | %6.2fx | %s%n",
                    size, restTime, grpcTime, ratio, winner);

        }
    }

    private ProductBatchRequestDTO buildRestBatchRequest(int size) {

        List<ProductCommandDTO> list =
                IntStream.range(0, size)
                        .mapToObj(i ->
                                new ProductCommandDTO(
                                        String.valueOf(i),
                                        "Product-" + i,
                                        "PLANT1",
                                        "TYPE1",
                                        BigDecimal.valueOf(100),
                                        "USD"
                                ))
                        .toList();

        return new ProductBatchRequestDTO(list);
    }


    private ProductBatchRequest buildGrpcBatchRequest(int size) {

        ProductBatchRequest.Builder builder =
                ProductBatchRequest.newBuilder();

        for (int i = 0; i < size; i++) {
            builder.addProducts(
                    Product.newBuilder()
                            .setMaterialCode(String.valueOf(i))
                            .setDescription("Product-" + i)
                            .setPlant("PLANT1")
                            .setMaterialType("TYPE1")
                            .setPrice(100)
                            .setCurrency("USD")
                            .build()
            );
        }
        return builder.build();
    }

    private void warmup(
            ProductBatchRequestDTO restReq,
            ProductBatchRequest grpcReq, Integer size) {

        for (int i = 0; i < 2; i++) {
            testRest(restReq, size);
            testGrpc(grpcReq, size);
        }
    }

    private long percentile95Rest(ProductBatchRequestDTO req, int size) {
        List<Long> times = new ArrayList<>();

        for (int i = 0; i < 20; i++) {
            times.add(testRest(req, size));
        }

        Collections.sort(times);
        return times.get((int)(times.size() * 0.95));
    }

    private long percentile95Grpc(ProductBatchRequest req, int size) {
        List<Long> times = new ArrayList<>();

        for (int i = 0; i < 20; i++) {
            times.add(testGrpc(req, size));
        }

        Collections.sort(times);
        return times.get((int)(times.size() * 0.95));
    }


    public long testRest(ProductBatchRequestDTO req, int batchSize) {

        Timer.Sample sample = Timer.start(meterRegistry);

        long start = System.nanoTime();
        restClient.processProducts(req);
        long duration = System.nanoTime() - start;

        sample.stop(
                Timer.builder("benchmark.latency")
                        .tag("protocol", "rest")
                        .tag("batch", String.valueOf(batchSize))
                        .register(meterRegistry)
        );

        return duration / 1_000; // microseconds
    }

    public long testGrpc(ProductBatchRequest req, int batchSize) {

        Timer.Sample sample = Timer.start(meterRegistry);

        long start = System.nanoTime();
        grpcClient.processProducts(req);
        long duration = System.nanoTime() - start;

        sample.stop(
                Timer.builder("benchmark.latency")
                        .tag("protocol", "grpc")
                        .tag("batch", String.valueOf(batchSize))
                        .register(meterRegistry)
        );

        return duration / 1_000;
    }

}


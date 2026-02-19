package strategicfarming.service;

import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import strategicfarming.client.GrpcApiClient;
import strategicfarming.client.RestApiClient;
import strategicfarming.dto.ProductBatchRequestDTO;
import strategicfarming.dto.ProductCommandDTO;
import strategicfarming.grpc.Product;
import strategicfarming.grpc.ProductBatchRequest;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

@Service
public class BenchmarkService {

    private final RestApiClient restClient;
    private final GrpcApiClient grpcClient;
    private final MeterRegistry meterRegistry;
    private final List<Integer> batchSizes =
            List.of(50, 100, 200, 300, 400, 500, 800, 1000);
    private int currentIndex = 0;

    public BenchmarkService(
            RestApiClient restClient,
            GrpcApiClient grpcClient,
            MeterRegistry meterRegistry) {
        this.restClient = restClient;
        this.grpcClient = grpcClient;
        this.meterRegistry = meterRegistry;
    }

    @Scheduled(fixedDelay = 3000)
    public void runCyclicBenchmark() {

        int size = batchSizes.get(currentIndex);

        ProductBatchRequestDTO restReq = buildRestBatchRequest(size);
        ProductBatchRequest grpcReq = buildGrpcBatchRequest(size);

        warmup(restReq, grpcReq);

        long restTime = executeRestLoad(restReq, size);
        long grpcTime = executeGrpcLoad(grpcReq, size);
        double ratio = grpcTime == 0 ? 0 : (double) restTime / grpcTime;
        String winner = restTime < grpcTime ? "REST" : "gRPC";

        System.out.printf(
                "Batch=%5d | REST=%8d µs | gRPC=%8d µs | Ratio=%5.2fx | Winner=%s%n",
                size, restTime, grpcTime, ratio, winner
        );


        currentIndex = (currentIndex + 1) % batchSizes.size();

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
            ProductBatchRequest grpcReq) {

        for (int i = 0; i < 5; i++) {
            callRest(restReq);
            callGrpc(grpcReq);
        }
    }

    private long callRest(ProductBatchRequestDTO req) {
        long start = System.nanoTime();
        restClient.processProducts(req);
        return System.nanoTime() - start;
    }


    private long callGrpc(ProductBatchRequest req) {
        long start = System.nanoTime();
        grpcClient.processProducts(req);
        return System.nanoTime() - start;
    }


    private long executeRestLoad(ProductBatchRequestDTO req, int size) {
        return (long) IntStream.range(0, 30)
                .mapToLong(i -> testRest(req, size))
                .average()
                .orElse(0);
    }

    private long executeGrpcLoad(ProductBatchRequest req, int size) {
        return (long) IntStream.range(0, 30)
                .mapToLong(i -> testGrpc(req, size))
                .average()
                .orElse(0);
    }


    public long testRest(ProductBatchRequestDTO req, int batchSize) {

        long start = System.nanoTime();
        restClient.processProducts(req);
        long duration = System.nanoTime() - start;

        meterRegistry.timer(
                "benchmark.latency",
                "protocol", "rest",
                "batch", String.valueOf(batchSize)
        ).record(duration, TimeUnit.NANOSECONDS);

        return duration / 1_000; // microseconds
    }

    public long testGrpc(ProductBatchRequest req, int batchSize) {

        long start = System.nanoTime();
        grpcClient.processProducts(req);
        long duration = System.nanoTime() - start;

        meterRegistry.timer(
                "benchmark.latency",
                "protocol", "grpc",
                "batch", String.valueOf(batchSize)
        ).record(duration, TimeUnit.NANOSECONDS);

        return duration / 1_000;
    }

}


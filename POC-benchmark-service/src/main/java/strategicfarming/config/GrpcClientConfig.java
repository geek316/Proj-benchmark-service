package strategicfarming.config;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import strategicfarming.grpc.ProductServiceGrpc;

@Configuration
public class GrpcClientConfig {

    @Bean
    public ManagedChannel managedChannel(
            @Value("${benchmark.api.grpc-host}") String host,
            @Value("${benchmark.api.grpc-port}") int port) {

        return ManagedChannelBuilder
                .forAddress(host, port)
                .usePlaintext()
                .build();
    }

    @Bean
    public ProductServiceGrpc.ProductServiceBlockingStub productStub(
            ManagedChannel channel) {

        return ProductServiceGrpc.newBlockingStub(channel);
    }
}


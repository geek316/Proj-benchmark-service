package strategicfarming.client;

import org.springframework.stereotype.Service;
import strategicfarming.grpc.ProductBatchRequest;
import strategicfarming.grpc.ProductServiceGrpc;

@Service
public class GrpcApiClient {

    private final ProductServiceGrpc.ProductServiceBlockingStub stub;

    public GrpcApiClient(
            ProductServiceGrpc.ProductServiceBlockingStub stub) {
        this.stub = stub;
    }

    public void processProducts(ProductBatchRequest request) {
        stub.processProducts(request);
    }
}


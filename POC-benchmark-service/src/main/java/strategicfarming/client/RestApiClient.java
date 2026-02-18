package strategicfarming.client;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import strategicfarming.dto.ProductBatchRequestDTO;

@Service
public class RestApiClient {

    private final WebClient webClient;

    public RestApiClient(WebClient webClient) {
        this.webClient = webClient;
    }

    public void processProducts(ProductBatchRequestDTO request) {

        webClient.post()
                .uri("/api/v1/products/process")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .retrieve()
                .bodyToMono(Void.class)
                .block(); // benchmark needs completion
    }
}


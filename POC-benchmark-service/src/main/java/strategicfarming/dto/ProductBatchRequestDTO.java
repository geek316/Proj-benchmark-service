package strategicfarming.dto;

import java.util.List;

public record ProductBatchRequestDTO(
        List<ProductCommandDTO> products
) {
}

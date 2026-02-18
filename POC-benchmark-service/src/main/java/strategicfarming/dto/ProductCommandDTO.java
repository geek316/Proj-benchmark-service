package strategicfarming.dto;

import java.math.BigDecimal;

public record ProductCommandDTO(
        String materialCode,
        String description,
        String plant,
        String materialType,
        BigDecimal price,
        String currency
) {
}

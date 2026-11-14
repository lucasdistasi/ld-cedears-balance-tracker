package com.distasilucas.model.response.insights;

import java.util.List;

public record TopCedearsResponse(
        List<TopCedearResponse> ars,
        List<TopCedearResponse> usd
) {
}

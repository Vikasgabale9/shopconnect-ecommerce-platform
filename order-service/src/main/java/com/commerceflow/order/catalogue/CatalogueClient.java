package com.commerceflow.order.catalogue;

import com.commerceflow.order.exception.CatalogueUnavailableException;
import com.commerceflow.order.exception.InvalidOrderException;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.*;

@Component
public class CatalogueClient {
    private final RestClient restClient;

    public CatalogueClient(RestClient.Builder builder,
                           @Value("${commerceflow.catalogue.base-url}") String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    public CatalogueProduct getActiveProduct(UUID productId) {
        try {
            CatalogueProduct product = restClient.get()
                    .uri("/api/products/{id}", productId)
                    .retrieve()
                    .body(CatalogueProduct.class);
            if (product == null || !"ACTIVE".equals(product.status())) {
                throw new InvalidOrderException("Product is unavailable for ordering: " + productId);
            }
            return product;
        } catch (HttpClientErrorException.NotFound ex) {
            throw new InvalidOrderException("Product not found: " + productId);
        } catch (InvalidOrderException ex) {
            throw ex;
        } catch (RestClientException ex) {
            throw new CatalogueUnavailableException("Product catalogue is unavailable; retry the order request");
        }
    }
}

package com.soa.workflow.client;

import com.soa.workflow.dto.ProductDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * REST client communicating with Product Service (Lab 3 - Port 8081).
 */
@Service
public class ProductServiceClient extends BaseServiceClient {

    public ProductServiceClient(RestClient restClient,
            @Value("${product.service.base-url:http://localhost:8081}") String productBaseUrl) {
        super(restClient, productBaseUrl, "Product Service", "product_service_8081");
    }

    public List<ProductDto> getAllProducts() {
        return execute("lấy danh sách sản phẩm", () -> {
            List<ProductDto> products = restClient.get()
                    .uri(baseUrl + "/products")
                    .header(HttpHeaders.AUTHORIZATION, requireBearerHeader())
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<ProductDto>>() {});
            return products != null ? products : List.of();
        });
    }

    public ProductDto getProductById(Integer id) {
        return execute("truy vấn sản phẩm ID = " + id, () -> {
            ProductDto product = restClient.get()
                    .uri(baseUrl + "/products/{id}", id)
                    .header(HttpHeaders.AUTHORIZATION, requireBearerHeader())
                    .retrieve()
                    .body(ProductDto.class);
            return requireNonNull(product, 404, "Không tìm thấy sản phẩm với ID = " + id);
        });
    }

    /**
     * Calls PUT /products/{id} to update product stock quantity while preserving name, description, and price.
     */
    public ProductDto updateProductQuantity(ProductDto currentProduct, int newQuantity) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("name", currentProduct.getName());
        payload.put("description", currentProduct.getDescription());
        payload.put("price", currentProduct.getPrice());
        payload.put("quantity", newQuantity);

        return execute("cập nhật tồn kho sản phẩm ID = " + currentProduct.getId(), () -> {
            ProductDto updated = restClient.put()
                    .uri(baseUrl + "/products/{id}", currentProduct.getId())
                    .header(HttpHeaders.AUTHORIZATION, requireBearerHeader())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(ProductDto.class);
            return requireNonNull(updated, 502,
                    "Product Service trả về rỗng khi cập nhật sản phẩm ID = " + currentProduct.getId());
        });
    }
}

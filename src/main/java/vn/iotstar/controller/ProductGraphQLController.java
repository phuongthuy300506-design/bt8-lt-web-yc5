package vn.iotstar.controller;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import vn.iotstar.entity.Product;
import vn.iotstar.model.ProductInput;
import vn.iotstar.service.ProductService;

@Controller
public class ProductGraphQLController {
    private final ProductService productService;

    public ProductGraphQLController(ProductService productService) {
        this.productService = productService;
    }

    @QueryMapping
    public List<Product> productsSortedByPriceAsc() {
        return productService.findAllSortedByPriceAsc();
    }

    @QueryMapping
    public List<Product> productsByCategory(@Argument Long categoryId) {
        return productService.findByCategoryId(categoryId);
    }

    @QueryMapping
    public List<Product> products() {
        return productService.findAll();
    }

    @QueryMapping
    public Optional<Product> productById(@Argument Long id) {
        return productService.findById(id);
    }

    @QueryMapping
    public Page<Product> searchProducts(
            @Argument String name,
            @Argument int page,
            @Argument int size) {
        return productService.search(name, page, size);
    }

    @MutationMapping
    public Product createProduct(@Argument ProductInput product) {
        return productService.create(product);
    }

    @MutationMapping
    public Product updateProduct(@Argument Long id, @Argument ProductInput product) {
        return productService.update(id, product);
    }

    @MutationMapping
    public boolean deleteProduct(@Argument Long id) {
        return productService.delete(id);
    }
}

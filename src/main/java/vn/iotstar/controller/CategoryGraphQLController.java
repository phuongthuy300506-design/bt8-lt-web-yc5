package vn.iotstar.controller;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

import vn.iotstar.entity.Category;
import vn.iotstar.entity.Product;
import vn.iotstar.model.CategoryInput;
import vn.iotstar.service.CategoryService;
import vn.iotstar.service.ProductService;

@Controller
public class CategoryGraphQLController {
    private final CategoryService categoryService;
    private final ProductService productService;

    public CategoryGraphQLController(CategoryService categoryService, ProductService productService) {
        this.categoryService = categoryService;
        this.productService = productService;
    }

    @QueryMapping
    public List<Category> categories() {
        return categoryService.findAll();
    }

    @QueryMapping
    public Optional<Category> categoryById(@Argument Long id) {
        return categoryService.findById(id);
    }

    @QueryMapping
    public Page<Category> searchCategories(
            @Argument String name,
            @Argument int page,
            @Argument int size) {
        return categoryService.search(name, page, size);
    }

    @SchemaMapping(typeName = "Category", field = "products")
    public List<Product> products(Category category) {
        return productService.findByCategoryId(category.getCategoryId());
    }

    @MutationMapping
    public Category createCategory(@Argument CategoryInput category) {
        return categoryService.create(category);
    }

    @MutationMapping
    public Category updateCategory(@Argument Long id, @Argument CategoryInput category) {
        return categoryService.update(id, category);
    }

    @MutationMapping
    public boolean deleteCategory(@Argument Long id) {
        return categoryService.delete(id);
    }
}

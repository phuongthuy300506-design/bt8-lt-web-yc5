package vn.iotstar.service;

import java.util.Date;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import vn.iotstar.entity.Category;
import vn.iotstar.entity.Product;
import vn.iotstar.model.ProductInput;
import vn.iotstar.repository.CategoryRepository;
import vn.iotstar.repository.ProductRepository;

@Service
public class ProductService {
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final StorageService storageService;

    public ProductService(
            ProductRepository productRepository,
            CategoryRepository categoryRepository,
            StorageService storageService) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.storageService = storageService;
    }

    public List<Product> findAll() {
        return productRepository.findAll(Sort.by("productId").ascending());
    }

    public List<Product> findAllSortedByPriceAsc() {
        return productRepository.findAllByOrderByUnitPriceAsc();
    }

    public List<Product> findByCategoryId(Long categoryId) {
        return productRepository.findByCategory_CategoryIdOrderByUnitPriceAsc(categoryId);
    }

    public Optional<Product> findById(Long id) {
        return productRepository.findById(id);
    }

    public Page<Product> search(String name, int page, int size) {
        String keyword = name == null ? "" : name.trim();
        return productRepository.findByProductNameContaining(
                keyword, PageRequest.of(Math.max(page, 0), Math.max(size, 1), Sort.by("productId").ascending()));
    }

    public Product create(ProductInput input) {
        String name = validateRequired(input.getProductName(), "Tên sản phẩm không được để trống");
        if (productRepository.findByProductName(name).isPresent()) {
            throw new IllegalArgumentException("Sản phẩm đã tồn tại: " + name);
        }
        Category category = resolveCategory(input.getCategoryId());
        Product product = new Product();
        applyFields(product, input, name, category);
        product.setCreateDate(new Date());
        if (StringUtils.hasText(input.getImages())) {
            product.setImages(input.getImages().trim());
        }
        return productRepository.save(product);
    }

    public Product update(Long id, ProductInput input) {
        Product existing = productRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy Product với id = " + id));
        String name = validateRequired(input.getProductName(), "Tên sản phẩm không được để trống");
        Optional<Product> duplicate = productRepository.findByProductName(name);
        if (duplicate.isPresent() && !duplicate.get().getProductId().equals(id)) {
            throw new IllegalArgumentException("Sản phẩm đã tồn tại: " + name);
        }
        Category category = resolveCategory(input.getCategoryId());
        applyFields(existing, input, name, category);
        if (existing.getCreateDate() == null) {
            existing.setCreateDate(new Date());
        }
        if (StringUtils.hasText(input.getImages())) {
            String newImage = input.getImages().trim();
            if (!newImage.equals(existing.getImages())) {
                storageService.deleteQuietly(existing.getImages());
                existing.setImages(newImage);
            }
        }
        return productRepository.save(existing);
    }

    public boolean delete(Long id) {
        Product existing = productRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy Product với id = " + id));
        String oldImage = existing.getImages();
        productRepository.delete(existing);
        storageService.deleteQuietly(oldImage);
        return true;
    }

    private Category resolveCategory(Long categoryId) {
        if (categoryId == null) {
            throw new IllegalArgumentException("categoryId không được để trống");
        }
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy Category với id = " + categoryId));
    }

    private void applyFields(Product product, ProductInput input, String name, Category category) {
        if (input.getUnitPrice() == null || input.getUnitPrice() < 0) {
            throw new IllegalArgumentException("Đơn giá phải >= 0");
        }
        if (input.getQuantity() == null || input.getQuantity() < 0) {
            throw new IllegalArgumentException("Số lượng phải >= 0");
        }
        double discount = input.getDiscount() == null ? 0.0 : input.getDiscount();
        if (discount < 0) {
            throw new IllegalArgumentException("Giảm giá phải >= 0");
        }
        String description = validateRequired(input.getDescription(), "Mô tả sản phẩm không được để trống");
        short status = input.getStatus() == null ? 1 : input.getStatus();

        product.setProductName(name);
        product.setUnitPrice(input.getUnitPrice());
        product.setDiscount(discount);
        product.setQuantity(input.getQuantity());
        product.setDescription(description);
        product.setStatus(status);
        product.setCategory(category);
    }

    private String validateRequired(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }
}

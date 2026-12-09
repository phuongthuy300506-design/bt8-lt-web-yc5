package vn.iotstar.service;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import vn.iotstar.entity.Category;
import vn.iotstar.model.CategoryInput;
import vn.iotstar.repository.CategoryRepository;

@Service
public class CategoryService {
    private final CategoryRepository categoryRepository;
    private final StorageService storageService;

    public CategoryService(CategoryRepository categoryRepository, StorageService storageService) {
        this.categoryRepository = categoryRepository;
        this.storageService = storageService;
    }

    public List<Category> findAll() {
        return categoryRepository.findAll(Sort.by("categoryId").ascending());
    }

    public Optional<Category> findById(Long id) {
        return categoryRepository.findById(id);
    }

    public Page<Category> search(String name, int page, int size) {
        String keyword = name == null ? "" : name.trim();
        return categoryRepository.findByCategoryNameContaining(
                keyword, PageRequest.of(Math.max(page, 0), Math.max(size, 1), Sort.by("categoryId").ascending()));
    }

    public Category create(CategoryInput input) {
        String name = validateName(input.getCategoryName());
        if (categoryRepository.findByCategoryName(name).isPresent()) {
            throw new IllegalArgumentException("Category đã tồn tại: " + name);
        }
        Category category = new Category();
        category.setCategoryName(name);
        if (StringUtils.hasText(input.getIcon())) {
            category.setIcon(input.getIcon().trim());
        }
        return categoryRepository.save(category);
    }

    public Category update(Long id, CategoryInput input) {
        Category existing = categoryRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy Category với id = " + id));
        String name = validateName(input.getCategoryName());
        Optional<Category> duplicate = categoryRepository.findByCategoryName(name);
        if (duplicate.isPresent() && !duplicate.get().getCategoryId().equals(id)) {
            throw new IllegalArgumentException("Category đã tồn tại: " + name);
        }

        existing.setCategoryName(name);
        if (StringUtils.hasText(input.getIcon())) {
            String newIcon = input.getIcon().trim();
            if (!newIcon.equals(existing.getIcon())) {
                storageService.deleteQuietly(existing.getIcon());
                existing.setIcon(newIcon);
            }
        }
        return categoryRepository.save(existing);
    }

    public boolean delete(Long id) {
        Category existing = categoryRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy Category với id = " + id));
        String oldIcon = existing.getIcon();
        categoryRepository.delete(existing);
        storageService.deleteQuietly(oldIcon);
        return true;
    }

    private String validateName(String rawName) {
        if (!StringUtils.hasText(rawName)) {
            throw new IllegalArgumentException("Tên Category không được để trống");
        }
        return rawName.trim();
    }
}

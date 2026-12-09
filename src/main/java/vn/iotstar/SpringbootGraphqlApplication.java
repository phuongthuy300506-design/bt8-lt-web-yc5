package vn.iotstar;

import java.util.Date;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;

import vn.iotstar.config.StorageProperties;
import vn.iotstar.entity.Category;
import vn.iotstar.entity.Product;
import vn.iotstar.repository.CategoryRepository;
import vn.iotstar.repository.ProductRepository;
import vn.iotstar.service.StorageService;

@SpringBootApplication
@EnableConfigurationProperties(StorageProperties.class)
public class SpringbootGraphqlApplication {
    public static void main(String[] args) {
        SpringApplication.run(SpringbootGraphqlApplication.class, args);
    }

    @Bean
    CommandLineRunner initApp(
            StorageService storageService,
            CategoryRepository categoryRepository,
            ProductRepository productRepository,
            Environment env) {
        return args -> {
            storageService.init();

            boolean isTest = env.matchesProfiles("test");
            if (!isTest && categoryRepository.count() == 0 && productRepository.count() == 0) {
                Category phone = categoryRepository.save(new Category(null, "Điện thoại", null, null));
                Category laptop = categoryRepository.save(new Category(null, "Laptop", null, null));
                Category accessory = categoryRepository.save(new Category(null, "Phụ kiện", null, null));

                productRepository.save(new Product(null, "Chuột không dây Logitech", 35, 350000, null,
                        "Chuột văn phòng nhỏ gọn", 5, new Date(), (short) 1, accessory));
                productRepository.save(new Product(null, "Tai nghe Bluetooth", 20, 890000, null,
                        "Tai nghe chống ồn cơ bản", 10, new Date(), (short) 1, accessory));
                productRepository.save(new Product(null, "Samsung Galaxy A55", 15, 9500000, null,
                        "Smartphone tầm trung 128GB", 5, new Date(), (short) 1, phone));
                productRepository.save(new Product(null, "Laptop Asus Vivobook 15", 10, 15900000, null,
                        "Laptop Core i5 RAM 16GB", 8, new Date(), (short) 1, laptop));
                productRepository.save(new Product(null, "iPhone 15", 8, 19900000, null,
                        "Smartphone flagship 128GB", 0, new Date(), (short) 1, phone));
            }
        };
    }
}

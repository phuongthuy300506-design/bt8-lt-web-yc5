package vn.iotstar;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import vn.iotstar.repository.CategoryRepository;
import vn.iotstar.repository.ProductRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class GraphQLAndThymeleafTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @BeforeEach
    void cleanDb() {
        productRepository.deleteAll();
        categoryRepository.deleteAll();
    }

    private JsonNode executeGraphQL(String query, Map<String, Object> variables) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of("query", query, "variables", variables));
        MvcResult mvcResult = mockMvc.perform(post("/graphql")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(request().asyncStarted())
                .andReturn();
        String response = mockMvc.perform(asyncDispatch(mvcResult))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);
        return objectMapper.readTree(response);
    }

    @Test
    void testGraphQlCrudSearchPaginationAndHomeQueries() throws Exception {
        // 1. Upload image for category
        MockMultipartFile file = new MockMultipartFile(
                "file", "cat.png", "image/png", "cat-icon".getBytes());
        String uploadResp = mockMvc.perform(multipart("/api/upload").file(file))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String uploadedIcon = objectMapper.readTree(uploadResp).get("filename").asText();
        mockMvc.perform(get("/uploads/" + uploadedIcon)).andExpect(status().isOk());

        // 2. Create 2 categories via GraphQL
        JsonNode cat1 = executeGraphQL(
                "mutation($input: CategoryInput!) { createCategory(category: $input) { categoryId categoryName icon } }",
                Map.of("input", Map.of("categoryName", "Phones", "icon", uploadedIcon)));
        Long phoneCatId = cat1.at("/data/createCategory/categoryId").asLong();
        assertEquals("Phones", cat1.at("/data/createCategory/categoryName").asText());

        JsonNode cat2 = executeGraphQL(
                "mutation($input: CategoryInput!) { createCategory(category: $input) { categoryId categoryName } }",
                Map.of("input", Map.of("categoryName", "Laptops")));
        Long laptopCatId = cat2.at("/data/createCategory/categoryId").asLong();

        // 3. Search & paginate categories
        JsonNode catPage = executeGraphQL(
                "query($name: String, $page: Int, $size: Int) { searchCategories(name: $name, page: $page, size: $size) { totalElements totalPages content { categoryName } } }",
                Map.of("name", "Phone", "page", 0, "size", 5));
        assertEquals(1, catPage.at("/data/searchCategories/totalElements").asInt());
        assertEquals("Phones", catPage.at("/data/searchCategories/content/0/categoryName").asText());

        // 4. Create 3 products with different prices across categories
        JsonNode p1 = executeGraphQL(
                "mutation($input: ProductInput!) { createProduct(product: $input) { productId productName unitPrice } }",
                Map.of("input", Map.of(
                        "productName", "Phone Expensive",
                        "quantity", 5,
                        "unitPrice", 2000.0,
                        "description", "Flagship phone",
                        "discount", 0.0,
                        "status", 1,
                        "categoryId", phoneCatId)));
        Long p1Id = p1.at("/data/createProduct/productId").asLong();

        executeGraphQL(
                "mutation($input: ProductInput!) { createProduct(product: $input) { productId } }",
                Map.of("input", Map.of(
                        "productName", "Laptop Mid",
                        "quantity", 3,
                        "unitPrice", 1500.0,
                        "description", "Work laptop",
                        "discount", 5.0,
                        "status", 1,
                        "categoryId", laptopCatId)));

        executeGraphQL(
                "mutation($input: ProductInput!) { createProduct(product: $input) { productId } }",
                Map.of("input", Map.of(
                        "productName", "Phone Budget",
                        "quantity", 12,
                        "unitPrice", 500.0,
                        "description", "Entry phone",
                        "discount", 10.0,
                        "status", 1,
                        "categoryId", phoneCatId)));

        // 5. Home query 1: All products sorted by price ascending
        JsonNode sorted = executeGraphQL(
                "query { productsSortedByPriceAsc { productName unitPrice category { categoryName } } }",
                Map.of());
        assertEquals("Phone Budget", sorted.at("/data/productsSortedByPriceAsc/0/productName").asText());
        assertEquals("Laptop Mid", sorted.at("/data/productsSortedByPriceAsc/1/productName").asText());
        assertEquals("Phone Expensive", sorted.at("/data/productsSortedByPriceAsc/2/productName").asText());

        // 6. Home query 2: All products of 1 category
        JsonNode byCat = executeGraphQL(
                "query($catId: ID!) { productsByCategory(categoryId: $catId) { productName unitPrice } }",
                Map.of("catId", phoneCatId));
        assertEquals(2, byCat.at("/data/productsByCategory").size());
        assertEquals("Phone Budget", byCat.at("/data/productsByCategory/0/productName").asText());

        // 7. Search & paginate products
        JsonNode prodPage = executeGraphQL(
                "query($name: String, $page: Int, $size: Int) { searchProducts(name: $name, page: $page, size: $size) { totalElements totalPages content { productName } } }",
                Map.of("name", "Phone", "page", 0, "size", 1));
        assertEquals(2, prodPage.at("/data/searchProducts/totalElements").asInt());
        assertEquals(2, prodPage.at("/data/searchProducts/totalPages").asInt());
        assertEquals(1, prodPage.at("/data/searchProducts/content").size());

        // 8. Update product & update category
        JsonNode updatedProd = executeGraphQL(
                "mutation($id: ID!, $input: ProductInput!) { updateProduct(id: $id, product: $input) { productName unitPrice } }",
                Map.of("id", p1Id, "input", Map.of(
                        "productName", "Phone Pro Updated",
                        "quantity", 4,
                        "unitPrice", 2200.0,
                        "description", "Updated desc",
                        "discount", 0.0,
                        "status", 1,
                        "categoryId", phoneCatId)));
        assertEquals("Phone Pro Updated", updatedProd.at("/data/updateProduct/productName").asText());

        JsonNode updatedCat = executeGraphQL(
                "mutation($id: ID!, $input: CategoryInput!) { updateCategory(id: $id, category: $input) { categoryName } }",
                Map.of("id", laptopCatId, "input", Map.of("categoryName", "Ultrabooks")));
        assertEquals("Ultrabooks", updatedCat.at("/data/updateCategory/categoryName").asText());

        // 9. Delete product & category
        JsonNode delProd = executeGraphQL("mutation($id: ID!) { deleteProduct(id: $id) }", Map.of("id", p1Id));
        assertTrue(delProd.at("/data/deleteProduct").asBoolean());

        JsonNode delCat = executeGraphQL("mutation($id: ID!) { deleteCategory(id: $id) }", Map.of("id", laptopCatId));
        assertTrue(delCat.at("/data/deleteCategory").asBoolean());
    }

    @Test
    void testThymeleafViewsAndStaticAssets() throws Exception {
        String homeHtml = mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(homeHtml.contains("productsSortedByPriceAsc"));
        assertTrue(homeHtml.contains("productsByCategory"));

        String categoriesHtml = mockMvc.perform(get("/categories"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(categoriesHtml.contains("createCategoryModal"));
        assertTrue(categoriesHtml.contains("searchCategories"));

        String productsHtml = mockMvc.perform(get("/products"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(productsHtml.contains("createProductModal"));
        assertTrue(productsHtml.contains("searchProducts"));

        mockMvc.perform(get("/js/graphql-client.js")).andExpect(status().isOk())
                .andExpect(content().string(containsString("callGraphQL")));
        mockMvc.perform(get("/webjars/jquery/3.6.4/jquery.min.js")).andExpect(status().isOk());
        mockMvc.perform(get("/webjars/bootstrap/5.3.2/css/bootstrap.min.css")).andExpect(status().isOk());
        mockMvc.perform(get("/graphiql")).andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/graphiql?path=/graphql")).andExpect(status().isOk());
    }
}

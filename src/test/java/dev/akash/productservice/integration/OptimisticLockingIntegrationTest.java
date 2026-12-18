
package dev.akash.productservice.integration;

import dev.akash.productservice.config.MySQLTestContainerConfig;
import dev.akash.productservice.enums.ProductStatus;
import dev.akash.productservice.models.Category;
import dev.akash.productservice.models.Product;
import dev.akash.productservice.repositories.CategoryRepository;
import dev.akash.productservice.repositories.ProductRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("integration")
@Import(MySQLTestContainerConfig.class)
class OptimisticLockingIntegrationTest {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private Long productId;

    private Long initialVersion;

    @BeforeEach
    void setUp() {

        // Verify database before deleting records
        assertEquals(
                "flashcart_integration_test",
                jdbcTemplate.queryForObject(
                        "SELECT DATABASE()",
                        String.class
                )
        );

        productRepository.deleteAllInBatch();
        categoryRepository.deleteAllInBatch();

        Category category = new Category();

        category.setName("Electronics");
        category.setDescription("Test category");

        category = categoryRepository.saveAndFlush(category);

        Product product = new Product();

        product.setName("Samsung Galaxy S24");
        product.setSku("SAMSUNG-S24");
        product.setDescription("Concurrency test product");
        product.setPrice(new BigDecimal("60000.00"));
        product.setImageUrl(
                "https://example.com/product.jpg"
        );
        product.setStatus(ProductStatus.ACTIVE);
        product.setCategory(category);

        Product savedProduct =
                productRepository.saveAndFlush(product);

        productId = savedProduct.getId();
        initialVersion = savedProduct.getVersion();
    }

    // ==========================================
    // TEST 1: VERSION INCREMENT
    // ==========================================

    @Test
    void shouldIncrementVersionAfterSuccessfulUpdate() {

        Product product = productRepository
                .findById(productId)
                .orElseThrow();

        product.setPrice(new BigDecimal("58000.00"));

        productRepository.saveAndFlush(product);

        Product updatedProduct = productRepository
                .findById(productId)
                .orElseThrow();

        assertEquals(
                initialVersion + 1,
                updatedProduct.getVersion()
        );

        assertEquals(
                new BigDecimal("58000.00"),
                updatedProduct.getPrice()
        );
    }

    // ==========================================
    // TEST 2: STALE DETACHED ENTITY
    // ==========================================

    @Test
    void shouldRejectUpdateUsingStaleDetachedEntity() {

        Product firstSnapshot = productRepository
                .findById(productId)
                .orElseThrow();

        Product secondSnapshot = productRepository
                .findById(productId)
                .orElseThrow();

        assertNotSame(firstSnapshot, secondSnapshot);

        assertEquals(
                firstSnapshot.getVersion(),
                secondSnapshot.getVersion()
        );

        // First snapshot updates successfully
        firstSnapshot.setPrice(
                new BigDecimal("58000.00")
        );

        productRepository.saveAndFlush(firstSnapshot);

        // Second snapshot still has the old version
        secondSnapshot.setPrice(
                new BigDecimal("55000.00")
        );

        assertThrows(
                OptimisticLockingFailureException.class,
                () -> productRepository.saveAndFlush(
                        secondSnapshot
                )
        );

        Product persistedProduct = productRepository
                .findById(productId)
                .orElseThrow();

        assertEquals(
                new BigDecimal("58000.00"),
                persistedProduct.getPrice()
        );

        assertEquals(
                initialVersion + 1,
                persistedProduct.getVersion()
        );
    }

    // ==========================================
    // TEST 3: ACTUAL CONCURRENT TRANSACTIONS
    // ==========================================

    @Test
    void shouldPreventLostUpdateBetweenConcurrentTransactions()
            throws Exception {

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        TransactionTemplate transactionTemplate =
                new TransactionTemplate(transactionManager);

        CountDownLatch bothTransactionsRead =
                new CountDownLatch(2);

        CountDownLatch firstTransactionCommitted =
                new CountDownLatch(1);

        try {

            // Transaction A
            Future<Long> firstTransaction =
                    executor.submit(() -> {

                        Long updatedVersion =
                                transactionTemplate.execute(status -> {

                                    Product product = productRepository
                                            .findById(productId)
                                            .orElseThrow();

                                    assertEquals(
                                            initialVersion,
                                            product.getVersion()
                                    );

                                    bothTransactionsRead.countDown();

                                    awaitLatch(bothTransactionsRead);

                                    product.setPrice(
                                            new BigDecimal("58000.00")
                                    );

                                    productRepository.flush();

                                    return product.getVersion();
                                });

                        // execute() has returned successfully,
                        // so the transaction has committed.
                        firstTransactionCommitted.countDown();

                        return updatedVersion;
                    });

            // Transaction B
            Future<?> secondTransaction =
                    executor.submit(() -> {

                        transactionTemplate.executeWithoutResult(
                                status -> {

                                    Product product = productRepository
                                            .findById(productId)
                                            .orElseThrow();

                                    assertEquals(
                                            initialVersion,
                                            product.getVersion()
                                    );

                                    bothTransactionsRead.countDown();

                                    awaitLatch(bothTransactionsRead);

                                    // Wait until Transaction A commits
                                    awaitLatch(firstTransactionCommitted);

                                    // This entity still has the old version
                                    product.setPrice(
                                            new BigDecimal("55000.00")
                                    );

                                    productRepository.flush();
                                });
                    });

            // Transaction A must succeed
            Long successfulVersion =
                    firstTransaction.get(
                            30,
                            TimeUnit.SECONDS
                    );

            assertEquals(
                    initialVersion + 1,
                    successfulVersion
            );

            // Transaction B must fail
            ExecutionException exception = assertThrows(
                    ExecutionException.class,
                    () -> secondTransaction.get(
                            30,
                            TimeUnit.SECONDS
                    )
            );

            assertInstanceOf(
                    OptimisticLockingFailureException.class,
                    exception.getCause()
            );

            // Verify final committed database state
            Product persistedProduct = productRepository
                    .findById(productId)
                    .orElseThrow();

            assertEquals(
                    new BigDecimal("58000.00"),
                    persistedProduct.getPrice()
            );

            assertEquals(
                    initialVersion + 1,
                    persistedProduct.getVersion()
            );

            assertEquals(
                    1L,
                    productRepository.count()
            );

        } finally {

            executor.shutdownNow();

            assertTrue(
                    executor.awaitTermination(
                            10,
                            TimeUnit.SECONDS
                    ),
                    "Executor did not terminate"
            );
        }
    }

    // ==========================================
    // HELPER METHOD
    // ==========================================

    private void awaitLatch(CountDownLatch latch) {

        try {

            boolean completed = latch.await(
                    15,
                    TimeUnit.SECONDS
            );

            if (!completed) {
                throw new IllegalStateException(
                        "Timed out waiting for transaction"
                );
            }

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Transaction thread interrupted",
                    exception
            );
        }
    }
}

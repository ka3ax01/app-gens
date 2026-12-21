package org.appgens.booking.web.rest;

import static org.appgens.booking.domain.StockReplenishmentAsserts.*;
import static org.appgens.booking.web.rest.TestUtil.createUpdateProxyForBean;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import jakarta.persistence.EntityManager;
import java.util.Random;
import java.util.concurrent.atomic.AtomicLong;
import org.appgens.booking.IntegrationTest;
import org.appgens.booking.domain.Product;
import org.appgens.booking.domain.StockReplenishment;
import org.appgens.booking.domain.User;
import org.appgens.booking.repository.StockReplenishmentRepository;
import org.appgens.booking.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

/**
 * Integration tests for the {@link StockReplenishmentResource} REST controller.
 */
@IntegrationTest
@AutoConfigureMockMvc
@WithMockUser
class StockReplenishmentResourceIT {

    private static final Integer DEFAULT_QUANTITY = 1;
    private static final Integer UPDATED_QUANTITY = 2;

    private static final String DEFAULT_IDEMPOTENCY_KEY = "AAAAAAAAAA";
    private static final String UPDATED_IDEMPOTENCY_KEY = "BBBBBBBBBB";

    private static final String ENTITY_API_URL = "/api/stock-replenishments";
    private static final String ENTITY_API_URL_ID = ENTITY_API_URL + "/{id}";

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);

    @Autowired
    private ObjectMapper om;

    @Autowired
    private StockReplenishmentRepository stockReplenishmentRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager em;

    @Autowired
    private MockMvc restStockReplenishmentMockMvc;

    private StockReplenishment stockReplenishment;

    private StockReplenishment insertedStockReplenishment;

    /**
     * Create an entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static StockReplenishment createEntity(EntityManager em) {
        StockReplenishment stockReplenishment = new StockReplenishment().quantity(DEFAULT_QUANTITY).idempotencyKey(DEFAULT_IDEMPOTENCY_KEY);
        // Add required entity
        Product product;
        if (TestUtil.findAll(em, Product.class).isEmpty()) {
            product = ProductResourceIT.createEntity();
            em.persist(product);
            em.flush();
        } else {
            product = TestUtil.findAll(em, Product.class).getFirst();
        }
        stockReplenishment.setProduct(product);
        // Add required entity
        User user = UserResourceIT.createEntity();
        em.persist(user);
        em.flush();
        stockReplenishment.setCreatedBy(user);
        return stockReplenishment;
    }

    /**
     * Create an updated entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static StockReplenishment createUpdatedEntity(EntityManager em) {
        StockReplenishment updatedStockReplenishment = new StockReplenishment()
            .quantity(UPDATED_QUANTITY)
            .idempotencyKey(UPDATED_IDEMPOTENCY_KEY);
        // Add required entity
        Product product;
        if (TestUtil.findAll(em, Product.class).isEmpty()) {
            product = ProductResourceIT.createUpdatedEntity();
            em.persist(product);
            em.flush();
        } else {
            product = TestUtil.findAll(em, Product.class).getFirst();
        }
        updatedStockReplenishment.setProduct(product);
        // Add required entity
        User user = UserResourceIT.createEntity();
        em.persist(user);
        em.flush();
        updatedStockReplenishment.setCreatedBy(user);
        return updatedStockReplenishment;
    }

    @BeforeEach
    void initTest() {
        stockReplenishment = createEntity(em);
    }

    @AfterEach
    void cleanup() {
        if (insertedStockReplenishment != null) {
            stockReplenishmentRepository.delete(insertedStockReplenishment);
            insertedStockReplenishment = null;
        }
    }

    @Test
    @Transactional
    void createStockReplenishment() throws Exception {
        long databaseSizeBeforeCreate = getRepositoryCount();
        // Create the StockReplenishment
        var returnedStockReplenishment = om.readValue(
            restStockReplenishmentMockMvc
                .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(stockReplenishment)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(),
            StockReplenishment.class
        );

        // Validate the StockReplenishment in the database
        assertIncrementedRepositoryCount(databaseSizeBeforeCreate);
        assertStockReplenishmentUpdatableFieldsEquals(
            returnedStockReplenishment,
            getPersistedStockReplenishment(returnedStockReplenishment)
        );

        insertedStockReplenishment = returnedStockReplenishment;
    }

    @Test
    @Transactional
    void createStockReplenishmentWithExistingId() throws Exception {
        // Create the StockReplenishment with an existing ID
        stockReplenishment.setId(1L);

        long databaseSizeBeforeCreate = getRepositoryCount();

        // An entity with an existing ID cannot be created, so this API call must fail
        restStockReplenishmentMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(stockReplenishment)))
            .andExpect(status().isBadRequest());

        // Validate the StockReplenishment in the database
        assertSameRepositoryCount(databaseSizeBeforeCreate);
    }

    @Test
    @Transactional
    void checkQuantityIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        stockReplenishment.setQuantity(null);

        // Create the StockReplenishment, which fails.

        restStockReplenishmentMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(stockReplenishment)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkIdempotencyKeyIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        stockReplenishment.setIdempotencyKey(null);

        // Create the StockReplenishment, which fails.

        restStockReplenishmentMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(stockReplenishment)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void getAllStockReplenishments() throws Exception {
        // Initialize the database
        insertedStockReplenishment = stockReplenishmentRepository.saveAndFlush(stockReplenishment);

        // Get all the stockReplenishmentList
        restStockReplenishmentMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(stockReplenishment.getId().intValue())))
            .andExpect(jsonPath("$.[*].quantity").value(hasItem(DEFAULT_QUANTITY)))
            .andExpect(jsonPath("$.[*].idempotencyKey").value(hasItem(DEFAULT_IDEMPOTENCY_KEY)));
    }

    @Test
    @Transactional
    void getStockReplenishment() throws Exception {
        // Initialize the database
        insertedStockReplenishment = stockReplenishmentRepository.saveAndFlush(stockReplenishment);

        // Get the stockReplenishment
        restStockReplenishmentMockMvc
            .perform(get(ENTITY_API_URL_ID, stockReplenishment.getId()))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.id").value(stockReplenishment.getId().intValue()))
            .andExpect(jsonPath("$.quantity").value(DEFAULT_QUANTITY))
            .andExpect(jsonPath("$.idempotencyKey").value(DEFAULT_IDEMPOTENCY_KEY));
    }

    @Test
    @Transactional
    void getNonExistingStockReplenishment() throws Exception {
        // Get the stockReplenishment
        restStockReplenishmentMockMvc.perform(get(ENTITY_API_URL_ID, Long.MAX_VALUE)).andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void putExistingStockReplenishment() throws Exception {
        // Initialize the database
        insertedStockReplenishment = stockReplenishmentRepository.saveAndFlush(stockReplenishment);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the stockReplenishment
        StockReplenishment updatedStockReplenishment = stockReplenishmentRepository.findById(stockReplenishment.getId()).orElseThrow();
        // Disconnect from session so that the updates on updatedStockReplenishment are not directly saved in db
        em.detach(updatedStockReplenishment);
        updatedStockReplenishment.quantity(UPDATED_QUANTITY).idempotencyKey(UPDATED_IDEMPOTENCY_KEY);

        restStockReplenishmentMockMvc
            .perform(
                put(ENTITY_API_URL_ID, updatedStockReplenishment.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(updatedStockReplenishment))
            )
            .andExpect(status().isOk());

        // Validate the StockReplenishment in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertPersistedStockReplenishmentToMatchAllProperties(updatedStockReplenishment);
    }

    @Test
    @Transactional
    void putNonExistingStockReplenishment() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        stockReplenishment.setId(longCount.incrementAndGet());

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restStockReplenishmentMockMvc
            .perform(
                put(ENTITY_API_URL_ID, stockReplenishment.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(stockReplenishment))
            )
            .andExpect(status().isBadRequest());

        // Validate the StockReplenishment in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithIdMismatchStockReplenishment() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        stockReplenishment.setId(longCount.incrementAndGet());

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restStockReplenishmentMockMvc
            .perform(
                put(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(stockReplenishment))
            )
            .andExpect(status().isBadRequest());

        // Validate the StockReplenishment in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithMissingIdPathParamStockReplenishment() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        stockReplenishment.setId(longCount.incrementAndGet());

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restStockReplenishmentMockMvc
            .perform(put(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(stockReplenishment)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the StockReplenishment in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void partialUpdateStockReplenishmentWithPatch() throws Exception {
        // Initialize the database
        insertedStockReplenishment = stockReplenishmentRepository.saveAndFlush(stockReplenishment);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the stockReplenishment using partial update
        StockReplenishment partialUpdatedStockReplenishment = new StockReplenishment();
        partialUpdatedStockReplenishment.setId(stockReplenishment.getId());

        partialUpdatedStockReplenishment.idempotencyKey(UPDATED_IDEMPOTENCY_KEY);

        restStockReplenishmentMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedStockReplenishment.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedStockReplenishment))
            )
            .andExpect(status().isOk());

        // Validate the StockReplenishment in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertStockReplenishmentUpdatableFieldsEquals(
            createUpdateProxyForBean(partialUpdatedStockReplenishment, stockReplenishment),
            getPersistedStockReplenishment(stockReplenishment)
        );
    }

    @Test
    @Transactional
    void fullUpdateStockReplenishmentWithPatch() throws Exception {
        // Initialize the database
        insertedStockReplenishment = stockReplenishmentRepository.saveAndFlush(stockReplenishment);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the stockReplenishment using partial update
        StockReplenishment partialUpdatedStockReplenishment = new StockReplenishment();
        partialUpdatedStockReplenishment.setId(stockReplenishment.getId());

        partialUpdatedStockReplenishment.quantity(UPDATED_QUANTITY).idempotencyKey(UPDATED_IDEMPOTENCY_KEY);

        restStockReplenishmentMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedStockReplenishment.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedStockReplenishment))
            )
            .andExpect(status().isOk());

        // Validate the StockReplenishment in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertStockReplenishmentUpdatableFieldsEquals(
            partialUpdatedStockReplenishment,
            getPersistedStockReplenishment(partialUpdatedStockReplenishment)
        );
    }

    @Test
    @Transactional
    void patchNonExistingStockReplenishment() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        stockReplenishment.setId(longCount.incrementAndGet());

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restStockReplenishmentMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, stockReplenishment.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(stockReplenishment))
            )
            .andExpect(status().isBadRequest());

        // Validate the StockReplenishment in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithIdMismatchStockReplenishment() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        stockReplenishment.setId(longCount.incrementAndGet());

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restStockReplenishmentMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(stockReplenishment))
            )
            .andExpect(status().isBadRequest());

        // Validate the StockReplenishment in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithMissingIdPathParamStockReplenishment() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        stockReplenishment.setId(longCount.incrementAndGet());

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restStockReplenishmentMockMvc
            .perform(patch(ENTITY_API_URL).contentType("application/merge-patch+json").content(om.writeValueAsBytes(stockReplenishment)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the StockReplenishment in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void deleteStockReplenishment() throws Exception {
        // Initialize the database
        insertedStockReplenishment = stockReplenishmentRepository.saveAndFlush(stockReplenishment);

        long databaseSizeBeforeDelete = getRepositoryCount();

        // Delete the stockReplenishment
        restStockReplenishmentMockMvc
            .perform(delete(ENTITY_API_URL_ID, stockReplenishment.getId()).accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isNoContent());

        // Validate the database contains one less item
        assertDecrementedRepositoryCount(databaseSizeBeforeDelete);
    }

    protected long getRepositoryCount() {
        return stockReplenishmentRepository.count();
    }

    protected void assertIncrementedRepositoryCount(long countBefore) {
        assertThat(countBefore + 1).isEqualTo(getRepositoryCount());
    }

    protected void assertDecrementedRepositoryCount(long countBefore) {
        assertThat(countBefore - 1).isEqualTo(getRepositoryCount());
    }

    protected void assertSameRepositoryCount(long countBefore) {
        assertThat(countBefore).isEqualTo(getRepositoryCount());
    }

    protected StockReplenishment getPersistedStockReplenishment(StockReplenishment stockReplenishment) {
        return stockReplenishmentRepository.findById(stockReplenishment.getId()).orElseThrow();
    }

    protected void assertPersistedStockReplenishmentToMatchAllProperties(StockReplenishment expectedStockReplenishment) {
        assertStockReplenishmentAllPropertiesEquals(expectedStockReplenishment, getPersistedStockReplenishment(expectedStockReplenishment));
    }

    protected void assertPersistedStockReplenishmentToMatchUpdatableProperties(StockReplenishment expectedStockReplenishment) {
        assertStockReplenishmentAllUpdatablePropertiesEquals(
            expectedStockReplenishment,
            getPersistedStockReplenishment(expectedStockReplenishment)
        );
    }
}

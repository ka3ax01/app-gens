package org.appgens.booking.web.rest;

import static org.appgens.booking.domain.ProductReturnAsserts.*;
import static org.appgens.booking.web.rest.TestUtil.createUpdateProxyForBean;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import jakarta.persistence.EntityManager;
import java.util.Random;
import java.util.concurrent.atomic.AtomicLong;
import org.appgens.booking.IntegrationTest;
import org.appgens.booking.domain.ProductReturn;
import org.appgens.booking.domain.Reservation;
import org.appgens.booking.domain.User;
import org.appgens.booking.repository.ProductReturnRepository;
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
 * Integration tests for the {@link ProductReturnResource} REST controller.
 */
@IntegrationTest
@AutoConfigureMockMvc
@WithMockUser
class ProductReturnResourceIT {

    private static final Integer DEFAULT_QUANTITY = 1;
    private static final Integer UPDATED_QUANTITY = 2;

    private static final String DEFAULT_IDEMPOTENCY_KEY = "AAAAAAAAAA";
    private static final String UPDATED_IDEMPOTENCY_KEY = "BBBBBBBBBB";

    private static final String ENTITY_API_URL = "/api/product-returns";
    private static final String ENTITY_API_URL_ID = ENTITY_API_URL + "/{id}";

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);

    @Autowired
    private ObjectMapper om;

    @Autowired
    private ProductReturnRepository productReturnRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager em;

    @Autowired
    private MockMvc restProductReturnMockMvc;

    private ProductReturn productReturn;

    private ProductReturn insertedProductReturn;

    /**
     * Create an entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static ProductReturn createEntity(EntityManager em) {
        ProductReturn productReturn = new ProductReturn().quantity(DEFAULT_QUANTITY).idempotencyKey(DEFAULT_IDEMPOTENCY_KEY);
        // Add required entity
        Reservation reservation;
        if (TestUtil.findAll(em, Reservation.class).isEmpty()) {
            reservation = ReservationResourceIT.createEntity(em);
            em.persist(reservation);
            em.flush();
        } else {
            reservation = TestUtil.findAll(em, Reservation.class).getFirst();
        }
        productReturn.setReservation(reservation);
        // Add required entity
        User user = UserResourceIT.createEntity();
        em.persist(user);
        em.flush();
        productReturn.setCreatedBy(user);
        return productReturn;
    }

    /**
     * Create an updated entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static ProductReturn createUpdatedEntity(EntityManager em) {
        ProductReturn updatedProductReturn = new ProductReturn().quantity(UPDATED_QUANTITY).idempotencyKey(UPDATED_IDEMPOTENCY_KEY);
        // Add required entity
        Reservation reservation;
        if (TestUtil.findAll(em, Reservation.class).isEmpty()) {
            reservation = ReservationResourceIT.createUpdatedEntity(em);
            em.persist(reservation);
            em.flush();
        } else {
            reservation = TestUtil.findAll(em, Reservation.class).getFirst();
        }
        updatedProductReturn.setReservation(reservation);
        // Add required entity
        User user = UserResourceIT.createEntity();
        em.persist(user);
        em.flush();
        updatedProductReturn.setCreatedBy(user);
        return updatedProductReturn;
    }

    @BeforeEach
    void initTest() {
        productReturn = createEntity(em);
    }

    @AfterEach
    void cleanup() {
        if (insertedProductReturn != null) {
            productReturnRepository.delete(insertedProductReturn);
            insertedProductReturn = null;
        }
    }

    @Test
    @Transactional
    void createProductReturn() throws Exception {
        long databaseSizeBeforeCreate = getRepositoryCount();
        // Create the ProductReturn
        var returnedProductReturn = om.readValue(
            restProductReturnMockMvc
                .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(productReturn)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(),
            ProductReturn.class
        );

        // Validate the ProductReturn in the database
        assertIncrementedRepositoryCount(databaseSizeBeforeCreate);
        assertProductReturnUpdatableFieldsEquals(returnedProductReturn, getPersistedProductReturn(returnedProductReturn));

        insertedProductReturn = returnedProductReturn;
    }

    @Test
    @Transactional
    void createProductReturnWithExistingId() throws Exception {
        // Create the ProductReturn with an existing ID
        productReturn.setId(1L);

        long databaseSizeBeforeCreate = getRepositoryCount();

        // An entity with an existing ID cannot be created, so this API call must fail
        restProductReturnMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(productReturn)))
            .andExpect(status().isBadRequest());

        // Validate the ProductReturn in the database
        assertSameRepositoryCount(databaseSizeBeforeCreate);
    }

    @Test
    @Transactional
    void checkQuantityIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        productReturn.setQuantity(null);

        // Create the ProductReturn, which fails.

        restProductReturnMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(productReturn)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkIdempotencyKeyIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        productReturn.setIdempotencyKey(null);

        // Create the ProductReturn, which fails.

        restProductReturnMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(productReturn)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void getAllProductReturns() throws Exception {
        // Initialize the database
        insertedProductReturn = productReturnRepository.saveAndFlush(productReturn);

        // Get all the productReturnList
        restProductReturnMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(productReturn.getId().intValue())))
            .andExpect(jsonPath("$.[*].quantity").value(hasItem(DEFAULT_QUANTITY)))
            .andExpect(jsonPath("$.[*].idempotencyKey").value(hasItem(DEFAULT_IDEMPOTENCY_KEY)));
    }

    @Test
    @Transactional
    void getProductReturn() throws Exception {
        // Initialize the database
        insertedProductReturn = productReturnRepository.saveAndFlush(productReturn);

        // Get the productReturn
        restProductReturnMockMvc
            .perform(get(ENTITY_API_URL_ID, productReturn.getId()))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.id").value(productReturn.getId().intValue()))
            .andExpect(jsonPath("$.quantity").value(DEFAULT_QUANTITY))
            .andExpect(jsonPath("$.idempotencyKey").value(DEFAULT_IDEMPOTENCY_KEY));
    }

    @Test
    @Transactional
    void getNonExistingProductReturn() throws Exception {
        // Get the productReturn
        restProductReturnMockMvc.perform(get(ENTITY_API_URL_ID, Long.MAX_VALUE)).andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void putExistingProductReturn() throws Exception {
        // Initialize the database
        insertedProductReturn = productReturnRepository.saveAndFlush(productReturn);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the productReturn
        ProductReturn updatedProductReturn = productReturnRepository.findById(productReturn.getId()).orElseThrow();
        // Disconnect from session so that the updates on updatedProductReturn are not directly saved in db
        em.detach(updatedProductReturn);
        updatedProductReturn.quantity(UPDATED_QUANTITY).idempotencyKey(UPDATED_IDEMPOTENCY_KEY);

        restProductReturnMockMvc
            .perform(
                put(ENTITY_API_URL_ID, updatedProductReturn.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(updatedProductReturn))
            )
            .andExpect(status().isOk());

        // Validate the ProductReturn in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertPersistedProductReturnToMatchAllProperties(updatedProductReturn);
    }

    @Test
    @Transactional
    void putNonExistingProductReturn() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        productReturn.setId(longCount.incrementAndGet());

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restProductReturnMockMvc
            .perform(
                put(ENTITY_API_URL_ID, productReturn.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(productReturn))
            )
            .andExpect(status().isBadRequest());

        // Validate the ProductReturn in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithIdMismatchProductReturn() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        productReturn.setId(longCount.incrementAndGet());

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restProductReturnMockMvc
            .perform(
                put(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(productReturn))
            )
            .andExpect(status().isBadRequest());

        // Validate the ProductReturn in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithMissingIdPathParamProductReturn() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        productReturn.setId(longCount.incrementAndGet());

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restProductReturnMockMvc
            .perform(put(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(productReturn)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the ProductReturn in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void partialUpdateProductReturnWithPatch() throws Exception {
        // Initialize the database
        insertedProductReturn = productReturnRepository.saveAndFlush(productReturn);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the productReturn using partial update
        ProductReturn partialUpdatedProductReturn = new ProductReturn();
        partialUpdatedProductReturn.setId(productReturn.getId());

        partialUpdatedProductReturn.quantity(UPDATED_QUANTITY).idempotencyKey(UPDATED_IDEMPOTENCY_KEY);

        restProductReturnMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedProductReturn.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedProductReturn))
            )
            .andExpect(status().isOk());

        // Validate the ProductReturn in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertProductReturnUpdatableFieldsEquals(
            createUpdateProxyForBean(partialUpdatedProductReturn, productReturn),
            getPersistedProductReturn(productReturn)
        );
    }

    @Test
    @Transactional
    void fullUpdateProductReturnWithPatch() throws Exception {
        // Initialize the database
        insertedProductReturn = productReturnRepository.saveAndFlush(productReturn);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the productReturn using partial update
        ProductReturn partialUpdatedProductReturn = new ProductReturn();
        partialUpdatedProductReturn.setId(productReturn.getId());

        partialUpdatedProductReturn.quantity(UPDATED_QUANTITY).idempotencyKey(UPDATED_IDEMPOTENCY_KEY);

        restProductReturnMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedProductReturn.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedProductReturn))
            )
            .andExpect(status().isOk());

        // Validate the ProductReturn in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertProductReturnUpdatableFieldsEquals(partialUpdatedProductReturn, getPersistedProductReturn(partialUpdatedProductReturn));
    }

    @Test
    @Transactional
    void patchNonExistingProductReturn() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        productReturn.setId(longCount.incrementAndGet());

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restProductReturnMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, productReturn.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(productReturn))
            )
            .andExpect(status().isBadRequest());

        // Validate the ProductReturn in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithIdMismatchProductReturn() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        productReturn.setId(longCount.incrementAndGet());

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restProductReturnMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(productReturn))
            )
            .andExpect(status().isBadRequest());

        // Validate the ProductReturn in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithMissingIdPathParamProductReturn() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        productReturn.setId(longCount.incrementAndGet());

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restProductReturnMockMvc
            .perform(patch(ENTITY_API_URL).contentType("application/merge-patch+json").content(om.writeValueAsBytes(productReturn)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the ProductReturn in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void deleteProductReturn() throws Exception {
        // Initialize the database
        insertedProductReturn = productReturnRepository.saveAndFlush(productReturn);

        long databaseSizeBeforeDelete = getRepositoryCount();

        // Delete the productReturn
        restProductReturnMockMvc
            .perform(delete(ENTITY_API_URL_ID, productReturn.getId()).accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isNoContent());

        // Validate the database contains one less item
        assertDecrementedRepositoryCount(databaseSizeBeforeDelete);
    }

    protected long getRepositoryCount() {
        return productReturnRepository.count();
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

    protected ProductReturn getPersistedProductReturn(ProductReturn productReturn) {
        return productReturnRepository.findById(productReturn.getId()).orElseThrow();
    }

    protected void assertPersistedProductReturnToMatchAllProperties(ProductReturn expectedProductReturn) {
        assertProductReturnAllPropertiesEquals(expectedProductReturn, getPersistedProductReturn(expectedProductReturn));
    }

    protected void assertPersistedProductReturnToMatchUpdatableProperties(ProductReturn expectedProductReturn) {
        assertProductReturnAllUpdatablePropertiesEquals(expectedProductReturn, getPersistedProductReturn(expectedProductReturn));
    }
}

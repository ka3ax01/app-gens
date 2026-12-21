package org.appgens.booking.web.rest;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import org.appgens.booking.domain.ProductReturn;
import org.appgens.booking.repository.ProductReturnRepository;
import org.appgens.booking.web.rest.errors.BadRequestAlertException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import tech.jhipster.web.util.HeaderUtil;
import tech.jhipster.web.util.ResponseUtil;

/**
 * REST controller for managing {@link org.appgens.booking.domain.ProductReturn}.
 */
@RestController
@RequestMapping("/api/product-returns")
@Transactional(rollbackFor = Exception.class)
public class ProductReturnResource {

    private static final Logger LOG = LoggerFactory.getLogger(ProductReturnResource.class);

    private static final String ENTITY_NAME = "productReturn";

    @Value("${jhipster.clientApp.name:booking}")
    private String applicationName;

    private final ProductReturnRepository productReturnRepository;

    public ProductReturnResource(ProductReturnRepository productReturnRepository) {
        this.productReturnRepository = productReturnRepository;
    }

    /**
     * {@code POST  /product-returns} : Create a new productReturn.
     *
     * @param productReturn the productReturn to create.
     * @return the {@link ResponseEntity} with status {@code 201 (Created)} and with body the new productReturn, or with status {@code 400 (Bad Request)} if the productReturn already has an ID.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PostMapping("")
    public ResponseEntity<ProductReturn> createProductReturn(@Valid @RequestBody ProductReturn productReturn) throws URISyntaxException {
        LOG.debug("REST request to save ProductReturn : {}", productReturn);
        if (productReturn.getId() != null) {
            throw new BadRequestAlertException("A new productReturn cannot already have an ID", ENTITY_NAME, "idexists");
        }
        productReturn = productReturnRepository.save(productReturn);
        return ResponseEntity.created(new URI("/api/product-returns/" + productReturn.getId()))
            .headers(HeaderUtil.createEntityCreationAlert(applicationName, false, ENTITY_NAME, productReturn.getId().toString()))
            .body(productReturn);
    }

    /**
     * {@code PUT  /product-returns/:id} : Updates an existing productReturn.
     *
     * @param id the id of the productReturn to save.
     * @param productReturn the productReturn to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated productReturn,
     * or with status {@code 400 (Bad Request)} if the productReturn is not valid,
     * or with status {@code 500 (Internal Server Error)} if the productReturn couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PutMapping("/{id}")
    public ResponseEntity<ProductReturn> updateProductReturn(
        @PathVariable(value = "id", required = false) final Long id,
        @Valid @RequestBody ProductReturn productReturn
    ) throws URISyntaxException {
        LOG.debug("REST request to update ProductReturn : {}, {}", id, productReturn);
        if (productReturn.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, productReturn.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!productReturnRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        productReturn = productReturnRepository.save(productReturn);
        return ResponseEntity.ok()
            .headers(HeaderUtil.createEntityUpdateAlert(applicationName, false, ENTITY_NAME, productReturn.getId().toString()))
            .body(productReturn);
    }

    /**
     * {@code PATCH  /product-returns/:id} : Partial updates given fields of an existing productReturn, field will ignore if it is null
     *
     * @param id the id of the productReturn to save.
     * @param productReturn the productReturn to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated productReturn,
     * or with status {@code 400 (Bad Request)} if the productReturn is not valid,
     * or with status {@code 404 (Not Found)} if the productReturn is not found,
     * or with status {@code 500 (Internal Server Error)} if the productReturn couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PatchMapping(value = "/{id}", consumes = { "application/json", "application/merge-patch+json" })
    public ResponseEntity<ProductReturn> partialUpdateProductReturn(
        @PathVariable(value = "id", required = false) final Long id,
        @NotNull @RequestBody ProductReturn productReturn
    ) throws URISyntaxException {
        LOG.debug("REST request to partially update ProductReturn : {}, {}", id, productReturn);
        if (productReturn.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, productReturn.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!productReturnRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        Optional<ProductReturn> result = productReturnRepository
            .findById(productReturn.getId())
            .map(existingProductReturn -> {
                updateIfPresent(existingProductReturn::setQuantity, productReturn.getQuantity());
                updateIfPresent(existingProductReturn::setIdempotencyKey, productReturn.getIdempotencyKey());

                return existingProductReturn;
            })
            .map(productReturnRepository::save);

        return ResponseUtil.wrapOrNotFound(
            result,
            HeaderUtil.createEntityUpdateAlert(applicationName, false, ENTITY_NAME, productReturn.getId().toString())
        );
    }

    /**
     * {@code GET  /product-returns} : get all the Product Returns.
     *
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and the list of Product Returns in body.
     */
    @GetMapping("")
    public List<ProductReturn> getAllProductReturns() {
        LOG.debug("REST request to get all ProductReturns");
        return productReturnRepository.findAll();
    }

    /**
     * {@code GET  /product-returns/:id} : get the "id" productReturn.
     *
     * @param id the id of the productReturn to retrieve.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the productReturn, or with status {@code 404 (Not Found)}.
     */
    @GetMapping("/{id}")
    public ResponseEntity<ProductReturn> getProductReturn(@PathVariable("id") Long id) {
        LOG.debug("REST request to get ProductReturn : {}", id);
        Optional<ProductReturn> productReturn = productReturnRepository.findById(id);
        return ResponseUtil.wrapOrNotFound(productReturn);
    }

    /**
     * {@code DELETE  /product-returns/:id} : delete the "id" productReturn.
     *
     * @param id the id of the productReturn to delete.
     * @return the {@link ResponseEntity} with status {@code 204 (NO_CONTENT)}.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProductReturn(@PathVariable("id") Long id) {
        LOG.debug("REST request to delete ProductReturn : {}", id);
        productReturnRepository.deleteById(id);
        return ResponseEntity.noContent()
            .headers(HeaderUtil.createEntityDeletionAlert(applicationName, false, ENTITY_NAME, id.toString()))
            .build();
    }

    private <T> void updateIfPresent(Consumer<T> setter, T value) {
        if (value != null) {
            setter.accept(value);
        }
    }
}

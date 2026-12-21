package org.appgens.booking.web.rest;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import org.appgens.booking.domain.StockReplenishment;
import org.appgens.booking.repository.StockReplenishmentRepository;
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
 * REST controller for managing {@link org.appgens.booking.domain.StockReplenishment}.
 */
@RestController
@RequestMapping("/api/stock-replenishments")
@Transactional(rollbackFor = Exception.class)
public class StockReplenishmentResource {

    private static final Logger LOG = LoggerFactory.getLogger(StockReplenishmentResource.class);

    private static final String ENTITY_NAME = "stockReplenishment";

    @Value("${jhipster.clientApp.name:booking}")
    private String applicationName;

    private final StockReplenishmentRepository stockReplenishmentRepository;

    public StockReplenishmentResource(StockReplenishmentRepository stockReplenishmentRepository) {
        this.stockReplenishmentRepository = stockReplenishmentRepository;
    }

    /**
     * {@code POST  /stock-replenishments} : Create a new stockReplenishment.
     *
     * @param stockReplenishment the stockReplenishment to create.
     * @return the {@link ResponseEntity} with status {@code 201 (Created)} and with body the new stockReplenishment, or with status {@code 400 (Bad Request)} if the stockReplenishment already has an ID.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PostMapping("")
    public ResponseEntity<StockReplenishment> createStockReplenishment(@Valid @RequestBody StockReplenishment stockReplenishment)
        throws URISyntaxException {
        LOG.debug("REST request to save StockReplenishment : {}", stockReplenishment);
        if (stockReplenishment.getId() != null) {
            throw new BadRequestAlertException("A new stockReplenishment cannot already have an ID", ENTITY_NAME, "idexists");
        }
        stockReplenishment = stockReplenishmentRepository.save(stockReplenishment);
        return ResponseEntity.created(new URI("/api/stock-replenishments/" + stockReplenishment.getId()))
            .headers(HeaderUtil.createEntityCreationAlert(applicationName, false, ENTITY_NAME, stockReplenishment.getId().toString()))
            .body(stockReplenishment);
    }

    /**
     * {@code PUT  /stock-replenishments/:id} : Updates an existing stockReplenishment.
     *
     * @param id the id of the stockReplenishment to save.
     * @param stockReplenishment the stockReplenishment to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated stockReplenishment,
     * or with status {@code 400 (Bad Request)} if the stockReplenishment is not valid,
     * or with status {@code 500 (Internal Server Error)} if the stockReplenishment couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PutMapping("/{id}")
    public ResponseEntity<StockReplenishment> updateStockReplenishment(
        @PathVariable(value = "id", required = false) final Long id,
        @Valid @RequestBody StockReplenishment stockReplenishment
    ) throws URISyntaxException {
        LOG.debug("REST request to update StockReplenishment : {}, {}", id, stockReplenishment);
        if (stockReplenishment.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, stockReplenishment.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!stockReplenishmentRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        stockReplenishment = stockReplenishmentRepository.save(stockReplenishment);
        return ResponseEntity.ok()
            .headers(HeaderUtil.createEntityUpdateAlert(applicationName, false, ENTITY_NAME, stockReplenishment.getId().toString()))
            .body(stockReplenishment);
    }

    /**
     * {@code PATCH  /stock-replenishments/:id} : Partial updates given fields of an existing stockReplenishment, field will ignore if it is null
     *
     * @param id the id of the stockReplenishment to save.
     * @param stockReplenishment the stockReplenishment to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated stockReplenishment,
     * or with status {@code 400 (Bad Request)} if the stockReplenishment is not valid,
     * or with status {@code 404 (Not Found)} if the stockReplenishment is not found,
     * or with status {@code 500 (Internal Server Error)} if the stockReplenishment couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PatchMapping(value = "/{id}", consumes = { "application/json", "application/merge-patch+json" })
    public ResponseEntity<StockReplenishment> partialUpdateStockReplenishment(
        @PathVariable(value = "id", required = false) final Long id,
        @NotNull @RequestBody StockReplenishment stockReplenishment
    ) throws URISyntaxException {
        LOG.debug("REST request to partially update StockReplenishment : {}, {}", id, stockReplenishment);
        if (stockReplenishment.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, stockReplenishment.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!stockReplenishmentRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        Optional<StockReplenishment> result = stockReplenishmentRepository
            .findById(stockReplenishment.getId())
            .map(existingStockReplenishment -> {
                updateIfPresent(existingStockReplenishment::setQuantity, stockReplenishment.getQuantity());
                updateIfPresent(existingStockReplenishment::setIdempotencyKey, stockReplenishment.getIdempotencyKey());

                return existingStockReplenishment;
            })
            .map(stockReplenishmentRepository::save);

        return ResponseUtil.wrapOrNotFound(
            result,
            HeaderUtil.createEntityUpdateAlert(applicationName, false, ENTITY_NAME, stockReplenishment.getId().toString())
        );
    }

    /**
     * {@code GET  /stock-replenishments} : get all the Stock Replenishments.
     *
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and the list of Stock Replenishments in body.
     */
    @GetMapping("")
    public List<StockReplenishment> getAllStockReplenishments() {
        LOG.debug("REST request to get all StockReplenishments");
        return stockReplenishmentRepository.findAll();
    }

    /**
     * {@code GET  /stock-replenishments/:id} : get the "id" stockReplenishment.
     *
     * @param id the id of the stockReplenishment to retrieve.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the stockReplenishment, or with status {@code 404 (Not Found)}.
     */
    @GetMapping("/{id}")
    public ResponseEntity<StockReplenishment> getStockReplenishment(@PathVariable("id") Long id) {
        LOG.debug("REST request to get StockReplenishment : {}", id);
        Optional<StockReplenishment> stockReplenishment = stockReplenishmentRepository.findById(id);
        return ResponseUtil.wrapOrNotFound(stockReplenishment);
    }

    /**
     * {@code DELETE  /stock-replenishments/:id} : delete the "id" stockReplenishment.
     *
     * @param id the id of the stockReplenishment to delete.
     * @return the {@link ResponseEntity} with status {@code 204 (NO_CONTENT)}.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteStockReplenishment(@PathVariable("id") Long id) {
        LOG.debug("REST request to delete StockReplenishment : {}", id);
        stockReplenishmentRepository.deleteById(id);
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

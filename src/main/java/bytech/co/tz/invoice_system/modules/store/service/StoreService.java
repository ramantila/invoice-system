package bytech.co.tz.invoice_system.modules.store.service;

import bytech.co.tz.invoice_system.modules.stocks.repository.StockRepository;
import bytech.co.tz.invoice_system.modules.store.entity.Store;
import bytech.co.tz.invoice_system.modules.store.payload.StoreRequest;
import bytech.co.tz.invoice_system.modules.store.repository.StoreRepository;
import bytech.co.tz.invoice_system.modules.store.response.StoreResponse;
import bytech.co.tz.invoice_system.modules.users.repository.UserRepository;
import bytech.co.tz.invoice_system.common.pagination.PageResponse;
import bytech.co.tz.invoice_system.common.pagination.Paging;
import org.springframework.data.domain.Sort;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class StoreService {
    private final StoreRepository storeRepository;
    private final UserRepository userRepository;
    private final StockRepository stockRepository;

    @Transactional
    public StoreResponse create(StoreRequest request) {
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        if (storeRepository.existsByCodeIgnoreCaseAndDeletedAtIsNull(code)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Store code already exists");
        }

        Store store = Store.builder()
                .name(request.name().trim())
                .code(code)
                .build();

        return toResponse(storeRepository.save(store));
    }

    @Transactional(readOnly = true)
    public PageResponse<StoreResponse> findAll(int page, int size) {
        return PageResponse.of(storeRepository.findAllByDeletedAtIsNull(Paging.of(page, size, Sort.by("name"))),
                this::toResponse);
    }

    @Transactional(readOnly = true)
    public StoreResponse findById(UUID id) {
        return toResponse(getActiveStore(id));
    }

    @Transactional
    public StoreResponse update(UUID id, StoreRequest request) {
        Store store = getActiveStore(id);
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        if (storeRepository.existsByCodeIgnoreCaseAndDeletedAtIsNullAndIdNot(code, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Store code already exists");
        }

        store.setName(request.name().trim());
        store.setCode(code);

        return toResponse(storeRepository.save(store));
    }

    @Transactional
    public void delete(UUID id) {
        Store store = getActiveStore(id);

        if (userRepository.existsByStore_IdAndDeletedAtIsNull(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Store still has one or more users");
        }
        if (stockRepository.existsByStore_IdAndDeletedAtIsNull(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Store still has stock records");
        }

        store.softDelete();
        storeRepository.save(store);
    }

    private Store getActiveStore(UUID id) {
        return storeRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Store not found"));
    }

    private StoreResponse toResponse(Store store) {
        return new StoreResponse(
                store.getId(),
                store.getName(),
                store.getCode()
        );
    }
}

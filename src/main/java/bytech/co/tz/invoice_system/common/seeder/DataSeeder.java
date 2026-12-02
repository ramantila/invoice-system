package bytech.co.tz.invoice_system.common.seeder;

import bytech.co.tz.invoice_system.modules.store.entity.Store;
import bytech.co.tz.invoice_system.modules.store.repository.StoreRepository;
import bytech.co.tz.invoice_system.modules.permissions.entity.Permission;
import bytech.co.tz.invoice_system.modules.permissions.repository.PermissionRepository;
import bytech.co.tz.invoice_system.modules.rolepermissions.service.RolePermissionService;
import bytech.co.tz.invoice_system.modules.roles.entity.Role;
import bytech.co.tz.invoice_system.modules.roles.repository.RoleRepository;
import bytech.co.tz.invoice_system.modules.users.entity.User;
import bytech.co.tz.invoice_system.modules.users.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

// Runs on every startup and only creates what is missing, so it is safe to
// leave on. Existing records (including the admin's password) are never changed,
// except that the Super Admin role is topped up with every active permission.
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DataSeeder implements ApplicationRunner {
    // Permission names are <RESOURCE>_<ACTION>, e.g. USER_CREATE.
    private static final List<String> RESOURCES = List.of(
            "PROFORMA", "INVOICE", "DELIVERY_NOTE", "CUSTOMER", "SUPPLIER", "LPO", "PRODUCT", "STOCK", "STORE", "USER", "ROLE", "PERMISSION", "ROLE_PERMISSION", "APPLICATION"
    );
    private static final List<String> ACTIONS = List.of("VIEW", "CREATE", "UPDATE", "DELETE");

    private final PermissionRepository permissionRepository;
    private final StoreRepository storeRepository;
    private final RoleRepository roleRepository;
    private final RolePermissionService rolePermissionService;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed.store-name}")
    private String storeName;

    @Value("${app.seed.store-code}")
    private String storeCode;

    @Value("${app.seed.role-name}")
    private String roleName;

    @Value("${app.seed.admin.username}")
    private String adminUsername;

    @Value("${app.seed.admin.password}")
    private String adminPassword;

    @Value("${app.seed.admin.first-name}")
    private String adminFirstName;

    @Value("${app.seed.admin.last-name}")
    private String adminLastName;

    @Value("${app.seed.admin.phone}")
    private String adminPhone;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        int createdPermissions = seedPermissions();
        Store store = seedStore();
        Role role = seedSuperAdminRole();
        boolean createdAdmin = seedAdminUser(store, role);

        log.info("Seeder finished: {} permission(s) created, admin user {}",
                createdPermissions, createdAdmin ? "created" : "already present");
    }

    private int seedPermissions() {
        int created = 0;
        for (String name : permissionNames()) {
            if (!permissionRepository.existsByNameIgnoreCaseAndDeletedAtIsNull(name)) {
                permissionRepository.save(Permission.builder().name(name).build());
                created++;
            }
        }
        return created;
    }

    private Store seedStore() {
        Store store = storeRepository.findFirstByNameIgnoreCaseAndDeletedAtIsNull(storeName)
                .orElseGet(() -> Store.builder().name(storeName).build());
        // Also fills in the code on a store seeded before stores had codes.
        if (store.getCode() == null) {
            store.setCode(storeCode);
            store = storeRepository.save(store);
        }
        return store;
    }

    private Role seedSuperAdminRole() {
        Role role = roleRepository.findFirstByNameIgnoreCaseAndDeletedAtIsNull(roleName)
                .orElseGet(() -> roleRepository.save(Role.builder()
                        .name(roleName)
                        .description("Full access to every module")
                        .active(true)
                        .build()));

        Set<UUID> allPermissionIds = permissionRepository.findAllByDeletedAtIsNullOrderByNameAsc()
                .stream()
                .map(Permission::getId)
                .collect(Collectors.toSet());
        rolePermissionService.replacePermissions(role, allPermissionIds);
        return role;
    }

    private boolean seedAdminUser(Store store, Role role) {
        if (userRepository.existsByUsernameIgnoreCaseAndDeletedAtIsNull(adminUsername)) {
            return false;
        }

        User admin = User.builder()
                .store(store)
                .firstName(adminFirstName)
                .lastName(adminLastName)
                .phone(adminPhone)
                .username(adminUsername)
                .password(passwordEncoder.encode(adminPassword))
                .roles(new HashSet<>(Set.of(role)))
                .build();
        userRepository.save(admin);

        log.warn("Seeded admin user '{}' with the configured default password. Change it after first login.",
                adminUsername);
        return true;
    }

    private static List<String> permissionNames() {
        List<String> names = new ArrayList<>();
        for (String resource : RESOURCES) {
            for (String action : ACTIONS) {
                names.add(resource + "_" + action);
            }
        }
        return names;
    }
}

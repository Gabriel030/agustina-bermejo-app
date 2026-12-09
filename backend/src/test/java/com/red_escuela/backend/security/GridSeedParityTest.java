package com.red_escuela.backend.security;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.config.RoleAuthorityExpander;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.permission.PermissionGate;
import com.red_escuela.backend.shared.permission.PermissionMode;
import com.red_escuela.backend.shared.permission.PermissionPolicyStore;
import com.red_escuela.backend.shared.permission.PermissionSnapshot;
import com.red_escuela.backend.shared.permission.PermissionSnapshotCache;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import com.red_escuela.backend.shared.permission.RequiresPermissionWithoutInheritance;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class GridSeedParityTest extends AbstractIntegrationTest {

    private static final Path EXCEPTIONS = Path.of("src", "test", "resources", "security", "permission-parity-exceptions.csv");

    private record GateRule(String code, String legacyRoles, boolean withoutInheritance) {
    }

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping handlerMapping;
    @Autowired
    private PermissionPolicyStore policyStore;
    @Autowired
    private RoleRepository roleRepository;

    @Test
    void everyGateDecisionInEnforceMatchesLegacyForEveryRole() {
        Map<String, GateRule> rulesByEndpoint = gateRulesByEndpoint();
        List<String> roles = roleRepository.findAll().stream().map(Role::getName).sorted().toList();
        PermissionSnapshot seed = policyStore.load();
        PermissionGate legacyGate = gateWithEveryModuleIn(PermissionMode.LEGACY, seed, rulesByEndpoint, roles);
        PermissionGate enforceGate = gateWithEveryModuleIn(PermissionMode.ENFORCE, seed, rulesByEndpoint, roles);
        assertThat(rulesByEndpoint).isNotEmpty();
        assertThat(roles).isNotEmpty();

        Set<String> discrepancies = new TreeSet<>();
        rulesByEndpoint.forEach((endpoint, rule) -> {
            for (String role : roles) {
                Authentication authentication = authenticationOf(role);
                boolean legacy = decide(legacyGate, authentication, rule);
                boolean enforce = decide(enforceGate, authentication, rule);
                if (legacy != enforce) {
                    discrepancies.add(role + "," + endpoint + "," + label(legacy) + "," + label(enforce));
                }
            }
        });

        Set<String> declared = declaredExceptions();
        Set<String> undeclared = new TreeSet<>(discrepancies);
        undeclared.removeAll(declared);
        Set<String> expired = declared.stream()
                .filter(line -> rulesByEndpoint.containsKey(endpointOf(line)))
                .filter(line -> !discrepancies.contains(line))
                .collect(Collectors.toCollection(TreeSet::new));
        assertThat(undeclared).as("discrepancias LEGACY vs ENFORCE no declaradas").isEmpty();
        assertThat(expired).as("excepciones declaradas que ya no ocurren").isEmpty();
    }

    private Map<String, GateRule> gateRulesByEndpoint() {
        Map<String, GateRule> rules = new HashMap<>();
        for (MappedEndpoint endpoint : MappedEndpointCatalog.listApplicationEndpoints(handlerMapping)) {
            gateRuleOf(endpoint.handler()).filter(rule -> !rule.legacyRoles().isEmpty()).ifPresent(rule -> rules.put(endpoint.key(), rule));
        }
        return rules;
    }

    private static Optional<GateRule> gateRuleOf(HandlerMethod handler) {
        RequiresPermission onMethod = AnnotatedElementUtils.findMergedAnnotation(handler.getMethod(), RequiresPermission.class);
        if (onMethod != null) {
            return Optional.of(new GateRule(onMethod.code(), onMethod.legacyRoles(), false));
        }
        RequiresPermissionWithoutInheritance onMethodWithout = AnnotatedElementUtils.findMergedAnnotation(handler.getMethod(), RequiresPermissionWithoutInheritance.class);
        if (onMethodWithout != null) {
            return Optional.of(new GateRule(onMethodWithout.code(), onMethodWithout.legacyRoles(), true));
        }
        RequiresPermission onType = AnnotatedElementUtils.findMergedAnnotation(handler.getBeanType(), RequiresPermission.class);
        if (onType != null) {
            return Optional.of(new GateRule(onType.code(), onType.legacyRoles(), false));
        }
        RequiresPermissionWithoutInheritance onTypeWithout = AnnotatedElementUtils.findMergedAnnotation(handler.getBeanType(), RequiresPermissionWithoutInheritance.class);
        return Optional.ofNullable(onTypeWithout)
                .map(annotation -> new GateRule(annotation.code(), annotation.legacyRoles(), true));
    }

    private static PermissionGate gateWithEveryModuleIn(PermissionMode mode, PermissionSnapshot seed,
                                                        Map<String, GateRule> rulesByEndpoint, List<String> roles) {
        Set<String> modules = rulesByEndpoint.values().stream()
                .map(rule -> moduleOf(rule.code()))
                .collect(Collectors.toSet());
        Map<String, PermissionMode> modes = new HashMap<>();
        for (String role : roles) {
            for (String module : modules) {
                modes.put(PermissionSnapshot.modeKey(role, module), mode);
            }
        }
        PermissionSnapshot snapshot = new PermissionSnapshot(seed.permissionsByRole(), modes);
        PermissionSnapshotCache cache = new PermissionSnapshotCache(() -> snapshot, Clock.systemUTC());
        return new PermissionGate(cache, (role, permission, legacyDecision, permissionDecision) -> { });
    }

    private static boolean decide(PermissionGate gate, Authentication authentication, GateRule rule) {
        return rule.withoutInheritance()
                ? gate.allowsWithoutInheritance(authentication, rule.code(), rule.legacyRoles())
                : gate.allows(authentication, rule.code(), rule.legacyRoles());
    }

    private static Authentication authenticationOf(String role) {
        List<GrantedAuthority> authorities = RoleAuthorityExpander.expand(List.of(role)).stream()
                .<GrantedAuthority>map(name -> new SimpleGrantedAuthority("ROLE_" + name))
                .toList();
        return new UsernamePasswordAuthenticationToken(1L, null, authorities);
    }

    private static String moduleOf(String code) {
        int dot = code.indexOf('.');
        return dot < 0 ? code : code.substring(0, dot);
    }

    private static String label(boolean allowed) {
        return allowed ? "ALLOWED" : "DENIED";
    }

    private static String endpointOf(String line) {
        return line.split(",")[1];
    }

    private static Set<String> declaredExceptions() {
        List<String> lines;
        try {
            lines = Files.readAllLines(EXCEPTIONS);
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        }
        assertThat(lines.get(0)).isEqualTo("role,endpoint,legacy,enforce,issue");
        List<String> declared = new ArrayList<>();
        for (String line : lines.subList(1, lines.size())) {
            if (line.isBlank()) {
                continue;
            }
            int lastComma = line.lastIndexOf(',');
            assertThat(line.substring(lastComma + 1).trim()).as("la excepcion exige un issue: %s", line).matches("#\\d+");
            declared.add(line.substring(0, lastComma));
        }
        return declared.stream().collect(Collectors.toCollection(TreeSet::new));
    }
}

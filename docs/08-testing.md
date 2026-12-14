# Testing

`./mvnw verify` runs everything. It must pass before you push, and the pull request check runs it again.

## Kinds of tests

| Kind | Where | Speed | What |
| --- | --- | --- | --- |
| Architecture | `architecture/ArchitectureTest` | seconds | the layer and module rules (docs/02) |
| Business rules | `businessrules/brNN_*/...Test` | milliseconds | plain JUnit, every case of a rule |
| Integration | `ApplicationIntegrationTest` and your FR tests | ~30 s start, then fast | the real app on an embedded PostgreSQL 16 |

The integration tests start a real PostgreSQL 16 (zonky embedded-postgres), run every Flyway migration and
the seed data, and call the API through MockMvc with real security. No Docker, no shared database.

## Writing a test for your FR

Put it next to your package: `src/test/java/lk/timbertrack/<module>/<frNN_name>/<Thing>ApiTest.java`.

```java
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureEmbeddedDatabase(type = DatabaseType.POSTGRES, provider = DatabaseProvider.ZONKY)
@ActiveProfiles("test")
class TreeApprovalApiTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    PasswordEncoder passwordEncoder;
    @Autowired
    AppUserDetailsService userDetails;

    /** A real user with a role from the seed data (ADMIN, FOREST_OFFICER, AUDITOR ...). */
    private AppUserDetails userWithRole(String email, String roleCode) {
        Long id = jdbc.queryForObject("""
                INSERT INTO auth.users (email, full_name, password_hash, status, mfa_required)
                VALUES (?, 'Test user', ?, 'ACTIVE', false)
                ON CONFLICT (email) DO UPDATE SET full_name = EXCLUDED.full_name RETURNING id
                """, Long.class, email, passwordEncoder.encode("Password-2026"));
        jdbc.update("INSERT INTO auth.user_roles (user_id, role_id) SELECT ?, id FROM auth.roles WHERE code = ? "
                + "ON CONFLICT DO NOTHING", id, roleCode);
        return (AppUserDetails) userDetails.loadUserByUsername(email);
    }

    @Test
    void approveMovesTreeToApproved() throws Exception {
        AppUserDetails surveyor = userWithRole("surveyor@test.local", "FOREST_OFFICER");
        AppUserDetails manager = userWithRole("manager@test.local", "MANAGER");
        // arrange: create the tree as the surveyor (through the API), read its id
        // act: the manager approves (BR-07: not the same person)
        mvc.perform(post("/api/v1/site-tree/tree-approvals/{treeId}/approve", treeId).with(user(manager)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"version\":0}"))
                // assert
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));
    }
}
```

Look at `ApplicationIntegrationTest` for working examples of: sign-in, permissions, version conflict,
maker-checker (two different users), child rows, idempotency and error bodies.

Keep the same annotations on every integration test class, so Spring reuses one application context
(and one database) for the whole run. Tests share that database: create your own rows with unique values
(for example `"T-" + UUID.randomUUID()`) and never expect a table to be empty.

## What to test for each endpoint

- the happy path (status code and the important fields)
- validation: a missing required field → 400 `VALIDATION_FAILED` with `fieldErrors`
- permission: a role without the permission → 403 `FORBIDDEN`
- every business rule the endpoint checks → the rule's code
- status: an action in the wrong status → 409 `INVALID_STATUS`
- version: a stale version → 409 `VERSION_CONFLICT`

## Running one test

```bash
./mvnw test -Dtest=TreeApprovalApiTest
./mvnw test -Dtest='TreeApprovalApiTest#approveMovesTreeToApproved'
```

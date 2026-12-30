# Database Schema

## 1. Ownership and migration policy

PostgreSQL owns the application schema. Spring Boot must never create, update,
or delete tables automatically.

```properties
spring.jpa.hibernate.ddl-auto=validate
```

Flyway manages future schema changes. Migration files are stored under:

```text
src/main/resources/db/migration
```

The existing database was baselined at Flyway version `1`. The baseline did not
recreate existing objects. Future changes must use new versioned migrations
(`V2`, `V3`, and so on).

Flyway's internal table is:

```text
flyway_schema_history
```

## 2. Schema overview

```text
app_user
    |
    |-- water_meter_reading.recorded_by_uuid
    |-- document.created_by_uuid

house
    |
    |-- agreement.house_uuid
    |-- water_meter_reading.house_uuid

tenant
    |
    |-- agreement.tenant_uuid
    |-- document.tenant_uuid

agreement
    |
    |-- document.agreement_uuid
    |-- water_bill.agreement_uuid
    |-- email_notification.agreement_uuid
```

## 3. Common conventions

- Primary keys use `UUID`.
- PostgreSQL generates UUIDs using `gen_random_uuid()`.
- All business tables contain `created_at` and `updated_at`.
- Foreign keys use the `<table>_uuid` convention.
- Financial values use `NUMERIC`, never floating-point types.
- Historical records are retained; destructive deletes are restricted where
  history depends on the record.

## 4. `app_user`

### Purpose

Stores authenticated application users. It is not the tenant master table.

### Columns

| Column | Type | Required | Description |
|---|---|---:|---|
| `uuid` | `UUID` | Yes | Technical primary key |
| `username` | `VARCHAR` | Yes | Unique login name |
| `full_name` | `VARCHAR` | Yes | Display name |
| `email` | `VARCHAR` | Yes | Unique email address |
| `password_hash` | `VARCHAR` | Yes | BCrypt password hash; never plaintext |
| `role` | `user_role` | Yes | `ADMIN` or `USER` |
| `is_active` | `BOOLEAN` | Yes | Whether login is permitted |
| `created_at` | `TIMESTAMPTZ` | Yes | Creation timestamp |
| `updated_at` | `TIMESTAMPTZ` | Yes | Last update timestamp |

### Constraints and indexes

- Primary key: `uuid`
- Unique: `username`
- Unique: `email`
- `is_active` defaults to `TRUE`

Users are inserted by Spring Boot using BCrypt. No seed users are stored in
the repository.

## 5. `house`

### Purpose

Stores permanent information about a rental unit.

Rent, security deposit, tenant, and occupancy are intentionally excluded.
Those are agreement-specific or derived values.

### Columns

| Column | Type | Required | Description |
|---|---|---:|---|
| `uuid` | `UUID` | Yes | Technical primary key |
| `house_number` | `VARCHAR(50)` | Yes | Unique business identifier |
| `configuration` | `VARCHAR(20)` | Yes | Layout such as `1BHK` or `2BHK` |
| `floor_number` | `SMALLINT` | Yes | Floor number; `0` represents ground floor |
| `created_at` | `TIMESTAMPTZ` | Yes | Creation timestamp |
| `updated_at` | `TIMESTAMPTZ` | Yes | Last update timestamp |

The water-meter number is not duplicated because it is the same as
`house_number`.

### Constraints and indexes

- Primary key: `uuid`
- Unique: `house_number`
- House number cannot be blank
- Configuration must follow the current `nBHK` format
- Floor number must be non-negative

## 6. `tenant`

### Purpose

Stores tenant master information independently from rental agreements.

A tenant may have multiple agreements over time.

### Columns

| Column | Type | Required | Description |
|---|---|---:|---|
| `uuid` | `UUID` | Yes | Technical primary key |
| `full_name` | `VARCHAR(200)` | Yes | Tenant name |
| `phone_number` | `VARCHAR(30)` | Yes | Primary contact number |
| `email` | `VARCHAR(255)` | No | Optional email address |
| `occupation` | `VARCHAR(100)` | No | Optional occupation |
| `created_at` | `TIMESTAMPTZ` | Yes | Creation timestamp |
| `updated_at` | `TIMESTAMPTZ` | Yes | Last update timestamp |

Tenant-to-house relationships are not stored here. They are represented by
`agreement`.

## 7. `agreement`

### Purpose

Central business table representing a tenant's rental contract for a house.

### Columns

| Column | Type | Required | Description |
|---|---|---:|---|
| `uuid` | `UUID` | Yes | Technical primary key |
| `agreement_number` | `VARCHAR(30)` | Yes | Unique business identifier |
| `house_uuid` | `UUID` | Yes | Referenced house |
| `tenant_uuid` | `UUID` | Yes | Referenced tenant |
| `start_date` | `DATE` | Yes | Agreement start |
| `end_date` | `DATE` | Yes | Scheduled expiry |
| `monthly_rent` | `NUMERIC(12,2)` | Yes | Rent for this agreement |
| `security_deposit` | `NUMERIC(12,2)` | Yes | Deposit for this agreement |
| `status` | `VARCHAR(20)` | Yes | `ACTIVE` or `TERMINATED` |
| `termination_date` | `DATE` | No | Early termination date |
| `termination_reason` | `TEXT` | No | Reason for termination |
| `remarks` | `TEXT` | No | Optional notes |
| `created_at` | `TIMESTAMPTZ` | Yes | Creation timestamp |
| `updated_at` | `TIMESTAMPTZ` | Yes | Last update timestamp |

Expiry is derived from `end_date`; it is not stored as a separate status.

### Constraints and relationships

- `agreement_number` is unique.
- `end_date` must not precede `start_date`.
- Rent and deposit must be non-negative.
- A terminated agreement requires `termination_date`.
- House and tenant deletion is restricted when agreement history exists.
- One agreement has exactly one tenant.
- One house may have many historical agreements.

The active-agreement uniqueness rule should be enforced with:

```sql
CREATE UNIQUE INDEX uq_agreement_active_house
    ON agreement (house_uuid)
    WHERE status = 'ACTIVE';
```

## 8. `water_meter_reading`

### Purpose

Stores the cumulative water-meter reading uploaded for a house for a specific
month.

This table stores raw readings only. Consumption and amount due belong to
`water_bill`.

### Columns

| Column | Type | Required | Description |
|---|---|---:|---|
| `uuid` | `UUID` | Yes | Technical primary key |
| `house_uuid` | `UUID` | Yes | Referenced house |
| `reading_month` | `DATE` | Yes | Month represented; first day of month |
| `reading_value_litres` | `NUMERIC(12,3)` | Yes | Cumulative reading in litres |
| `recorded_by_uuid` | `UUID` | No | User who recorded the reading |
| `remarks` | `TEXT` | No | Optional notes |
| `created_at` | `TIMESTAMPTZ` | Yes | Creation timestamp |
| `updated_at` | `TIMESTAMPTZ` | Yes | Last update timestamp |

### Constraints and indexes

- One reading per house per month.
- Reading values cannot be negative.
- The reading month must be the first day of its month.
- House deletion is restricted.
- Recording user deletion sets `recorded_by_uuid` to `NULL`.

Consumption is calculated as:

```text
current reading - previous reading
```

## 9. `water_bill`

### Purpose

Stores the calculated monthly water charge for an agreement.

Calculated values are persisted so historical bills do not change if the
allowance or rate changes later.

### Columns

| Column | Type | Required | Description |
|---|---|---:|---|
| `uuid` | `UUID` | Yes | Technical primary key |
| `agreement_uuid` | `UUID` | Yes | Agreement being billed |
| `billing_month` | `DATE` | Yes | Billing month |
| `previous_reading_litres` | `NUMERIC(12,3)` | Yes | Previous cumulative reading |
| `current_reading_litres` | `NUMERIC(12,3)` | Yes | Current cumulative reading |
| `water_used_litres` | `NUMERIC(12,3)` | Yes | Calculated consumption |
| `free_allowance_litres` | `NUMERIC(12,3)` | Yes | Allowance snapshot |
| `chargeable_water_litres` | `NUMERIC(12,3)` | Yes | Consumption above allowance |
| `rate_per_litre` | `NUMERIC(10,2)` | Yes | Rate snapshot |
| `amount_due` | `NUMERIC(12,2)` | Yes | Calculated amount |
| `bill_status` | `VARCHAR(20)` | Yes | `GENERATED`, `ISSUED`, or `CANCELLED` |
| `remarks` | `TEXT` | No | Optional notes |
| `created_at` | `TIMESTAMPTZ` | Yes | Creation timestamp |
| `updated_at` | `TIMESTAMPTZ` | Yes | Last update timestamp |

### Calculation

```text
water_used_litres =
    current_reading_litres - previous_reading_litres

chargeable_water_litres =
    greatest(water_used_litres - free_allowance_litres, 0)

amount_due =
    round(chargeable_water_litres * rate_per_litre, 2)
```

The first bill may use a previous reading of zero when the reading represents
the beginning of the system's billing history.

### Constraints and indexes

- One bill per agreement per month.
- Current reading cannot be less than previous reading.
- Calculation values must be non-negative.
- The database validates the charge and amount formulas.
- Agreement deletion is restricted.

## 10. `document`

### Purpose

Stores metadata for tenant Aadhaar documents and agreement documents.
The physical file is stored in protected object storage, not in PostgreSQL.

### Supported document workflow

- `AADHAAR`: linked to `tenant`
- `AGREEMENT_DRAFT`: generated from the agreement template
- `AGREEMENT_SIGNED`: uploaded after tenant and owner signatures

Draft and signed files are separate records. The signed file must not overwrite
the generated draft.

### Columns

| Column | Type | Required | Description |
|---|---|---:|---|
| `uuid` | `UUID` | Yes | Technical primary key |
| `tenant_uuid` | `UUID` | Conditional | Parent for Aadhaar documents |
| `agreement_uuid` | `UUID` | Conditional | Parent for agreement documents |
| `document_type` | `VARCHAR(30)` | Yes | Aadhaar, draft, or signed |
| `document_state` | `VARCHAR(20)` | Yes | `ACTIVE`, `SUPERSEDED`, or `REVOKED` |
| `original_file_name` | `VARCHAR(255)` | Yes | User-facing file name |
| `storage_object_key` | `VARCHAR(500)` | Yes | Protected storage identifier |
| `content_type` | `VARCHAR(100)` | Yes | MIME type |
| `file_size_bytes` | `BIGINT` | Yes | File size |
| `checksum_sha256` | `CHAR(64)` | Yes | File integrity checksum |
| `template_version` | `VARCHAR(30)` | No | Agreement template version |
| `supersedes_document_uuid` | `UUID` | No | Previous document version |
| `created_by_uuid` | `UUID` | No | User who created/uploaded it |
| `signed_at` | `TIMESTAMPTZ` | No | Signature date when known |
| `created_at` | `TIMESTAMPTZ` | Yes | Creation timestamp |
| `updated_at` | `TIMESTAMPTZ` | Yes | Last update timestamp |

Exactly one of `tenant_uuid` and `agreement_uuid` must be populated.
Aadhaar documents must use `tenant_uuid`; agreement documents must use
`agreement_uuid`.

Sensitive documents require encryption, authorization checks, signed download
URLs, and access auditing.

## 11. `email_notification`

### Purpose

Durable outbound email queue and delivery audit record.

The recipient address is stored as a snapshot so historical notifications are
not changed when a tenant updates their email address.

### Columns

| Column | Type | Required | Description |
|---|---|---:|---|
| `uuid` | `UUID` | Yes | Technical primary key |
| `agreement_uuid` | `UUID` | Yes | Related agreement |
| `notification_type` | `VARCHAR(50)` | Yes | Notification category |
| `template_code` | `VARCHAR(100)` | Yes | Email template identifier |
| `idempotency_key` | `VARCHAR(200)` | Yes | Prevents duplicate notifications |
| `recipient_email` | `VARCHAR(255)` | Yes | Recipient snapshot |
| `recipient_name` | `VARCHAR(200)` | No | Recipient name snapshot |
| `subject` | `VARCHAR(255)` | Yes | Rendered subject |
| `body` | `TEXT` | Yes | Rendered email body |
| `notification_status` | `VARCHAR(20)` | Yes | Queue/delivery state |
| `scheduled_at` | `TIMESTAMPTZ` | Yes | Earliest send time |
| `attempt_count` | `INTEGER` | Yes | Number of send attempts |
| `last_attempt_at` | `TIMESTAMPTZ` | No | Last attempt timestamp |
| `sent_at` | `TIMESTAMPTZ` | No | Successful send timestamp |
| `provider_message_id` | `VARCHAR(255)` | No | Email-provider reference |
| `last_error` | `TEXT` | No | Latest delivery failure |
| `created_at` | `TIMESTAMPTZ` | Yes | Creation timestamp |
| `updated_at` | `TIMESTAMPTZ` | Yes | Last update timestamp |

### Processing

A background worker claims queued records, sends the email, and updates the
status. `idempotency_key` prevents duplicate scheduled notifications.

The queue index covers records with status `QUEUED` or `FAILED` whose
`scheduled_at` has arrived.

## 12. `flyway_schema_history`

This is managed by Flyway and must not be modified manually.

It records migration versions, checksums, execution times, and success status.

## 13. Existing legacy database types

The following PostgreSQL enum types currently exist:

- `user_role`: `ADMIN`, `USER` — used by `app_user`
- `house_configuration`: `1BHK`, `2BHK` — currently not used by the `house`
  column, which is `VARCHAR(20)`
- `occupancy_status`: `VACANT`, `OCCUPIED` — intentionally not used because
  occupancy is derived from active agreements

The unused types should be removed through a future Flyway migration only after
confirming that no external database objects depend on them.

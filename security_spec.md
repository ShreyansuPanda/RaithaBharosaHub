# Security Specification: Raitha-Bharosa Hub

## 1. Data Invariants
- A farmer can only read and write their own profile (`/users/{userId}`).
- Soil records (`/users/{userId}/soil_records/{recordId}`) must belong to the authenticated user.
- Farming logs (`/users/{userId}/farming_logs/{logId}`) must belong to the authenticated user.
- Timestamps (`createdAt`, `recordedAt`, etc.) must be handled securely (mostly handled via client-side for now, but rules should ideally enforce server-time where possible).
- Crop types and languages must be from a strictly defined allowlist.

## 2. The "Dirty Dozen" Payloads (Red Team Test Cases)

| ID | Target Path | Payload | Expected | Reason |
|----|-------------|---------|----------|--------|
| 1  | `/users/victim` | `{ "name": "Attacker", "uid": "attacker_id" }` | 403 Denied | Identity Spoofing (Writing to another user's profile) |
| 2  | `/users/attacker` | `{ "name": "A", "language": "fr", "uid": "attacker" }` | 403 Denied | Schema Violation (Unsupported language 'fr') |
| 3  | `/users/attacker/soil_records/junk` | `{ "userId": "victim", "nitrogen": 50 }` | 403 Denied | Resource Poisoning (Setting victim userId in attacker's subcollection) |
| 4  | `/users/attacker/soil_records/123` | `{ "nitrogen": -50 }` | 403 Denied | Value Poisoning (Negative nitrogen level) |
| 5  | `/users/attacker` | `{ "name": "Large..." } (1MB string)` | 403 Denied | Size Exhaustion (Name field length limit) |
| 6  | `/users/attacker/farming_logs/1` | `{ "activity": "...", "userId": "attacker" }` (No Auth) | 403 Denied | Unauthorized Write |
| 7  | `/admin/settings` | `{ "give_me": "access" }` | 403 Denied | Default Deny (Accessing non-existing/protected collection) |
| 8  | `/users/attacker` | `{ "uid": "attacker", "role": "admin" }` | 403 Denied | Privilege Escalation (Shadow field 'role') |
| 9  | `/users/attacker/soil_records/large_id_...` | `{ ... }` (ID size > 128) | 403 Denied | ID Poisoning (Extremely large document ID) |
| 10 | `/users/attacker` | `{ "name": "New Name", "uid": "attacker" }` (Update name only) | 200 OK | Legitimate Update |
| 11 | `/users/victim` | `get request` | 403 Denied | Privacy Leak (Reading another farmer's profile) |
| 12 | `/users/attacker/soil_records/1` | `{ "nitrogen": "lots" }` | 403 Denied | Type Confusion (String instead of Number) |

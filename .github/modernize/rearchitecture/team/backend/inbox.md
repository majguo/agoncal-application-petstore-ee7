## 2026-05-20T07:54Z — from t3 [backend]
data.sql sets `customer.role` to null for all 6 seed users. PetstoreUserDetailsService must either default null roles to ROLE_USER, or t4's security work should patch the seed (admin→ADMIN, others→USER). Confirmed seed plaintexts: admin/admin and user/user (SHA-256+Base64 hashes preserved from legacy).

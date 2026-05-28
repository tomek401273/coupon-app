# Notatki — coupon-app (Q&A)

Zapis pytań zadanych podczas przeglądu kodu i odpowiedzi.

---

## 1. Czemu `Instant` a nie `LocalDate` / `LocalDateTime`?

`Instant` to najlepszy wybór dla pól audytowych typu `created_at`:
- `Instant` = punkt w czasie w UTC, zawsze jednoznaczny, bez strefy.
- `LocalDateTime` **nie ma strefy** — ta sama wartość może oznaczać różne momenty zależnie od serwera/DB. Pułapka przy deploymencie w innej strefie.
- W PostgreSQL: `Instant` → `TIMESTAMPTZ` (bezpieczne), `LocalDateTime` → `TIMESTAMP` (ryzykowne).

`LocalDate` ma sens dla daty bez czasu (np. „ważny do 31.12.2025"). Tu nie dotyczy.

## 2. Co z `LocalDateTime` ze strefą? (`ZonedDateTime` / `OffsetDateTime`)

- `OffsetDateTime` — data+czas+offset (`+02:00`), jednoznaczny, dobry kompromis.
- `ZonedDateTime` — data+czas+pełna strefa (`Europe/Warsaw`), zna DST, ale nadmiarowy dla `created_at`.

Dla `created_at` `Instant` i `OffsetDateTime` są praktycznie równoważne; `Instant` prostszy i bardziej idiomatyczny.

## 3. PostgreSQL gubi nazwę strefy — czy `Instant` ma ten problem? Czy `Instant` jest stary?

- `TIMESTAMPTZ` przechowuje wartość **zawsze w UTC**, nie przechowuje nazwy strefy. Przy `ZonedDateTime` Hibernate przy odczycie „zgaduje" strefę z konfiguracji JVM → różne wyniki na różnych serwerach.
- `Instant` tego problemu **nie ma** — zawsze UTC, nic nie trzeba odtwarzać.
- `Instant` **nie jest stary** — pochodzi z Java 8 (2014), z tej samej biblioteki `java.time` co `ZonedDateTime`. Stary i zły jest `java.util.Date`.

**Decyzja: zostawiamy `Instant`.** Jedna strefa (UTC), `ZonedDateTime` niepotrzebny.

## 4. `saveAndFlush` — czy potrzebny?

Tak. `saveAndFlush` wymusza wysłanie INSERT do bazy **od razu**, dzięki czemu `DataIntegrityViolationException` (naruszenie unique constraint) leci wewnątrz bloku `try/catch` i można go przepakować na wyjątek domenowy. Bez flush exception poleciałby dopiero przy commicie — poza `try/catch` → 500 zamiast 409.

## 5. Insert od razu, a commit kiedy?

- `saveAndFlush` → INSERT trafia do DB od razu, ale wciąż w tej samej (otwartej) transakcji — można rollback.
- COMMIT leci **na końcu metody `@Transactional`**, nie po flushu. Wszystkie operacje w `redeem` są w jednej transakcji; COMMIT po `return`, albo ROLLBACK przy wyjątku.

## 6. Sens robienia insertów od razu, ale bez natychmiastowego commitu?

**Atomowość (all-or-nothing).** W `redeem` INSERT redemption + UPDATE licznika muszą się udać razem albo wcale. Jedna transakcja gwarantuje, że jeśli np. kupon jest wyczerpany, cofany jest też wcześniejszy INSERT. Flush bez commitu pozwala sprawdzić constrainty wcześniej, zachowując możliwość rollbacku całości.

## 7. Czemu `saveAndFlush` lepsze od `save`?

Chodzi o **kiedy** poleci `DataIntegrityViolationException`:
- `save` → INSERT odłożony do pamięci Hibernate; exception leci dopiero przy flush na końcu transakcji → poza `try/catch` → 500.
- `saveAndFlush` → INSERT teraz; exception w `try/catch` → przepakowanie na 409.

## 8. `createCoupon` — po co tam `saveAndFlush`?

Ten sam powód: złapać naruszenie unique indexu `lower(code)` w `try/catch` i zwrócić 409 (`DuplicateCouponCodeException`) zamiast 500. Spójność z `recordRedemption`.

## 9. `recordRedemption` — czy to po to, żeby użyć kupon tylko raz?

Tak. Wstawia wiersz do `coupon_redemptions` jako dowód użycia. Constraint `UNIQUE (coupon_id, user_id)` blokuje drugą próbę tego samego użytkownika na poziomie bazy (bez `SELECT` przed `INSERT` → brak race condition). Kolumna `country` to audit.

## 10. `incrementUsageIfAvailable(...) == 0` — czy nie „podejżane"? Locki? Alternatywy?

To **wzorcowe** rozwiązanie (conditional/atomic UPDATE):
```sql
UPDATE coupons SET current_uses = current_uses + 1 WHERE id = :id AND current_uses < max_uses
```
Sprawdzenie i increment w jednym atomowym UPDATE; zwraca 1 (zaklepane) lub 0 (wyczerpane).

Alternatywy:
- **SELECT + check w Javie** → błędny (race condition).
- **Optimistic `@Version`** → poprawny, ale słaby przy dużej kontencji (retry storm), więcej kodu.
- **Pessimistic `FOR UPDATE`** → poprawny, ale zbędny narzut: serializuje wątki, trzyma lock przez całą transakcję.
- **Conditional UPDATE (obecne)** → poprawny i optymalny: 1 roundtrip, krótki lock, prosty kod. ✅

## 11. Po co drugi odczyt z bazy (`findById`) w `redeem`?

Bo `incrementUsageIfAvailable` ma `@Modifying(clearAutomatically = true)` — czyści persistence context po UPDATE. Obiekt `coupon` w pamięci miałby **przestarzały** `currentUses`. Ponowny odczyt zwraca świeży licznik do response.

## 12. Skoro ta sama transakcja — a co gdyby ktoś usunął kupon?

- Re-read i tak ma sens (stale entity po clear), niezależnie od transakcji.
- UPDATE założył **row-level lock** trzymany do końca transakcji. Konkurencyjny DELETE **zablokuje się** i poczeka na COMMIT. Więc `findById` zawsze znajdzie wiersz.
- `orElseThrow` w tym miejscu jest w praktyce nieosiągalny — to defensive guard, bo `findById` zwraca `Optional`.

## 13. Czy da się obsłużyć inaczej niż `orElseThrow`?

- **Opcja A** (wybrana): zostaw `Optional`, ale rzuć `IllegalStateException` zamiast `CouponNotFoundException`. Nieosiągalny branch mapuje się wtedy na 500 (złamany niezmiennik), a nie mylące 404.
- **Opcja B:** pominąć drugi query — skoro UPDATE zwrócił 1, wiadomo, że licznik wzrósł o 1; zaktualizować obiekt w pamięci. Oszczędza SELECT, ale wprowadza coupling i wymaga metody mutującej na encji.

## 14. A `findById` bez `Optional`?

Można zadeklarować metodę zwracającą `Coupon` zamiast `Optional<Coupon>`, ale przy braku wiersza zwróci **`null`** → cichy NPE później, bez kontekstu. To krok wstecz: zamienia jawny `Optional` (zmusza do obsługi) na ukryty null. `getReferenceById` też nie — zwraca leniwy proxy i rzuca `EntityNotFoundException` poza kontrolą.

## 15. Czy brakuje constraintu na unikalność `code`?

Nie. Unikalność jest w changeSet `002-coupons-code-unique-index`:
```sql
CREATE UNIQUE INDEX ux_coupons_code_lower ON coupons (lower(code))
```
To **case-insensitive** functional index — lepszy niż zwykły `unique: true`, bo serwis działa case-insensitive (`findByCodeIgnoreCase`). Zwykły constraint pozwoliłby na `SAVE10` i `save10` jako osobne kupony. TODO „dodaj unikalność" jest nieaktualne.

## 16. Czy jest test integracyjny na unikalność `code`?

Tak — `CouponApiIT.shouldRejectDuplicateCodeIgnoringCase`. Tworzy `WIOSNA`, potem próbuje `wiosna` (inna wielkość liter) i oczekuje 409 + `DUPLICATE_CODE`. Test integracyjny (Testcontainers, prawdziwy PostgreSQL), więc realnie sprawdza funkcyjny index `lower(code)`.

---

## Zmiany wprowadzone w kodzie

- `Coupon.java` — usunięty TODO przy `createdAt` (zostaje `Instant`).
- `CouponService.redeem` — drugi `findById` rzuca teraz `IllegalStateException` zamiast `CouponNotFoundException` (Opcja A); usunięte TODO.

# Spring's `data.sql` Requires `;` Statement Terminators

When migrating a Java EE container-managed SQL seed file (e.g. WildFly/JBoss `<datasource><sql>` bootstrap) to Spring Boot's `spring.sql.init.data-locations`, statements must end in `;` — Spring's `ScriptUtils` won't run them otherwise.

## What Happened
Migrating `agoncal-application-petstore-ee7`'s `init_db.sql` (53 KB, 286 INSERTs) to `petstore-new/src/main/resources/data.sql` for a Spring Boot 3 rewrite. The legacy file had **one** `;` total — most likely because the JBoss/WildFly data-source SQL loader interprets the file as line-delimited statements rather than `;`-delimited. Spring's default `ScriptUtils.DEFAULT_STATEMENT_SEPARATOR` is `";"`. With `spring.sql.init.continue-on-error: false` (the recommended setting), the app boot-fails with a SQL syntax error on what looks like an entire concatenated mass of INSERTs.

## Takeaway
- Never `cp init_db.sql data.sql` — always re-terminate statements.
- Strategy: split on `^\s*INSERT\s+INTO` (PowerShell `-match` or POSIX `awk`), append `;` to each accumulated statement, **preserve continuation lines** (some INSERTs span multiple physical lines because of embedded newlines in string literals).
- Alternative if the separator can't be standardised: set `spring.sql.init.separator: "\n\n"` (or any token guaranteed not to appear in the data) — fragile, do not recommend.
- Don't change `spring.sql.init.continue-on-error` to `true` to "hide" the problem — silent failures here mean missing seed data and broken tests downstream.

## Example
```powershell
$lines = Get-Content init_db.sql
$out = New-Object System.Collections.Generic.List[string]
$current = ""
foreach ($line in $lines) {
    if ($line -match '^\s*INSERT\s+INTO') {
        if ($current.Length -gt 0) { $out.Add($current.TrimEnd() + ';') }
        $current = $line
    } elseif ($line.Trim().Length -gt 0) {
        $current = $current + ' ' + $line.Trim()
    }
}
if ($current.Length -gt 0) { $out.Add($current.TrimEnd().TrimEnd(';') + ';') }
$out | Set-Content -Encoding UTF8 data.sql
```

## History
- 2026-05-20 (agoncal-petstore/t3): initial — caught during petstore-new bootstrap before any boot attempt.

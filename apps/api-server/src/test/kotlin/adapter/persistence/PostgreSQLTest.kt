package adapter.persistence

import com.zaxxer.hikari.pool.HikariPool.PoolInitializationException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import org.jdbi.v3.core.statement.UnableToExecuteStatementException
import java.sql.SQLException

class PostgreSQLTest :
  FunSpec({
    context("API サーバーの利用者の権限") {
      listOf(
        "表を作れない" to "create table extra (id integer)",
        "表を変えられない" to "alter table orders add column note text",
        "表を消せない" to "drop table orders",
        "表を一度に空にできない" to "truncate orders",
        "マイグレーションの記録を読めない" to "select * from atlas_schema_revisions.atlas_schema_revisions",
      ).forEach { (name, sql) ->
        test(name) {
          TestDatabase.open().use { postgres ->
            val failure = shouldThrow<UnableToExecuteStatementException> {
              postgres.jdbi.useHandle<RuntimeException> { handle -> val _ = handle.execute(sql) }
            }

            failure.cause.shouldBeInstanceOf<SQLException>().sqlState shouldBe INSUFFICIENT_PRIVILEGE
          }
        }
      }

      test("マイグレーションの記録のほかは、どのスキーマの表でも、データの読み書きの4つの権限だけを持つ") {
        TestDatabase.open().use { postgres ->
          val privileges = postgres.jdbi.withHandle<Map<String, String?>, RuntimeException> { handle ->
            handle.createQuery(TABLE_PRIVILEGES).mapToMap().associate { row ->
              row["name"].toString() to row["privileges"]?.toString()
            }
          }

          val (records, tables) = privileges.entries.partition { it.key.startsWith(prefix = "atlas_schema_revisions.") }
          records.map { it.value } shouldBe listOf(element = null)
          tables.map { it.value }.toSet() shouldBe setOf(element = "DELETE,INSERT,SELECT,UPDATE")
        }
      }
    }

    context("DB への接続") {
      test("つながらなければ、例外を投げる") {
        val _ = shouldThrow<PoolInitializationException> { TestDatabase.missing().open() }
      }
    }
  })

/** PostgreSQL が、権限が足りないときに返すエラーコード。 */
private const val INSUFFICIENT_PRIVILEGE = "42501"

/** 表ごとに、API サーバーの利用者が持つ権限を集める。全員（public）に付いた権限は `public:` を付けて区別する。 */
private const val TABLE_PRIVILEGES = """
  select
    c.relnamespace::regnamespace || '.' || c.relname as name,
    (
      select string_agg(p.privilege, ',' order by p.privilege)
      from aclexplode(c.relacl) a
      cross join lateral (select case a.grantee when 0 then 'public:' else '' end || a.privilege_type) p (privilege)
      where a.grantee in (0, current_user::regrole)
    ) as privileges
  from pg_class c
  where c.relnamespace::regnamespace::text not in ('pg_catalog', 'information_schema', 'pg_toast')
    and c.relkind in ('r', 'p', 'v', 'm', 'f')
"""

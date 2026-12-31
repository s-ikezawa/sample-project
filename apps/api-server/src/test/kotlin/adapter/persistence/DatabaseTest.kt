package adapter.persistence

import com.zaxxer.hikari.pool.HikariPool.PoolInitializationException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.maps.shouldNotBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import org.jdbi.v3.core.Jdbi
import org.jdbi.v3.core.statement.UnableToExecuteStatementException
import java.sql.SQLException

class DatabaseTest :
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
          TestDatabase.open().use { database ->
            val failure = shouldThrow<UnableToExecuteStatementException> {
              Jdbi.create(database).useHandle<RuntimeException> { handle -> val _ = handle.execute(sql) }
            }

            failure.cause.shouldBeInstanceOf<SQLException>().sqlState shouldBe INSUFFICIENT_PRIVILEGE
          }
        }
      }

      test("どの表でも、データの読み書きの4つの権限だけを持つ") {
        TestDatabase.open().use { database ->
          val privileges = Jdbi.create(database).withHandle<Map<String, String?>, RuntimeException> { handle ->
            handle.createQuery(TABLE_PRIVILEGES).mapToMap().associate { row ->
              row["name"].toString() to row["privileges"]?.toString()
            }
          }

          privileges.shouldNotBeEmpty()
          privileges.values.toSet() shouldBe setOf(element = "DELETE,INSERT,SELECT,UPDATE")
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

/** 表ごとに、API サーバーの利用者が持つ権限を集める。全員（public）に付いた権限も含める。 */
private const val TABLE_PRIVILEGES = """
  select
    c.relname as name,
    (
      select string_agg(distinct a.privilege_type, ',' order by a.privilege_type)
      from aclexplode(c.relacl) a
      where a.grantee in (0, current_user::regrole)
    ) as privileges
  from pg_class c
  where c.relnamespace = 'public'::regnamespace and c.relkind in ('r', 'p', 'v', 'm')
"""

package adapter.persistence

import domain.Order
import domain.OrderNumber
import domain.Quantity
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import org.jdbi.v3.core.Jdbi
import org.jdbi.v3.core.statement.UnableToExecuteStatementException
import java.sql.SQLException
import java.util.concurrent.Callable
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.Executors

class PostgresOrderRepositoryTest :
  FunSpec({
    fun order(
      number: String,
      quantity: Int,
    ) = Order(
      number = OrderNumber.of(value = number).shouldNotBeNull(),
      quantity = Quantity.of(value = quantity).shouldNotBeNull(),
    )

    context("【サンプル】注文を PostgreSQL に保存する") {
      test("同じ番号の注文は、最初の1つだけを保存し、2つ目からは保存済みの注文を返す") {
        TestDatabase.open().use { database ->
          val orders = PostgresOrderRepository(jdbi = Jdbi.create(database))
          val first = order(number = "A-0001", quantity = 1)

          orders.addIfAbsent(order = first).shouldBeNull()
          orders.addIfAbsent(order = order(number = "A-0001", quantity = 2)) shouldBe first
          orders.addIfAbsent(order = order(number = "A-0001", quantity = 3)) shouldBe first
        }
      }

      test("番号が違えば、どちらも保存する") {
        TestDatabase.open().use { database ->
          val orders = PostgresOrderRepository(jdbi = Jdbi.create(database))

          orders.addIfAbsent(order = order(number = "A-0001", quantity = 1)).shouldBeNull()
          orders.addIfAbsent(order = order(number = "A-0002", quantity = 1)).shouldBeNull()
        }
      }

      test("同じ番号の注文が同時に来ても、保存するのは番号ごとに1つだけ") {
        val callers = 8
        val requests = List(size = 100) {
          order(number = "A-" + "$it".padStart(length = 4, padChar = '0'), quantity = 1)
        }

        val saved = TestDatabase.open().use { database ->
          val orders = PostgresOrderRepository(jdbi = Jdbi.create(database))
          val start = CyclicBarrier(callers)
          val saveAll = Callable {
            val _ = start.await()
            requests.count { request -> orders.addIfAbsent(order = request) == null }
          }
          Executors.newFixedThreadPool(callers).use { pool ->
            pool.invokeAll(List(size = callers) { saveAll }).sumOf { count -> count.get() }
          }
        }

        saved shouldBe requests.size
      }

      test("保存されている数量が範囲の外なら、注文として返さずに失敗する") {
        TestDatabase.open().use { database ->
          val jdbi = Jdbi.create(database)
          jdbi.useHandle<RuntimeException> { handle ->
            val _ = handle.execute("insert into orders (number, quantity) values ('A-0001', 0)")
          }

          shouldThrow<IllegalStateException> {
            PostgresOrderRepository(jdbi = jdbi).addIfAbsent(order = order(number = "A-0001", quantity = 1))
          }.message shouldBe "保存されている数量が正しくない: 0"
        }
      }

      test("数量のない注文は、DB が保存を断る") {
        TestDatabase.open().use { database ->
          val failure = shouldThrow<UnableToExecuteStatementException> {
            Jdbi.create(database).useHandle<RuntimeException> { handle ->
              val _ = handle.execute("insert into orders (number) values ('A-0001')")
            }
          }

          failure.cause.shouldBeInstanceOf<SQLException>().sqlState shouldBe NOT_NULL_VIOLATION
        }
      }
    }
  })

/** PostgreSQL が、必須の列に値がないときに返すエラーコード。 */
private const val NOT_NULL_VIOLATION = "23502"

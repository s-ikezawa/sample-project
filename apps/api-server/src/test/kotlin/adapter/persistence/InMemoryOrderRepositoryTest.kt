package adapter.persistence

import domain.Order
import domain.OrderNumber
import domain.Quantity
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import java.util.concurrent.Callable
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.Executors

class InMemoryOrderRepositoryTest :
  FunSpec({
    fun order(
      number: String,
      quantity: Int,
    ) = Order(
      number = OrderNumber.of(value = number).shouldNotBeNull(),
      quantity = Quantity.of(value = quantity).shouldNotBeNull(),
    )

    context("【サンプル】注文をメモリーに保存する") {
      test("同じ番号の注文は、最初の1つだけを保存し、2つ目からは保存済みの注文を返す") {
        val orders = InMemoryOrderRepository()
        val first = order(number = "A-0001", quantity = 1)

        orders.addIfAbsent(order = first).shouldBeNull()
        orders.addIfAbsent(order = order(number = "A-0001", quantity = 2)) shouldBe first
        orders.addIfAbsent(order = order(number = "A-0001", quantity = 3)) shouldBe first
      }

      test("番号が違えば、どちらも保存する") {
        val orders = InMemoryOrderRepository()

        orders.addIfAbsent(order = order(number = "A-0001", quantity = 1)).shouldBeNull()
        orders.addIfAbsent(order = order(number = "A-0002", quantity = 1)).shouldBeNull()
      }

      test("同じ番号の注文が同時に来ても、保存するのは番号ごとに1つだけ") {
        val callers = 8
        val requests = List(size = 1000) {
          order(number = "A-" + "$it".padStart(length = 4, padChar = '0'), quantity = 1)
        }

        val savedCounts = Executors.newFixedThreadPool(callers).use { pool ->
          List(size = 100) {
            val orders = InMemoryOrderRepository()
            val start = CyclicBarrier(callers)
            val saveAll = Callable {
              start.await()
              requests.count { request -> orders.addIfAbsent(order = request) == null }
            }
            pool.invokeAll(List(size = callers) { saveAll }).sumOf { saved -> saved.get() }
          }
        }

        savedCounts.distinct() shouldBe listOf(element = requests.size)
      }
    }
  })

package adapter.persistence

import com.zaxxer.hikari.HikariDataSource
import org.testcontainers.postgresql.PostgreSQLContainer
import java.util.concurrent.atomic.AtomicInteger

/**
 * テスト用の PostgreSQL。1つだけ起動し、`migrations` を適用した DB を、テストごとに複製して渡す。
 *
 * 版は、ルートの `docker-compose.yaml` の `postgres` とそろえる。
 */
object TestDatabase {
  private const val TEMPLATE = "migrated"
  private const val API_USER = "api_server"
  private const val API_PASSWORD = "api"

  private val copies = AtomicInteger()

  /** 止めるのは Testcontainers に任せる。消えてよいデータなので、ディスクへの書き込みを待たない。 */
  private val server = PostgreSQLContainer("postgres:18.7").withCommand("postgres", "-c", "fsync=off")

  init {
    server.start()
    execute(sql = "create role $API_USER login password '$API_PASSWORD'")
    execute(sql = "create database $TEMPLATE")
    migrate()
  }

  /** 空の表がそろった新しい DB に、API サーバーと同じ権限でつなぐ。使い終わったら閉じる。 */
  fun open(): HikariDataSource = create().open()

  /**
   * 空の表がそろった新しい DB を作る。
   *
   * 複製の元には同時に1つしか触れないので、1つずつ作る。
   */
  @Synchronized
  fun create(): TestConnection {
    val name = "test_${copies.incrementAndGet()}"
    execute(sql = "create database $name template $TEMPLATE")
    return connection(name = name)
  }

  /** 存在しない DB。つなごうとすると失敗する。 */
  fun missing(): TestConnection = connection(name = "missing")

  private fun connection(
    name: String,
  ) = TestConnection(
    url = "jdbc:postgresql://${server.host}:${server.firstMappedPort}/$name",
    user = API_USER,
    password = API_PASSWORD,
  )

  private fun execute(
    sql: String,
  ) {
    server.createConnection("").use { connection ->
      connection.createStatement().use { statement -> val _ = statement.execute(sql) }
    }
  }

  /** 開発や本番と同じ Atlas のコマンドで適用する。mise のタスクから動かすと、PATH に入っている。 */
  private fun migrate() {
    val target = "postgres://${server.username}:${server.password}@${server.host}:${server.firstMappedPort}/$TEMPLATE"
    val process = ProcessBuilder(
      "atlas",
      "migrate",
      "apply",
      "--dir",
      "file://migrations",
      "--url",
      "$target?sslmode=disable",
    ).redirectErrorStream(true).start()
    val output = process.inputStream.bufferedReader().readText()
    check(value = process.waitFor() == 0) { "マイグレーションに失敗しました\n$output" }
  }
}

/** テスト用の DB に、API サーバーと同じ権限でつなぐための値。 */
data class TestConnection(
  val url: String,
  val user: String,
  val password: String,
) {
  /** 使い終わったら閉じる。 */
  fun open(): HikariDataSource = openDatabase(url = url, user = user, password = password)
}
